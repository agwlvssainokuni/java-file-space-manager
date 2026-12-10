# マトリクス型 PCL（プログラムチェックリスト）

テストクラスごとに、何を条件にして何を確かめているかを、マトリクスの形で並べた一覧です。

## 読み方

- **行**：`IN` 行は前提条件・入力・状態、`OU` 行は期待結果（戻り値・状態の変化・例外・副作用）です。大項目（太字の `[...]`）の下に詳細項目（`└`）を置き、必要なら 3 階層目（`　└`）を置きます。
- **列**：`C01`, `C02`... の 1 列が、チェックリストの 1 件（条件と確認事項の組み合わせ 1 つ）です。1 つの `@Test` の中に独立した検証が複数あるときと、パラメータ化テストの値ごとに、列を分けています。前の手順の結果を次が使う一連の流れは、1 列にしています。1 列にまとめた列は、対応表（第 2 節）にその手順を書いています。
- **◯**：その列で成り立たせている条件と、アサーションで確かめている結果です。`@AfterEach` やテストの最後で確かめる事後の状態も含みます。◯ は詳細項目にだけ付けます。アサーションのない結果には付けません。
- **◯ のない行**：そのクラスでは確かめていない条件・結果です。各ファイルの第 3 節で、行ごとに次のどれかを示しています。
  - 【他クラス】ほかのテストクラスで確かめている（クラス名とメソッド名を書いています）
  - 【未作成】仕様の範囲にあるが、どのテストクラスにも無い
  - 【対象外】仕様の範囲外、またはテストで確かめる対象ではない（理由を書いています）
- 各ファイルの第 2 節は、列とテストメソッドの対応表です。第 3 節は、階層ごとの偏り、アサーションの弱い列、仕様にあって列のない組み合わせのメモです。仕様から決められない点は `[要確認: ...]` で示します。

## 一覧

### ライブラリ（`src/test/java/cherry/filespace/`）

| 分野 | PCL | 内容 | 列 | 行（IN / OU） |
|---|---|---|---:|---:|
| アクセス制御 | [AccessControlTest](AccessControlTest.md) | 機能ID領域・一時領域のアクセス制御 | 26 | 50 / 14 |
| | [ExecutionContextTest](ExecutionContextTest.md) | 実行コンテキストと領域ハンドル | 19 | 32 / 7 |
| | [TransferPolicyTest](TransferPolicyTest.md) | 許可テーブル | 20 | 24 / 5 |
| | [TempSpacePermissionTest](TempSpacePermissionTest.md) | 一時領域が絡む権限の判定 | 28 | 45 / 12 |
| | [TempSpaceLifecycleTest](TempSpaceLifecycleTest.md) | 一時領域の払い出しと削除 | 9 | 25 / 16 |
| | [SharedSpaceAccessTest](SharedSpaceAccessTest.md) | 共用領域の直接操作 | 56 | 35 / 18 |
| | [SharedSpaceTransferTest](SharedSpaceTransferTest.md) | 共用領域が絡む copy / move | 34 | 42 / 13 |
| | [RunSpaceAccessTest](RunSpaceAccessTest.md) | 実行領域のハンドルの取得と直接操作・一覧 | 50 | 48 / 22 |
| | [RunSpaceTransferTest](RunSpaceTransferTest.md) | 実行領域が絡む copy / move | 36 | 35 / 10 |
| パスと境界 | [TraversalAttackTest](TraversalAttackTest.md) | トラバーサル攻撃 | 54 | 67 / 16 |
| | [SharedSpaceSymlinkTest](SharedSpaceSymlinkTest.md) | 共用領域の中の、領域外を指すリンク | 26 | 37 / 13 |
| | [SpacePathTest](SpacePathTest.md) | 領域内パスの検証と操作 | 91 | 59 / 27 |
| | [ForgedSpacePathTest](ForgedSpacePathTest.md) | 検証を経ない `SpacePath` | 26 | 36 / 13 |
| | [SpecialFileTest](SpecialFileTest.md) | 通常のファイルでない対象 | 18 | 31 / 17 |
| ファイル操作 | [FileOperationsTest](FileOperationsTest.md) | ファイル操作 | 32 | 41 / 27 |
| | [BytesOperationsTest](BytesOperationsTest.md) | 全部読む・全部書く | 28 | 39 / 26 |
| | [CopyMoveTest](CopyMoveTest.md) | copy / move | 21 | 35 / 20 |
| | [AtomicCopyTest](AtomicCopyTest.md) | 一時名を経由するアトミックなコピー | 29 | 47 / 33 |
| 退避 | [BackupStructureTest](BackupStructureTest.md) | 退避の結果の構造 | 17 | 24 / 24 |
| | [BackupAccessTest](BackupAccessTest.md) | 退避の権限の判定 | 15 | 23 / 14 |
| | [BackupFailureTest](BackupFailureTest.md) | 退避の時計と失敗 | 11 | 19 / 28 |
| 機能ID の伝播 | [WebPropagationTest](WebPropagationTest.md) | Web での機能ID の伝播 | 6 | 12 / 8 |
| | [BatchPropagationTest](BatchPropagationTest.md) | バッチでの機能ID の伝播 | 8 | 16 / 14 |
| | [RunSpaceIsolationTest](RunSpaceIsolationTest.md) | 同じ機能ID の実行を並行に動かしたときの分離 | 2 | 12 / 11 |
| 設定と初期化 | [FileSpacesConfigTest](FileSpacesConfigTest.md) | 設定の組み立てと構築時の検証 | 57 | 73 / 14 |
| | [SharedSpaceConfigTest](SharedSpaceConfigTest.md) | 共用領域の定義と設定の検証 | 41 | 65 / 12 |
| | [FileSpacesInitTest](FileSpacesInitTest.md) | 領域ルートの初期化 | 9 | 22 / 9 |
| | [SharedSpaceInitTest](SharedSpaceInitTest.md) | 共用領域の初期化とハンドルの取得 | 17 | 28 / 14 |
| | [RunSpaceConfigTest](RunSpaceConfigTest.md) | 実行領域の定義と設定の検証 | 49 | 57 / 13 |
| | [RunSpaceInitTest](RunSpaceInitTest.md) | 実行領域の初期化とハンドルの型 | 21 | 32 / 17 |
| 静的検査 | [FileSpaceArchRulesTest](FileSpaceArchRulesTest.md) | 利用側に配る ArchUnit ルール | 32 | 35 / 14 |
| | [NullAwayProbeTest](NullAwayProbeTest.md) | NullAway の効き目 | 4 | 8 / 8 |

