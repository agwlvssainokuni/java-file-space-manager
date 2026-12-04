# Architecture — java-file-space-manager

## Architecture Analysis

### System Overview

単一の Gradle プロジェクトで作る、外部依存のない Java 25 ライブラリである。入口の `FileSpaces`（アプリ全体で 1 つ、不変）が設定から領域ルートを実パスで解決し、処理単位ごとに `FileSpaceManager`（実装は `DefaultFileSpaceManager`）を払い出す。マネージャは、受け取った `SpacePath` を検証し直し、権限を判定し、`PathGuard` で実パスの境界を検証してから `java.nio.file.Files` を呼ぶ。

### Architectural Style

モノリシックなライブラリ（単一モジュール、2 パッケージ）。根拠：`settings.gradle.kts` は `rootProject.name` だけ、`build.gradle.kts` は `java` プラグインだけ。サーバーやエントリポイント（`main`）は本体になく、利用側のアプリから呼ばれる。設計の型は「ファサード＋値オブジェクト＋差し替え口」：

- ファサード：`FileSpaceManager`（公開 interface）と `DefaultFileSpaceManager`（パッケージ内の final クラス）
- 値オブジェクト：`SpacePath`（sealed、実装は `SpacePathSupport.DefaultSpacePath` の 1 つ）、`Space`（sealed：`FunctionSpace` / `TempSpace`）、`SpaceEntry`、設定の `record`
- 差し替え口：`AtomicMover`、`LinkCreator`（パッケージ内の関数型 interface。テストで別ファイルシステムや割り込みを模擬する）

### Component Relationships

```mermaid
flowchart LR
    App["利用側アプリ"] --> FS["FileSpaces"]
    App --> EC["ExecutionContext.FUNCTION_ID"]
    FS --> CFG["config: FileSpacesConfig"]
    FS --> TP["TransferPolicy"]
    FS -->|openManager| DFM["DefaultFileSpaceManager"]
    DFM -.implements.-> FSM["FileSpaceManager"]
    DFM --> SPS["SpacePathSupport"]
    DFM --> PG["PathGuard"]
    DFM --> TP
    DFM --> AM["AtomicMover"]
    DFM --> LC["LinkCreator"]
    DFM --> EC
    PG --> NIO["java.nio.file.Files"]
    DFM --> NIO
    FS --> NIO
    AM --> NIO
    LC --> NIO
    CFG --> SPS
```

テキストによる代替：

- 利用側アプリ → `FileSpaces`（初期化・マネージャの払い出し）、`ExecutionContext.FUNCTION_ID`（機能IDの束縛）
- `FileSpaces` → `FileSpacesConfig`（設定）、`TransferPolicy`（許可テーブル）、`DefaultFileSpaceManager`（`openManager` で生成）
- `DefaultFileSpaceManager` は `FileSpaceManager` を実装し、`SpacePathSupport`（再検証）、`PathGuard`（境界検証）、`TransferPolicy`（転送の許可）、`AtomicMover`・`LinkCreator`（差し替え口）、`ExecutionContext`（現在の機能ID）を使う
- `java.nio.file.Files` を呼ぶのは `DefaultFileSpaceManager`、`PathGuard`、`FileSpaces`、`AtomicMover`、`LinkCreator` の 5 つだけ
- 設定（`SpaceDefinition`）は `SpacePathSupport.validate` でサブパスを検証する

### Data Flow

1. 起動時：`FileSpacesConfig` を Java コードで組み立てる（構築時に検証、不正なら `IllegalArgumentException`）→ `FileSpaces.initialize` が基底ディレクトリと領域ルートを `toRealPath()` で解決し、重なり・基底外を拒否する。
2. 処理ごと：機能IDを `ScopedValue` に束縛 → `openManager()` → 操作 → `close()` で払い出した一時領域を削除。
3. 操作ごと：`SpacePath`（領域＋相対パス）→ 相対パスの再検証 → 権限判定（自領域か、許可ルールがあるか）→ 領域ルートの実パスから対象を解決して `startsWith` で境界検証 → `Files` で実行 → `IOException` は `SpaceIoException` に包む。
4. データ（ファイル内容）は `InputStream` / `OutputStream` で呼び出し側とやり取りする。基盤は内容を解釈しない。

### Key Design Decisions

`docs/design-notes.md` に詳しい。要点だけを挙げる。

- 疑わしいパス表記は正規化せず一律に拒否する（1.2）。文字列検証と実パス検証の二段構え（3 章）。
- `SpacePath` を sealed にし、受け取った値も再検証、`PathGuard.resolveEntry` で末尾の `.`/`..` を拒否する三段の防御（8.1）。
- 例外は非チェックの `SpaceException` 系 3 種。設定の不正だけ `IllegalArgumentException`（1.1）。
- 一時領域は許可判定で「現在の機能ID」として扱う（9 章）。
- copy は一時名を経由してハードリンク／アトミック移動で付け替える（10 章）。
- 機能IDは `ScopedValue` で渡し、コア API は HTTP やバッチフレームワークに依存しない（5 章）。

