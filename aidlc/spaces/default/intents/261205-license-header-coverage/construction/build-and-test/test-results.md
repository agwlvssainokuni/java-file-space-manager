# テストの結果

実行日：2026-12-05。場所：ワークスペースのルート（macOS、JDK 25、Gradle 9.9.0）。依存はローカルのキャッシュにあったので `--offline` で動かした。

## ビルド

| コマンド | 終了コード | 結果 |
|---|---|---|
| `./gradlew clean build --offline --warning-mode all` | 0 | `BUILD SUCCESSFUL in 8s`。17 タスクを実行。コンパイルの警告も、Gradle の非推奨警告もなし |
| `./gradlew check --dry-run --offline` | 0 | `check` に、spotless の 4 つの format の確認（`spotlessJavaCheck`、`spotlessJavaPackageInfoCheck`、`spotlessJavaProbeCheck`、`spotlessKotlinGradleCheck`）が含まれる |

## テスト

### 全体（`./gradlew clean build` の中の `test`）

`build/test-results/test/*.xml` を集計した。

| 合計 | 合格 | 失敗 | エラー | スキップ |
|---|---|---|---|---|
| 203 | 203 | 0 | 0 | 0 |

### この作業の確認（`unit-test-instructions.md` のコマンド）

| コマンド | 終了コード | 結果 |
|---|---|---|
| `./gradlew spotlessCheck jacocoTestReport --offline` | 0 | ヘッダの確認に合格。カバレッジの報告ができた |

失敗はないので、失敗の詳細はない。

## カバレッジ（main だけ）

`build/reports/jacoco/test/jacocoTestReport.xml` から読み取った。HTML は `build/reports/jacoco/test/html/index.html`。

| 範囲 | 行 | 分岐 |
|---|---|---|
| 合計 | 92.1%（535/581） | 87.7%（286/326） |

- 報告に載ったパッケージは `cherry/filespace` と `cherry/filespace/config` の 2 つだけ。
- パッケージごとの値（Code Generation の測定）：
  - `cherry.filespace`：行 93.0%、分岐 90.8%
  - `cherry.filespace.config`：行 87.6%、分岐 79.5%

## 依存の確認（NFR2）

| コマンド | 結果 |
|---|---|
| `./gradlew dependencies --offline --configuration runtimeClasspath -q` | `\--- org.jspecify:jspecify:1.0.0` の 1 行だけ |

## 手での確認（Code Generation で実施。結果は code-summary.md と design-notes 13 章）

| 確認 | 結果 |
|---|---|
| ヘッダを消す | `spotlessJavaCheck` が失敗し、そのファイル名が出た |
| 年を 2027 に替える | 合格した |
| 著作者名を替える | 失敗した |
| `spotlessApply` の差分 | 63 ファイル（src の下の 61 と、`*.gradle.kts` の 2）で、先頭への 16 行の追加だけ。削除した行は 0 |
| `package-info.java` の 4 ファイル | Javadoc・`@NullMarked`・`package`・`import` が残っている |

## 所要時間（NFR4）

| 時点 | `./gradlew clean build --offline` |
|---|---|
| 変更前（Code Generation の Step 1） | 7 秒 |
| 変更後（Code Generation の Step 6） | 11 秒（約 1.6 倍） |
| この段階 | 8 秒 |

2 倍の目安は超えていない。

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| NFR1-build | requirements.md NFR1 | `./gradlew clean build` が警告なしで成功 | 成功、警告なし | 上の「ビルド」 | build-and-test | Met |
| NFR1-tests | requirements.md NFR1 | 既存の 203 件がすべて合格 | 203 件合格、失敗 0 | 上の「全体」 | build-and-test | Met |
| NFR2-runtime | requirements.md NFR2 | 本体の実行時の依存が JSpecify だけ | `org.jspecify:jspecify:1.0.0` だけ | 上の「依存の確認」 | build-and-test | Met |
| NFR3-versions | requirements.md NFR3 | Spotless と JaCoCo の版が固定で、Gradle 9.9 と Java 25 で動く | 8.12.0 と 0.8.16 を固定。そのまま動いた | `build.gradle.kts`、上の「ビルド」 | build-and-test | Met |
| NFR4-time | requirements.md NFR4 | 所要時間が変更前の 2 倍以内（報告の目安） | 約 1.6 倍 | 上の「所要時間」 | build-and-test | Met |
| FR1.5-diff | requirements.md FR1.5 | 差分は先頭のヘッダと空行 1 行だけ。`package-info.java` が保たれる | そのとおり | 上の「手での確認」 | build-and-test | Met |
| FR2.2-check | requirements.md FR2.2 | ヘッダの付け忘れと文面の誤りで失敗し、年の混在は通る | そのとおり | 上の「手での確認」、`check --dry-run` | build-and-test | Met |
| FR3.2-report | requirements.md FR3.2 | HTML と XML ができ、main の 2 パッケージだけが載る | そのとおり | 上の「カバレッジ」 | build-and-test | Met |
| TC-ci | code-generation-plan.md の Testing Contract | CI での実行 | — | the plan runs no CI Pipeline | — | N/A |
| TC-coverage-floor | requirements.md FR3.4 | 行のカバレッジの下限 | — | 下限は設けないと要件で決めた | — | N/A |
