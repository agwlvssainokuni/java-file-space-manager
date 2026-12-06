# マトリクス型 PCL：`TempSpaceLifecycleTest`（一時領域の払い出しと削除）

対象：`src/test/java/cherry/filespace/TempSpaceLifecycleTest.java`
仕様：`docs/specification.md` 2.2、3.5（`createTempSpace`）、5.6、5.7、7.10、10.9 の 4・5

行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。テストの設定は `TestConfigs` の標準の構成（一時領域 `@temp` は `app/temp`）です。`createTempSpaceWithoutTempDefinitionIsDenied` だけは、`@temp` を定義しない構成を使います。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[機能ID]** |   |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ 有効（設定にある機能ID に束縛） |   |   |   |   |   |   |   |   |   |
| IN | IN-1.2 | └ 無効（束縛なし） | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-1.3 | └ 無効（設定にない値に束縛） |   |   |   |   |   |   |   |   |   |
| IN | IN-2 | **[設定]** |   |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ 一時領域 `@temp` を定義している | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |
| IN | IN-2.2 | └ 一時領域 `@temp` を定義していない |   |   |   |   |   |   |   |   | ◯ |
| IN | IN-3 | **[操作]** |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ `createTempSpace()` | ◯ |   |   |   | ◯ |   |   | ◯ | ◯ |
| IN | IN-3.2 | └ 一時領域への書き（`newOutputStream`） |   |   |   |   | ◯ |   |   |   |   |
| IN | IN-3.3 | └ 一時領域の読み（`newInputStream`） |   |   |   |   | ◯ |   |   |   |   |
| IN | IN-3.4 | └ `close()` |   | ◯ | ◯ |   |   | ◯ |   |   |   |
| IN | IN-3.5 | └ `close()`（2 回目） |   |   |   | ◯ |   |   | ◯ |   |   |
| IN | IN-4 | **[インスタンスの状態]** |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1 | └ 一時領域を 1 つ払い出し済み |   |   | ◯ | ◯ |   |   |   |   |   |
| IN | IN-4.2 | └ 一時領域を 2 つ払い出し済み（中にファイルがある） |   | ◯ |   |   |   | ◯ |   |   |   |
| IN | IN-4.3 | └ 自分の機能ID領域にもファイルを書いた |   | ◯ |   |   |   |   |   |   |   |
| IN | IN-4.4 | └ 一時領域の中に、領域外を指すシンボリックリンクがある |   |   |   |   |   |   |   |   |   |
| IN | IN-4.4.1 | 　└ 直下に、領域外のファイルを指すリンク |   |   | ◯ |   |   |   |   |   |   |
| IN | IN-4.4.2 | 　└ 直下に、領域外のディレクトリを指すリンク |   |   | ◯ |   |   |   |   |   |   |
| IN | IN-4.4.3 | 　└ 配下のディレクトリの中に、領域外のディレクトリを指すリンク |   |   | ◯ |   |   |   |   |   |   |
| IN | IN-4.5 | └ 閉じている（`close()` 済み） |   |   |   | ◯ |   |   | ◯ | ◯ |   |
| IN | IN-5 | **[削除の失敗]** |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1 | └ 一時領域の 1 つが削除できない（配下のディレクトリが書き込み不可） |   |   |   |   |   | ◯ | ◯ | ◯ |   |
| IN | IN-5.2 | └ 2 つ以上の一時領域が削除できない |   |   |   |   |   |   |   |   |   |
| OU | OU-1 | **[成功]** |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ 例外にならず、操作が完了する |   |   |   | ◯ |   |   | ◯ |   |   |
| OU | OU-1.2 | └ 書いた内容を読み出せる |   |   |   |   | ◯ |   |   |   |   |
| OU | OU-1.3 | └ 払い出すたびに、別の ID の一時領域のディレクトリが `@temp` の置き場にできる | ◯ |   |   |   |   |   |   |   |   |
| OU | OU-2 | **[`close()` の結果]** |   |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ 払い出したすべての一時領域が、配下ごと消える |   | ◯ | ◯ |   |   |   |   |   |   |
| OU | OU-2.2 | └ `@temp` の置き場（ルート）は残る |   | ◯ |   |   |   |   |   |   |   |
| OU | OU-2.3 | └ 機能ID領域のファイルは残る |   | ◯ |   |   |   |   |   |   |   |
| OU | OU-2.4 | └ 中のリンクはたどらずに消し、リンク先（領域外）のファイル・ディレクトリは中身ごと残る |   |   | ◯ |   |   |   |   |   |   |
| OU | OU-2.5 | └ 削除に失敗した一時領域の中身は残る |   |   |   |   |   | ◯ |   |   |   |
| OU | OU-2.6 | └ 1 つの削除に失敗しても、残りの一時領域を削除する |   |   |   |   |   | ◯ |   |   |   |
| OU | OU-2.7 | └ `SpaceIoException`（原因は `IOException`）になる |   |   |   |   |   | ◯ |   |   |   |
| OU | OU-2.8 | └ 文に失敗の件数が出て、2 件目以降の失敗が suppressed に入る |   |   |   |   |   |   |   |   |   |
| OU | OU-3 | **[拒否]** |   |   |   |   |   |   |   |   |   |
| OU | OU-3.1 | └ `SpaceAccessDeniedException` になる |   |   |   |   |   |   |   | ◯ | ◯ |
| OU | OU-3.2 | └ 文が「閉じた FileSpaceManager は使えません」 |   |   |   |   |   |   |   |   |   |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `createsMultipleTempSpacesAndCloseDeletesAll`（2 回の払い出し） — 払い出すたびに別の ID の一時領域ができる。同じ 2 回の払い出しの結果（ID とディレクトリ）を見るので 1 列
- C02: `createsMultipleTempSpacesAndCloseDeletesAll`（`close()`） — `close()` で一時領域はすべて消え、置き場と機能ID領域のファイルは残る。一連の流れとして 1 列（2 つの一時領域と機能ID領域に書く → `close()` → 一時領域が消え、置き場と機能ID領域のファイルが残ることを確かめる）
- C03: `closeDeletesLinksInsideTempWithoutFollowing` — 一時領域の中に領域外を指すリンクがあっても、`close()` はリンクをたどらずに一時領域ごと消し、リンク先は残る。一連の流れとして 1 列（一時領域に書く → 中にリンクを置く → `close()` → 一時領域が消え、リンク先が残ることを確かめる）
- C04: `closeTwiceIsNoOp` — 2 回目の `close()` は何もしない
- C05: `tempSpaceWorksWithoutFunctionId` — 束縛なしでも、一時領域を払い出して読み書きできる。一連の流れとして 1 列（払い出し → 書き → 読み）
- C06: `closeContinuesAfterFailureAndThrowsAtEnd`（失敗する `close()`） — 1 つの削除に失敗しても残りを削除し、最後に `SpaceIoException` になる。一連の流れとして 1 列（2 つの一時領域に書く → 片方を書き込み不可にする → `close()` → 例外と原因、消えた一時領域、残った中身を確かめる）
- C07: `closeContinuesAfterFailureAndThrowsAtEnd`（失敗の後の 2 回目の `close()`） — 失敗した後でも、2 回目の `close()` は何もしない
- C08: `closeContinuesAfterFailureAndThrowsAtEnd`（失敗の後の `createTempSpace()`） — 失敗して閉じた後は払い出せない
- C09: `createTempSpaceWithoutTempDefinitionIsDenied` — `@temp` を定義しない構成では払い出せない

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [機能ID]：すべての列が IN-1.2（束縛なし）で `createTempSpace()`・`close()` を呼んでいます。C01・C02 では一時領域への書き込みだけを `FUNC_INGEST` に束縛して行っていますが、その内容は確かめていません。IN-1.1（束縛ありで払い出す）・IN-1.3（設定にない値に束縛して払い出す）には列がありません（下記）。
  - [インスタンスの状態]：一時領域の中のリンク（IN-4.4）は C03 だけです。リンクは、テストが基盤を通さずに直接作っています。
  - [削除の失敗]：IN-5.2（2 つ以上の削除に失敗）と OU-2.8（失敗の件数の文と suppressed）は空です（下記）。
  - [拒否]：OU-3.2（閉じたときの拒否の文）は空です（下記）。
