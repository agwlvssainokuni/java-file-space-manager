# テストの結果

実行日：2026-12-05。場所：ワークスペースのルート（macOS、JDK 25、Gradle 9.9.0）。依存はローカルのキャッシュにあったので `--offline` で動かした。

## ビルド

| コマンド | 終了コード | 結果 |
|---|---|---|
| `./gradlew clean build --offline --warning-mode all` | 0 | `BUILD SUCCESSFUL`。コンパイルの警告も、Gradle の非推奨警告もなし |
| `./gradlew clean compileJava compileTestFixturesJava compileTestJava --offline` | 0 | 警告・エラーの出力なし（`warning` / `error` で検索して 0 件） |

## テスト

### 全体（`./gradlew clean build` の中の `test`）

`build/test-results/test/*.xml` を集計した。

| 合計 | 合格 | 失敗 | エラー | スキップ |
|---|---|---|---|---|
| 203 | 203 | 0 | 0 | 0 |

内訳：既存のテスト 190 件、この作業で加えたテスト 13 件。

### この作業のテスト（`unit-test-instructions.md` のコマンド）

| コマンド | 終了コード | 結果 |
|---|---|---|
| `./gradlew test --offline --tests 'cherry.filespace.archunit.*' --tests 'cherry.filespace.NullAwayProbeTest'` | 0 | `FileSpaceArchRulesTest` 12 件、`NullAwayProbeTest` 1 件、すべて合格 |

失敗はないので、失敗の詳細はない。

## 依存の確認（NFR2）

| コマンド | 結果 |
|---|---|
| `./gradlew dependencies --offline --configuration runtimeClasspath -q` | `\--- org.jspecify:jspecify:1.0.0` の 1 行だけ |

## 網羅率

行の網羅率は測っていない。refactor の計画でもテスト戦略（Minimal）でも、網羅率の下限は定めておらず、網羅率を測る道具もビルドに入っていない。

## NullAway の効き目（FR2.4 の受け入れ条件）

Code Generation で手で確かめた結果（`code-summary.md`、`docs/design-notes.md` 12.4）：`nullAwayArgs` を一時的に `-Xep:NullAway:OFF` に替えると、`NullAwayProbeTest` は「違反用のソースがコンパイルできてしまいました（NullAway が効いていません）」で失敗した。元に戻すと合格した。この段階では、設定を書き換える確認は繰り返していない（ソースを変えないため）。

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| NFR1-build | requirements.md NFR1 | `./gradlew clean build` が警告なしで成功 | 成功、警告なし | 上の「ビルド」 | build-and-test | Met |
| NFR1-tests | requirements.md NFR1 | 既存の 190 件がすべて合格 | 203 件合格（既存 190 件を含む）、失敗 0 | 上の「全体」 | build-and-test | Met |
| NFR2-runtime | requirements.md NFR2 | 本体の実行時の依存が JSpecify だけ | `org.jspecify:jspecify:1.0.0` だけ | 上の「依存の確認」 | build-and-test | Met |
| FR2.3-nullaway-zero | requirements.md FR2.3 | `./gradlew compileJava` が NullAway の指摘 0 件で成功 | 成功 | 上の「ビルド」 | build-and-test | Met |
| FR2.4-probe | requirements.md FR2.4 | 効き目の確認が `check` の中で動いて合格し、NullAway を外すと失敗する | 合格。OFF にすると失敗することを Code Generation で確認済み | 上の「この作業のテスト」、code-summary.md | build-and-test | Met |
| FR4.4-FR4.5-archunit | requirements.md FR4.4、FR4.5 | ルールのテストがすべて合格 | 12 件合格 | 上の「この作業のテスト」 | build-and-test | Met |
| TC-ci | code-generation-plan.md の Testing Contract | CI での実行 | — | refactor の計画は CI の段階を含まない | — | N/A（the plan runs no CI Pipeline） |
| TC-coverage | code-generation-plan.md の Testing Contract | 行の網羅率の下限 | — | refactor の範囲は網羅率の下限を加えない | — | N/A（下限が定められていない） |
