# テストの手順：JSpecify・NullAway の導入と、ファイル操作を基盤に限る ArchUnit ルール

## テストの仕組みと設定

- テストの仕組み：JUnit 5（`org.junit:junit-bom:5.13.4`）。既存の設定（`build.gradle.kts` の `tasks.test { useJUnitPlatform() }`）をそのまま使う。
- 追加するもの：
  - ArchUnit（`archunit-junit5` 1.5.1）。testFixtures の `api` 依存なので、test からも使える。
  - NullAway の効き目の確認のため、`test` タスクに次を渡す（Step 6）。
    - システムプロパティ 3 つ：`filespace.nullaway.args`、`filespace.errorprone.path`、`filespace.probe.classpath`
    - JVM 引数：`--add-exports` / `--add-opens`
- Java 25（ツールチェーン）、Gradle Wrapper で動かす。

## この作業のテストの動かし方

ワークスペースのルートで、そのまま実行する。

```bash
./gradlew test --tests 'cherry.filespace.archunit.*' --tests 'cherry.filespace.NullAwayProbeTest'
```

- `cherry.filespace.archunit.FileSpaceArchRulesTest`（12 件）と、`cherry.filespace.NullAwayProbeTest`（1 件）を動かす。
- `samples` パッケージのクラスはテストではないので、実行されない。

既存の 190 件が合格のままであること（refactor の条件）は、Build and Test が `./gradlew clean build` で全体を動かして確かめる。

## 期待する網羅の目安

- テスト戦略は Minimal。要件ごとに 1 件以上のテストを置く。
  - FR4.2 の 5 分類：検出の確認 8 件、違反しないこと 1 件
  - FR4.4：回帰の見張り 1 件、ルールのクラス自身 1 件
  - FR4.5：メッセージ 1 件
  - FR2.4：NullAway の効き目 1 件
- FR1〜FR3 は、コンパイル（`./gradlew compileJava compileTestJava compileTestFixturesJava` が警告なしで通ること）と、既存の 190 件の合格で確かめる。
- 行の網羅率の下限は、refactor の計画では定めていない。

## モックとスタブ

- 使わない。
- ArchUnit のテストは、サンプルのクラスを取り込むだけで、実行しない。ファイルにも触れない。
- NullAway の効き目の確認は、本物のコンパイラで、`@TempDir` の一時ディレクトリに出力する。

## テストのデータ

- 違反用サンプル：`src/test/java/cherry/filespace/archunit/samples/`（8 クラス＋違反しない 1 クラス）
- NullAway の確認用のソース：`src/test/resources/nullaway-probe/clean/` と `src/test/resources/nullaway-probe/violation/`。どちらも同じ構成で、違いは `Probe#value()` の戻り値だけ。
