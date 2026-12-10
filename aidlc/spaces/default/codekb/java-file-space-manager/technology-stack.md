# 技術スタック

| 分類 | 技術 | 版 | 使う場所・目的 |
|---|---|---|---|
| 言語 | Java | 25（Gradle ツールチェーン） | 本体・testFixtures・テスト・事例。`ScopedValue`、sealed、record、パターンマッチの `switch`、無名変数 `_`（事例） |
| ビルド | Gradle Wrapper | 9.9.3（Kotlin DSL） | ルートと事例の 2 つのビルド。事例は `includeBuild("../..")` で本体を取り込む |
| プラグイン | `java-library`、`java-test-fixtures`、`jacoco` | Gradle 同梱 | 本体のライブラリ化（ソースと Javadoc の jar も作る）、ArchUnit ルールの配布 |
| プラグイン | `net.ltgt.errorprone` | 5.2.0 | Error Prone の組み込み |
| プラグイン | `com.diffplug.spotless` | 8.12.0 | ライセンスヘッダだけ |
| プラグイン | `org.springframework.boot` | 4.2.0 | 事例だけ |
| 実行時の依存 | JSpecify | 1.0.1 | null 注釈（`api`）。本体の唯一の依存 |
| 静的検査 | Error Prone | 2.53.0 | 全ソースセット。`-Xlint:all -Werror` で警告も失敗 |
| 静的検査 | NullAway | 0.14.4 | 本体だけ（`OnlyNullMarked`、`JSpecifyMode`） |
| テスト | JUnit Jupiter（junit-bom） | 6.1.3 | 単体・結合テスト |
| テスト | ArchUnit（archunit-junit5） | 1.5.1 | testFixtures のルール（`testFixturesApi`） |
| テスト | Spring Boot Test（`spring-boot-starter-test`、`spring-boot-starter-webmvc-test`） | Boot の BOM | 事例 |
| カバレッジ | JaCoCo | 0.8.16 | HTML/XML 報告。下限なし |
| Web（事例） | Spring Boot MVC（`spring-boot-starter-webmvc`） | 4.2.0 の BOM | 事例のアプリ |
| CI/CD | GitHub Actions | `actions/checkout` v7.0.1、`actions/setup-java` v6.3.0（Temurin 25）、`gradle/actions/setup-gradle` v6.4.1、`actions/upload-artifact` v7.0.2（すべて SHA 固定） | 3 つの OS でのビルド、タグでのリリース |
| 依存の更新 | Dependabot | ― | Actions と 2 つの Gradle ビルド、週次 |

成果物の座標は `cherry.filespace:java-file-space-manager:0.2.0`（`group`、`version`、`rootProject.name`）。事例は `cherry.filespace.example:spring-boot-sample:0.0.0`。次の版は人が決める（プロジェクトの規則）。

今回の意図に関わる点：日時の書式（`yyyy-MM-dd_HHmmssSSS`）には JDK の `java.time`（`Clock`、`DateTimeFormatter`）で足り、新しい依存は要らない。本体は今 `java.time` を使っていない。

依存の向きと配布の範囲は dependencies.md を参照。
