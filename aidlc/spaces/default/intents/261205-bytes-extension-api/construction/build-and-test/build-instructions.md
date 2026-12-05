# ビルドの手順

## 前提

- JDK 25（Gradle のツールチェーンで指定）と Gradle Wrapper（`./gradlew`、Gradle 9.9.0）。
- 環境変数・設定ファイル・ローカルのサービスは要らない。
- この作業では依存を加えていない。依存がローカルのキャッシュにあれば、`--offline` で動かせる。

## ビルドのコマンド

ワークスペースのルートで実行する。

```bash
./gradlew clean build
```

このコマンドは次のことを行う。

- コンパイル。`-Xlint:all -Werror` と Error Prone を使い、本体には NullAway も掛ける。
- テスト。
- ライセンスヘッダの確認（`spotlessCheck`）。
- カバレッジの報告。

## ビルドの確認

1. `./gradlew clean build` が `BUILD SUCCESSFUL` で終わる。
2. `build/test-results/test/*.xml` を集計し、テストが 229 件、失敗・エラー・スキップが 0 件である。
3. 本体の実行時の依存が JSpecify だけである。

   ```bash
   ./gradlew dependencies --configuration runtimeClasspath -q
   ```

## この作業のテストだけを動かす

Code Generation の `unit-test-instructions.md` に書いたコマンドを使う。

```bash
./gradlew test --tests 'cherry.filespace.SpacePathTest' --tests 'cherry.filespace.BytesOperationsTest'
```

## よくある問題

| 症状 | 原因と対処 |
|---|---|
| シンボリックリンクのテストがスキップされる | シンボリックリンクを作れない環境（権限のない Windows など）。テストは失敗ではなくスキップになる。 |
| 新しいテストのファイルで `spotlessJavaCheck` が失敗する | ライセンスヘッダがない。`./gradlew spotlessApply` で付ける。 |
