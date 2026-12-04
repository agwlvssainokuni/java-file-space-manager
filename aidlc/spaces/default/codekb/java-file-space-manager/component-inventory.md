# コンポーネント一覧

パッケージ表記は `com.example.filespace` を `filespace` と略す。公開 API の詳細は [api-documentation.md](api-documentation.md) を参照。

## 本体（src/main）

### FileSpaces
- 場所：`filespace/FileSpaces.java`（公開、不変）
- 責務：設定から基底ディレクトリ・領域ルートを実パスで初期化し、重なりと基底外を拒否する。`TransferPolicy` を保持し、`DefaultFileSpaceManager` を払い出す
- 依存：`FileSpacesConfig`、`BaseDirectory`、`SpaceDefinition`、`TransferPolicy`、`DefaultFileSpaceManager`、`AtomicMover`

### FileSpaceManager
- 場所：`filespace/FileSpaceManager.java`（公開インタフェース、`AutoCloseable`）
- 責務：処理単位ごとのファイル操作の窓口（10 メソッド）

### DefaultFileSpaceManager
- 場所：`filespace/DefaultFileSpaceManager.java`（パッケージ内、非スレッドセーフ、494 行）
- 責務：`FileSpaceManager` の実装。自領域判定（`isOwn`）、他領域の一覧可否（`isListableOther`）、直接操作の許可（`requireDirect`）、copy / move の許可（`checkTransfer`、`policyId`）、送信元・送信先の解決、`copyTree` / `deleteTree` / `ensureNoSymbolicLinks`、一時領域の払い出しと `close()` での削除
- 依存：`FileSpaces`、`TransferPolicy`、`PathGuard`、`SpacePathSupport`、`AtomicMover`、`ExecutionContext`、`SpaceDefinition`、`TransferAction`
- 今回の意図 (1)(2) の主な変更箇所

### TransferPolicy
- 場所：`filespace/TransferPolicy.java`（公開、不変）
- 責務：明示ルールと標準ルール（`@temp` 関連）をまとめた許可テーブル。`allows`、`hasAnyRule`
- 依存：`FileSpacesConfig`、`SpaceDefinition`、`TransferRule`、`TransferAction`

### PathGuard
- 場所：`filespace/PathGuard.java`（パッケージ内）
- 責務：実パスによる境界検証。`resolveFollowing`（リンクをたどる。未存在部分は最も近い既存祖先から結合）、`resolveEntry`（末尾要素はリンク自体。末尾 `.`/`..` を拒否）、`isSymbolicLink`

### AtomicMover
- 場所：`filespace/AtomicMover.java`（パッケージ内、関数型インタフェース）
- 責務：`ATOMIC_MOVE` 付き移動の差し替え口。今回の意図 (2) で copy の最終段にも使う候補

### SpacePath
- 場所：`filespace/SpacePath.java`（公開、sealed）
- 責務：領域と検証済み相対パスの組

### SpacePathSupport
- 場所：`filespace/SpacePathSupport.java`（公開）
- 責務：相対パスの検証（`validate`）と `SpacePath` の唯一の実装 `DefaultSpacePath`（record、パッケージ内からは検証なしで構築可能）

### Space
- 場所：`filespace/Space.java`（公開、sealed）
- 責務：領域ハンドルの共通インタフェース（`TempSpace`、`FunctionSpace`）

### FunctionSpace
- 場所：`filespace/FunctionSpace.java`（公開 record）
- 責務：機能ID領域のハンドル

### TempSpace
- 場所：`filespace/TempSpace.java`（公開 record）
- 責務：一時領域のハンドル（ID は UUID）

### SpaceEntry
- 場所：`filespace/SpaceEntry.java`（公開 record）
- 責務：`listFiles` の要素（パス・種別・サイズ）

### ExecutionContext
- 場所：`filespace/ExecutionContext.java`（公開）
- 責務：現在の機能ID `FUNCTION_ID`（`ScopedValue<String>`）

### SpaceException
- 場所：`filespace/SpaceException.java`（公開、非チェック例外の基底）

### SpaceAccessDeniedException
- 場所：`filespace/SpaceAccessDeniedException.java`（公開）
- 責務：権限違反・領域外到達など

### InvalidSpacePathException
- 場所：`filespace/InvalidSpacePathException.java`（公開）
- 責務：相対パスの規則違反、自分の配下への転送

### SpaceIoException
- 場所：`filespace/SpaceIoException.java`（公開）
- 責務：I/O エラー（原因の `IOException` を必ず保持）

### FileSpacesConfig
- 場所：`filespace/config/FileSpacesConfig.java`（公開 record）
- 責務：設定全体と構築時の検証
- 依存：`BaseDirectory`、`SpaceDefinition`、`TransferRule`

### BaseDirectory
- 場所：`filespace/config/BaseDirectory.java`（公開 record）

### SpaceDefinition
- 場所：`filespace/config/SpaceDefinition.java`（公開 record）
- 責務：領域の定義と `TEMP_ID`。サブパスの検証に `SpacePathSupport` を使う（`config` → `filespace` の逆向き依存）

### TransferRule
- 場所：`filespace/config/TransferRule.java`（公開 record）

### TransferAction
- 場所：`filespace/config/TransferAction.java`（公開 enum）

## テスト補助（src/test）

### SpaceTestSupport
- 場所：`filespace/SpaceTestSupport.java`
- 責務：`@TempDir` に 3 つの基底ディレクトリと領域外 `outside` を作り、仕様書 4.2 の構成で初期化する抽象基底。`runAs`、`callAs`、`write`、`read`、`chmod` など

### TestConfigs
- 場所：`filespace/TestConfigs.java`
- 責務：仕様書 4.2 の設定（`FUNC_INGEST`、`FUNC_SFTP_A_ROOT`、`FUNC_SFTP_B_OUT`、明示ルール 3 本）

### PropagationWorkload
- 場所：`filespace/PropagationWorkload.java`
- 責務：Web / バッチの伝播テストで使う 1 回分の処理（一時領域 2 つ → copy → 自領域へ move）

### OverheadBenchmark
- 場所：`filespace/OverheadBenchmark.java`
- 責務：NFR2 の計測プログラム（テストではない）。`./gradlew benchmark` から `mainClass` 文字列で起動される

テストクラス（14 個）の一覧は [code-quality-assessment.md](code-quality-assessment.md) の「テスト」を参照。
