# Component Inventory — java-file-space-manager

各コンポーネントの見出し名は、`reverse-engineering-timestamp.md` の `analyzed.components` と一致させている。パスは `src/main/java/cherry/filespace/`、`src/testFixtures/java/cherry/filespace/`、`src/test/java/cherry/filespace/` からの相対である。★ はこのワークフロー（`bytes-extension-api`）が変更する見込みのもの。

## 本体：`cherry.filespace`

### FileSpaces
- 種別：public final class（入口、不変） — `FileSpaces.java`
- 責務：設定から基底ディレクトリ・領域ルートを実パスで解決して保持し、`FileSpaceManager` を払い出す
- 依存：`config.*`、`TransferPolicy`、`DefaultFileSpaceManager`、`AtomicMover`、`LinkCreator`、`SpaceIoException`

### FileSpaceManager
- 種別：public interface（`AutoCloseable`） — `FileSpaceManager.java` ★
- 責務：処理単位ごとの操作の窓口（API 契約と Javadoc）
- 依存：`Space` 系、`SpacePath`、`SpaceEntry`
- このワークフロー：`readAllBytes(SpacePath)` と `write(SpacePath, byte[], boolean)` を足す

### DefaultFileSpaceManager
- 種別：package-private final class（実装、636 行） — `DefaultFileSpaceManager.java` ★
- 責務：再検証、権限判定、境界の解決、一覧・読み書き・削除、アトミックなコピー、move のフォールバック、一時領域の払い出しと削除
- 依存：`FileSpaces`、`PathGuard`、`SpacePathSupport`、`TransferPolicy`、`AtomicMover`、`LinkCreator`、`ExecutionContext`、例外 3 種、`config.TransferAction`
- このワークフロー：2 メソッドの実装。`newInputStream` の検査と、`copyAtomically` の一時名・付け替えの仕組みを使う

### PathGuard
- 種別：package-private final class（static ユーティリティ） — `PathGuard.java`
- 責務：領域ルートの実パスを基準に対象を解決し、境界を検証する（`resolveFollowing`、`resolveEntry`、`isSymbolicLink`）
- 依存：例外 3 種

### SpacePathSupport
- 種別：public final class ＋ package-private の record `DefaultSpacePath` — `SpacePathSupport.java` ★
- 責務：相対パスの検証、予約接頭辞の判定（`RESERVED_PREFIX`、`isReservedName`）、`SpacePath` の唯一の実装
- 依存：`Space`、`SpacePath`、`InvalidSpacePathException`
- このワークフロー：`DefaultSpacePath` に拡張子の分解を実装する（`SpacePath` の default メソッドにする選択肢もある）

### SpacePath
- 種別：public sealed interface — `SpacePath.java` ★
- 責務：領域と検証済み相対パスの組
- 依存：`Space`、`SpacePathSupport`
- このワークフロー：`extension()` と `baseName()` を足す

### Space
- 種別：public sealed interface — `Space.java`
- 責務：論理的な領域のハンドル
- 依存：`SpacePath`

### FunctionSpace
- 種別：public record — `FunctionSpace.java`
- 責務：機能ID領域のハンドル
- 依存：`Space`、`SpacePath`

### TempSpace
- 種別：public record — `TempSpace.java`
- 責務：一時領域のハンドル
- 依存：`Space`、`SpacePath`

### SpaceEntry
- 種別：public record ＋ enum `EntryType` — `SpaceEntry.java`
- 責務：`listFiles` の返却要素
- 依存：`SpacePath`

### ExecutionContext
- 種別：public final class — `ExecutionContext.java`
- 責務：現在の機能ID（`ScopedValue<String> FUNCTION_ID`）
- 依存：なし

### TransferPolicy
- 種別：public final class（不変） — `TransferPolicy.java`
- 責務：機能ID領域どうしの明示ルールの許可テーブル
- 依存：`config.FileSpacesConfig`、`config.TransferRule`、`config.TransferAction`、JSpecify

### AtomicMover
- 種別：package-private functional interface（差し替え口） — `AtomicMover.java`
- 責務：アトミックな移動。`DEFAULT` は `Files.move(..., ATOMIC_MOVE)`（`REPLACE_EXISTING` なし）
- 依存：なし

### LinkCreator
- 種別：package-private functional interface（差し替え口） — `LinkCreator.java`
- 責務：ハードリンクの作成（最終名があれば失敗）。`DEFAULT` は `Files::createLink`
- 依存：なし

### SpaceException
- 種別：public class（`RuntimeException` の子） — `SpaceException.java`
- 責務：実行時のファイル操作の失敗の共通基底
- 依存：なし

### InvalidSpacePathException
- 種別：public class（`SpaceException` の子） — `InvalidSpacePathException.java`
- 責務：相対パスの規則違反、自分の配下への copy / move
- 依存：`SpaceException`

### SpaceAccessDeniedException
- 種別：public class（`SpaceException` の子） — `SpaceAccessDeniedException.java`
- 責務：権限違反、領域外への到達、通常のファイルでない対象の読み書き、領域ルートの削除・移動、閉じた後の操作など
- 依存：`SpaceException`

