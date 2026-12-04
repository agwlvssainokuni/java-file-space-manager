# Component Inventory — java-file-space-manager

各コンポーネントの見出し名は、`reverse-engineering-timestamp.md` の `analyzed.components` と一致させている。「ファイル API」の詳細（使うメソッドの一覧）は `code-quality-assessment.md` の「このワークフローに関わる所見」にまとめている。パスはすべて `src/main/java/cherry/filespace/` または `src/test/java/cherry/filespace/` からの相対である。

## 本体：`cherry.filespace`

### FileSpaces
- 種別：public final class（入口、不変） — `FileSpaces.java`
- 責務：設定から基底ディレクトリ・領域ルートを実パスで解決して保持し、`FileSpaceManager` を払い出す
- 依存：`config.*`、`TransferPolicy`、`DefaultFileSpaceManager`、`AtomicMover`、`LinkCreator`、`SpaceIoException`
- ファイル API：あり

### FileSpaceManager
- 種別：public interface（`AutoCloseable`） — `FileSpaceManager.java`
- 責務：処理単位ごとの操作の窓口（API 契約と Javadoc）
- 依存：`Space` 系、`SpacePath`、`SpaceEntry`
- ファイル API：なし（`InputStream`/`OutputStream` を戻り値の型として使うだけ）

### DefaultFileSpaceManager
- 種別：package-private final class（実装、612 行） — `DefaultFileSpaceManager.java`
- 責務：再検証、自領域・転送の権限判定、境界の解決、一覧・読み書き・削除、アトミックなコピー、move のフォールバック、一時領域の払い出しと `close()` での削除
- 依存：`FileSpaces`、`PathGuard`、`SpacePathSupport`、`TransferPolicy`、`AtomicMover`、`LinkCreator`、`ExecutionContext`、例外 3 種、`config.TransferAction`
- ファイル API：あり（本体で最も多い）

### PathGuard
- 種別：package-private final class（static ユーティリティ） — `PathGuard.java`
- 責務：領域ルートの実パスを基準に対象を解決し、`startsWith` で境界を検証する（`resolveFollowing`、`resolveEntry`、`isSymbolicLink`）
- 依存：`SpaceAccessDeniedException`、`SpaceIoException`、`InvalidSpacePathException`
- ファイル API：あり

### SpacePathSupport
- 種別：public final class ＋ package-private の record `DefaultSpacePath` — `SpacePathSupport.java`
- 責務：相対パスの検証（`validate`）、予約接頭辞の判定（`isReservedName`）、`SpacePath` の唯一の実装
- 依存：`Space`、`SpacePath`、`InvalidSpacePathException`
- ファイル API：なし

### SpacePath
- 種別：public sealed interface — `SpacePath.java`
- 責務：領域と検証済み相対パスの組（値オブジェクト）
- 依存：`Space`、`SpacePathSupport`
- ファイル API：なし

### Space
- 種別：public sealed interface（`permits TempSpace, FunctionSpace`） — `Space.java`
- 責務：論理的な領域のハンドル
- 依存：`SpacePath`
- ファイル API：なし

### FunctionSpace
- 種別：public record — `FunctionSpace.java`
- 責務：機能ID領域のハンドル
- 依存：`Space`、`SpacePath`
- ファイル API：なし

### TempSpace
- 種別：public record — `TempSpace.java`
- 責務：一時領域のハンドル（ID は `@temp` 配下の UUID のディレクトリ名）
- 依存：`Space`、`SpacePath`
- ファイル API：なし

### SpaceEntry
- 種別：public record ＋ enum `EntryType` — `SpaceEntry.java`
- 責務：`listFiles` の返却要素
- 依存：`SpacePath`
- ファイル API：なし

### ExecutionContext
- 種別：public final class — `ExecutionContext.java`
- 責務：現在の機能ID（`ScopedValue<String> FUNCTION_ID`）の保持
- 依存：なし
- ファイル API：なし

### TransferPolicy
- 種別：public final class（不変） — `TransferPolicy.java`
- 責務：機能ID領域どうしの明示ルールの許可テーブル（`allows`、`hasAnyRule`）
- 依存：`config.FileSpacesConfig`、`config.TransferRule`、`config.TransferAction`
- ファイル API：なし

### AtomicMover
- 種別：package-private functional interface（差し替え口） — `AtomicMover.java`
- 責務：アトミックな移動。`DEFAULT` は `Files.move(..., ATOMIC_MOVE)` を呼ぶラムダ
- 依存：なし
- ファイル API：あり（`DEFAULT` のみ）

