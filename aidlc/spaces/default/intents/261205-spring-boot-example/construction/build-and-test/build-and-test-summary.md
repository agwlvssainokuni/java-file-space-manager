# ビルドとテストのまとめ

入力にしたのは、Code Generation の次の 3 つ。

- `code-generation-plan.md`：計画で決めたことと、Step 8 の全体の確認。
- `code-summary.md`：実装の判断、計画との違い、手での確認。
- `unit-test-instructions.md`：事例のテストのコマンド。

## 全体の状態

- 本体のビルド：成功。テストは 229 件すべて合格（本体はこの作業で変えていない）。
- 事例のビルド：成功。警告はない。テストは 35 件すべて合格。
- 前提は JDK 25。事例の初回のビルドは、依存をネットワークから取得する。手順は `build-instructions.md` にある。

## テストの種類

| 種類 | 件数 | 手順 |
|---|---|---|
| 本体の単体テスト（既存） | 229 | ルートで `./gradlew build` |
| 事例の結合テスト（MockMvc） | 18 | 事例で `./gradlew test` |
| 事例の起動時の検査 | 10 | 同上 |
| 事例の例外の変換 | 4 | 同上 |
| 事例の ArchUnit | 3 | 同上 |

- 事例の確認には、Code Generation の `unit-test-instructions.md` のコマンドを使った。
- テスト戦略は Minimal なので、結合・性能・セキュリティのテストの手順書は別に作っていない。結合テスト（MockMvc）は、事例のテストの中にある。

## 網羅率の見込み

- 下限はない。
- 事例の main の値：行 93.8%、分岐 91.7%。

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| FR1-build | requirements.md FR1 | 事例のディレクトリで `./gradlew build` が成功する | 成功 | test-results.md「ビルド」 | build-and-test | Met |
| FR1.3-versions | requirements.md FR1.3、NFR3 | Spring Boot 4.2.0 と Java 25 で動く | 動いた | test-results.md | build-and-test | Met |
| FR6-tests | requirements.md FR6 | 事例のテストがすべて合格する | 35 件合格 | test-results.md「テスト」 | build-and-test | Met |
| NFR1-checks | requirements.md NFR1 | 本体と同じ検査を通し、警告がない | 合格、抑止なし | test-results.md「ビルド」 | build-and-test | Met |
| NFR2-library | requirements.md NFR2 | 本体は変わらず、既存のテストが合格する | 差分なし、229 件合格 | test-results.md | build-and-test | Met |
| NFR4-no-path | requirements.md NFR4 | 応答の本文に実際のパスを出さない | 出ない | test-results.md | build-and-test | Met |
| TC-ci | Testing Contract | CI での実行 | — | the plan runs no CI Pipeline | — | N/A |
| TC-coverage-floor | org の Testing Posture | 行のカバレッジの下限 | — | この計画の範囲は下限を加えない | — | N/A |

## 準備の状態

| 項目 | 状態 |
|---|---|
| ビルドできる | はい（本体・事例とも） |
| テストできる | はい（すべて合格） |
| 起動できる | はい（`./gradlew bootRun` または `java -jar`） |
| 配布できる | この作業の対象外 |

## 既知の限界と残っている事項

- 取り込み（imports）は、本文を一時領域に書いてから拡張子を確かめる。許していない拡張子の本文も、いったん書かれる。これは要件の手順どおりで、一時領域はマネージャを閉じると消える（コードレビュー指摘 R-01、受け入れ済み）。
- 事例のテストの実行中に、JVM の実行時の通知（Mockito のエージェント）が出る。
- 事例のビルドは本体と別なので、ルートの `./gradlew build` では事例はビルドもテストもされない。CI に入れることは対象外である。
