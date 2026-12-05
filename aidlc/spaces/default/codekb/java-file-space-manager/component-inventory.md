# Component Inventory — java-file-space-manager

## 本体：`cherry.filespace`

### FileSpaces
設定から領域ルートを初期化し、マネージャを払い出す入口（`FileSpaces.java`、171 行）。機能ID領域のルートの表 `functionRoots`（L53）と一時領域のルート `tempRoot`（L55）、許可テーブル（L52）を持つ。不変。依存：`config.*`、`TransferPolicy`、`DefaultFileSpaceManager`、`SpaceIoException`。

### FileSpaceManager
ファイル操作の窓口の interface（`FileSpaceManager.java`、208 行）。13 の抽象メソッド。スレッドセーフではない。

### DefaultFileSpaceManager
`FileSpaceManager` の唯一の実装（`DefaultFileSpaceManager.java`、772 行、パッケージ内）。払い出した一時領域の表 `issuedTemps`（L66）を持つ。権限の判定（`isOwn` L442-447、`isListableOther` L453-459、`rootOf` L462-474、`requireDirect` L477-484、`checkTransfer` L494-540）、アトミックなコピーと書き込み（L590-680）、ツリーの走査（L688-771）を行う。依存：`FileSpaces`、`ExecutionContext`、`TransferPolicy`、`PathGuard`、`SpacePathSupport`、`AtomicMover`、`LinkCreator`、例外。

### PathGuard
実パスによる境界検証（`PathGuard.java`、126 行、パッケージ内）。`resolveFollowing`（リンクをたどる。L51-79）、`resolveEntry`（末尾はリンク自体。L96-109）、`isSymbolicLink`。

### SpacePathSupport
相対パスの検証と `SpacePath` の唯一の実装 `DefaultSpacePath`（`SpacePathSupport.java`、158 行）。予約接頭辞 `.filespace-tmp-`（L34）の判定は大文字小文字を区別しない（L103-105）。

### SpacePath
領域と相対パスの組（sealed interface。`SpacePath.java`、136 行）。`extension()` と `baseName()` は default メソッド。

### Space
領域の sealed interface（`Space.java`、49 行）。`permits TempSpace, FunctionSpace`（L25）。

### FunctionSpace
機能ID領域の record（`FunctionSpace.java`、54 行）。`id()` は機能ID。

### TempSpace
一時領域の record（`TempSpace.java`、53 行）。ID は UUID。

### SpaceEntry
一覧の要素の record（`SpaceEntry.java`、56 行）。

### ExecutionContext
現在の機能IDの `ScopedValue`（`ExecutionContext.java`、33 行）。

### TransferPolicy
明示の許可ルールの表（`TransferPolicy.java`、103 行）。不変。

### AtomicMover
アトミックな移動の差し替え口（`AtomicMover.java`、47 行、パッケージ内）。

### LinkCreator
ハードリンクの作成の差し替え口（`LinkCreator.java`、47 行、パッケージ内）。

### SpaceException
例外の共通基底（`SpaceException.java`）。

### InvalidSpacePathException
パスの規則違反（`InvalidSpacePathException.java`）。

### SpaceAccessDeniedException
権限違反など（`SpaceAccessDeniedException.java`）。

### SpaceIoException
I/O エラー（`SpaceIoException.java`）。`getCause()` は `IOException`。

### package-info（cherry.filespace）
`@NullMarked`（`package-info.java`）。

## 本体：`cherry.filespace.config`

### FileSpacesConfig
設定全体の record と検証（`FileSpacesConfig.java`、155 行）。

### BaseDirectory
基底ディレクトリの record（`BaseDirectory.java`、44 行）。

### SpaceDefinition
領域の定義の record（`SpaceDefinition.java`、92 行）。種類は `boolean ephemeral`。`TEMP_ID = "@temp"`。依存：`SpacePathSupport`、`InvalidSpacePathException`。

### TransferRule
許可ルールの record（`TransferRule.java`、69 行）。

### TransferAction
`COPY` / `MOVE` の列挙型（`TransferAction.java`）。

### package-info（cherry.filespace.config）
`@NullMarked`（`config/package-info.java`）。

