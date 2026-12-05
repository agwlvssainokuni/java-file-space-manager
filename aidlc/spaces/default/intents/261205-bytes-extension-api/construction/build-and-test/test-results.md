# テストの結果

- 実行日：2026-12-05
- 場所：ワークスペースのルート（macOS、JDK 25、Gradle 9.9.0）
- `--offline` で動かした。

## ビルド

| コマンド | 終了コード | 結果 |
|---|---|---|
| `./gradlew clean build --offline --warning-mode all` | 0 | `BUILD SUCCESSFUL in 9s`。コンパイルの警告も、Gradle の非推奨警告もなし。Spotless・ArchUnit も合格 |

## テスト

### 全体

`build/test-results/test/*.xml` を集計した。

| 合計 | 合格 | 失敗 | エラー | スキップ |
|---|---|---|---|---|
| 229 | 229 | 0 | 0 | 0 |

内訳は次のとおり。

- 既存のテスト：203 件
- この作業のテスト：26 件
  - `SpacePathTest` の追加分：11 件（値の表 10 行と、領域ルート 1 件）
  - `BytesOperationsTest`：15 件

### この作業のテスト（`unit-test-instructions.md` のコマンド）

| コマンド | 終了コード | 結果 |
|---|---|---|
| `./gradlew test --offline --tests 'cherry.filespace.SpacePathTest' --tests 'cherry.filespace.BytesOperationsTest'` | 0 | 合格 |

失敗はないので、失敗の詳細はない。

## カバレッジ（main だけ。下限はない）

| 範囲 | 行 | 分岐 |
|---|---|---|
| 合計 | 91.6%（587/641） | 87.4%（306/350） |

前回の基準値（行 92.1%、分岐 87.7%）とほぼ同じである。

## 依存の確認（NFR3）

| コマンド | 結果 |
|---|---|
| `./gradlew dependencies --offline --configuration runtimeClasspath -q` | `org.jspecify:jspecify:1.0.0` だけ |

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| NFR1-build | requirements.md NFR1 | `./gradlew clean build` が警告なしで成功 | 成功、警告なし | 上の「ビルド」 | build-and-test | Met |
| NFR1-tests | requirements.md NFR1 | 既存の 203 件と新しいテストがすべて合格 | 229 件合格、失敗 0 | 上の「全体」 | build-and-test | Met |
| NFR2-compat | requirements.md NFR2 | 既存の公開メソッドのシグネチャと振る舞いが変わらない | 変わっていない。既存の 203 件が合格 | code-summary.md、上の「全体」 | build-and-test | Met |
| NFR3-runtime | requirements.md NFR3 | 本体の実行時の依存が JSpecify だけ | `org.jspecify:jspecify:1.0.0` だけ | 上の「依存の確認」 | build-and-test | Met |
| NFR4-checks | requirements.md NFR4 | NullAway・Error Prone・`-Werror`・Spotless・ArchUnit がすべて合格 | 合格。抑止の注釈や無効にしたチェックはない | 上の「ビルド」、code-summary.md | build-and-test | Met |
| FR1-FR2-table | requirements.md FR1、FR2 | 値の表どおり | 11 件合格 | 上の「この作業のテスト」 | build-and-test | Met |
| FR3-FR4-behaviour | requirements.md FR3、FR4 | 正常・例外・上限・アトミックな確定・後始末 | 15 件合格 | 上の「この作業のテスト」 | build-and-test | Met |
| TC-ci | code-generation-plan.md の Testing Contract | CI での実行 | — | the plan runs no CI Pipeline | — | N/A |
| TC-coverage-floor | org の Testing Posture（poc） | 行のカバレッジの下限 | — | poc の範囲は下限を加えない | — | N/A |
