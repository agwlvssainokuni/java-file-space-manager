# ビルド手順

入力は次の 3 つで、いずれも `aidlc/spaces/default/intents/261204-temp-atomic-pkg/construction/code-generation/` にある。
- コード作成計画（code-generation-plan）
- 単体テストの手順（unit-test-instructions）
- コード作成の要約（code-summary）

## 前提

- Java 25（Gradle のツールチェーンで指定）と、リポジトリ内の Gradle Wrapper（Gradle 9.9.0）。Gradle 本体のインストールは不要。
- 本体（main）は JDK 以外に依存しない。テストだけが JUnit 5（BOM 5.13.4）に依存する。
- 環境変数・設定ファイル・外部サービスは不要。

## ビルド

リポジトリのルートで次を実行する。

```bash
./gradlew clean build
```

- `-Xlint:all -Werror` が付いているので、コンパイル時に警告が 1 つでも出るとビルドは失敗する。
- `build` タスクはテストも実行する。

## ビルドの確認

- 出力の最後に `BUILD SUCCESSFUL` が出ること。
- `build/libs/java-file-space-manager-0.0.0.jar` ができていること。今回の変更で `group` は `cherry.filespace` になった。jar の名前はプロジェクト名で決まるので変わらない。
- パッケージ名の変更が完了していること。`git grep -n 'com\.example' -- . ':!aidlc'` の結果が 0 件になる。

## その他のタスク

```bash
./gradlew benchmark   # オーバーヘッドの計測（メインクラスは cherry.filespace.OverheadBenchmark）
./gradlew javadoc     # API 文書
```

## トラブルシューティング

- **パッケージ名の変更後に古いクラスが残る**：IDE や Gradle のキャッシュに古いパッケージのクラスが残っている。`./gradlew clean build` を実行し、IDE ではプロジェクトを再読み込みする。
- **FIFO・権限・シンボリックリンクを使うテスト**：macOS / Linux での実行を前提とする。POSIX でない環境や root で実行すると、これらのテストは `assumeTrue` でスキップされる（今回の作業の前と同じ）。
- **ハードリンクを使えないファイルシステム**：アトミックなコピーは自動で別の方法（直前の確認と `ATOMIC_MOVE`）に切り替わるので、ビルドやテストの設定を変える必要はない。
