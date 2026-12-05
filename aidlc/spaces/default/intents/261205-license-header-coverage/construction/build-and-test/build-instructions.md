# ビルドの手順

## 前提

- JDK 25（Gradle のツールチェーンで指定）
- Gradle Wrapper（`./gradlew`、Gradle 9.9.0）
- 環境変数・設定ファイル・ローカルのサービスは不要。

## 依存の取得

`./gradlew` の初回実行で、Maven Central と Gradle Plugin Portal から取得する。この作業で加えたものは次のとおり（版は `build.gradle.kts` で固定）。

| 依存 | 版 | 用途 |
|---|---|---|
| Gradle プラグイン `com.diffplug.spotless` | 8.12.0 | ライセンスヘッダの付与と確認 |
| JaCoCo（`jacoco` プラグインの `toolVersion`） | 0.8.16 | カバレッジの計測と報告 |

既存の依存（JSpecify、Error Prone、NullAway、ArchUnit、JUnit）は変えていない。依存がローカルのキャッシュにあれば、`--offline` で動かせる。

## ビルドのコマンド

ワークスペースのルートで実行する。

```bash
./gradlew clean build
```

- コンパイル（`-Xlint:all -Werror`、Error Prone、本体の NullAway）、テスト（203 件）、ライセンスヘッダの確認（`spotlessCheck`）を行う。
- テストのあとに、カバレッジの報告（`jacocoTestReport`）を作る。

## ビルドの確認

1. `./gradlew clean build` が `BUILD SUCCESSFUL` で終わる。
2. `build/test-results/test/*.xml` の集計で、テストが 203 件、失敗・エラー・スキップが 0 件である。
3. 報告が 2 つある。
   - `build/reports/jacoco/test/html/index.html`
   - `build/reports/jacoco/test/jacocoTestReport.xml`
4. 本体の実行時の依存が JSpecify だけである。

   ```bash
   ./gradlew dependencies --configuration runtimeClasspath -q
   ```

この作業の確認だけを動かすコマンドは、Code Generation の `unit-test-instructions.md` にある（`./gradlew spotlessCheck jacocoTestReport`）。

## ライセンスヘッダの付け方

新しいファイルを足したときは、次を実行する。

```bash
./gradlew spotlessApply
```

ヘッダのないファイルに、その年のヘッダが付く。

## よくある問題

| 症状 | 原因と対処 |
|---|---|
| `spotlessJavaCheck`（ほかの format の Check を含む）が失敗し、ファイル名が出る | そのファイルにヘッダがない、または文面が違う。`./gradlew spotlessApply` で付け直す。 |
| `spotlessApply` で、ファイルの先頭の行が消えた | 区切り（`package `、`import `、`/**`、`@` で始まる行）より前の行は、ヘッダとして置き換わる。`package` の前に `//` の行コメントなどを置かない。`spotlessApply` のあとは `git diff` で確かめる（`docs/design-notes.md` 13 章）。 |
| カバレッジの値が環境によって違う | POSIX や root を前提とするテストが、環境によって飛ばされるため。下限はないので、ビルドは失敗しない。 |
