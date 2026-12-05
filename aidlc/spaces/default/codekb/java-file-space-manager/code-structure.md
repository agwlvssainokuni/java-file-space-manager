# Code Structure — java-file-space-manager

## 最上位の構成

| パス | 内容 |
|------|------|
| `build.gradle.kts`、`settings.gradle.kts` | 本体の Gradle ビルド（Kotlin DSL） |
| `gradle/wrapper/`、`gradlew`、`gradlew.bat` | Gradle Wrapper（9.9.0） |
| `src/main/java/cherry/filespace/` | 本体（19 ファイル） |
| `src/main/java/cherry/filespace/config/` | 設定の record（6 ファイル） |
| `src/testFixtures/java/cherry/filespace/archunit/` | 利用側に配る ArchUnit ルール（1 ファイル） |
| `src/test/java/cherry/filespace/` | 本体のテスト（テストクラス 18 と、共通部分 `SpaceTestSupport`・`TestConfigs`、計測用 `OverheadBenchmark`・`PropagationWorkload`） |
| `src/test/java/cherry/filespace/config/` | 設定のテスト（`FileSpacesConfigTest`） |
| `src/test/java/cherry/filespace/archunit/` | ArchUnit ルールのテストと、違反用のサンプル 9 つ |
| `src/test/resources/nullaway-probe/` | NullAway の効き目を確かめるためのソース（clean / violation） |
| `docs/design-notes.md` | 設計判断とその理由、計測結果、既知の限界 |
| `README.md` | 使い方 |
| `examples/spring-boot-sample/` | Spring Boot（MVC）への組み込みの事例。別の Gradle ビルド（自分の Wrapper を持つ） |
| `.idea/` | IDE の設定（分析していない） |

## ファイルの分類（本体）

| 分類 | ファイル |
|------|---------|
| Model / 値オブジェクト | `Space.java`（sealed）、`FunctionSpace.java`、`TempSpace.java`、`SpacePath.java`（sealed）、`SpaceEntry.java` |
| Service | `FileSpaceManager.java`（interface）、`DefaultFileSpaceManager.java`（唯一の実装。772 行） |
| 入口 / 初期化 | `FileSpaces.java` |
| 権限 | `TransferPolicy.java` |
| Utility / 検証 | `SpacePathSupport.java`（文字列の検証と `SpacePath` の実装）、`PathGuard.java`（実パスの検証） |
| 差し替え口（パッケージ内） | `AtomicMover.java`、`LinkCreator.java` |
| 実行コンテキスト | `ExecutionContext.java` |
| 例外 | `SpaceException.java`、`InvalidSpacePathException.java`、`SpaceAccessDeniedException.java`、`SpaceIoException.java` |
| Configuration | `config/FileSpacesConfig.java`、`config/SpaceDefinition.java`、`config/BaseDirectory.java`、`config/TransferRule.java`、`config/TransferAction.java` |
| パッケージの注釈 | `package-info.java`、`config/package-info.java`（どちらも `@NullMarked`） |

## ファイルの分類（事例 `examples/spring-boot-sample/src/main/java/cherry/filespace/example/`）

| 分類 | ファイル |
|------|---------|
| 起点 | `SampleApplication.java` |
| Configuration | `SampleProperties.java`（`@ConfigurationProperties("sample")` の record）、`FileSpacesConfiguration.java`（`FileSpaces` の Bean）、`BaseDirectoryInitializer.java`（基底ディレクトリを作る。事例で唯一ファイル API を直接使う） |
| Middleware | `FunctionIdFilter.java`（URL の接頭辞 → 機能ID の束縛） |
| Controller | `FileController.java`（4 エンドポイント） |
| エラーの変換 | `ApiExceptionHandler.java`（例外 → `ProblemDetail`） |
| 設定値 | `src/main/resources/application.yml` |

## コードのパターン

- **sealed と record**：`Space` と `SpacePath` は sealed、領域と設定は record。領域の種類による分岐は、パターンマッチの switch（`DefaultFileSpaceManager.java` L443-446、L463-473）と `instanceof`（L454、L501、L510-511）で書かれている。
- **検証はコンストラクタで**：record のコンパクトコンストラクタで入力を検証する（`FunctionSpace.java` L33-38、`SpaceDefinition.java` L44-68、`FileSpacesConfig.java` L65-111 など）。
- **多重の防御**：`SpacePath` は作るときに検証し、マネージャは受け取ったときにもう一度検証し（`revalidate` L427-431）、さらに実パスで領域の内側か確かめる。
- **例外の使い分け**：実行時は `SpaceException` の系統、設定の不正は `IllegalArgumentException`（`docs/design-notes.md` 1.1）。
- **テストの形**：`SpaceTestSupport` を継承し、`@TempDir` の下に `TestConfigs.specConfig` の構成（基底ディレクトリ 3 つ、機能ID領域 3 つ、`@temp`）を作り、`runAs(機能ID, ...)` で `ScopedValue` を束縛して操作する（`SpaceTestSupport.java` L62-92）。
- **文書**：Javadoc とコメントは日本語。要件 ID（FR、NFR）とレビュー指摘の ID（R-01 など）をコメントで参照する。
- **ライセンスヘッダ**：すべての Java ファイルと `*.gradle.kts` の先頭に Apache License 2.0 のヘッダ（Spotless で確認）。
