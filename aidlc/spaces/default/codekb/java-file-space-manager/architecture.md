# Architecture — java-file-space-manager

## Architecture Analysis

### System Overview

単一の Gradle プロジェクトで作る Java 25 ライブラリである。入口の `FileSpaces`（アプリ全体で 1 つ、不変）が設定から領域ルートを実パスで解決し、処理単位ごとに `FileSpaceManager`（実装は `DefaultFileSpaceManager`）を払い出す。マネージャは、受け取った `SpacePath` を検証し直し、権限を判定し、`PathGuard` で実パスの境界を検証してから `java.nio.file.Files` を呼ぶ。testFixtures のソースセットが、利用側に配る ArchUnit ルールを持つ。

### Architectural Style

モノリシックなライブラリ（単一プロジェクト、main は 2 パッケージ）。根拠：`settings.gradle.kts` は `rootProject.name` だけ、`build.gradle.kts` のプラグインは `java-library`、`java-test-fixtures`、Error Prone、Spotless、`jacoco`。本体にエントリポイントはなく、利用側のアプリから呼ばれる。設計の型は「ファサード＋値オブジェクト＋差し替え口」：

- ファサード：`FileSpaceManager`（公開 interface）と `DefaultFileSpaceManager`（パッケージ内の final クラス）
- 値オブジェクト：`SpacePath`（sealed、実装は `SpacePathSupport.DefaultSpacePath` だけ）、`Space`（sealed：`FunctionSpace` / `TempSpace`）、`SpaceEntry`、設定の record
- 差し替え口：`AtomicMover`、`LinkCreator`（パッケージ内の関数型 interface。テストで別ファイルシステムや割り込みを模擬する）

| ソースセット | 中身 | 依存 |
|-------------|------|------|
| main | `cherry.filespace`、`cherry.filespace.config` | JSpecify（`api`）だけ |
| testFixtures | `cherry.filespace.archunit.FileSpaceArchRules` | main、ArchUnit（`testFixturesApi`） |
| test | テスト、テスト支援、計測（`OverheadBenchmark`）、ArchUnit 用サンプル、NullAway 確認用のリソース | main、testFixtures、JUnit 5 |

### Component Relationships

```mermaid
flowchart LR
    App["利用側アプリ"] --> FS["FileSpaces"]
    App --> EC["ExecutionContext.FUNCTION_ID"]
    AppTest["利用側のテスト"] --> AR["FileSpaceArchRules（testFixtures）"]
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
- 利用側のテスト → `FileSpaceArchRules`（testFixtures の ArchUnit ルール）
- `FileSpaces` → `FileSpacesConfig`、`TransferPolicy`、`DefaultFileSpaceManager`（`openManager` で生成）
- `DefaultFileSpaceManager` は `FileSpaceManager` を実装し、`SpacePathSupport`、`PathGuard`、`TransferPolicy`、`AtomicMover`・`LinkCreator`、`ExecutionContext` を使う
- `java.nio.file.Files` を呼ぶのは `DefaultFileSpaceManager`、`PathGuard`、`FileSpaces`、`AtomicMover`、`LinkCreator` の 5 つだけ
- 設定（`SpaceDefinition`）は `SpacePathSupport.validate` でサブパスを検証する

### Data Flow

1. 起動時：`FileSpacesConfig` を Java コードで組み立てる（構築時に検証、不正なら `IllegalArgumentException`）→ `FileSpaces.initialize` が基底ディレクトリと領域ルートを `toRealPath()` で解決し、重なり・基底外を拒否する。
2. 処理ごと：機能IDを `ScopedValue` に束縛 → `openManager()` → 操作 → `close()` で払い出した一時領域を削除。
3. 操作ごと：`SpacePath` → 相対パスの再検証 → 権限判定 → 領域ルートの実パスから対象を解決して `startsWith` で境界検証 → `Files` で実行 → `IOException` は `SpaceIoException` に包む。
4. ファイル内容は `InputStream` / `OutputStream` で呼び出し側とやり取りする。基盤は内容を解釈しない。`byte[]` を直接やり取りする API はまだない。

### Key Design Decisions

詳細は `docs/design-notes.md`。

- 疑わしいパス表記は正規化せず一律に拒否する（1.2）。文字列検証と実パス検証の二段構え（3 章）。
- `SpacePath` を sealed にし、受け取った値も再検証、`PathGuard.resolveEntry` で末尾の `.`/`..` を拒否する（8.1）。
- 通常のファイル以外（ディレクトリ・FIFO など）は読み書きしない。拒否は `SpaceAccessDeniedException`（8.2）。
- 例外は非チェックの `SpaceException` 系 3 種。設定の不正だけ `IllegalArgumentException`（1.1）。
- copy は一時名を経由してハードリンク／アトミック移動で付け替える（10 章）。
- main の依存は JSpecify だけ。null 契約は NullAway、ファイル API の制限は ArchUnit、ライセンスヘッダは Spotless で機械的に守る（12・13 章）。

### Improvement Opportunities

- `DefaultFileSpaceManager`（636 行）を、権限判定・パス解決・ツリー操作に分ける余地がある。
- TOCTOU と残骸の掃除は既知の限界として残る（`docs/design-notes.md` 8.2・10.2・10.5）。
- CI がない。

## Interaction Diagrams

### 1. Web リクエストでの書き込みと移動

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
    G-->>M: 実パス（領域内）
    M->>F: newOutputStream(CREATE_NEW, NOFOLLOW_LINKS)
    SV->>M: move(temp:/upload.dat, FUNC_INGEST:/inbox/upload.dat)
    M->>M: checkTransfer
    M->>F: move(ATOMIC_MOVE)（AtomicMover 経由）
    SV->>M: close()
    M->>F: walkFileTree + delete（一時領域を削除）
```

