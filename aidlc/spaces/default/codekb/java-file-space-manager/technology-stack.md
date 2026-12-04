# Technology Stack — java-file-space-manager

## 言語・実行環境

| 項目 | バージョン | 根拠 |
|------|-----------|------|
| Java | 25（Gradle ツールチェーンで指定） | `build.gradle.kts:8-12` |
| 計測時の JDK | Temurin 25.0.5（記録のみ） | `docs/design-notes.md` 6.1 |
| 文字コード | UTF-8（`JavaCompile` の `options.encoding`） | `build.gradle.kts:43` |

使っている Java の言語機能・API：`ScopedValue`（Java 25 で正式）、sealed interface、record と compact コンストラクタ、パターンマッチの `switch`（`case TempSpace temp ->`）、`List#getFirst`、仮想スレッド（テスト）、`java.nio.file` の NIO.2。プレビュー機能は使っていない（`StructuredTaskScope` は使わない判断。`docs/design-notes.md` 5 章）。

## ビルド

| 項目 | 内容 | 根拠 |
|------|------|------|
| ビルドツール | Gradle Wrapper 9.9.0（Kotlin DSL） | `gradle/wrapper/gradle-wrapper.properties` |
| プラグイン | `java` のみ | `build.gradle.kts:1-3` |
| リポジトリ | `mavenCentral()` | `build.gradle.kts:14-16` |
| `group` / `version` | `cherry.filespace` / `0.0.0` | `build.gradle.kts:5-6` |
| コンパイラ引数 | `-Xlint:all -Werror`（全 `JavaCompile`、main と test の両方） | `build.gradle.kts:42-45` |
| 独自タスク | `benchmark`（`JavaExec`） | `build.gradle.kts:31-40` |

## ライブラリ

| ライブラリ | バージョン | 構成 | 用途 |
|-----------|-----------|------|------|
| `org.junit:junit-bom` | 5.13.4 | `testImplementation(platform(...))` | JUnit のバージョン管理 |
| `org.junit.jupiter:junit-jupiter` | BOM 管理（5.13.4） | `testImplementation` | テスト（params を含む） |
| `org.junit.platform:junit-platform-launcher` | BOM 管理 | `testRuntimeOnly` | Gradle からのテスト実行 |

本体（main）は JDK 以外に依存しない（NFR4。`build.gradle.kts:18-19` のコメント、`README.md`）。テストだけが JDK 同梱の `com.sun.net.httpserver` と `java.net.http.HttpClient` を使う。

## 品質ツール

- コンパイラの警告：`-Xlint:all -Werror`
- 静的解析（Error Prone、NullAway、SpotBugs、Checkstyle）、フォーマッター、カバレッジ（JaCoCo）、アーキテクチャテスト（ArchUnit）：なし
- CI：なし

## このワークフローで加わる予定のもの（参考）

JSpecify（null 注釈）、Error Prone ＋ NullAway（コンパイル時の null 検査）、ArchUnit（アーキテクチャ規則のテスト）。現状の設定への影響は `code-quality-assessment.md` の「ビルド設定（新しいプラグインが触れる箇所）」を参照。