### Improvement Opportunities

- `DefaultFileSpaceManager`（612 行）を、権限判定・パス解決・ツリー操作に分ける余地がある。
- ファイル API を使ってよいクラスが規約でしか守られていない。ArchUnit で機械的に守る（このワークフローの目的）。
- null の扱いが `Objects.requireNonNull`・明示の null 確認・`Optional` の併用で、注釈がない。JSpecify と NullAway で契約を型に表す（このワークフローの目的）。
- TOCTOU と残骸の掃除は既知の限界として残る（`docs/design-notes.md` 3 章・7 章・10.5）。

## Interaction Diagrams

### 1. Web リクエストでの書き込みと移動（README の例）

```mermaid
sequenceDiagram
    participant H as HTTPハンドラ
    participant SV as ScopedValue
    participant FS as FileSpaces
    participant M as DefaultFileSpaceManager
    participant G as PathGuard
    participant F as java.nio.file.Files
    H->>SV: where(FUNCTION_ID, "FUNC_INGEST").call
    SV->>FS: openManager()
    FS-->>SV: manager
    SV->>M: createTempSpace()
    M->>F: createDirectory(@temp/UUID)
    SV->>M: newOutputStream(temp:/upload.dat, false)
    M->>G: resolveFollowing(tempRoot, "upload.dat")
    G->>F: exists / toRealPath
    G-->>M: 実パス（領域内）
    M->>F: newOutputStream(CREATE_NEW, NOFOLLOW_LINKS)
    SV->>M: move(temp:/upload.dat, FUNC_INGEST:/inbox/upload.dat)
    M->>M: checkTransfer（一時領域⇔自機能ID領域は許可）
    M->>F: move(ATOMIC_MOVE)（AtomicMover 経由）
    SV->>M: close()
    M->>F: walkFileTree + delete（一時領域を削除）
```

テキストによる代替：ハンドラが機能IDを束縛 → `openManager()` → `createTempSpace()` が `@temp/<UUID>` を作る → `newOutputStream` は `PathGuard.resolveFollowing` で実パスを検証してから `NOFOLLOW_LINKS` 付きで開く → `move` は `checkTransfer` で許可を判定し、`AtomicMover` で `ATOMIC_MOVE` する → `close()` が払い出した一時領域を配下ごと削除する。

### 2. 領域間の copy（アトミックなコピー）

```mermaid
sequenceDiagram
    participant C as 呼び出し側
    participant M as DefaultFileSpaceManager
    participant TP as TransferPolicy
    participant G as PathGuard
    participant L as LinkCreator
    participant A as AtomicMover
    participant F as java.nio.file.Files
    C->>M: copy(source, target)
    M->>M: revalidate（相対パスを再検証）
    M->>TP: allows(fromId, toId, COPY, current)
    M->>G: resolveEntry(source) / resolveFollowing(target)
    M->>F: exists(target) / createDirectories(parent)
    M->>F: walkFileTree + copy → .filespace-tmp-UUID
    alt ファイル
        M->>L: createLink(final, temp)
        M->>F: delete(temp)
    else ディレクトリ、またはハードリンク不可
        M->>F: exists(final)
        M->>A: move(temp, final)
    end
    opt 失敗
        M->>F: 自分の一時名だけを削除
    end
```

テキストによる代替：`copy` は相対パスの再検証と許可判定の後、送信元をリンク自体で、送信先を実パスで解決する。送信先と同じディレクトリの一時名 `.filespace-tmp-<UUID>` にツリーをコピーし（走査中にリンクと予約名を拒否）、ファイルならハードリンクで最終名を作って一時名を消す。ディレクトリ、またはハードリンクを使えないときは、最終名がないことを確かめて `AtomicMover` で付け替える。失敗したら自分の一時名のものだけを消す。

### 3. 別ファイルシステム間の move

```mermaid
flowchart TD
    S["move(source, target)"] --> P["checkTransfer(MOVE)"]
    P --> R["resolveSource / resolveTarget"]
    R --> E["ensureTransferable（リンク・予約名の検査）"]
    E --> AM{"AtomicMover.move"}
    AM -->|成功| OK["完了"]
    AM -->|AtomicMoveNotSupportedException| CP["copyAtomically（一時名経由）"]
    AM -->|そのほかの IOException| ERR1["SpaceIoException"]
    CP -->|失敗| ERR2["SpaceIoException（宛先は作らない）"]
    CP -->|成功| DEL["deleteTree(source)"]
    DEL -->|失敗| ERR3["SpaceIoException（宛先は残す）"]
    DEL -->|成功| OK
```

テキストによる代替：`move` はまずアトミックな移動を試す。`AtomicMoveNotSupportedException` のときだけ、一時名を経由するコピーと元の削除に切り替える。コピーに失敗したら宛先を作らずに、元の削除に失敗したら宛先を残したまま `SpaceIoException` を投げる。それ以外の `IOException` は切り替えずに `SpaceIoException` にする。