- 1 つの `@Test` に入っている独立した検証を、列に分けました。6 メソッドで 9 列です。C01 と C02、C06〜C08 は同じインスタンスを順に使う流れですが、確かめる操作が違うので分けています。1 列にまとめた判断は対応表に書いています。
- C06〜C08 は、POSIX の権限が使えない環境と root 権限の環境では、`assumeTrue` でスキップされます。
- アサーションの弱い列：
  - C04 は、例外が出ないことしか確かめていません。
  - C05 は、`newOutputStream` と `newInputStream` だけです。`readAllBytes`・`write`・`createDirectories`・`delete`・`listFiles` を束縛なしで一時領域に使うこと（仕様 5.6）は、`TempSpacePermissionTest.ownTempSupportsEveryDirectOperationWithoutFunctionId` で確かめています。
  - C09 は、例外の型だけを確かめています。
- このクラスでは ◯ が付かない行：
  - IN-1.1（束縛ありで払い出す）：【他クラス】`BatchPropagationTest.batchJobsOnPlatformThreadsOperateOnlyOnTheirOwnFunctionSpace` と `WebPropagationTest.concurrentRequestsOperateOnlyOnTheirOwnFunctionSpace` で確かめています（範囲：束縛ありで 1 回の処理ごとに 2 つ払い出し、ID がすべて違うことと、`close()` の後に一時領域が 1 つも残らないこと）。払い出した一時領域で書き込みと転送ができることは、`TempSpacePermissionTest.tempAndOwnFunctionNeedNoRule` などでも確かめています。
  - IN-1.3（設定にない値に束縛して払い出す）：【他クラス】`SharedSpaceTransferTest.unknownFunctionIdIsDenied` で確かめています（範囲：設定にない機能ID `zzz` で払い出せること。払い出した一時領域は、拒否される copy の送信先に使うだけ）。
  - IN-1.3（設定にない値に束縛して払い出す）：【未作成】払い出した一時領域の ID・ディレクトリと、`close()` での削除は、どのテストクラスにも列がありません。
  - IN-5.2（2 つ以上の削除に失敗）・OU-2.8（失敗の件数の文と suppressed）：【未作成】どのテストクラスにも列がありません。
  - OU-3.2（閉じたときの拒否の文「閉じた FileSpaceManager は使えません」）：【未作成】どのテストクラスにも、この文を確かめる列がありません。
- 仕様 7.10 のうち、このクラスに列のないもの：
  - 削除に失敗した一時領域を、以後は追跡しないこと（失敗の後の 2 回目の `close()` が何もしないことは C07 で確かめています）
- 仕様 3.5 の「ディレクトリを作れなければ `SpaceIoException`」（`createTempSpace()`）には列がありません。