### SpaceIoException
- 種別：public class（`SpaceException` の子） — `SpaceIoException.java`
- 責務：I/O エラー。原因の `IOException` を必ず保持する（null 不可）
- 依存：`SpaceException`

### package-info（cherry.filespace）
- 種別：パッケージ宣言 — `package-info.java`
- 責務：パッケージの Javadoc と `@NullMarked`
- 依存：JSpecify

## 本体：`cherry.filespace.config`

### FileSpacesConfig
- 種別：public record — `config/FileSpacesConfig.java`
- 責務：設定全体。構築時に検証し、リストを不変にする
- 依存：`BaseDirectory`、`SpaceDefinition`、`TransferRule`

### BaseDirectory
- 種別：public record — `config/BaseDirectory.java`
- 責務：基底ディレクトリの名前と実パス
- 依存：`java.nio.file.Path`（型として保持するだけ）

### SpaceDefinition
- 種別：public record — `config/SpaceDefinition.java`
- 責務：領域の定義
- 依存：`cherry.filespace.SpacePathSupport`、`cherry.filespace.InvalidSpacePathException`

### TransferRule
- 種別：public record — `config/TransferRule.java`
- 責務：向きのある許可ルール
- 依存：`TransferAction`

### TransferAction
- 種別：public enum（`COPY`、`MOVE`） — `config/TransferAction.java`
- 責務：転送操作の種類
- 依存：なし

### package-info（cherry.filespace.config）
- 種別：パッケージ宣言 — `config/package-info.java`
- 責務：パッケージの Javadoc と `@NullMarked`
- 依存：JSpecify

## testFixtures：`cherry.filespace.archunit`

### FileSpaceArchRules
- 種別：public final class（定数 `NO_DIRECT_FILE_ACCESS`） — `archunit/FileSpaceArchRules.java`（testFixtures）
- 責務：利用側に配る ArchUnit ルール。基盤の 2 パッケージ（完全一致）の外のクラスのファイル API の利用を禁止する
- 依存：ArchUnit。禁止する型は完全修飾名で持つ

## テスト側

### SpaceTestSupport
- 種別：package-private abstract class — `SpaceTestSupport.java`
- 責務：`@TempDir` の下に基底ディレクトリと `outside` を作って初期化、`runAs`/`callAs`、`write`/`read`/`writeRaw`、`reservedEntries`、`CROSS_FS`（別 FS の模擬）
- 依存：`FileSpaces`、`TestConfigs`、`AtomicMover`、`ExecutionContext`、JUnit

### TestConfigs
- 種別：public final class — `TestConfigs.java`
- 責務：仕様書 4.2 の構成を組み立てる
- 依存：`config.*`

### PropagationWorkload
- 種別：package-private final class — `PropagationWorkload.java`
- 責務：Web / バッチの伝播テストで使う 1 回分の処理
- 依存：`FileSpaces`、`FileSpaceManager`、`ExecutionContext`

### OverheadBenchmark
- 種別：public final class（`main` あり。テストではない） — `OverheadBenchmark.java`
- 責務：基盤経由と素の `Files` の処理時間を比べる。`./gradlew benchmark` で動かす
- 依存：`FileSpaces`、`TestConfigs`、`ExecutionContext`

### NullAwayProbeTest
- 種別：JUnit 5 のテストクラス — `NullAwayProbeTest.java`
- 責務：本体と同じ NullAway の設定で `nullaway-probe` のソースをテストの JVM の中でコンパイルし、NullAway が効いていることを確かめる
- 依存：`javax.tools`、システムプロパティ（`build.gradle.kts` の `tasks.test` が渡す）、`src/test/resources/nullaway-probe/`

### FileSpaceArchRulesTest
- 種別：JUnit 5 のテストクラス — `archunit/FileSpaceArchRulesTest.java`
- 責務：配布ルールの検出・非検出・メッセージ、main と testFixtures の出力に違反がないことを確かめる
- 依存：`FileSpaceArchRules`、`archunit/samples/*`、ArchUnit の `ClassFileImporter`

### ArchUnit samples
- 種別：public final class 9 個 — `archunit/samples/*.java`
- 責務：違反用 8 個と非違反用 1 個（`UsesPathOnly`）。取り込むだけで実行しない
- 依存：JDK のファイル API（意図的）

### NullAway probe sources
- 種別：テストのリソース 4 ファイル — `src/test/resources/nullaway-probe/{clean,violation}/probe/{Probe,package-info}.java`
- 責務：比較用（エラーなく通る）と違反用（`value()` が `null` を返す）の 2 組
- 依存：JSpecify

### Test classes
- 種別：JUnit 5 のテストクラス 16 個（`NullAwayProbeTest` と `FileSpaceArchRulesTest` を除く。`config/FileSpacesConfigTest` を含む）
- 責務：要件（FR1〜FR9、NFR1）とレビュー指摘（R-01〜R-07）の検証。このワークフローに近いのは `SpacePathTest`、`FileOperationsTest`、`SpecialFileTest`、`AtomicCopyTest`、`AccessControlTest`、`TraversalAttackTest`、`ForgedSpacePathTest`
- 依存：本体の全公開型、パッケージプライベートの `PathGuard`・`AtomicMover`・`LinkCreator`・`SpacePathSupport.DefaultSpacePath`
