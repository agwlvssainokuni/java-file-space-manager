# マトリクス型 PCL：`SpecialFileTest`（通常のファイルでない対象）

対象：`src/test/java/cherry/filespace/SpecialFileTest.java`
仕様：`docs/specification.md` 6.4、7.7、7.8、10.7

基盤が扱う対象は、通常のファイルとディレクトリだけです。このクラスは、読み書き（`newInputStream`・`readAllBytes`・`newOutputStream`・`write`）が通常のファイル以外（ディレクトリ・FIFO）を開かずに拒否すること、FIFO でもブロックしないこと、配下に FIFO があるディレクトリの copy / move が失敗して送信先に何も残さないこと、`listFiles` が FIFO を一覧に含めないこと、`delete` で FIFO を消せることを確かめます。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。テストの前提は次のとおりです。

- 機能ID `FUNC_INGEST` を束縛し、その機能ID領域を使います。copy / move の送信先は `FUNC_SFTP_A_ROOT` の領域です（`FUNC_INGEST` → `FUNC_SFTP_A_ROOT` は `COPY`・`MOVE`）。
- FIFO は `mkfifo` コマンドで作ります。POSIX でない環境、`mkfifo` が使えない環境では、FIFO を使うメソッドをスキップします（`assumeTrue`）。
- 「ブロックしない」は、`assertTimeoutPreemptively` で 5 秒以内に終わることとして確かめます。
- 別ファイルシステムへの move は、移動を別ファイルシステムとして扱う `AtomicMover`（`SpaceTestSupport.CROSS_FS`）で模します。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 | C12 | C13 | C14 | C15 | C16 | C17 | C18 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[機能ID]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ 有効（設定にある機能ID に束縛） | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-2 | **[操作の対象・送信元]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ 自分の機能ID領域 | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-3 | **[送信先（copy / move）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ 他の機能ID領域（F → X のルールで `COPY`・`MOVE` を許可） |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |
| IN | IN-4 | **[ファイルの種類]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1 | └ 通常のファイル |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1.1 | 　└ まだない（新規作成） | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1.2 | 　└ 既にある | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.2 | └ ディレクトリ |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.3 | └ FIFO |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   | ◯ | ◯ |
| IN | IN-4.4 | └ 領域内の FIFO を指す、領域内のシンボリックリンク |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ |   |   |   |   |
| IN | IN-4.5 | └ 配下に FIFO があるディレクトリ（ほかに通常のファイルもある） |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |
| IN | IN-4.6 | └ デバイスなど、そのほかの特殊ファイル |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5 | **[操作]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1 | └ 読み（`newInputStream` / `readAllBytes`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1.1 | 　└ `newInputStream` | ◯ | ◯ |   |   | ◯ |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |
| IN | IN-5.1.2 | 　└ `readAllBytes` |   |   |   |   |   | ◯ |   |   |   |   |   | ◯ |   |   |   |   |   |   |
| IN | IN-5.2 | └ 書き（`newOutputStream` / `write`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.2.1 | 　└ `newOutputStream`（`overwrite` = true） |   |   | ◯ |   |   |   | ◯ |   |   |   |   |   | ◯ |   |   |   |   |   |
| IN | IN-5.2.2 | 　└ `newOutputStream`（`overwrite` = false） | ◯ |   |   | ◯ |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.2.3 | 　└ `write`（`overwrite` = true） |   |   |   |   |   |   |   |   | ◯ |   |   |   |   | ◯ |   |   |   |   |
| IN | IN-5.2.4 | 　└ `write`（`overwrite` = false） |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |
| IN | IN-5.3 | └ `listFiles`（親ディレクトリの一覧） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |
| IN | IN-5.4 | └ `copy`（送信元の走査） |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |
| IN | IN-5.5 | └ 別ファイルシステムへの `move`（コピーに切り替えた走査） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |
| IN | IN-5.6 | └ `delete` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| IN | IN-6 | **[実行環境]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.1 | └ POSIX で `mkfifo` が使える（使えなければスキップ） |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-6.2 | └ 移動を、別ファイルシステムとして扱う `AtomicMover`（`CROSS_FS`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |
| OU | OU-1 | **[成功]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ 書いた内容を読み出せる | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.2 | └ `listFiles` の一覧に含まれない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |
| OU | OU-1.3 | └ `delete` で消える |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| OU | OU-2 | **[待ち]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ ブロックせず、5 秒以内に返る |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| OU | OU-3 | **[拒否・失敗]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3.1 | └ `SpaceAccessDeniedException` になる |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |
| OU | OU-3.2 | └ `SpaceIoException` になる |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |
| OU | OU-3.3 | └ 原因が `FileSystemException` |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |
| OU | OU-4 | **[対象・送信元の状態]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-4.1 | └ 対象（ディレクトリ・FIFO）が残る |   |   | ◯ | ◯ |   |   | ◯ | ◯ | ◯ | ◯ |   |   |   | ◯ | ◯ | ◯ |   |   |
| OU | OU-4.2 | └ FIFO を指すリンクが残る |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |
| OU | OU-4.3 | └ 送信元のディレクトリの、通常のファイルが残る |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |
| OU | OU-5 | **[書き込み先・送信先の状態]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-5.1 | └ 送信先に何もできない |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |
| OU | OU-5.2 | └ 一時名のもの（予約接頭辞の名前）が残らない |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   | ◯ | ◯ |   |   |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `regularFileIsStillReadableAndWritable`（書いてから読む一連） — 通常のファイルは引き続き読み書きできる。一連の流れとして 1 列（書き → 読み返し）
- C02: `directoryIsRejectedForInputAndOutput`（`newInputStream`） — ディレクトリは読めない
- C03: `directoryIsRejectedForInputAndOutput`（`newOutputStream`、上書き） — ディレクトリには書けず、ディレクトリが残る
- C04: `directoryIsRejectedForInputAndOutput`（`newOutputStream`、新規） — 同じく書けず、ディレクトリが残る
- C05: `fifoIsRejectedWithoutBlocking`（`newInputStream`） — FIFO はブロックせずに拒否する
- C06: `fifoIsRejectedByReadAllBytesAndWriteWithoutBlocking`（`readAllBytes`） — `readAllBytes` も FIFO をブロックせずに拒否する
- C07: `fifoIsRejectedWithoutBlocking`（`newOutputStream`、上書き） — 書き込みもブロックせずに拒否し、FIFO が残る
- C08: `fifoIsRejectedWithoutBlocking`（`newOutputStream`、新規） — 同じくブロックせずに拒否し、FIFO が残る
- C09: `fifoIsRejectedByReadAllBytesAndWriteWithoutBlocking`（`write`、上書き） — `write` もブロックせずに拒否し、FIFO が残り、一時名のものも残らない
- C10: `fifoIsRejectedByReadAllBytesAndWriteWithoutBlocking`（`write`、新規） — 同じくブロックせずに拒否し、FIFO が残り、一時名のものも残らない
- C11: `symbolicLinkToFifoInsideSpaceIsRejected`（`newInputStream`） — FIFO を指すリンクも読めない
- C12: `symbolicLinkToFifoIsRejectedByReadAllBytesAndWrite`（`readAllBytes`） — FIFO を指すリンクは `readAllBytes` でも読めない
- C13: `symbolicLinkToFifoInsideSpaceIsRejected`（`newOutputStream`、上書き） — FIFO を指すリンクにも書けない
- C14: `symbolicLinkToFifoIsRejectedByReadAllBytesAndWrite`（`write`、上書き） — FIFO を指すリンクには `write` でも書けず、FIFO とリンクが残る
- C15: `copyOfDirectoryContainingFifoFails` — 配下に FIFO があるディレクトリの copy は `SpaceIoException` になり、送信先には何も残らない。同じ例外（型と原因）を見るので 1 列
- C16: `moveAcrossFileSystemsOfDirectoryContainingFifoFails` — 別ファイルシステムへの move でも `SpaceIoException` になり、送信先には何も残らず、送信元は残る
- C17: `listFilesHidesFifo` — `listFiles` はブロックせずに返り、FIFO を一覧に含めない（通常のファイルだけを返す）
- C18: `deleteRemovesFifo` — `delete` はブロックせずに FIFO を消す

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [操作]：IN-5.3（`listFiles`）・IN-5.6（`delete`）は、FIFO そのもの（IN-4.3）の C17・C18 だけです。FIFO を指すリンクを一覧・削除する組み合わせは、列がありません。
  - [ファイルの種類]：ディレクトリ・FIFO・FIFO を指すリンク・配下に FIFO があるディレクトリは列があります。デバイスなど、そのほかの特殊ファイル（IN-4.6）はありません。
  - [操作] × [ファイルの種類]：ディレクトリ（IN-4.2）は `newInputStream`・`newOutputStream` だけです。ディレクトリへの `readAllBytes`・`write`（`overwrite` = true・false）は、`BytesOperationsTest.readAllBytesRejectsDirectory` と `BytesOperationsTest.writeRejectsOtherFunctionSpaceAndDirectory` で確かめています。FIFO を指すリンク（IN-4.4）への書きは、`overwrite` = true（C13・C14）だけです。
  - [送信先]：copy / move の送信先は、他の機能ID領域（IN-3.1）だけです。同じファイルシステムの中の move（名前の変更で済む場合）に、配下に FIFO があるディレクトリを渡す組み合わせは、列がありません。
- 1 つの `@Test` に入っている独立した検証を、列に分けました。10 メソッドで 18 列です。1 列にまとめた判断は対応表に書いています。
- `assertTimeoutPreemptively`（OU-2.1）は、1 つの `@Test` の中の複数の操作をまとめて 5 秒で囲んでいます。各列には ◯ を付けていますが、個々の操作の時間は区別できません。
- 「対象が残る」（OU-4.1）・「リンクが残る」（OU-4.2）・「一時名のものが残らない」（OU-5.2）は、テストの最後に 1 回だけ確かめます。読みの列には付けず、書きの列にだけ付けています。`symbolicLinkToFifoInsideSpaceIsRejected`（C11・C13）では、FIFO とリンクが残ることを確かめていません。
- 各メソッドの「FIFO が作られていること」の assert は、テストの前提の確認なので列にしていません。
- アサーションの弱い列：
  - C05〜C18：環境によってはスキップされます。スキップされた実行では、この 14 列は確かめていないことになります。
  - C16：`SpaceIoException` の型だけで、原因（OU-3.3）は確かめていません。
  - C01：通常のファイルの新規作成と読み込みだけで、既にある通常のファイルへの上書き（`overwrite` = true）は確かめていません。
- このクラスでは ◯ が付かない行：
  - IN-4.6（デバイスなど、そのほかの特殊ファイル）：【対象外】仕様 10.7 がテストで確かめると定めているのは、ディレクトリと FIFO だけです。デバイスファイルは、管理者の権限がないと作れません。
