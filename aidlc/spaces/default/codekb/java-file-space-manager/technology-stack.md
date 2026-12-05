# Technology Stack — java-file-space-manager

| 分類 | 技術 | 版 | 根拠 |
|------|------|----|------|
| 言語・実行環境 | Java（Gradle のツールチェーン） | 25 | `build.gradle.kts` L31-35 |
| 言語機能 | `ScopedValue`（正式機能）、`record`、`sealed`、`switch` のパターンマッチ | Java 25 | `ExecutionContext.java`、`DefaultFileSpaceManager.java` |
| ビルド | Gradle（Wrapper、Kotlin DSL） | 9.9.0 | `gradle/wrapper/gradle-wrapper.properties` L3 |
| ビルドのプラグイン | `java-library`、`java-test-fixtures`、`jacoco` | Gradle 同梱 | `build.gradle.kts` L20-26 |
| null 注釈 | JSpecify（`api`） | 1.0.0 | L47 |
| 静的検査 | Error Prone（プラグイン `net.ltgt.errorprone` 5.2.0） | 2.53.0 | L23、L49 |
| null 検査 | NullAway（main だけ） | 0.14.4 | L50、L204-206 |
| ライセンスヘッダ | Spotless（プラグイン） | 8.12.0 | L24、L180-201 |
| カバレッジ | JaCoCo | 0.8.16 | L116-118 |
| アーキテクチャの検査 | ArchUnit（archunit-junit5、`testFixturesApi`） | 1.5.1 | L52 |
| テスト | JUnit Jupiter（BOM） | 5.13.4 | L54-56 |
| Web フレームワーク | なし（テストでは JDK の `com.sun.net.httpserver.HttpServer` を使う） | — | `WebPropagationTest.java` |
| Spring | なし | — | リポジトリに Spring への参照はない |

## 補足

- プロジェクトのバージョンは `0.0.0`（`build.gradle.kts` L29、`project.md` の Tech Stack の規則）。
- コンパイルは `-Xlint:all -Werror`（L144-147）。
- Spring Boot のサンプルを足す場合、Java 25 に対応した Spring Boot の版を選ぶ必要がある（ライブラリのツールチェーンが Java 25 固定のため）。