### サンプルアプリ（`examples/spring-boot-sample/src/test/java/cherry/filespace/example/`）

| PCL | 内容 | 列 | 行（IN / OU） |
|---|---|---:|---:|
| [FileApiIntegrationTest](spring-boot-sample/FileApiIntegrationTest.md) | ファイル API の通しの動き | 20 | 45 / 29 |
| [SharedSpaceApiIntegrationTest](spring-boot-sample/SharedSpaceApiIntegrationTest.md) | 共用領域の API の通しの動き | 17 | 34 / 26 |
| [RunSpaceApiIntegrationTest](spring-boot-sample/RunSpaceApiIntegrationTest.md) | 実行領域へ送る・受け取る API の通しの動き | 12 | 18 / 14 |
| [BackupApiIntegrationTest](spring-boot-sample/BackupApiIntegrationTest.md) | 退避の API の通しの動き | 9 | 18 / 14 |
| [StartupValidationTest](spring-boot-sample/StartupValidationTest.md) | 起動時の検査と既定値 | 11 | 40 / 26 |
| [ApiExceptionHandlerTest](spring-boot-sample/ApiExceptionHandlerTest.md) | 例外の変換 | 4 | 14 / 12 |
| [FileAccessArchTest](spring-boot-sample/FileAccessArchTest.md) | ファイル API の直接の使用の禁止 | 8 | 15 / 8 |

## 保守

テストを足したり変えたりしたときは、対応する PCL も合わせて直します。行・列の ID は、並びが自然になるように振り直してかまいません。

PCL を作る・直すときに AI へ渡すプロンプトは [docs/pcl-prompt.md](../pcl-prompt.md) です。このリポジトリでは、次のように当てはめます。

- 変更・再構成のポイントは、PCL のメモではなくコミットメッセージに書きます。PCL のメモには今の状態だけを書きます。
- ◯ のない行の区分は、メモに【他クラス】【未作成】【対象外】の印で書きます。
- 3 階層目の字下げは、全角スペース（`　└`）にします。Markdown の表では、セルの先頭の半角スペースが消えるためです。
