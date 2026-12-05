# ビルドとテストのまとめ

## 全体の状態

- ビルド：`./gradlew clean build` が警告なしで成功した。ライセンスヘッダの確認、ArchUnit、カバレッジの報告も含む。
- テスト：229 件合格。失敗 0 件、スキップ 0 件。
- 前提：JDK 25、Gradle Wrapper。手順は `build-instructions.md`。

## テストの種類

| 種類 | 件数 | 手順 |
|---|---|---|
| 単体テスト（既存） | 203 | `./gradlew test` |
| `SpacePath` の拡張子（新規） | 11 | Code Generation の `unit-test-instructions.md` |
| 全部読む・全部書く（新規） | 15 | 同上 |

テスト戦略は Minimal なので、結合・性能・セキュリティのテストの手順書は作っていない。

## 網羅率の見込み

- 下限はない（poc）。
- 今回の値：main で行 91.6%、分岐 87.4%。

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| NFR1-build | requirements.md NFR1 | `./gradlew clean build` が警告なしで成功 | 成功、警告なし | test-results.md「ビルド」 | build-and-test | Met |
| NFR1-tests | requirements.md NFR1 | 既存と新しいテストがすべて合格 | 229 件合格 | test-results.md「全体」 | build-and-test | Met |
| NFR2-compat | requirements.md NFR2 | 既存の公開メソッドが変わらない | 変わっていない | code-summary.md | build-and-test | Met |
| NFR3-runtime | requirements.md NFR3 | 本体の実行時の依存が JSpecify だけ | JSpecify だけ | test-results.md「依存の確認」 | build-and-test | Met |
| NFR4-checks | requirements.md NFR4 | 既存の検査をすべて通す | 合格、抑止なし | test-results.md「ビルド」 | build-and-test | Met |
| FR1-FR2-table | requirements.md FR1、FR2 | 値の表どおり | 11 件合格 | test-results.md | build-and-test | Met |
| FR3-FR4-behaviour | requirements.md FR3、FR4 | 正常・例外・上限・アトミックな確定・後始末 | 15 件合格 | test-results.md | build-and-test | Met |
| TC-ci | code-generation-plan.md の Testing Contract | CI での実行 | — | the plan runs no CI Pipeline | — | N/A |
| TC-coverage-floor | org の Testing Posture（poc） | 行のカバレッジの下限 | — | poc の範囲は下限を加えない | — | N/A |

この作業の確認には、Code Generation の `unit-test-instructions.md` のコマンドをそのまま使った。

## 準備の状態

- ビルドできる：はい
- テストできる：はい（すべて合格）
- 配布できる：この作業の対象外（poc の計画にデプロイの段階はない）

## 既知の限界と残っている事項

design-notes の 14 章に書いた。

- `write` の一時名の残骸（異常終了と `Error` のとき）
- `overwrite=true` の置き換えでは、権限・所有者・ハードリンクを引き継がない
- アトミックな置き換えができない環境では、`SpaceIoException` になる
- `write` 自体の失敗（`Files.write` の失敗）での後始末は、テストしていない（コードレビュー指摘 R-02。受け入れ済み）
