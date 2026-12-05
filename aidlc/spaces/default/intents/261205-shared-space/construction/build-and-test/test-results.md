# テストの結果

- 実行日：2026-12-05
- 環境：macOS、JDK 25、Gradle 9.9.0
- 対象のコミット：`7a7485e`（コードレビューの指摘 R-02・R-03 を直したあと）

## ビルド

| コマンド | 終了コード | 結果 |
|---|---|---|
| `./gradlew clean build --offline`（ルート、基盤） | 0 | 成功。Spotless・Error Prone・NullAway・`-Werror`・ArchUnit・JaCoCo も合格し、抑止は使っていない |
| `examples/spring-boot-sample/gradlew -p examples/spring-boot-sample clean build --warning-mode all` | 0 | 成功。コンパイルと Gradle の警告はない |

事例のテストの実行中に、JVM が「Sharing is only supported for boot loader classes ...」と出す。これは作業前からある実行時の通知で、Mockito のエージェントの読み込みが原因である。

## テスト

| ビルド | 合計 | 合格 | 失敗 | エラー | スキップ | 作業前 |
|---|---|---|---|---|---|---|
| 基盤 | 288 | 288 | 0 | 0 | 0 | 229 |
| 事例 | 41 | 41 | 0 | 0 | 0 | 35 |

### この作業で加えたテスト

| テストクラス | 件数（実行） | 確かめること |
|---|---|---|
| `config/SharedSpaceConfigTest` | 28（14 メソッド、パラメータ化を含む） | 設定の検証（BR1.1〜BR1.9） |
| `SharedSpaceInitTest` | 6 | 初期化、実パスの重なり、ハンドルの取得（BR2.x、BR3.x） |
| `SharedSpaceAccessTest` | 12 | 直接の操作の許可と拒否、偽造パス、メッセージ（WF3 の表、BR4.x） |
| `SharedSpaceTransferTest` | 13 | 転送の許可と拒否の両方向、メッセージ（WF4 の表、BR5.x） |
| `SharedSpaceApiIntegrationTest`（事例） | 6 | 読み書き・一覧、403、404、本文にパスが出ないこと（BR7.x） |

### この作業のテスト（`unit-test-instructions.md` のコマンド）

| コマンド | 終了コード | 結果 |
|---|---|---|
| `./gradlew test --offline` | 0 | 合格（上の基盤のビルドの中で実行） |
| `examples/spring-boot-sample/gradlew -p examples/spring-boot-sample test` | 0 | 合格（上の事例のビルドの中で実行） |

## カバレッジ（main。下限はない）

| ビルド | 行 | 分岐 |
|---|---|---|
| 基盤 | 92.8%（683/736） | 90.1%（384/426） |
| 事例 | 94.8%（127/134） | 92.1%（35/38） |

## 既存のテストと公開 API（NFR2、NFR3）

- **NFR2**：`git diff --name-status 77317ac HEAD -- src/test examples/spring-boot-sample/src/test` で、変更は新しいファイル（`A`）だけである。既存のテストのファイルは変わっていない。
- **NFR3**：公開 API の変化は、BR9.3 に挙げたものだけである（`code-summary.md` の差分の確認）。
  - `SharedSpace`、`SharedSpaceDefinition`
  - `Space` の permits への `SharedSpace` の追加
  - `FileSpacesConfig` の要素 `sharedSpaces` と 4 引数の正準コンストラクタ（3 引数のコンストラクタは残っている）
  - `FileSpaceManager#sharedSpace`

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| NFR1-checks | requirements.md NFR1 | 基盤と事例の両方で、静的な検査を抑止なしで通し、警告がない | 合格、警告なし、抑止なし | 上の「ビルド」 | build-and-test | Met |
| NFR2-existing | requirements.md NFR2 | 既存のテストが、変更なしで全部合格する | 既存のファイルの変更なし。基盤 288 件、事例 41 件が合格 | 上の「既存のテストと公開 API」 | build-and-test | Met |
| NFR3-api | requirements.md NFR3 | 公開 API の変化が、決めたものだけで、design-notes に影響が書かれている | 決めたものだけ。design-notes 15.4 に記載 | `code-summary.md`、`docs/design-notes.md` | build-and-test | Met |
| NFR4-default-deny | requirements.md NFR4 | 許可していない機能ID・未束縛・手作り・閉じたマネージャは拒否される | すべて拒否。①' を外すとテストが落ちることをレビューで確認 | `SharedSpaceAccessTest`、`SharedSpaceTransferTest`、コードレビュー | build-and-test | Met |
| NFR5-matrix | requirements.md NFR5 | WF3・WF4 の表の各行がテストになっている | 各行にテストがある | 上の「この作業で加えたテスト」 | build-and-test | Met |
| FR6-sample | requirements.md FR6.4 | 許可された側は読み書きと一覧ができ、許可されていない側は 403、未定義は 404 | そのとおり | `SharedSpaceApiIntegrationTest` | build-and-test | Met |
| TC-ci | Testing Contract | CI での実行 | — | the plan runs no CI Pipeline | — | N/A |
| TC-coverage-floor | org の Testing Posture（refactor） | 行のカバレッジの下限 | — | refactor の範囲は下限を加えない（既存のテストの合格を求める） | — | N/A |
