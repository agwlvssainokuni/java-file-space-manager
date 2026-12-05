# ビルドの手順

## 前提

- JDK 25（両方のビルドが Gradle のツールチェーンで指定する）
- ネットワーク：事例の初回のビルドは、Spring Boot 4.2.0 などの依存を Maven Central と Gradle Plugin Portal から取得する。本体のビルドは、依存がローカルのキャッシュにあれば `--offline` で動く。
- 環境変数やローカルのサービスは要らない。

## 本体のビルド（ワークスペースのルート）

```bash
./gradlew clean build
```

本体のビルドはこの作業で変えていない。今回もテスト 229 件が合格する。

## 事例のビルド（`examples/spring-boot-sample`）

事例は、専用の Wrapper を持つ別のビルドである。本体は `includeBuild("../..")` で取り込む。

```bash
cd examples/spring-boot-sample
./gradlew clean build
```

または、ワークスペースのルートから次のように実行する。

```bash
examples/spring-boot-sample/gradlew -p examples/spring-boot-sample clean build
```

このビルドは次のことを行う。

- コンパイル。Error Prone と NullAway（`@NullMarked`）を使い、`-Xlint:all -Werror` で警告をエラーにする。
- Spotless でライセンスヘッダを確かめる。
- テスト（35 件）を動かし、JaCoCo の報告を作る。

## 事例の起動

```bash
cd examples/spring-boot-sample
./gradlew bootRun
```

基底ディレクトリ（既定は `build/sample-data/app`）は、起動時になければ作られる。呼び出しの例は、事例の `README.md` にある。

## ビルドの確認

1. 両方のビルドが `BUILD SUCCESSFUL` で終わる。
2. 事例の `build/test-results/test/*.xml` を集計し、テストが 35 件、失敗・エラー・スキップが 0 件である。
3. 本体の `build/test-results/test/*.xml` を集計し、テストが 229 件、失敗が 0 件である。

## よくある問題

| 症状 | 原因と対処 |
|---|---|
| テスト中に JVM が「Sharing is only supported for boot loader classes ...」と出す | Spring Boot のテストの仕組みが Mockito のエージェントを読み込むための、実行時の通知。ビルドは成功する。 |
| 起動時に「一時領域が定義されていません」や「機能ID が領域にありません」で失敗する | `application.yml` の `temp-space`、`spaces`、`prefixes` の組み合わせを直す（事例の README の「設定」）。 |
| 新しいファイルで `spotlessJavaCheck` が失敗する | 事例のディレクトリで `./gradlew spotlessApply` を実行する。 |
