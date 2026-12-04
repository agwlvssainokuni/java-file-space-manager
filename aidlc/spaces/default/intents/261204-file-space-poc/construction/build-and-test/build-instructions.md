# ビルド手順

入力：コード作成計画（code-generation-plan）、単体テストの手順（unit-test-instructions）、コード作成の要約（code-summary）。いずれも `aidlc/spaces/default/intents/261204-file-space-poc/construction/code-generation/` にある。

## 前提

- Java 25（この環境では Temurin 25.0.5）。Gradle のツールチェーンが Java 25 を要求する（`build.gradle.kts` の `languageVersion = JavaLanguageVersion.of(25)`）。
- Gradle 本体のインストールは不要。リポジトリ内の Gradle Wrapper（Gradle 9.9.0）を使う。
- 本体（main）は JDK 以外に依存しない。テストだけが JUnit 5（BOM 5.13.4）に依存し、初回ビルド時に Maven Central から取得する。
- 環境変数・設定ファイル・外部サービスは不要。テストは JUnit の `@TempDir` に一時ディレクトリを作って動く。

## ビルド

リポジトリのルートで実行する。

```bash
./gradlew clean build
```

- コンパイルは `-Xlint:all -Werror` 付きで、警告があると失敗する。
- `build` はテスト（`test`）も実行する。

## ビルドの確認

- 出力の最後に `BUILD SUCCESSFUL` が出ること。
- `build/libs/java-file-space-manager-0.0.0.jar` ができていること（バージョン 0.0.0）。
- テスト結果は `build/test-results/test/*.xml`、HTML レポートは `build/reports/tests/test/index.html`。

## その他のタスク

```bash
./gradlew javadoc     # API 文書（build/docs/javadoc）
./gradlew benchmark   # オーバーヘッド計測（NFR2）。結果は設計メモ 6 章に記録
```

## トラブルシューティング

- **ツールチェーンが見つからない**：Java 25 が入っていないか、Gradle から見えていない。`java -version` で 25 であることを確かめるか、`JAVA_HOME` を Java 25 に向ける。
- **FIFO のテストがスキップされる**：`mkfifo` コマンドがない環境（Windows など）では、`SpecialFileTest` の FIFO のテストは `assumeTrue` でスキップされる。失敗ではない。
- **権限を使うテストがスキップされる**：POSIX でない環境、または root で実行した場合は、権限で失敗を模擬するテストがスキップされる。
- **シンボリックリンクのテストが失敗する**：シンボリックリンクを作れない環境（Windows の一般ユーザーなど）では、トラバーサルのテストが動かないことがある。macOS / Linux で実行する。
