# Technology Stack — java-file-space-manager

## 言語・実行環境

| 項目 | バージョン | 根拠 |
|------|-----------|------|
| Java | 25（Gradle ツールチェーンで指定） | `build.gradle.kts:31-35` |
| 文字コード | UTF-8（`JavaCompile` の `options.encoding`） | `build.gradle.kts:145` |

使っている Java の言語機能・API：`ScopedValue`、sealed interface、record と compact コンストラクタ、パターンマッチの `switch`、`List#getFirst`、仮想スレッド（テスト）、NIO.2、`javax.tools`（`NullAwayProbeTest`）。プレビュー機能は使っていない。

## ビルド

| 項目 | 内容 | 根拠 |
|------|------|------|
| ビルドツール | Gradle Wrapper 9.9.0（Kotlin DSL） | `gradle/wrapper/gradle-wrapper.properties` |
| プラグイン | `java-library`、`java-test-fixtures`、`net.ltgt.errorprone` 5.2.0、`com.diffplug.spotless` 8.12.0、`jacoco` | `build.gradle.kts:20-26` |
| リポジトリ | `mavenCentral()` | `build.gradle.kts:37-39` |
| `group` / `version` | `cherry.filespace` / `0.0.0` | `build.gradle.kts:28-29` |
| コンパイラ引数 | `-Xlint:all -Werror`（全 `JavaCompile`） | `build.gradle.kts:144-147` |
| NullAway | main だけ `ERROR`（`OnlyNullMarked=true`、`JSpecifyMode=true`）、testFixtures と test は `OFF` | `build.gradle.kts:61-65,204-213` |
| 独自の構成 | `nullawayProbe`（`errorprone` を継承） | `build.gradle.kts:69-73` |
| 独自タスク | `benchmark`（`JavaExec`、group `verification`） | `build.gradle.kts:131-140` |
| バージョンの管理 | `build.gradle.kts` に直接書く（`libs.versions.toml` なし） | `settings.gradle.kts` |

## ライブラリ

| ライブラリ | バージョン | 構成 | 用途 |
|-----------|-----------|------|------|
| `org.jspecify:jspecify` | 1.0.0 | `api` | null 注釈（main の唯一の依存） |
| `com.google.errorprone:error_prone_core` | 2.53.0 | `errorprone` | コンパイル時の静的検査 |
| `com.uber.nullaway:nullaway` | 0.14.4 | `errorprone` | null 安全の検査（main のみ有効） |
| `com.tngtech.archunit:archunit-junit5` | 1.5.1 | `testFixturesApi` | 配布用 ArchUnit ルール |
| `org.junit:junit-bom` | 5.13.4 | `testImplementation(platform(...))` | JUnit のバージョン管理 |
| `org.junit.jupiter:junit-jupiter` | BOM 管理 | `testImplementation` | テスト（params を含む） |
| `org.junit.platform:junit-platform-launcher` | BOM 管理 | `testRuntimeOnly` | Gradle からのテスト実行 |

テストだけが JDK 同梱の `com.sun.net.httpserver` と `java.net.http.HttpClient` を使う。

## 品質ツール

| 種類 | 状態 |
|------|------|
| コンパイラの警告 | `-Xlint:all -Werror` |
| 静的解析 | Error Prone（全ソースセット）、NullAway（main のみ） |
| アーキテクチャテスト | ArchUnit（配布用ルールとそのテスト） |
| ライセンスヘッダ | Spotless の `licenseHeader`（Java、`package-info.java`、`nullaway-probe`、`*.gradle.kts`）。`spotlessCheck` は `check` に含まれる |
| コードの整形 | なし（Spotless は `licenseHeader` だけ） |
| カバレッジ | JaCoCo 0.8.16。計測は `cherry.filespace.*` だけ、報告は main の HTML・XML、下限なし |
| CI | なし |
