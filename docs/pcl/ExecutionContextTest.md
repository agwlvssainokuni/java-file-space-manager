# マトリクス型 PCL：`ExecutionContextTest`（実行コンテキストと領域ハンドル）

対象：`src/test/java/cherry/filespace/ExecutionContextTest.java`
仕様：`docs/specification.md` 2.5、3.3（`ExecutionContext`）、3.5（`currentSpace`・`space`）、5.1、5.3、5.6、5.7、10.2 の 12〜14・17

行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。テストの設定は `TestConfigs` の標準の構成（一時領域 `@temp` と、機能ID `FUNC_INGEST`・`FUNC_SFTP_A_ROOT`・`FUNC_SFTP_B_OUT`。共用領域はない）です。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 | C12 | C13 | C14 | C15 | C16 | C17 | C18 | C19 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[機能ID]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ 有効（設定にある機能ID に束縛） | ◯ | ◯ |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-1.2 | └ 無効（束縛なし） |   |   | ◯ |   | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.3 | └ 無効（設定にない値に束縛） |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2 | **[`space(id)` に渡す ID]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ 設定にある機能ID |   |   |   |   |   | ◯ |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |
| IN | IN-2.2 | └ 設定にない ID |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.3 | └ `@temp` |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.4 | └ 共用領域 ID |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.5 | └ null |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3 | **[操作の対象（直接操作・一覧）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ 自分の機能ID領域 |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |
| IN | IN-3.2 | └ 束縛していれば自分のものになる機能ID領域（束縛なしで操作） |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4 | **[送信元（copy / move）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1 | └ 自分が払い出した一時領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |
| IN | IN-5 | **[送信先（copy / move）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1 | └ 自分の機能ID領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |
| IN | IN-6 | **[操作]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.1 | └ `currentSpace()` | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |
| IN | IN-6.2 | └ `space(id)` |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ |   |   | ◯ |   |   |   |   |   |   |   |
| IN | IN-6.3 | └ `sharedSpace(id)` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.4 | └ `createTempSpace()` |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |
| IN | IN-6.5 | └ 読み（`newInputStream` / `readAllBytes`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |
| IN | IN-6.6 | └ 書き（`newOutputStream` / `write`） |   |   |   |   | ◯ |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |
| IN | IN-6.7 | └ `createDirectories` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |
| IN | IN-6.8 | └ `delete` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |
| IN | IN-6.9 | └ `listFiles` |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |
| IN | IN-6.10 | └ `copy` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |
| IN | IN-6.11 | └ `move` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| IN | IN-7 | **[インスタンスの状態]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.1 | └ 同じインスタンスで、直前に別の機能ID に束縛して呼んだ |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.2 | └ 閉じている（一時領域を払い出してから `close()`） |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| OU | OU-1 | **[成功]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ `currentSpace()` が、束縛した機能ID の `FunctionSpace` を返す | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.2 | └ `space(id)` が、その機能ID の `FunctionSpace` を返す |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2 | **[拒否]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ `SpaceAccessDeniedException` になる |   |   | ◯ | ◯ | ◯ |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| OU | OU-2.2 | └ 対象の領域に、新しいファイル・ディレクトリができない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.3 | └ 文が「閉じた FileSpaceManager は使えません」 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `currentSpaceUsesBoundFunctionId`（`FUNC_INGEST`） — 束縛した機能ID の領域が返る
- C02: `currentSpaceUsesBoundFunctionId`（続けて `FUNC_SFTP_A_ROOT`） — 同じインスタンスでも、呼び出しのたびに束縛を読み直す
- C03: `currentSpaceWithoutFunctionIdIsDenied` — 束縛なしでは拒否される
- C04: `currentSpaceWithUndefinedFunctionIdIsDenied` — 設定にない機能ID `FUNC_UNKNOWN` では拒否される
- C05: `ownFunctionSpaceIsNotOwnWithoutBinding` — 束縛なしでは、`FUNC_INGEST` の領域にも書けない
- C06: `spaceReturnsHandleForDefinedId` — 束縛なしでも、設定にある機能ID のハンドルを得られる
- C07: `spaceWithUndefinedIdIsDenied`（`FUNC_UNKNOWN`） — 設定にない ID は拒否される
- C08: `spaceWithUndefinedIdIsDenied`（`@temp`） — `@temp` は機能ID ではないので拒否される
- C09: `spaceWithUndefinedIdIsDenied`（null） — null は拒否される
- C10: `operationsAfterCloseAreDenied`（`createTempSpace()`） — 閉じた後は、自分の領域でも拒否される
- C11: `operationsAfterCloseAreDenied`（`currentSpace()`） — 閉じた後は、自分の領域でも拒否される
- C12: `operationsAfterCloseAreDenied`（`space(FUNC_INGEST)`） — 閉じた後は、自分の領域でも拒否される
- C13: `operationsAfterCloseAreDenied`（`listFiles`） — 閉じた後は、自分の領域でも拒否される
- C14: `operationsAfterCloseAreDenied`（`newOutputStream`） — 閉じた後は、自分の領域でも拒否される
- C15: `operationsAfterCloseAreDenied`（`newInputStream`） — 閉じた後は、自分の領域でも拒否される
- C16: `operationsAfterCloseAreDenied`（`createDirectories`） — 閉じた後は、自分の領域でも拒否される
- C17: `operationsAfterCloseAreDenied`（`delete`） — 閉じた後は、自分の領域でも拒否される
- C18: `operationsAfterCloseAreDenied`（`copy`（一時領域 → 自分の機能ID領域）） — 閉じた後は、自分の領域でも拒否される
- C19: `operationsAfterCloseAreDenied`（`move`（一時領域 → 自分の機能ID領域）） — 閉じた後は、自分の領域でも拒否される

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [機能ID]：IN-1.3（設定にない値）は `currentSpace()` の C04 だけです。設定にない値に束縛したときの `space(id)`、直接操作は確かめていません。
  - [`space(id)` に渡す ID]：IN-2.4（共用領域 ID）には列がありません。標準の構成に共用領域がないためです（下記）。C06〜C09 はどれも束縛なしです。束縛ありで `space(id)` を呼ぶのは閉じた後の C12（拒否）だけで、束縛ありのとき（仕様 3.5「束縛の有無と現在の機能ID は問わない」）にハンドルが返ることは確かめていません。
  - [操作の対象]：IN-3.2（束縛なしで操作する機能ID領域）は、書き（`newOutputStream`）の C05 だけです。束縛なしのときの読み・`createDirectories`・`delete`・`listFiles` は、このクラスでは確かめていません。
  - [操作]：IN-6.3（`sharedSpace(id)`）には列がありません（下記）。閉じた後の C10〜C19 は、読みが `newInputStream`、書きが `newOutputStream` だけで、`readAllBytes`・`write` は含みません。
- 1 つの `@Test` に入っている独立した assert を、列に分けました。7 メソッドで 19 列です。
- アサーションの弱い列：
  - C05 は、例外の型だけを確かめています。`FUNC_INGEST` の領域に `a.txt` ができていないことは確かめていません（OU-2.2 に ◯ がありません）。
  - C10〜C19（閉じた後）は、例外の型だけを確かめています。仕様 3.5 の文「閉じた FileSpaceManager は使えません」（OU-2.3）も、拒否が「ほかのどの検査よりも先」であること（仕様 5.7）も確かめていません。C18・C19 の送信元は、`close()` で消えた一時領域です。
- このクラスでは ◯ が付かない行：
  - IN-2.4（`space(id)` に共用領域 ID）：【他クラス】`SharedSpaceInitTest.rejectsUndefinedIdsAndCrossKindLookups` で確かめています（範囲：機能ID `a` に束縛した `space("s1")`。例外の型だけ）。
  - IN-6.3（`sharedSpace(id)`）：【他クラス】`SharedSpaceInitTest.sharedSpaceReturnsHandleRegardlessOfPermission`（ハンドルを返す）、`SharedSpaceInitTest.rejectsUndefinedIdsAndCrossKindLookups`（拒否）、`SharedSpaceAccessTest.closedManagerIsDenied`（閉じた後の拒否）で確かめています（範囲：開いているときと閉じた後の両方）。
  - OU-2.2（拒否の後に、対象の領域に新しいファイル・ディレクトリができない）：【未作成】束縛なしの書き込み（C05）と閉じた後の操作（C10〜C19）について、拒否の後に機能ID領域が変わらないことは、どのテストクラスにも列がありません。
  - OU-2.3（閉じたときの拒否の文「閉じた FileSpaceManager は使えません」）：【未作成】どのテストクラスにも、この文を確かめる列がありません。
- 仕様 3.3 の `ExecutionContext`（`FUNCTION_ID` が `ScopedValue` であること、コンストラクタが private であること）は、このクラスでは直接確かめていません。テストは `ScopedValue.where(ExecutionContext.FUNCTION_ID, ...)` で束縛して使っているだけです。
