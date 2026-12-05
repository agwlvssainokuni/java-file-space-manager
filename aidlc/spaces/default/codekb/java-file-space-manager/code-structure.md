# Code Structure — java-file-space-manager

## 最上位の構成

| パス | 内容 |
|------|------|
| `build.gradle.kts` | ビルドの定義（java-library、java-test-fixtures、Error Prone、Spotless、JaCoCo、`benchmark` タスク） |
| `settings.gradle.kts` | `rootProject.name = "java-file-space-manager"`（L17）。サブプロジェクトはない |
| `gradlew`、`gradlew.bat`、`gradle/wrapper/` | Gradle Wrapper（9.9.0） |
| `src/main/java/cherry/filespace/` | 本体の公開 API と実装 |
| `src/main/java/cherry/filespace/config/` | 設定の `record` と `enum` |
| `src/testFixtures/java/cherry/filespace/archunit/` | 利用側に配る ArchUnit ルール |
| `src/test/java/` | テスト（JUnit 5）、計測（`OverheadBenchmark`） |
| `src/test/resources/nullaway-probe/` | NullAway の効き目の確認用のソース |
| `README.md`、`docs/design-notes.md` | 使い方と設計判断 |
| `.idea/` | IDE の設定（存在のみ確認。分析していない） |
| `examples/` | まだない（本ワークフローで新設予定） |

## ファイルの分類（本体）

| 分類 | ファイル |
|------|---------|
| Service / 入口 | `FileSpaces`、`FileSpaceManager`（interface）、`DefaultFileSpaceManager`（package-private） |
| Model / 値 | `SpacePath`（sealed）、`Space`（sealed）、`FunctionSpace`、`TempSpace`、`SpaceEntry` |
| Utility | `PathGuard`、`SpacePathSupport`、`TransferPolicy` |
| 差し替え口（package-private） | `AtomicMover`、`LinkCreator` |
| コンテキスト | `ExecutionContext` |
| 例外 | `SpaceException`、`InvalidSpacePathException`、`SpaceAccessDeniedException`、`SpaceIoException` |
| Configuration | `config.FileSpacesConfig`、`BaseDirectory`、`SpaceDefinition`、`TransferRule`、`TransferAction` |
| パッケージ注釈 | 2 つの `package-info.java`（`@NullMarked`） |

## コードのパターン

- 値は `record`、種類は `sealed interface` と `switch` のパターンマッチ（`DefaultFileSpaceManager.java` L442-474）。
- 入力の検証は `record` のコンパクトコンストラクタで行う。
- 公開 API の Javadoc は日本語で、要件の ID（`FR…`、レビュー指摘 `R-…`）を引用する。
- すべての Java ソースと `*.gradle.kts` の先頭に Apache License 2.0 のヘッダ（Spotless で確認）。
- テストは同じパッケージに置き、package-private の差し替え口（`openManager(AtomicMover, LinkCreator)`、`FileSpaces.java` L127-134）で異常系を模擬する。
