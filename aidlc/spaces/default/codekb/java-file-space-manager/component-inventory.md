# コンポーネント一覧

見出しの名前は reverse-engineering-timestamp.md の `analyzed.components` と一字一句そろえている。「意図との関係」は今回の意図（実行識別名と実行領域 `RunSpace`）で手が入る見込みを示す（高：必ず変わる、中：変わりうる、低：ほぼ変わらない）。

## 本体（`cherry.filespace`）

### FileSpaces
- 責務：設定の検証済み値から領域ルートを作り、実パス化と基底ディレクトリ外・重なりの検査をして、不変の対応表（`functionRoots`・`tempRoot`・`sharedRoots`・`sharedMembers`）と `TransferPolicy` を持つ。`openManager()` でマネージャを作る。
- 依存：`config.*`、`TransferPolicy`、`DefaultFileSpaceManager`、`AtomicMover`、`LinkCreator`
- 意図との関係：高（実行領域のルートの作成・検査・保持）

### FileSpaceManager
- 責務：処理単位のファイル操作の公開インタフェース（14 操作）。自領域の定義を Javadoc で定める。
- 依存：`Space` 系、`SpacePath`、`SpaceEntry`
- 意図との関係：高（実行領域のハンドルの取得、自領域の定義の文言）

### DefaultFileSpaceManager
- 責務：`FileSpaceManager` の実装。自領域の判定（`isOwn`）、ルートの解決（`rootOf`）、直接操作の権限（`requireDirect`）、転送の判定（`checkTransfer` ①〜⑥）、他の機能ID領域の一覧（`isListableOther`）、一時領域の払い出しと削除、アトミックな確定とツリー操作。
- 依存：`FileSpaces`、`ExecutionContext`、`PathGuard`、`SpacePathSupport`、`AtomicMover`、`LinkCreator`
- 意図との関係：高（`switch` と `instanceof` の分岐、現在の機能ID への置き換え）

### PathGuard
- 責務：領域ルートの実パスを基準に、対象をリンクをたどって（`resolveFollowing`）またはリンク自体として（`resolveEntry`）解決し、領域内にあることを検証する。
- 依存：JDK のみ
- 意図との関係：低（領域の種類によらない）

### SpacePathSupport
- 責務：相対パスの検証（`validate`）、予約接頭辞 `.filespace-tmp-` の判定、`SpacePath` の唯一の実装 `DefaultSpacePath`（`toString` は `<id>:/<相対パス>`）。
- 依存：`Space`、`SpacePath`、`InvalidSpacePathException`
- 意図との関係：低（ただし `RunSpace#id()` の値が `toString` に出る）

### SpacePath
- 責務：領域と検証済み相対パスの組の sealed インタフェース。`extension`・`baseName` の既定の実装。
- 依存：`Space`、`SpacePathSupport`
- 意図との関係：低

### Space
- 責務：領域の sealed インタフェース（`permits TempSpace, FunctionSpace, SharedSpace`）。
- 依存：`SpacePath`
- 意図との関係：高（`permits` に `RunSpace` を足す）

### FunctionSpace
- 責務：機能ID領域のハンドル（record）。
- 意図との関係：低（実行領域との関係づけの比較対象）

### TempSpace
- 責務：一時領域のハンドル（record）。自領域かは払い出しの記録で決まる。
- 意図との関係：低

### SharedSpace
- 責務：共用領域のハンドル（record）。権限は操作時に判定。
- 意図との関係：低（新しい領域の種類の手本）

### SpaceEntry
- 責務：`listFiles` の要素（パス・種別・大きさ）。
- 意図との関係：低

### ExecutionContext
- 責務：`ScopedValue<String> FUNCTION_ID` を持つ。
- 意図との関係：高（実行識別名の `ScopedValue` を足す）

### TransferPolicy
- 責務：機能ID領域どうしの明示ルールの許可テーブル（`allows`、`hasAnyRule`）。不変。
- 依存：`config.FileSpacesConfig`、`config.TransferRule`、`config.TransferAction`
- 意図との関係：中（実行領域を現在の機能ID に置き換えるなら表は変わらず、Javadoc の説明だけ変わる）

### AtomicMover
- 責務：アトミックな移動の差し替え口（パッケージ内）。
- 意図との関係：低

### LinkCreator
- 責務：ハードリンク作成の差し替え口（パッケージ内）。
- 意図との関係：低

### SpaceException
- 責務：基盤の非チェック例外の基底。
- 意図との関係：低

### InvalidSpacePathException
- 責務：相対パスの規則違反、自分の配下への copy / move。
- 意図との関係：低

### SpaceAccessDeniedException
- 責務：権限違反、領域外への到達、ルートの削除・移動、閉じたインスタンス、未定義の ID。
- 意図との関係：中（実行領域の拒否の文）

### SpaceIoException
- 責務：I/O の失敗。原因の `IOException` を必ず持つ。
- 意図との関係：低

### package-info（cherry.filespace）
- 責務：`@NullMarked`。
- 意図との関係：低

## 設定（`cherry.filespace.config`）

### FileSpacesConfig
- 責務：設定全体の record（正準 4 引数、補助 3 引数）。名前空間・参照・重なり・許可ルールの検証。
- 意図との関係：高（実行領域の定義のリストを足すなら正準コンストラクタが変わる）