## testFixtures：`cherry.filespace.archunit`

### FileSpaceArchRules
利用側に配る ArchUnit ルール `NO_DIRECT_FILE_ACCESS`（`FileSpaceArchRules.java`、89 行）。

## テスト側

### SpaceTestSupport
テストの共通の基底クラス（`SpaceTestSupport.java`）。`@TempDir` に基底ディレクトリ 3 つと `outside` を作り、`TestConfigs.specConfig` で初期化する。`functionDir`（機能IDごとの実ディレクトリ。switch で 3 つの機能IDを列挙。L72-79）、`tempRootDir`、`runAs`、`callAs`、`write`、`read`、`writeRaw`、`chmod`、`reservedEntries`、別ファイルシステムの模擬 `CROSS_FS`。

### TestConfigs
仕様書 4.2 の構成（`TestConfigs.java`）。`@temp`（`app/temp`）、`FUNC_INGEST`（`app/functions/FUNC_INGEST`）、`FUNC_SFTP_A_ROOT`（`sftp-partner-a` 直下）、`FUNC_SFTP_B_OUT`（`sftp-partner-b/outbox`）と、許可ルール 3 つ。

### PropagationWorkload
Web / バッチの伝播テストの共通の作業（`PropagationWorkload.java`）。

### OverheadBenchmark
オーバーヘッドの計測（テストではない。`./gradlew benchmark`）。

### NullAwayProbeTest
NullAway の効き目の確認（`NullAwayProbeTest.java`）。テストの JVM の中で javac と Error Prone を動かす。

### FileSpaceArchRulesTest
ArchUnit ルールの検出と、本体・testFixtures に違反がないことの確認（`FileSpaceArchRulesTest.java`）。

### ArchUnit samples
違反用のサンプル 8 つと、違反しないサンプル 1 つ（`src/test/java/cherry/filespace/archunit/samples/`）。

### NullAway probe sources
`src/test/resources/nullaway-probe/clean/` と `violation/`。

### Test classes
権限：`AccessControlTest`（8）、`TempSpacePermissionTest`（8）、`TransferPolicyTest`（6）、`ExecutionContextTest`（7）。操作：`FileOperationsTest`（9）、`BytesOperationsTest`（15）、`CopyMoveTest`（14）、`AtomicCopyTest`（15）、`SpecialFileTest`（4）、`TempSpaceLifecycleTest`（5）。境界：`TraversalAttackTest`（15）、`ForgedSpacePathTest`（7）、`SpacePathTest`（14）。初期化・設定：`FileSpacesInitTest`（6）、`config/FileSpacesConfigTest`（16）。伝播：`WebPropagationTest`（1）、`BatchPropagationTest`（2）。（括弧はテストの注釈の数）

## 事例：`cherry.filespace.example`（`examples/spring-boot-sample/`）

### SampleApplication
Spring Boot の起点（`SampleApplication.java`）。

### SampleProperties
`sample.*` の設定の record（`SampleProperties.java`）。`baseDirectory`、`spaces`（機能ID → サブパス）、`tempSpace`、`prefixes`（URL の接頭辞 → 機能ID）、`allowedExtensions`。

### FileSpacesConfiguration
`SampleProperties` から `FileSpacesConfig` を組み立て、`FileSpaces` の Bean を作る（`FileSpacesConfiguration.java`）。基底ディレクトリは `app` だけ、許可ルールは空。

### BaseDirectoryInitializer
基底ディレクトリを作る（`BaseDirectoryInitializer.java`）。ArchUnit の検査から外す唯一のクラス。

### FunctionIdFilter
URL の接頭辞から機能IDを決めて `ScopedValue` に束縛する Filter（`FunctionIdFilter.java`）。

### FileController
4 つのエンドポイント（`FileController.java`）。

### ApiExceptionHandler
例外を `ProblemDetail` に変える（`ApiExceptionHandler.java`）。

### Sample test classes
`FileApiIntegrationTest`（18）、`StartupValidationTest`（10）、`ApiExceptionHandlerTest`（4）、`FileAccessArchTest`（2）。
