# ビルドとテストのまとめ

## 全体の状態

- ビルド：成功（`./gradlew clean build`、警告なし。`-Xlint:all -Werror`、Error Prone、本体の NullAway はすべて有効）
- テスト：203 件合格、失敗 0、スキップ 0
- 前提：JDK 25、Gradle Wrapper。手順は `build-instructions.md`。

## テストの種類

| 種類 | 件数 | 手順 |
|---|---|---|
| 単体テスト（既存） | 190 | `./gradlew test` |
| ArchUnit ルールのテスト（新規） | 12 | `code-generation/unit-test-instructions.md` |
| NullAway の効き目の確認（新規） | 1 | 同上 |
| コンパイル時の検査（NullAway、Error Prone、`-Xlint:all -Werror`） | — | `./gradlew build` のコンパイル |

テスト戦略は Minimal なので、結合・性能・セキュリティのテストの手順書は作っていない。

## 網羅率の見込み

行の網羅率の下限は、計画でも要件でも定めていない（refactor、Minimal）。要件ごとに 1 件以上のテストがあることは、`cross-unit-traceability.md` と `test-results.md` で確かめた。

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| NFR1-build | requirements.md NFR1 | `./gradlew clean build` が警告なしで成功 | 成功、警告なし | test-results.md「ビルド」 | build-and-test | Met |
| NFR1-tests | requirements.md NFR1 | 既存の 190 件がすべて合格 | 203 件合格（既存 190 件を含む） | test-results.md「全体」 | build-and-test | Met |
| NFR2-runtime | requirements.md NFR2 | 本体の実行時の依存が JSpecify だけ | `org.jspecify:jspecify:1.0.0` だけ | test-results.md「依存の確認」 | build-and-test | Met |
| FR2.3-nullaway-zero | requirements.md FR2.3 | 本体が NullAway の指摘 0 件でコンパイル | 成功 | test-results.md「ビルド」 | build-and-test | Met |
| FR2.4-probe | requirements.md FR2.4 | 効き目の確認が合格し、NullAway を外すと失敗する | 合格。OFF で失敗することを確認済み | test-results.md、code-summary.md | build-and-test | Met |
| FR4.4-FR4.5-archunit | requirements.md FR4.4、FR4.5 | ルールのテストがすべて合格 | 12 件合格 | test-results.md「この作業のテスト」 | build-and-test | Met |
| TC-ci | code-generation-plan.md の Testing Contract | CI での実行 | — | the plan runs no CI Pipeline | — | N/A |
| TC-coverage | code-generation-plan.md の Testing Contract | 行の網羅率の下限 | — | 下限が定められていない | — | N/A |

## 準備の状態

- ビルドできる：はい
- テストできる：はい（すべて合格）
- 配布できる：この作業の対象外（成果物の公開は別の作業。デプロイの段階は、配る先がないので行わない想定）

## 既知の限界と残っている事項

- ArchUnit ルールの検出の限界（ローカル変数の型、リフレクション、`Path` を継承した型を通した呼び出し）と、対象外の経路は、`docs/design-notes.md` 12.5 に記録した。
- NullAway の効き目の確認は、本体の `compileJava` が `nullAwayArgs` を使っていることまでは確かめない（`docs/design-notes.md` 12.4）。
- 回帰の見張りのテストは、現時点では検査対象が 0 件である（設計どおり）。