### LinkCreator
- 種別：package-private functional interface（差し替え口） — `LinkCreator.java`
- 責務：ハードリンクの作成。`DEFAULT` は `Files::createLink` のメソッド参照
- 依存：なし
- ファイル API：あり（`DEFAULT` のみ）

### SpaceException
- 種別：public class（`RuntimeException` の子、例外の共通基底） — `SpaceException.java`
- 責務：実行時のファイル操作の失敗の共通基底
- 依存：なし
- ファイル API：なし

### InvalidSpacePathException
- 種別：public class（`SpaceException` の子） — `InvalidSpacePathException.java`
- 責務：相対パスの規則違反、自分の配下への copy / move
- 依存：`SpaceException`
- ファイル API：なし

### SpaceAccessDeniedException
- 種別：public class（`SpaceException` の子） — `SpaceAccessDeniedException.java`
- 責務：権限違反、領域外への到達、領域ルートの削除・移動、閉じた後の操作など
- 依存：`SpaceException`
- ファイル API：なし

### SpaceIoException
- 種別：public class（`SpaceException` の子） — `SpaceIoException.java`
- 責務：I/O エラー。原因の `IOException` を必ず保持する
- 依存：`SpaceException`
- ファイル API：なし

## 本体：`cherry.filespace.config`

### FileSpacesConfig
- 種別：public record — `config/FileSpacesConfig.java`
- 責務：設定全体。構築時に検証し、リストを不変にする
- 依存：`BaseDirectory`、`SpaceDefinition`、`TransferRule`
- ファイル API：なし

### BaseDirectory
- 種別：public record — `config/BaseDirectory.java`
- 責務：基底ディレクトリの名前と実パス
- 依存：`java.nio.file.Path`（型として保持するだけ）
- ファイル API：なし

### SpaceDefinition
- 種別：public record — `config/SpaceDefinition.java`
- 責務：領域の定義（ID、基底ディレクトリ名、サブパス、一時領域か）
- 依存：`cherry.filespace.SpacePathSupport`、`cherry.filespace.InvalidSpacePathException`（パッケージをまたぐ参照）
- ファイル API：なし

### TransferRule
- 種別：public record — `config/TransferRule.java`
- 責務：向きのある許可ルール（送信元、送信先、操作の集合）
- 依存：`TransferAction`
- ファイル API：なし

### TransferAction
- 種別：public enum（`COPY`、`MOVE`） — `config/TransferAction.java`
- 責務：転送操作の種類
- 依存：なし
- ファイル API：なし

## テスト側

### SpaceTestSupport
- 種別：package-private abstract class（テストの共通基底） — `SpaceTestSupport.java`
- 責務：`@TempDir` の下に基底ディレクトリと `outside` を作って初期化、`runAs`/`callAs`、生のファイル書き込み、POSIX 権限の変更、`CROSS_FS`（別 FS の模擬）、予約名の列挙
- 依存：`FileSpaces`、`TestConfigs`、`AtomicMover`、`ExecutionContext`、JUnit
- ファイル API：あり

### TestConfigs
- 種別：public final class — `TestConfigs.java`
- 責務：仕様書 4.2 の構成（基底ディレクトリ 3 つ、領域 4 つ、ルール 3 つ）を組み立てる
- 依存：`config.*`
- ファイル API：なし（`Path#resolve` だけ）

### PropagationWorkload
- 種別：package-private final class — `PropagationWorkload.java`
- 責務：Web / バッチの伝播テストで使う 1 回分の処理（一時領域 2 つ、copy、move、読み戻し）
- 依存：`FileSpaces`、`FileSpaceManager`、`ExecutionContext`
- ファイル API：なし（基盤経由のみ）

### OverheadBenchmark
- 種別：public final class（`main` あり。テストではない） — `OverheadBenchmark.java`
- 責務：基盤経由と素の `Files` の write / read / list / copy の時間を比べる
- 依存：`FileSpaces`、`TestConfigs`、`ExecutionContext`
- ファイル API：あり（比較対象として素の `Files` を意図的に使う）

### Test classes
- 種別：JUnit 5 のテストクラス 16 個（`config/FileSpacesConfigTest` を含む）
- 責務：要件（FR1〜FR9、NFR1）とレビュー指摘（R-01〜R-07）の検証。一覧と対象は `code-structure.md` の「ファイルの分類」と `code-quality-assessment.md` を参照
- 依存：本体の全公開型、パッケージプライベートの `PathGuard`・`AtomicMover`・`LinkCreator`・`SpacePathSupport.DefaultSpacePath`
- ファイル API：あり（12 クラスが前提の準備と結果の確認に `Files` を直接使う）
