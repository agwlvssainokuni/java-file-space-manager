# マトリクス型 PCL：`BackupAccessTest`（退避の権限の判定）

対象：`src/test/java/cherry/filespace/BackupAccessTest.java`
仕様：`docs/specification.md` 3.5 の `backup`、5.2、5.7、5.10、10.11 の 8〜11

退避の結果の構造は `BackupStructureTest.md` で、時計・失敗・別のファイルシステムは `BackupFailureTest.md` で扱います。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。テストは、一時ディレクトリの別々の場所に、`TestConfigs`（C01〜C08）、`SharedSpaceTestConfigs`（C09・C10）、`RunSpaceTestConfigs`（C11〜C15）の構成を作って使います。時計は差し替えません。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 | C12 | C13 | C14 | C15 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[束縛]** |     |     |     |     |     |     |     |     |     |     |     |     |     |     |     |
| IN | IN-1.1 | └ 機能ID `FUNC_INGEST`（`TestConfigs`） | ◯ |     | ◯ | ◯ | ◯ |     |     |     |     |     |     |     |     |     |     |
| IN | IN-1.2 | └ 束縛なし（`TestConfigs`） |     | ◯ |     |     |     | ◯ | ◯ | ◯ |     |     |     |     |     |     |     |
| IN | IN-1.3 | └ 機能ID `b`（`SharedSpaceTestConfigs`） |     |     |     |     |     |     |     |     | ◯ |     |     |     |     |     |     |
| IN | IN-1.4 | └ 機能ID `a`（`SharedSpaceTestConfigs`） |     |     |     |     |     |     |     |     |     | ◯ |     |     |     |     |     |
| IN | IN-1.5 | └ 機能ID `f` だけ（`RunSpaceTestConfigs`） |     |     |     |     |     |     |     |     |     |     | ◯ |     | ◯ | ◯ | ◯ |
| IN | IN-1.6 | └ 機能ID `f` と実行識別名 `r1`（`RunSpaceTestConfigs`） |     |     |     |     |     |     |     |     |     |     |     | ◯ |     |     |     |
| IN | IN-2 | **[マネージャ]** |     |     |     |     |     |     |     |     |     |     |     |     |     |     |     |
| IN | IN-2.1 | └ 開いている | ◯ | ◯ | ◯ | ◯ | ◯ |     |     | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-2.2 | └ `close()` の後 |     |     |     |     |     | ◯ | ◯ |     |     |     |     |     |     |     |     |
| IN | IN-3 | **[対象の領域]** |     |     |     |     |     |     |     |     |     |     |     |     |     |     |     |
| IN | IN-3.1 | └ 他の機能ID の機能ID領域 `FUNC_SFTP_A_ROOT`（`FUNC_INGEST → FUNC_SFTP_A_ROOT` の許可ルールあり。中にファイルあり） | ◯ |     |     |     |     |     |     |     |     |     |     |     |     |     |     |
| IN | IN-3.2 | └ 機能ID領域 `FUNC_INGEST`（C02 では中にファイルあり） |     | ◯ |     |     |     |     | ◯ |     |     |     |     |     |     |     |     |
| IN | IN-3.3 | └ 設定にない機能ID の `FunctionSpace`（`FUNC_UNKNOWN`） |     |     | ◯ |     |     |     |     |     |     |     |     |     |     |     |     |
| IN | IN-3.4 | └ 払い出した一時領域（中にファイルあり） |     |     |     | ◯ |     |     |     |     |     |     |     |     |     |     |     |
| IN | IN-3.5 | └ 払い出していない一時領域（`new TempSpace("not-issued")`） |     |     |     |     | ◯ |     |     |     |     |     |     |     |     |     |     |
| IN | IN-3.6 | └ null |     |     |     |     |     | ◯ |     | ◯ |     |     |     |     |     |     |     |
| IN | IN-3.7 | └ 使ってよくない共用領域 `s2`（中にファイルあり） |     |     |     |     |     |     |     |     | ◯ |     |     |     |     |     |     |
| IN | IN-3.8 | └ 設定にない共用領域（`new SharedSpace("s-unknown")`） |     |     |     |     |     |     |     |     |     | ◯ |     |     |     |     |     |
| IN | IN-3.9 | └ 他の機能ID の実行領域 `g/q1`（`f → g` の許可ルールあり。中にファイルあり） |     |     |     |     |     |     |     |     |     |     | ◯ |     |     |     |     |
| IN | IN-3.10 | └ 設定にない組の実行領域 `f/r9` |     |     |     |     |     |     |     |     |     |     |     |     | ◯ |     |     |
| IN | IN-3.11 | └ 実行領域 `f/r1`（中にファイルあり） |     |     |     |     |     |     |     |     |     |     |     |     |     | ◯ |     |
| IN | IN-3.12 | └ 実行領域 `f/r2`（中にファイルあり） |     |     |     |     |     |     |     |     |     |     |     | ◯ |     |     | ◯ |
| OU | OU-1 | **[拒否]** |     |     |     |     |     |     |     |     |     |     |     |     |     |     |     |
| OU | OU-1.1 | └ `SpaceAccessDeniedException` | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |     | ◯ | ◯ | ◯ | ◯ | ◯ |     |     |
| OU | OU-1.2 | └ `NullPointerException` |     |     |     |     |     |     |     | ◯ |     |     |     |     |     |     |     |
| OU | OU-1.3 | └ 文に「自領域ではないため退避できません」を含む | ◯ |     |     |     |     |     |     |     |     |     | ◯ |     |     |     |     |
| OU | OU-1.4 | └ 文に「一時領域は退避できません」を含む |     |     |     | ◯ |     |     |     |     |     |     |     |     |     |     |     |
| OU | OU-1.5 | └ 文に「共用領域 s2 の使用は許可されていません」を含む |     |     |     |     |     |     |     |     | ◯ |     |     |     |     |     |     |
| OU | OU-1.6 | └ 文に「自分の実行の領域ではない」を含む |     |     |     |     |     |     |     |     |     |     |     | ◯ |     |     |     |
| OU | OU-1.7 | └ 文に一時ディレクトリの実パス（実パスに解決したものを含む）を含まない | ◯ |     | ◯ | ◯ |     |     |     |     | ◯ | ◯ | ◯ | ◯ | ◯ |     |     |
| OU | OU-2 | **[領域の状態]** |     |     |     |     |     |     |     |     |     |     |     |     |     |     |     |
| OU | OU-2.1 | └ 対象の領域に `backup` が作られず、中身が置いたファイルだけのまま | ◯ | ◯ |     |     |     |     |     |     | ◯ |     | ◯ | ◯ |     |     |     |
| OU | OU-2.2 | └ 払い出した一時領域のファイルを読め、一覧が変わらない |     |     |     | ◯ |     |     |     |     |     |     |     |     |     |     |     |
| OU | OU-3 | **[成功]** |     |     |     |     |     |     |     |     |     |     |     |     |     |     |     |
| OU | OU-3.1 | └ 戻り値の退避先から、退避したファイルの内容を読める |     |     |     |     |     |     |     |     |     |     |     |     |     | ◯ | ◯ |
| OU | OU-3.2 | └ 元の実行領域からファイルが消える |     |     |     |     |     |     |     |     |     |     |     |     |     | ◯ | ◯ |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `otherFunctionSpaceIsDeniedEvenWithRule` — 他の機能ID の機能ID領域は、許可ルールがあっても拒否し、何も作らない
- C02: `unboundFunctionIdIsDenied` — 機能ID を束縛していなければ、機能ID領域を退避できない
- C03: `undefinedFunctionSpaceIsDenied` — 設定にない機能ID の領域は拒否する
- C04: `tempSpaceIsDeniedEvenIfIssued`（払い出した一時領域） — 払い出した一時領域も拒否し、その中身は変わらない
- C05: `tempSpaceIsDeniedEvenIfIssued`（払い出していない一時領域） — 払い出していない一時領域も拒否する
- C06: `closedManagerIsDeniedBeforeNullCheck`（null） — 閉じたマネージャでは、null の検査より先に拒否する
- C07: `closedManagerIsDeniedBeforeNullCheck`（`FUNC_INGEST`） — 閉じたマネージャでは、機能ID領域も拒否する
- C08: `nullIsRejected` — 閉じていなければ、null は `NullPointerException`
- C09: `unpermittedOrUndefinedSharedSpaceIsDenied`（`s2`） — 使ってよくない共用領域を、共用領域の拒否の文で拒否し、何も作らない
- C10: `unpermittedOrUndefinedSharedSpaceIsDenied`（`s-unknown`） — 設定にない共用領域を拒否する
- C11: `otherFunctionRunSpaceIsDeniedEvenWithRule` — 他の機能ID の実行領域は、許可ルールがあっても拒否し、何も作らない
- C12: `sameFunctionOtherRunOrUndefinedRunIsDenied`（`f/r2`） — 実行識別名 `r1` を束縛した処理から、同じ機能ID の別の実行の実行領域を、実行領域の拒否の文で拒否する
- C13: `sameFunctionOtherRunOrUndefinedRunIsDenied`（`f/r9`） — 設定にない組の実行領域を拒否する
- C14: `functionOnlyBindingCanBackUpAllRuns`（`f/r1`） — 機能ID だけを束縛した処理が `f/r1` を退避できる
- C15: `functionOnlyBindingCanBackUpAllRuns`（`f/r2`） — 同じ処理が `f/r2` も退避できる