### BaseDirectory
- 責務：基底ディレクトリの名前と実パス。
- 意図との関係：低

### SpaceDefinition
- 責務：機能ID領域・一時領域の定義。`TEMP_ID`、`temp`/`function` の作成メソッド。
- 意図との関係：中（実行領域の定義の手本、機能ID の検証）

### SharedSpaceDefinition
- 責務：共用領域の定義（ID、基底ディレクトリ、サブパス、使ってよい機能ID）。
- 意図との関係：中（実行領域の定義の手本）

### TransferRule
- 責務：向きと操作を持つ許可ルール。
- 意図との関係：低（実行領域の ID を書けないようにする検査は `FileSpacesConfig` 側）

### TransferAction
- 責務：`COPY` / `MOVE`。
- 意図との関係：低

### package-info（cherry.filespace.config）
- 責務：`@NullMarked`。
- 意図との関係：低

## 配布するルール（testFixtures）

### FileSpaceArchRules
- 責務：`NO_DIRECT_FILE_ACCESS`（基盤の外からのファイル API の直接利用を禁止）。
- 意図との関係：低

## テスト（`src/test/`）

### SpaceTestSupport
- 責務：テストの共通基盤（`@TempDir` に 3 つの基底ディレクトリ、`runAs`/`callAs`、`CROSS_FS` の模擬）。
- 意図との関係：中（実行識別名の束縛の補助）

### TestConfigs
- 責務：標準構成（一時領域と 3 つの機能ID領域、許可ルール）。3 引数のコンストラクタを使う。
- 意図との関係：中

### SharedSpaceTestConfigs
- 責務：共用領域のテスト用の別構成（4 引数のコンストラクタ）。
- 意図との関係：中（実行領域の別構成の手本）

### PropagationWorkload
- 責務：Web / バッチの伝播テストで使う 1 回分の処理。
- 意図との関係：中（同じ機能ID の並行実行の分離を確かめる手本）

### OverheadBenchmark
- 責務：基盤経由と素の `Files` の処理時間の比較（`./gradlew benchmark`。テストではない）。
- 意図との関係：低

### NullAwayProbeTest
- 責務：同じ NullAway 設定で違反あり・なしのソースをコンパイルし、効き目を確かめる。
- 意図との関係：低

### FileSpaceArchRulesTest
- 責務：ArchUnit ルールの検出と、本体・ルール自身の違反 0 件。
- 意図との関係：低

### ArchUnit samples
- 責務：`archunit/samples/` の違反例・非違反例のクラス群。
- 意図との関係：低

### NullAway probe sources
- 責務：`src/test/resources/nullaway-probe/{clean,violation}/`。
- 意図との関係：低

### Test classes
- 責務：そのほかのテストクラス（`AccessControlTest`、`TempSpacePermissionTest`、`SharedSpaceAccessTest`、`SharedSpaceTransferTest`、`SharedSpaceInitTest`、`ExecutionContextTest`、`BatchPropagationTest`、`WebPropagationTest`、`FileSpacesInitTest`、`config/FileSpacesConfigTest`、`config/SharedSpaceConfigTest`、`TransferPolicyTest`、`TraversalAttackTest` など計 24）。
- 意図との関係：中（実行領域の権限・設定・初期化・伝播のテストを足す。既存は緑のまま）

## 事例（`examples/spring-boot-sample`）

### SampleApplication
- 責務：起点。`@ConfigurationPropertiesScan`。
- 意図との関係：低

### SampleProperties
- 責務：`sample.*` の record（`base-directory`、`spaces`、`temp-space`、`prefixes`、`allowed-extensions`、`shared-spaces`）。
- 意図との関係：中（実行領域の宣言を足すなら）

### FileSpacesConfiguration
- 責務：事例の設定の検査と、基盤の `FileSpacesConfig` の組み立て、`FileSpaces` の Bean。
- 意図との関係：中

### BaseDirectoryInitializer
- 責務：基底ディレクトリをなければ作る（事例で唯一 `Files` を使う。ArchUnit の検査から除外）。
- 意図との関係：低

### FunctionIdFilter
- 責務：URL の接頭辞から機能ID を決めて `ScopedValue` に束縛する。
- 意図との関係：中（実行識別名を束縛するなら。Web では実行の概念が薄い）

### FileController
- 責務：7 つのエンドポイント。
- 意図との関係：低

### ApiExceptionHandler
- 責務：例外を `ProblemDetail` に変換。機能ID が束縛されていない拒否は 500。
- 意図との関係：低

### Sample test classes
- 責務：`FileApiIntegrationTest`、`SharedSpaceApiIntegrationTest`、`StartupValidationTest`、`ApiExceptionHandlerTest`、`FileAccessArchTest`。
- 意図との関係：低〜中

## ビルドと CI

### GitHub Actions workflows
- 責務：`ci.yml`（main への push と PR）→ `build.yml`（3 つの OS で基盤と事例の `./gradlew build`）、`release.yml`（タグとバージョンの照合、jar とチェックサムの GitHub Release）、`dependabot.yml`。
- 意図との関係：低
