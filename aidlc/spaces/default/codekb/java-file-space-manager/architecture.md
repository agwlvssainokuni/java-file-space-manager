# アーキテクチャ

## Architecture Analysis

### System Overview

単一モジュールの Java 25 ライブラリ。アプリ全体で共有する不変の `FileSpaces`（設定・許可テーブル・領域ルートの実パス）と、処理単位ごとに作る可変の `FileSpaceManager`（払い出した一時領域の表を持つ）の 2 層で構成される。現在の機能IDは操作のたびに `ScopedValue` から読むため、コア API は HTTP やバッチフレームワークに依存しない。

### Architectural Style

モノリシックなライブラリ（デプロイ単位なし）。インタフェース `FileSpaceManager` とパッケージ内実装 `DefaultFileSpaceManager` を分け、権限判定（`TransferPolicy`）・境界検証（`PathGuard`）・パス検証（`SpacePathSupport`）・アトミック移動（`AtomicMover`）を小さな協力クラスに分けている。証拠：`build.gradle.kts` は `java` プラグインのみで `application` などがない。

### Component Relationships

```mermaid
flowchart LR
    App[利用アプリ] --> FS[FileSpaces]
    App --> FSM[FileSpaceManager]
    App --> EC[ExecutionContext]
    FS --> CFG[config.FileSpacesConfig]
    FS --> TP[TransferPolicy]
    FS -->|openManager| DFSM[DefaultFileSpaceManager]
    DFSM -.implements.-> FSM
    DFSM --> TP
    DFSM --> PG[PathGuard]
    DFSM --> SPS[SpacePathSupport]
    DFSM --> AM[AtomicMover]
    DFSM --> EC
    TP --> CFG
    CFG --> SPS
```

テキスト版：利用アプリは `FileSpaces`・`FileSpaceManager`・`ExecutionContext` を使う。`FileSpaces` は設定から `TransferPolicy` を作り、`openManager` で `DefaultFileSpaceManager`（`FileSpaceManager` の実装）を作る。`DefaultFileSpaceManager` は許可判定に `TransferPolicy`、境界検証に `PathGuard`、相対パスの再検証に `SpacePathSupport`、移動に `AtomicMover`、機能IDの取得に `ExecutionContext` を使う。`config.SpaceDefinition` もサブパスの検証に `SpacePathSupport` を使う（パッケージ間の相互依存）。

各コンポーネントの責務は [component-inventory.md](component-inventory.md) を参照。

### Data Flow

1. 起動時：`FileSpacesConfig`（record、構築時に検証）→ `FileSpaces.initialize` が基底ディレクトリ・領域ルートを実パスに解決し、領域の重なりを拒否し、`TransferPolicy` を構築する。
2. 処理単位ごと：`ScopedValue.where(FUNCTION_ID, id)` の中で `openManager()` → 操作 → `close()`（一時領域を削除）。
3. 操作ごと：`SpacePath` を再検証 → 自領域・許可ルールを判定 → `PathGuard` で実パスに解決し領域ルート配下かを検証 → `java.nio.file.Files` で I/O → `IOException` を `SpaceIoException` に包む。

### Key Design Decisions

| 判断 | 理由・影響（出典：`docs/design-notes.md`） |
|------|------|
| 疑わしい表記（`..`、先頭 `/` など）は正規化せず一律拒否 | 抜け道を作りにくい（1.2 節） |
| 実パス（`toRealPath`）による境界検証を全操作で行う | シンボリックリンクによる領域外到達を防ぐ。TOCTOU は既知の限界（3 章） |
| `SpacePath` を sealed にし、受け取った値も再検証する | 偽造パスで領域ルートを消せた指摘 R-01 への多重防御（8.1 節） |
| 一時領域はマネージャ内の ID → 実パス表で管理 | 同じ ID で手作りした `TempSpace` を自領域とみなさない |
| 許可テーブル上、一時領域は常に `@temp` として引く | `@temp` ⇔ 機能ID領域の標準ルールは現在の機能IDにだけ効く。結果として一時領域から他の機能ID領域へは明示の `@temp` ルールがない限り転送できない（今回の意図 (1) の対象） |
| move はまず `ATOMIC_MOVE`、不可ならコピー → 元を削除 | 別マウントの SFTP 連携に対応し、データを失わない方を優先（1.3 節） |
| copy は宛先の最終名へ直接コピーし、失敗時に宛先を削除 | コピー途中の状態が宛先名で見える（今回の意図 (2) の対象） |
| 本体は JDK 以外に依存しない | NFR4 |