## 3. 変換メモ・抜け漏れ/要確認事項

- 1 つのメソッドで独立した 2 つの対象を確かめるもの（C04・C05、C06・C07、C09・C10、C12・C13、C14・C15）は、対象ごとに列を分けています。C14・C15 の OU-3.2 は、2 つの退避の後にまとめて確かめています。
- C02 は、拒否の文の中身を確かめていません。C05・C06・C07 も、拒否の文を確かめていません（拒否されることだけを確かめています）。
- C10・C13 は、拒否の文に実パスがないことだけを確かめ、文そのものは確かめていません。C13 の文は、実行領域の拒否の文になります（仕様 5.10）。
- 判定がファイルシステムに触れる前に行われることは、拒否のときに `backup` が作られないこと（OU-2.1）で確かめています。C03・C10・C13 は対象のディレクトリがないので、OU-2.1 の列がありません。
- 使ってよい共用領域・自分の実行領域・サブパスが空文字の機能ID領域の退避の成功は【他クラス】`BackupStructureTest`（`sharedSpaceCanBeBackedUp`、`runSpaceCanBeBackedUp`、`functionSpaceAtBaseDirectoryCanBeBackedUp`）で扱います。
- 事例の API での 403・404 は【他クラス】`BackupApiIntegrationTest` で扱います。
- このクラスでは ◯ のない行はありません。