テキストによる代替：ハンドラが機能IDを束縛 → `openManager()` → `createTempSpace()` が `@temp/<UUID>` を作る → `newOutputStream` は `PathGuard.resolveFollowing` で実パスを検証してから `NOFOLLOW_LINKS` 付きで開く → `move` は `checkTransfer` で許可を判定し、`AtomicMover` で `ATOMIC_MOVE` する → `close()` が払い出した一時領域を配下ごと削除する。

### 2. 自領域のファイルの読み込み（`newInputStream`）

```mermaid
sequenceDiagram
    participant C as 呼び出し側
    participant M as DefaultFileSpaceManager
    participant G as PathGuard
    participant F as java.nio.file.Files
    C->>M: newInputStream(file)
    M->>M: requireDirect（閉じていないか、再検証、自領域か）
    M->>G: resolveFollowing(root, relativePath)
    G-->>M: 実パス（領域内）
    M->>F: readAttributes(NOFOLLOW)
    alt 通常のファイルでない
        M-->>C: SpaceAccessDeniedException
    else 通常のファイル
        M->>F: newInputStream(real, NOFOLLOW)
        M-->>C: InputStream
    end
```

テキストによる代替：`newInputStream` は `requireDirect` で自領域かを確かめ、`PathGuard.resolveFollowing` で実パスに解決して境界を検証する。属性をリンクをたどらずに読み、通常のファイルでなければ `SpaceAccessDeniedException`、通常のファイルなら `NOFOLLOW_LINKS` で開いて返す。I/O の失敗は `SpaceIoException`。このワークフローの `readAllBytes` は、この経路の上に作る見込みである。

### 3. 領域間の copy（アトミックなコピー）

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
    M->>M: checkTransfer（再検証、権限）
    M->>TP: allows(fromId, toId, COPY, current)
    M->>G: resolveEntry(source) / resolveFollowing(target)
    M->>F: walkFileTree + copy → .filespace-tmp-UUID
    alt ファイル
        M->>L: createLink(final, temp)
        M->>F: delete(temp)
    else ディレクトリ、またはハードリンク不可
        M->>F: exists(final)?
        M->>A: move(temp, final)
    end
    opt 失敗
        M->>F: 自分の一時名だけを削除
    end
```

テキストによる代替：`copy` は相対パスの再検証と許可判定の後、送信元をリンク自体で、送信先を実パスで解決する（送信先が既にあれば失敗、親がなければ作る）。送信先と同じディレクトリの一時名 `.filespace-tmp-<UUID>` にツリーをコピーし（走査中にリンクと予約名を拒否）、ファイルならハードリンクで最終名を「無ければ作る」形で作って一時名を消す。ディレクトリ、またはハードリンクを使えないときは、最終名がないことを確かめて `AtomicMover` で付け替える。失敗したら自分の一時名のものだけを消す。このワークフローの `write(SpacePath, byte[], boolean)` は、この一時名と付け替えの仕組みを使う見込みである。
