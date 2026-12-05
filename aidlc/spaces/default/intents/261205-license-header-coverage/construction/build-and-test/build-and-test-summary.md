# ビルドとテストのまとめ

## 全体の状態

- ビルド：成功（`./gradlew clean build`、警告なし）。ライセンスヘッダの確認、カバレッジの計測と報告も含む。
- テスト：203 件合格。失敗 0、スキップ 0。
- 前提：JDK 25、Gradle Wrapper。手順は `build-instructions.md`。

## テストと確認の種類

| 種類 | 件数・中身 | 手順 |
|---|---|---|
| 単体テスト（既存） | 203 件 | `./gradlew test` |
| ライセンスヘッダの確認 | spotless の 4 つの format の確認（`check` に含まれる） | `./gradlew spotlessCheck` |
| カバレッジの報告 | main の 2 パッケージ。HTML と XML | `./gradlew test`（`jacocoTestReport` が続く） |
| 手での確認 | ヘッダの付け忘れ・年の混在・文面の誤り・差分（Code Generation で実施） | `code-summary.md` |

この作業の確認のコマンドは、Code Generation の `unit-test-instructions.md` のもの（`./gradlew spotlessCheck jacocoTestReport`）をそのまま使った。

テスト戦略は Minimal なので、結合・性能・セキュリティのテストの手順書は作っていない。

## 網羅率の見込み

- カバレッジの下限は設けない（要件 FR3.4）。
- 今回の値は、main で行 92.1%、分岐 87.7%。design-notes 13 章に、今後の下限を決めるときの基準値として記録してある。

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| NFR1-build | requirements.md NFR1 | `./gradlew clean build` が警告なしで成功 | 成功、警告なし | test-results.md「ビルド」 | build-and-test | Met |
| NFR1-tests | requirements.md NFR1 | 既存の 203 件がすべて合格 | 203 件合格 | test-results.md「全体」 | build-and-test | Met |
| NFR2-runtime | requirements.md NFR2 | 本体の実行時の依存が JSpecify だけ | `org.jspecify:jspecify:1.0.0` だけ | test-results.md「依存の確認」 | build-and-test | Met |
| NFR3-versions | requirements.md NFR3 | 版を固定し、Gradle 9.9 と Java 25 で動く | 8.12.0 と 0.8.16、そのまま動いた | `build.gradle.kts`、test-results.md | build-and-test | Met |
| NFR4-time | requirements.md NFR4 | 所要時間が 2 倍以内（報告の目安） | 約 1.6 倍 | test-results.md「所要時間」 | build-and-test | Met |
| FR1.5-diff | requirements.md FR1.5 | 差分はヘッダと空行 1 行だけ。`package-info.java` が保たれる | そのとおり | test-results.md「手での確認」 | build-and-test | Met |
| FR2.2-check | requirements.md FR2.2 | 付け忘れと文面の誤りで失敗し、年の混在は通る | そのとおり | test-results.md「手での確認」 | build-and-test | Met |
| FR3.2-report | requirements.md FR3.2 | HTML と XML ができ、main の 2 パッケージだけが載る | そのとおり | test-results.md「カバレッジ」 | build-and-test | Met |
| TC-ci | code-generation-plan.md の Testing Contract | CI での実行 | — | the plan runs no CI Pipeline | — | N/A |
| TC-coverage-floor | requirements.md FR3.4 | 行のカバレッジの下限 | — | 下限は設けないと要件で決めた | — | N/A |

## 準備の状態

- ビルドできる：はい
- テストできる：はい（すべて合格）
- 配布できる：この作業の対象外（成果物の公開は別の作業）

## 既知の限界と残っている事項

- 区切り（`package `、`import `、`/**`、`@` で始まる行）より前の行は、`spotlessApply` でヘッダとして置き換わる。今のファイルには当てはまるものはない（コードレビューの指摘 R-01。受け入れ済み）。`build-instructions.md` の「よくある問題」に書いた。
- Spotless の Java の format は `package-info.java` を対象から外すため、専用の format（`javaPackageInfo`）を足している（Code Generation で承認済みの、計画との違い）。
- カバレッジの値は、環境によって飛ばされるテストのため、実行環境で揺れうる。
