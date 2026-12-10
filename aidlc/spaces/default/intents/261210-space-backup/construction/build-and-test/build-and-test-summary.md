# ビルドとテストのまとめ：領域の退避

## ビルドの状態と前提

- **状態**：成功。ライブラリ・事例とも、ローカル（macOS）と GitHub Actions の 3 つの OS（run 48663593385、コミット 5db9e3e）で、ビルドとテストが通った。
- **前提**：JDK 25。依存は Gradle Wrapper が取る。手順は build-instructions.md。

## テストの種類

- テストの戦略は Minimal なので、追加のテスト手順書（結合・性能・セキュリティ）は作っていない。テストは、コード生成で作ったものを走らせた。
- この作業で足したテストは次のとおり。
  - 単体のテスト（ライブラリ 34 件）：構造と除外、権限、失敗と時計、別のファイルシステムの模擬
  - 事例の結合テスト（6 件）：3 つの API の成功、403、404
- 権限の判定は、許可と拒否の両方を確かめている。拒否したときは何も作らず何も移さないことも、テストで確かめている。

## カバレッジの見込み

- プロジェクトに、行カバレッジの下限はない（refactor の計画では、範囲の下限は「既存のテストを通す」だけ）。
- 本体の行カバレッジは 94.7%、分岐カバレッジは 93.6%（報告：`build/reports/jacoco/test/html/index.html`）。
- Units を分けていないので、Unit ごとの目標はない。

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| TC-SCOPE-FLOOR | code-generation-plan.md > Testing Contract | 既存のテストがすべて通る | ライブラリ 421 件・事例 55 件、失敗 0 | test-results.md、CI run 48663593385 | build-and-test | Met |
| TC-STRATEGY | code-generation-plan.md > Testing Contract | 要件ごとに少なくとも 1 つの確かめ | 機能要件・業務規則すべてに対応 | cross-unit-traceability.md | build-and-test | Met |
| NFR1 | requirements.md > NFR1 | 既存のテストを変えずにすべて通す | 変更前の 387 件・49 件を含めすべて通る。既存のテストは変えていない | test-results.md | build-and-test | Met |
| NFR2 | requirements.md > NFR2 | 構造と除外の確かめ | `BackupStructureTest` が通る | test-results.md | build-and-test | Met |
| NFR3 | requirements.md > NFR3 | 権限と失敗の確かめ | `BackupAccessTest`・`BackupFailureTest` が通る | test-results.md | build-and-test | Met |
| NFR4 | requirements.md > NFR4 | 依存は JDK と JSpecify だけ、静的検査を通る | 依存の追加なし、`clean build` が成功 | test-results.md | build-and-test | Met |
| NFR5 | requirements.md > NFR5 | 3 つの OS でビルドとテストが通る | ubuntu・macOS・Windows とも成功 | GitHub Actions run 48663593385 | build-and-test | Met |
| NFR6 | requirements.md > NFR6 | 例外の文に実パスや設定の中身を書かない | テストで確かめている | test-results.md | build-and-test | Met |

## 準備の状態

- **ビルドの準備**：できている。
- **テストの準備**：できている。すべての目標が Met。
- **配布の準備**：できている。main は push 済みで、CI が通っている。リリースする場合は、版を決めてタグを付ける（このプロジェクトの手順）。

## 残っていること・既知の限界

- Windows の CI では、19 件のテストが意図どおりスキップされる。内訳は、既存の 14 件と、この作業で足した 5 件。この作業の 5 件は、シンボリックリンク・FIFO・`\` を含む名前・POSIX の権限を作れない環境で飛ばすもの。
- 次の分岐にはテストがない。いずれも PCL に未作成として記録している。
  - コピーの後に元を消せなかった場合
  - `backup` が同時に作られた場合
  - 大文字の `Backup` の除外（大文字小文字を区別しないファイルシステム）
  - 事例の 409・400
- コード生成のレビューで、Minor の指摘が 2 件あった。どちらも、承認のときに受け入れた。
  - 大文字の `Backup` の分岐にテストがない。
  - 別のファイルシステムで移す途中に、項目がリンクに差し替わると、`SpaceAccessDeniedException` が退避の失敗の文にそろわない。この例外の文には実パスが出る。
- 退避は排他を取らない。退避の最中の並行書き込みの扱いは、運用のガイドに書いた。
