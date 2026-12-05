# ビルドの手順

## 前提

- JDK 25。基盤と事例の両方のビルドで、Gradle のツールチェーンとして指定している。
- ネットワーク：
  - 基盤：依存がローカルのキャッシュにあれば、`--offline` で動く。
  - 事例：初回のビルドで、Spring Boot 4.2.0 などの依存を取得する。
- 環境変数やローカルのサービスは要らない。

## 基盤のビルド（ワークスペースのルート）

```bash
./gradlew clean build
```

このコマンドで、次のことを行う。

- Error Prone と NullAway（`@NullMarked`）を使ってコンパイルする。`-Xlint:all -Werror` で、警告をエラーにする。
- Spotless でライセンスヘッダを確かめる。
- テスト（288 件。ArchUnit を含む）を動かし、JaCoCo の報告を作る。

## 事例のビルド（`examples/spring-boot-sample`）

事例は、専用の Wrapper を持つ別のビルドである。基盤は `includeBuild("../..")` で取り込む。

```bash
examples/spring-boot-sample/gradlew -p examples/spring-boot-sample clean build
```

テストは 41 件。共用領域の `exchange` は、`application.yml` で `func-ingest` だけに許可している。

## ビルドの確認

1. 両方のビルドが `BUILD SUCCESSFUL` で終わる。
2. 基盤の `build/test-results/test/*.xml` を集計し、テストが 288 件、失敗・エラー・スキップが 0 件であることを確かめる。
3. 事例の `build/test-results/test/*.xml` を集計し、テストが 41 件、失敗・エラー・スキップが 0 件であることを確かめる。

## よくある問題

| 症状 | 原因と対処 |
|---|---|
| 起動または構築で「領域ID が重複しています」と出る | 共用領域の ID が、機能ID・`@temp`・他の共用領域と同じになっている。ID を変える |
| 「許可ルールに共用領域 … は書けません」と出る | 転送のルールの送り元か送り先に、共用領域の ID を書いている。共用領域は、いまの機能ID として判定される。ルールは機能ID の間に書く |
| 事例の起動で、共用領域の `sub-path` がないと言われる | 事例の `shared-spaces` では、`sub-path` を省けない（事例の README の「設定」） |
| 利用側のコードが `Space` の網羅の `switch` でコンパイルできない | `SharedSpace` が加わったため。`case SharedSpace` を加える（design-notes 15.4） |
| 新しいファイルで `spotlessJavaCheck` が失敗する | `./gradlew spotlessApply` を実行する |
