# Component Inventory — java-file-space-manager

## 本体：`cherry.filespace`

### FileSpaces
- 公開・final。設定から領域ルートを初期化し、`FileSpaceManager` を払い出す入口。不変でアプリ全体で共有する。
- 依存：`FileSpacesConfig`、`TransferPolicy`、`DefaultFileSpaceManager`、`AtomicMover`、`LinkCreator`。

### FileSpaceManager
- 公開 interface（`AutoCloseable`）。処理単位ごとのファイル操作の窓口。スレッドセーフでない。

### DefaultFileSpaceManager
- package-private。`FileSpaceManager` の唯一の実装。権限判定、境界検証、アトミックな copy / write、一時領域の払い出しと削除。
- 依存：`FileSpaces`、`ExecutionContext`、`PathGuard`、`SpacePathSupport`、`TransferPolicy`、`AtomicMover`、`LinkCreator`。

### PathGuard
- package-private。実パスへの解決と、領域ルート配下にあることの検証。

### SpacePathSupport
- 公開・final。相対パスの検証（`validate`）と `SpacePath` の生成（`create`）。予約接頭辞 `.filespace-tmp-`。`SpacePath` の唯一の実装 `DefaultSpacePath` を持つ。

### SpacePath
- 公開 sealed interface。領域と検証済み相対パスの組。

### Space
- 公開 sealed interface。`FunctionSpace` と `TempSpace` だけを許す。

### FunctionSpace
- 公開 record。機能IDの領域のハンドル。

### TempSpace
- 公開 record。処理ごとに払い出す一時領域のハンドル。

### SpaceEntry
- 公開 record。`listFiles` の要素。

### ExecutionContext
- 公開・final。`FUNCTION_ID`（`ScopedValue<String>`）を持つ。

### TransferPolicy
- 公開・final。明示の許可ルールの表。不変。

### AtomicMover
- package-private の関数型 interface。アトミックな移動の差し替え口（テスト用）。

### LinkCreator
- package-private の関数型 interface。ハードリンクの作成の差し替え口（テスト用）。

### SpaceException
- 公開。実行時の失敗の非チェック例外の基底。

### InvalidSpacePathException
- 公開。パスの規則違反。

### SpaceAccessDeniedException
- 公開。権限違反・領域外への到達など。

### SpaceIoException
- 公開。I/O エラー。原因の `IOException` を必ず持つ。

### package-info（cherry.filespace）
- `@NullMarked`。

## 本体：`cherry.filespace.config`

### FileSpacesConfig
- 公開 record。設定全体。構築時に全体の整合を検証する。

### BaseDirectory
- 公開 record。基底ディレクトリの名前と実パス。

### SpaceDefinition
- 公開 record。領域の定義（機能ID領域または `@temp`）。

### TransferRule
- 公開 record。向きのある許可ルール。

### TransferAction
- 公開 enum。`COPY`、`MOVE`。

### package-info（cherry.filespace.config）
- `@NullMarked`。

## testFixtures：`cherry.filespace.archunit`

### FileSpaceArchRules
- 公開・final。利用側に配る ArchUnit ルール `NO_DIRECT_FILE_ACCESS`。依存：ArchUnit。

## テスト側

### SpaceTestSupport
- テストの共通の土台（`@TempDir` で基底ディレクトリを用意する）。

### TestConfigs
- テスト用の設定と機能IDの定数。

### PropagationWorkload
- Web とバッチの伝播テストで共通に使う処理。

### OverheadBenchmark
- オーバーヘッドの計測（`benchmark` タスク）。テストではない。

### NullAwayProbeTest
- 本体と同じ NullAway の設定で確認用のソースをコンパイルし、検査が効くことを確かめる。

### FileSpaceArchRulesTest
- ArchUnit ルールの検出・メッセージ・回帰の確認。

### ArchUnit samples
- `src/test/java/cherry/filespace/archunit/samples/` の違反用・非違反用のサンプル 9 つ。

### NullAway probe sources
- `src/test/resources/nullaway-probe/` の clean / violation のソース。

### Test classes
- そのほかのテストクラス（`AccessControlTest`、`AtomicCopyTest`、`BatchPropagationTest`、`BytesOperationsTest`、`CopyMoveTest`、`ExecutionContextTest`、`FileOperationsTest`、`FileSpacesInitTest`、`ForgedSpacePathTest`、`SpacePathTest`、`SpecialFileTest`、`TempSpaceLifecycleTest`、`TempSpacePermissionTest`、`TransferPolicyTest`、`TraversalAttackTest`、`WebPropagationTest`、`config.FileSpacesConfigTest`）。
