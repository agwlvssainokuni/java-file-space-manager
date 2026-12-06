# マトリクス型 PCL：`SpecialFileTest`（通常のファイルでない対象）

対象：`src/test/java/cherry/filespace/SpecialFileTest.java`
仕様：`docs/specification.md` 6.4、10.7

基盤が扱う対象は、通常のファイルとディレクトリだけです。このクラスは、`newInputStream` / `newOutputStream` が通常のファイル以外（ディレクトリ・FIFO）を開かずに拒否すること、FIFO でもブロックしないことを確かめます。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。テストの前提は次のとおりです。

- 機能ID `FUNC_INGEST` を束縛し、その機能ID領域を使います。
- FIFO は `mkfifo` コマンドで作ります。POSIX でない環境、`mkfifo` が使えない環境では、FIFO の 2 メソッドをスキップします（`assumeTrue`）。
- 「ブロックしない」は、`assertTimeoutPreemptively` で 5 秒以内に終わることとして確かめます。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[機能ID]** |   |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ 有効（設定にある機能ID に束縛） | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-2 | **[操作の対象（直接操作・一覧）]** |   |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ 自分の機能ID領域 | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-3 | **[ファイルの種類]** |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ 通常のファイル |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1.1 | 　└ まだない（新規作成） | ◯ |   |   |   |   |   |   |   |   |
| IN | IN-3.1.2 | 　└ 既にある | ◯ |   |   |   |   |   |   |   |   |
| IN | IN-3.2 | └ ディレクトリ |   | ◯ | ◯ | ◯ |   |   |   |   |   |
| IN | IN-3.3 | └ FIFO |   |   |   |   | ◯ | ◯ | ◯ |   |   |
| IN | IN-3.4 | └ 領域内の FIFO を指す、領域内のシンボリックリンク |   |   |   |   |   |   |   | ◯ | ◯ |
| IN | IN-3.5 | └ デバイスなど、そのほかの特殊ファイル |   |   |   |   |   |   |   |   |   |
| IN | IN-4 | **[操作]** |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1 | └ 読み（`newInputStream` / `readAllBytes`） |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1.1 | 　└ `newInputStream` | ◯ | ◯ |   |   | ◯ |   |   | ◯ |   |
| IN | IN-4.1.2 | 　└ `readAllBytes` |   |   |   |   |   |   |   |   |   |
| IN | IN-4.2 | └ 書き（`newOutputStream` / `write`） |   |   |   |   |   |   |   |   |   |
| IN | IN-4.2.1 | 　└ `newOutputStream`（`overwrite` = true） |   |   | ◯ |   |   | ◯ |   |   | ◯ |
| IN | IN-4.2.2 | 　└ `newOutputStream`（`overwrite` = false） | ◯ |   |   | ◯ |   |   | ◯ |   |   |
| IN | IN-4.2.3 | 　└ `write` |   |   |   |   |   |   |   |   |   |
| IN | IN-4.3 | └ `listFiles`（親ディレクトリの一覧） |   |   |   |   |   |   |   |   |   |
| IN | IN-4.4 | └ `copy`（送信元の走査） |   |   |   |   |   |   |   |   |   |
| IN | IN-4.5 | └ `delete` |   |   |   |   |   |   |   |   |   |
| IN | IN-5 | **[実行環境]** |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1 | └ POSIX で `mkfifo` が使える（使えなければスキップ） |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ |
| OU | OU-1 | **[成功]** |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ 書いた内容を読み出せる | ◯ |   |   |   |   |   |   |   |   |
| OU | OU-1.2 | └ `listFiles` の一覧に含まれない |   |   |   |   |   |   |   |   |   |
| OU | OU-1.3 | └ `delete` で消える |   |   |   |   |   |   |   |   |   |
| OU | OU-2 | **[拒否]** |   |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ `SpaceAccessDeniedException` になる |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| OU | OU-2.2 | └ ブロックせず、5 秒以内に返る |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ |
| OU | OU-2.3 | └ `SpaceIoException`（原因 `FileSystemException`）になる |   |   |   |   |   |   |   |   |   |
| OU | OU-3 | **[対象の状態]** |   |   |   |   |   |   |   |   |   |
| OU | OU-3.1 | └ 対象（ディレクトリ・FIFO）が残る |   |   | ◯ | ◯ |   | ◯ | ◯ |   |   |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `regularFileIsStillReadableAndWritable`（書いてから読む一連） — 通常のファイルは引き続き読み書きできる
- C02: `directoryIsRejectedForInputAndOutput`（`newInputStream`） — ディレクトリは読めない
- C03: `directoryIsRejectedForInputAndOutput`（`newOutputStream`、上書き） — ディレクトリには書けず、ディレクトリが残る
- C04: `directoryIsRejectedForInputAndOutput`（`newOutputStream`、新規） — 同じく書けず、ディレクトリが残る
- C05: `fifoIsRejectedWithoutBlocking`（`newInputStream`） — FIFO はブロックせずに拒否する
- C06: `fifoIsRejectedWithoutBlocking`（`newOutputStream`、上書き） — 書き込みもブロックせずに拒否し、FIFO が残る
- C07: `fifoIsRejectedWithoutBlocking`（`newOutputStream`、新規） — 同じくブロックせずに拒否し、FIFO が残る
- C08: `symbolicLinkToFifoInsideSpaceIsRejected`（`newInputStream`） — FIFO を指すリンクも読めない
- C09: `symbolicLinkToFifoInsideSpaceIsRejected`（`newOutputStream`、上書き） — FIFO を指すリンクにも書けない

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [操作]：`newInputStream` と `newOutputStream` だけです。仕様 6.4 の表にある `readAllBytes`・`write`・`listFiles`・`copy`・`delete`（IN-4.1.2・IN-4.2.3・IN-4.3〜4.5）は、このクラスに列がありません。
  - [ファイルの種類]：ディレクトリ・FIFO・FIFO を指すリンクは列があります。デバイスなど、そのほかの特殊ファイル（IN-3.5）はありません。
  - [操作] × [ファイルの種類]：FIFO を指すリンク（IN-3.4）への `newOutputStream` は、`overwrite` = true（C09）だけです。
