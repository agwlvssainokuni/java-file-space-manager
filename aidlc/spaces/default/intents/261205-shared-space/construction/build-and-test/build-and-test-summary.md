# ビルドとテストのまとめ

入力にしたのは、Code Generation の次の 3 つ。

- `code-generation-plan.md`：10 のステップと、Step 10 の全体の確認。
- `code-summary.md`：実装の内容、計画との違い、公開 API の差分、承認後のテストの強化。
- `unit-test-instructions.md`：基盤と事例のテストのコマンド。

## 全体の状態

- 基盤のビルドは成功した。テストは 288 件すべて合格（作業前は 229 件）。
- 事例のビルドも成功した。テストは 41 件すべて合格（作業前は 35 件）。
- どちらのビルドも警告はなく、抑止も使っていない。既存のテストのファイルは変わっていない。
- 前提は JDK 25。手順は `build-instructions.md` にある。

## テストの種類

| 種類 | 件数 | 手順 |
|---|---|---|
| 基盤の単体テスト（設定の検証） | 28 | `./gradlew test --offline` |
| 基盤の結合テスト（公開 API と実際のファイルシステム） | 31 | 同上（`integration-test-instructions.md` の境界 1） |
| 事例の結合テスト（HTTP と基盤） | 6 | 事例の `test`（境界 2） |
| 既存のテスト | 基盤 229、事例 35 | 両方のビルド |

- テスト戦略は Standard なので、結合テストの手順書 `integration-test-instructions.md` を作った。
- 性能とセキュリティのテストの手順書は、Comprehensive のときだけ作るものなので作っていない。
  - セキュリティの要件（NFR4：拒否側に倒れること）は、結合テストの判定表と、コードレビュー（穴を探す方針）で確かめた。
  - 性能の要件はない。

## 網羅率

- 下限はない（refactor の範囲）。
- 基盤の main：行 92.8%、分岐 90.1%。
- 事例の main：行 94.8%、分岐 92.1%。

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| NFR1-checks | requirements.md NFR1 | 静的な検査を抑止なしで通し、警告がない | 合格、抑止なし | test-results.md「ビルド」 | build-and-test | Met |
| NFR2-existing | requirements.md NFR2 | 既存のテストが変更なしで全部合格する | 変更なし、全部合格 | test-results.md | build-and-test | Met |
| NFR3-api | requirements.md NFR3 | 公開 API の変化が決めたものだけ | 決めたものだけ | test-results.md、code-summary.md | build-and-test | Met |
| NFR4-default-deny | requirements.md NFR4 | 許可のない経路はすべて拒否 | すべて拒否 | test-results.md | build-and-test | Met |
| NFR5-matrix | requirements.md NFR5 | 判定表の各行がテストになっている | 各行にテストがある | test-results.md | build-and-test | Met |
| FR6-sample | requirements.md FR6.4 | 事例の 200・403・404 | そのとおり | test-results.md | build-and-test | Met |
| TC-ci | Testing Contract | CI での実行 | — | the plan runs no CI Pipeline | — | N/A |
| TC-coverage-floor | org の Testing Posture | 行のカバレッジの下限 | — | refactor の範囲は下限を加えない | — | N/A |

## 準備の状態

| 項目 | 状態 |
|---|---|
| ビルドできる | はい（基盤・事例とも） |
| テストできる | はい（すべて合格） |
| 事例を起動できる | はい（`./gradlew bootRun`） |
| 配布できる | この作業の対象外 |

## 既知の限界と残っている事項

- **互換性**：
  - `FileSpaceManager` に抽象メソッドを加えたので、利用者が独自に実装したクラスはコンパイルできなくなる。
  - `Space` に `SharedSpace` が加わったので、網羅の `switch` で分けているコードも直す必要がある。
  - `FileSpacesConfig` の record の分解（パターン）も、要素が増えたので直す必要がある。
  - いずれも design-notes 15.4 に書いた。
- **ID の有無**：事例の 404 と 403 の分け方では、許可されていない機能にも共用領域の ID があるかどうかが分かる。要件どおりで、受け入れた事項である（README と design-notes に記載）。
- **同時書き込み**：基盤はロックを持たない。共用領域では、同時の書き込みでディレクトリの付け替えの競合や TOCTOU が起きやすくなる（design-notes に記載）。
- **メッセージ**：リンクや予約名を拒否するメッセージには、実際のパスが入る。これは作業前からある、全領域に共通の振る舞いである。コードレビューの指摘 R-01 で、リスクとして受け入れた。
- **CI**：ルートの `./gradlew build` では、事例はビルドもテストもされない。CI の段階はない。
