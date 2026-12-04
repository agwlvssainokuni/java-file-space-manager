# 技術スタック

| 分類 | 技術 | バージョン | 出典・用途 |
|------|------|------|------|
| 言語 | Java | 25（Gradle ツールチェーン） | `build.gradle.kts:8-12`。`ScopedValue`、sealed interface、record、switch のパターンマッチを使う |
| ビルド | Gradle（Kotlin DSL） | Wrapper 9.9.0 | `gradle/wrapper/gradle-wrapper.properties`。`java` プラグインのみ |
| コンパイラ設定 | javac | — | `-Xlint:all -Werror`、`encoding = UTF-8`（`build.gradle.kts:42-45`） |
| 標準ライブラリ | `java.nio.file` | JDK 25 | ファイル操作・属性・`walkFileTree`・`ATOMIC_MOVE` |
| テスト | JUnit 5（Jupiter、Params） | BOM 5.13.4 | `testImplementation` のみ。`junit-platform-launcher` は `testRuntimeOnly` |
| テスト内 HTTP | `com.sun.net.httpserver.HttpServer`、`java.net.http.HttpClient` | JDK 25 | `WebPropagationTest`（仮想スレッドで動かす） |
| 計測 | 独自の `main`（`OverheadBenchmark`） | — | Gradle の `benchmark` タスク（`JavaExec`） |
| ライセンス | Apache License 2.0 | — | `LICENSE` |

- プロジェクトの座標：`group = "com.example"`、`version = "0.0.0"`、`rootProject.name = "java-file-space-manager"`（今回の意図 (3) で `group` を変えるかは未決）
- 実行時の外部サービス・データベース・フレームワーク（Spring など）はない
- 依存の一覧と制約は [dependencies.md](dependencies.md) を参照
