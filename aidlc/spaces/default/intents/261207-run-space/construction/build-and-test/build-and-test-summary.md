# ビルドとテストのまとめ：実行識別名と実行領域

## ビルドの状態と前提

- **状態**：成功。ライブラリ・事例とも、ローカル（macOS）と GitHub Actions の 3 つの OS（run 47845946135、コミット 8b37081）で、ビルドとテストが通った。
- **前提**：JDK 25。依存は Gradle Wrapper が取る。手順は build-instructions.md。

## テストの種類

- Minimal のテスト戦略なので、追加のテスト手順書（結合・性能・セキュリティ）は作っていない。テストはコード生成で作ったものを走らせた。
- この作業で足したテスト：単体（設定・初期化・ハンドルと直接操作・転送・並行の分離。ライブラリ 69 件）と、事例の結合テスト（送る・受け取る API と起動時の検査。8 件）。
- 拒否の確かめは、権限の判定がこの作業の中心なので、許可と拒否の両方を全件テストにしている（機能設計の転送の結果表の全行を含む）。

## カバレッジの見込み

- プロジェクトに行カバレッジの下限はない（refactor の計画で、範囲の下限は「既存のテストを通す」だけ）。
- 本体の行カバレッジ 95.4%、分岐カバレッジ 94.8%（報告：`build/reports/jacoco/test/html/index.html`）。
- Units を分けていないので、Unit ごとの目標はない。

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| TC-SCOPE-FLOOR | code-generation-plan.md > Testing Contract | 既存のテストがすべて通る | ライブラリ 387 件・事例 49 件、失敗 0 | test-results.md、CI run 47845946135 | build-and-test | Met |
| TC-STRATEGY | code-generation-plan.md > Testing Contract | 要件ごとに少なくとも 1 つの確かめ | 要件 40 項目すべてに対応 | cross-unit-traceability.md | build-and-test | Met |
| NFR1 | requirements.md > NFR1 | 既存のテストを変えずにすべて通す | 変更前の 318 件を含めすべて通る。既存のテストは変えていない | test-results.md、code-summary.md | build-and-test | Met |
| NFR2 | requirements.md > NFR2 | 並行の分離をプラットフォームスレッドと仮想スレッドで確かめる | `RunSpaceIsolationTest` が通る | test-results.md | build-and-test | Met |
| NFR3 | requirements.md > NFR3 | 権限と転送の判定の許可・拒否、①'' の拒否を確かめる | `RunSpaceAccessTest`・`RunSpaceTransferTest` が通る | test-results.md | build-and-test | Met |
| NFR4 | requirements.md > NFR4 | 依存は JDK と JSpecify だけ、静的検査を通る | 依存の追加なし、`clean build` が成功 | test-results.md | build-and-test | Met |
| NFR5 | requirements.md > NFR5 | 3 つの OS でビルドとテストが通る | ubuntu・macOS・Windows とも成功 | GitHub Actions run 47845946135 | build-and-test | Met |
| NFR6 | requirements.md > NFR6 | 拒否の文に実パスや設定の中身を書かない | テストで確かめている | test-results.md | build-and-test | Met |

## 準備の状態

- **ビルドの準備**：できている。
- **テストの準備**：できている。すべての目標が Met。
- **配布の準備**：できている。main は push 済みで、CI が通っている。リリースする場合は、版を決めてタグを付ける（このプロジェクトの手順）。

## 残っていること・既知の限界

- Windows の CI では、POSIX でだけ意味を持つテストと、アトミックな移動の既知の限界に当たるテストの 14 件が、意図どおりスキップされる。この作業で足したテストはスキップされていない。
- 機能ID だけを束縛した処理は、その機能ID のすべての実行領域を使える（設計どおり）。1 つの実行を動かす入口では実行識別名も束縛することを、運用のガイドに書いた。
- 計画の範囲の外として残したもの：README の「取り込み方」の例の版（0.0.0）と「JUnit 5」の表記、AI-DLC の記憶（project.md）の「バージョンは 0.0.0」。
