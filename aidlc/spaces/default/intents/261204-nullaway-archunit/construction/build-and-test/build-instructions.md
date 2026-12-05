# ビルドの手順

## 前提

- JDK 25（Gradle のツールチェーンで指定。このマシンでは Temurin 25.0.5）
- Gradle Wrapper（`./gradlew`、Gradle 9.9.0）。Gradle を別に入れる必要はない。
- 環境変数・設定ファイル・ローカルのサービスは不要。

## 依存の取得

`./gradlew` の初回実行で、Maven Central から次の依存を取得する。いずれもバージョンは `build.gradle.kts` で固定している。

| 依存 | バージョン | 使う場所 |
|---|---|---|
| `org.jspecify:jspecify` | 1.0.0 | 本体（`api`） |
| `com.google.errorprone:error_prone_core` | 2.53.0 | コンパイル時（`errorprone`） |
| `com.uber.nullaway:nullaway` | 0.14.4 | コンパイル時（`errorprone`） |
| `com.tngtech.archunit:archunit-junit5` | 1.5.1 | testFixtures（`testFixturesApi`） |
| `org.junit:junit-bom` | 5.13.4 | テスト |
| Gradle プラグイン `net.ltgt.errorprone` | 5.2.0 | ビルド |

依存がすでにローカルのキャッシュにあれば、`--offline` を付けてネットワークなしで動かせる。

## ビルドのコマンド

ワークスペースのルートで実行する。

```bash
./gradlew clean build
```

- 本体、testFixtures、テストをコンパイルし、すべてのテストを動かす。
- コンパイルは、すべてのソースセットで `-Xlint:all -Werror` と Error Prone の標準チェックを使う。本体だけは NullAway も有効（ERROR）。警告が 1 件でもあればビルドは失敗する。

## ビルドの確認

1. `./gradlew clean build` が `BUILD SUCCESSFUL` で終わる。
2. `build/test-results/test/*.xml` の集計で、テストが 203 件、失敗・エラー・スキップが 0 件である。
3. 本体の実行時の依存が JSpecify だけである（NFR2）。

   ```bash
   ./gradlew dependencies --configuration runtimeClasspath -q
   ```

   出力が `\--- org.jspecify:jspecify:1.0.0` の 1 行だけであること。

## よくある問題

| 症状 | 原因と対処 |
|---|---|
| `NullAway` のエラーでコンパイルが失敗する | 本体の `@NullMarked` の範囲で、null を取りうる値が非 null として扱われている。`@Nullable` を付けるか、コードで非 null を示す。抑止は、理由をコメントに書ける場合に限る。 |
| Error Prone の警告でコンパイルが失敗する | `-Werror` のため。指摘どおり直す。直すのが妥当でなければ、そのチェックだけを無効にし、`build.gradle.kts` のコメントと `docs/design-notes.md` に理由を書く。 |
| `NullAwayProbeTest` が「システムプロパティがない」で失敗する | IDE からテストを直接動かしている。このテストは Gradle の `test` タスクから渡すシステムプロパティと JVM 引数に頼るので、`./gradlew test` で動かす。 |
| JDK の内部 API へのアクセスで Error Prone が起動しない | Error Prone の Gradle プラグイン 5.2.0 は必要な `--add-exports` を自動で付ける。プラグインのバージョンを変えたときは、この設定を確かめる。 |
