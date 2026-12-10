# コード構造

## ディレクトリ構成

```
./
├── build.gradle.kts, settings.gradle.kts, gradlew, gradlew.bat, gradle/wrapper/   ライブラリのビルド
├── src/main/java/cherry/filespace/            本体（21 ファイル）
│   └── config/                                設定（8 ファイル）
├── src/testFixtures/java/cherry/filespace/archunit/   利用側に配る ArchUnit ルール
├── src/test/java/cherry/filespace/            テスト（config/、archunit/、archunit/samples/ を含む）
├── src/test/resources/nullaway-probe/         NullAway の効き目を確かめるソース（clean/、violation/）
├── examples/spring-boot-sample/               Spring Boot の事例（独立した Gradle ビルド）
├── docs/                                      仕様書、設計メモ、ユーザーガイド（guide/）、PCL（pcl/）と PCL の作り方
├── .github/                                   CI・リリースのワークフロー、Dependabot、リリースノートのひな形
└── .idea/                                     IntelliJ の共有設定（コードではない）
```

## ファイルの分類

| 分類 | ファイル |
|---|---|
| Model/Entity（値） | `Space`、`FunctionSpace`、`TempSpace`、`SharedSpace`、`RunSpace`、`SpacePath`、`SpaceEntry` |
| Service/UseCase | `FileSpaceManager`（インタフェース）、`DefaultFileSpaceManager`（実装）、`TransferPolicy` |
| Configuration | `FileSpaces`（初期化と共有）、`ExecutionContext`、`config/FileSpacesConfig`、`config/BaseDirectory`、`config/SpaceDefinition`、`config/SharedSpaceDefinition`、`config/RunSpaceDefinition`、`config/TransferRule`、`config/TransferAction` |
| Utility/Helper | `PathGuard`、`SpacePathSupport`、`AtomicMover`、`LinkCreator` |
| 例外 | `SpaceException`、`InvalidSpacePathException`、`SpaceAccessDeniedException`、`SpaceIoException` |
| パッケージ注釈 | `package-info.java`（本体と config。`@NullMarked`） |
| Test | `src/test/java/**`、`src/test/resources/nullaway-probe/**`、事例の `src/test/java/**` |
| Test fixture（配布） | `FileSpaceArchRules` |
| 事例（Controller/Middleware/Configuration） | `FileController`、`FunctionIdFilter`、`ApiExceptionHandler`、`FileSpacesConfiguration`、`SampleProperties`、`BaseDirectoryInitializer`、`SampleApplication` |

## パッケージ内の依存（隣接リスト、抜粋）

- `FileSpaces` → `config.*`、`TransferPolicy`、`DefaultFileSpaceManager`、`AtomicMover`、`LinkCreator`、`RunSpace`、`SpaceIoException`
- `DefaultFileSpaceManager` → `FileSpaces`、`ExecutionContext`、`PathGuard`、`SpacePathSupport`、`Space` 系 4 種、`TransferPolicy`（`spaces.policy()` 経由）、`config.TransferAction`、例外
- `TransferPolicy` → `config.FileSpacesConfig`、`config.TransferRule`、`config.TransferAction`
- `config.SpaceDefinition`・`config.SharedSpaceDefinition`・`config.RunSpaceDefinition` → `SpacePathSupport`、`InvalidSpacePathException`（サブパスの検証）
- `SpacePath` ⇄ `SpacePathSupport`（`permits SpacePathSupport.DefaultSpacePath`）
- `Space` 系の record → `SpacePath`（`root`/`of`）

`cherry.filespace` と `cherry.filespace.config` は互いに参照する（本体が設定を読み、設定がパスの検証を使う）。同じ配布物の中の相互参照で、問題にする循環ではない。

## コードのパターン

- **record と正準コンストラクタでの検証**：`FunctionSpace`・`RunSpace`・`SharedSpaceDefinition` などは compact constructor で null・空・禁止文字（`/`、先頭 `@`）を検証し、集合・リストを `Set.copyOf`/`List.copyOf` で不変にする。
- **sealed + パターンマッチの switch**：`isOwn`・`rootOf` は `switch (space) { case TempSpace ... case RunSpace ... }` で網羅する。ほかの分岐は `instanceof` のパターンで書く。
- **ScopedValue の読み取り**：`isBound()` → `get()`。基盤は操作のたびに読み、マネージャには保持しない。
- **一時名経由の確定**：`.filespace-tmp-<UUID>` に作り、ハードリンクまたはアトミックな移動で付け替え、失敗時は自分の一時名だけ消す。後始末の失敗は suppressed に加える。
- **ツリーの走査**：`Files.walkFileTree` と `SimpleFileVisitor` の匿名クラス（`copyTree`、`ensureTransferable`、`deleteTree`）。リンクはたどらない。
- **差し替え口**：パッケージ内の関数型インタフェース（`AtomicMover.DEFAULT`、`LinkCreator.DEFAULT`）を、パッケージ内の `FileSpaces#openManager(AtomicMover[, LinkCreator])` で渡す。
- **例外の系統**：実行時の失敗は `SpaceException` の 3 つの子、設定の誤りは `IllegalArgumentException`。メッセージは日本語で、実パスを出すのは `IOException` の原因の側だけ。
- **テストの構成**：`SpaceTestSupport`（`@TempDir` に 3 つの基底ディレクトリと領域外の置き場、`TestConfigs` の標準構成、`runAs`/`callAs`、`CROSS_FS` の模擬）。共用領域は `SharedSpaceTestConfigs`、実行領域は `RunSpaceTestConfigs` の別構成。テストクラスごとに `docs/pcl/<クラス名>.md` のマトリクス型 PCL があり、`docs/pcl-prompt.md` の手順で作る。

コンポーネントごとの責務は component-inventory.md を参照。