- 1 つの `@Test` に入っている独立した検証を、列に分けました。4 メソッドで 9 列です。C01 は、書いた結果を読む一連の流れなので、分けずに 1 列にしています。
- `assertTimeoutPreemptively`（OU-2.2）は、1 つの `@Test` の中の 3 つ（または 2 つ）の操作をまとめて 5 秒で囲んでいます。各列には ◯ を付けていますが、個々の操作の時間は区別できません。
- 「対象が残る」（OU-3.1）は、テストの最後に 1 回だけ確かめます。読みの列（C02・C05）には付けず、書きの列にだけ付けています。FIFO を指すリンクの列（C08・C09）では、FIFO とリンクが残ることを確かめていません。
- `fifoIsRejectedWithoutBlocking` の「FIFO が作られていること」の assert は、テストの前提の確認なので列にしていません。
- アサーションの弱い列：
  - C05〜C09：環境によってはスキップされます。スキップされた実行では、この 5 列は確かめていないことになります。
  - C01：通常のファイルの新規作成と読み込みだけで、既にある通常のファイルへの上書き（`overwrite` = true）は確かめていません。
- このクラスでは ◯ が付かない行：
  - IN-4.1.2（`readAllBytes`）：ディレクトリは `BytesOperationsTest.readAllBytesRejectsDirectory` で確かめています。FIFO と、FIFO を指すリンクは、どのテストクラスにも列がありません。
  - IN-4.2.3（`write`）：ディレクトリは `BytesOperationsTest.writeRejectsOtherFunctionSpaceAndDirectory` で確かめています（`overwrite` = true・false）。FIFO と、FIFO を指すリンクは、どのテストクラスにも列がありません。
  - IN-4.3・OU-1.2（`listFiles` が FIFO を含めない）、IN-4.4・OU-2.3（copy の走査で FIFO に当たると `SpaceIoException`）、IN-4.5・OU-1.3（FIFO の `delete`）：テストのソースを `mkfifo`・`FIFO`・`isOther` で探したかぎり、このクラスのほかに見当たりません。
  - IN-3.5（デバイスなど）
