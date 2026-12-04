# 依存関係

## 外部依存

| 構成 | 依存 | バージョン | 備考 |
|------|------|------|------|
| `testImplementation` | `org.junit:junit-bom`（platform） | 5.13.4 | |
| `testImplementation` | `org.junit.jupiter:junit-jupiter` | BOM による | |
| `testRuntimeOnly` | `org.junit.platform:junit-platform-launcher` | BOM による | |
| リポジトリ | Maven Central | — | |

本体（main）は JDK 以外のライブラリに依存しない（`build.gradle.kts:18-19` のコメント、NFR4）。この制約は今回の変更でも維持する。

## 内部依存（パッケージ間）

```mermaid
flowchart LR
    F[com.example.filespace] --> C[com.example.filespace.config]
    C --> F
```

テキスト版：`filespace` は設定型（`FileSpacesConfig`、`SpaceDefinition`、`TransferRule`、`TransferAction`、`BaseDirectory`）を使う。逆に `config.SpaceDefinition` は `filespace.SpacePathSupport` と `filespace.InvalidSpacePathException` を使う。パッケージ単位の循環がある（クラス単位の循環ではない）。

## 内部依存（主なクラス間）

| クラス | 依存先 |
|------|------|
| `FileSpaces` | `FileSpacesConfig`、`BaseDirectory`、`SpaceDefinition`、`TransferPolicy`、`DefaultFileSpaceManager`、`AtomicMover`、`SpaceIoException` |
| `DefaultFileSpaceManager` | `FileSpaces`、`TransferPolicy`、`PathGuard`、`SpacePathSupport`、`AtomicMover`、`ExecutionContext`、`SpaceDefinition`、`TransferAction`、`Space` 系、例外 3 種 |
| `TransferPolicy` | `FileSpacesConfig`、`SpaceDefinition`、`TransferRule`、`TransferAction` |
| `PathGuard` | `SpaceAccessDeniedException`、`SpaceIoException`、`InvalidSpacePathException` |
| `SpacePathSupport` | `Space`、`SpacePath`、`InvalidSpacePathException` |
| `config.SpaceDefinition` | `SpacePathSupport`、`InvalidSpacePathException` |
| `config.FileSpacesConfig` | `BaseDirectory`、`SpaceDefinition`、`TransferRule` |

## ビルドとパッケージ名の結びつき

`build.gradle.kts:35` の `mainClass = "com.example.filespace.OverheadBenchmark"` は文字列なので、パッケージ名を変えてもコンパイルでは検出されない（`./gradlew benchmark` の実行時に初めて失敗する）。今回の意図 (3) で併せて変える必要がある。