### Improvement Opportunities

- 今回の意図 (1)(2)(3)（[code-quality-assessment.md](code-quality-assessment.md) 参照）
- `filespace` ⇔ `filespace.config` の相互依存の解消（検証関数を config 側に置く、など）
- TOCTOU 対策（`SecureDirectoryStream` 等）と一時領域の残骸の掃除（PoC 範囲外として記録済み）

## Interaction Diagrams

### 1. Web リクエストでの書き込みと自領域への移動

```mermaid
sequenceDiagram
    participant H as HTTP ハンドラ
    participant SV as ScopedValue
    participant FS as FileSpaces
    participant M as DefaultFileSpaceManager
    participant PG as PathGuard
    participant AM as AtomicMover
    H->>SV: where(FUNCTION_ID, "FUNC_INGEST").call
    SV->>FS: openManager()
    FS-->>SV: manager
    SV->>M: createTempSpace()
    M-->>SV: TempSpace(UUID)
    SV->>M: newOutputStream(temp:/upload.dat)
    M->>PG: resolveFollowing(tempRoot, "upload.dat")
    PG-->>M: 実パス（領域内を検証済み）
    SV->>M: move(temp:/upload.dat, FUNC_INGEST:/inbox/upload.dat)
    M->>M: checkTransfer（@temp → FUNC_INGEST の標準ルール、現在の機能IDと一致）
    M->>AM: move(src, dst)  ATOMIC_MOVE
    SV->>M: close()
    M->>M: 払い出した一時領域を削除
```

テキスト版：ハンドラが機能IDを束縛し、マネージャを開く。一時領域を払い出して書き込み（`PathGuard` で境界検証）、`move` で自分の機能ID領域へ移す。`checkTransfer` は一時領域を `@temp` として許可テーブルを引き、`@temp → FUNC_INGEST` の標準ルール（現在の機能IDが FUNC_INGEST のときだけ有効）で許可する。移動は `AtomicMover` の `ATOMIC_MOVE`。最後に `close()` で一時領域を消す。

### 2. 領域間 copy の権限判定と実行（現行）

```mermaid
flowchart TD
    A[copy source, target] --> B[ensureOpen と SpacePath の再検証]
    B --> C{自分が払い出していない一時領域が絡むか}
    C -- はい --> X[SpaceAccessDeniedException]
    C -- いいえ --> D{送信元・送信先のどちらかが自領域か}
    D -- いいえ --> X
    D -- はい --> E{同じ領域か}
    E -- はい --> G[resolveSource / resolveTarget]
    E -- いいえ --> F{"policy.allows(policyId(from), policyId(to), COPY, 現在の機能ID)<br/>一時領域は @temp に置き換え"}
    F -- いいえ --> X
    F -- はい --> G
    G --> H[宛先が存在しないことを確認し親を作成]
    H --> I[copyTree：宛先の最終名へ直接コピー]
    I -- 失敗 --> J[宛先を削除して SpaceIoException]
    I -- 成功 --> K[完了]
```

テキスト版：`copy` はまず閉じていないことと `SpacePath` を確かめる。他インスタンスの一時領域が絡めば拒否、どちらも自領域でなければ拒否、同じ領域なら許可、それ以外は許可テーブルで判定する（一時領域は `@temp` に置き換える）。許可されたら送信元（リンクは拒否）と送信先（存在すれば失敗、親は作る）を解決し、`copyTree` で宛先の最終名へ直接コピーする。失敗したら宛先を削除して `SpaceIoException` を投げる。今回の意図では、(1) の置き換え規則と (2) の直接コピーがそれぞれ変更対象になる。

### 3. move の別ファイルシステムへのフォールバック

```mermaid
sequenceDiagram
    participant M as DefaultFileSpaceManager
    participant AM as AtomicMover
    participant F as Files
    M->>M: checkTransfer(MOVE) と領域ルートの移動拒否
    M->>M: ensureNoSymbolicLinks(src)
    M->>AM: move(src, dst)
    alt 成功
        AM-->>M: 完了
    else AtomicMoveNotSupportedException
        M->>F: copyTree(src, dst)
        M->>F: deleteTree(src)
    else その他の IOException
        M-->>M: SpaceIoException（切り替えない）
    end
```

テキスト版：move は権限判定と領域ルートの移動拒否の後、配下にリンクがないことを確かめて `ATOMIC_MOVE` を試す。別ファイルシステムで不可なら `copyTree` → `deleteTree` に切り替え、その他の I/O エラーは切り替えずに `SpaceIoException` にする。
