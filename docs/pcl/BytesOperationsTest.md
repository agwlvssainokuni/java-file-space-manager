# マトリクス型 PCL：`BytesOperationsTest`（全部読む・全部書く）

対象：`src/test/java/cherry/filespace/BytesOperationsTest.java`
仕様：`docs/specification.md` 3.5（`readAllBytes`・`write`）、6.2、6.4、7.3、7.5、7.9

機能ID は `FUNC_INGEST` に束縛します。他の機能ID領域として使う `FUNC_SFTP_A_ROOT` は、`FUNC_INGEST` との間に両方向の `COPY`・`MOVE` のルールがあり、一覧はできる領域です。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。

上限（`Integer.MAX_VALUE - 8` バイト）を超える大きさのファイルは実際には作らず、内部のメソッドに小さな上限を渡して確かめています（`readAllBytesUpTo(file, limit)`・`readUpTo(stream, limit)`）。これを IN-1.3 として分けています。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 | C12 | C13 | C14 | C15 | C16 | C17 | C18 | C19 | C20 | C21 | C22 | C23 | C24 | C25 | C26 | C27 | C28 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[操作]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ `readAllBytes` | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.2 | └ `write` |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-1.3 | └ 上限を指定した読み込み（内部の `readAllBytesUpTo`・`readUpTo`） |   |   |   |   |   |   | ◯ | ◯ |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2 | **[操作の対象]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ 自分の機能ID領域 | ◯ | ◯ |   | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   | ◯ |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   | ◯ | ◯ |   | ◯ | ◯ | ◯ |
| IN | IN-2.2 | └ 自分が払い出した一時領域 |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.3 | └ 他の機能ID領域（ルールあり） |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   | ◯ |   |   |   |
| IN | IN-3 | **[対象の状態]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ 存在しない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1.1 | 　└ 親ディレクトリもない |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1.2 | 　└ 親ディレクトリはある |   |   |   |   |   | ◯ |   |   |   |   |   |   |   | ◯ |   | ◯ | ◯ | ◯ | ◯ |   |   | ◯ |   |   | ◯ | ◯ |   | ◯ |
| IN | IN-3.2 | └ 通常のファイル |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.2.1 | 　└ 中身あり | ◯ |   | ◯ |   |   |   | ◯ | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |
| IN | IN-3.2.2 | 　└ 空 |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.3 | └ ディレクトリ |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |
| IN | IN-3.4 | └ 領域ルート |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.5 | └ 領域内のファイルを指すシンボリックリンク |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |
| IN | IN-3.6 | └ 領域外を指すシンボリックリンク |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.7 | └ 通常のファイルでもディレクトリでもないもの（FIFO など） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4 | **[内容（ファイルの中身・`data`）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1 | └ 0〜255 のすべてのバイト値 | ◯ |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.2 | └ 長さ 0 |   | ◯ |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.3 | └ `data` が null |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |
| IN | IN-4.4 | └ 短いテキスト |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   | ◯ | ◯ |
| IN | IN-5 | **[上書き指定]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1 | └ `overwrite` = true |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ |   |   | ◯ | ◯ | ◯ |
| IN | IN-5.2 | └ `overwrite` = false |   |   |   |   |   |   |   |   |   |   |   | ◯ |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   | ◯ | ◯ |   |   |   |
| IN | IN-6 | **[ファイルの大きさと上限]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.1 | └ 読む前に上限を超えている |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.2 | └ 上限ちょうど |   |   |   |   |   |   |   | ◯ |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.3 | └ 読む途中で上限を超える（大きさを見た後に伸びる） |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.4 | └ 上限の値そのもの（`MAX_READ_BYTES`） |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7 | **[確定の条件（`write`）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.1 | └ アトミックな移動ができない（`AtomicMoveNotSupportedException`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |
| IN | IN-7.2 | └ ハードリンクを使えない（`overwrite` = false の確定） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.2.1 | 　└ ハードリンクに対応していない（`UnsupportedOperationException`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   | ◯ |   |   |   |   |   |   |   |   |   |
| IN | IN-7.2.2 | 　└ ファイルシステムがハードリンクを拒否する（`FileSystemException`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.3 | └ 確定の直前に、別の主体が対象を作る（`overwrite` = false） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |
| OU | OU-1 | **[成功]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ 書いた内容と同じバイト列を読み出せる | ◯ |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.2 | └ 長さ 0 の配列が返る |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.3 | └ 空のファイルができる |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.4 | └ 親ディレクトリが作られる |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.5 | └ 既存の内容が置き換わる |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |
| OU | OU-1.6 | └ リンク自体は残り、リンク先のファイルが置き換わる |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |
| OU | OU-1.7 | └ 上限ちょうどの大きさは読める |   |   |   |   |   |   |   | ◯ |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.8 | └ 上限が `Integer.MAX_VALUE - 8` バイトである |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2 | **[拒否]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ `SpaceAccessDeniedException` になる |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |
| OU | OU-2.2 | └ 新しいファイルができない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   | ◯ |   |   |
| OU | OU-2.3 | └ 既存のディレクトリが残る |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |
| OU | OU-2.4 | └ `NullPointerException` になる（権限の検査より先） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |
| OU | OU-3 | **[入出力の失敗]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3.1 | └ `SpaceIoException` になる |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   | ◯ |   |   | ◯ | ◯ |   |   |   |   |   |   |   | ◯ | ◯ |
| OU | OU-3.2 | └ 原因が `NoSuchFileException` |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3.3 | └ 原因が `FileAlreadyExistsException` |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |
| OU | OU-3.4 | └ 原因が `AtomicMoveNotSupportedException` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |
| OU | OU-3.5 | └ 原因が理由を書いた `IOException` |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3.6 | └ 既存の内容が変わらない |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |
| OU | OU-3.7 | └ 別の主体が作ったファイルが変わらない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |
| OU | OU-3.8 | └ 新しいファイルができない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| OU | OU-3.9 | └ 読む途中で上限を超えると、打ち切って `IOException` になる |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-4 | **[一時名]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-4.1 | └ 予約接頭辞 `.filespace-tmp-` で始まるものが残らない |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   | ◯ | ◯ |   |   | ◯ | ◯ |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `readAllBytesReturnsBinaryContent` — すべてのバイト値を含む内容がそのまま返る
- C02: `readAllBytesOfEmptyFileReturnsEmptyArray` — 空のファイルは長さ 0 の配列になる
- C03: `readAllBytesRejectsOtherFunctionSpace` — 一覧できる他の機能ID領域でも読めない
- C04: `readAllBytesRejectsSymlinkToOutside` — 領域外を指すリンクは読めない（リンクを作れない環境では飛ばす）
- C05: `readAllBytesRejectsDirectory` — ディレクトリは読まない
- C06: `readAllBytesOfMissingFileFails` — 存在しないファイルは `SpaceIoException`（原因 `NoSuchFileException`）。同じ例外（型と原因）を見るので 1 列
- C07: `readAllBytesRejectsContentOverLimit`（10 バイトのファイルを上限 9 で読む） — 読まずに `SpaceIoException`（原因 `IOException`）。同じ例外（型と原因）を見るので 1 列
- C08: `readAllBytesRejectsContentOverLimit`（10 バイトのファイルを上限 10 で読む） — 上限ちょうどは読める
- C09: `readAllBytesRejectsContentOverLimit`（`MAX_READ_BYTES` の値） — 上限が `Integer.MAX_VALUE - 8` である
- C10: `readAllBytesRejectsContentOverLimit`（11 バイトのストリームを上限 10 で読む） — 途中で打ち切って `IOException`
- C11: `readAllBytesRejectsContentOverLimit`（10 バイトのストリームを上限 10 で読む） — 10 バイト読める
- C12: `writeThenReadReturnsSameContent`（機能ID領域の `new/dir/data.bin`、`overwrite` = false） — 同じ内容を読め、親ディレクトリができ、一時名が残らない。一連の流れとして 1 列（書き → 読み返し）
- C13: `writeThenReadReturnsSameContent`（一時領域の `t/data.bin`、`overwrite` = true） — 一時領域でも同じ内容を読め、一時名が残らない。一連の流れとして 1 列（一時領域の払い出し → 書き → 読み返し）
- C14: `writeEmptyArrayCreatesEmptyFile` — 長さ 0 の配列で空のファイルができる
- C15: `writeWithoutOverwriteFailsWhenFileExists` — `SpaceIoException`（原因 `FileAlreadyExistsException`）になり、既存の内容が残る。同じ例外（型と原因）を見るので 1 列
- C16: `writeWithoutOverwriteFallsBackWhenHardLinkUnavailable`（`UnsupportedOperationException`） — 存在確認とアトミックな移動に切り替えて書け、一時名が残らない
- C17: `writeWithoutOverwriteFallsBackWhenHardLinkUnavailable`（`FileSystemException`） — 同じく切り替えて書け、一時名が残らない
- C18: `writeWithoutOverwriteKeepsIntrudersFile`（ハードリンクを使える） — 確定の直前に別の主体が作ると `SpaceIoException`（原因 `FileAlreadyExistsException`）になり、そのファイルは変わらない。同じ例外（型と原因）を見るので 1 列
- C19: `writeWithoutOverwriteKeepsIntrudersFile`（ハードリンクに対応していない） — 切り替えた後の直前確認でも同じく失敗し、そのファイルは変わらない。同じ例外（型と原因）を見るので 1 列
- C20: `writeWithOverwriteReplacesContent` — 既存の内容が置き換わる
- C21: `writeWithOverwriteThroughSymlinkReplacesTarget` — リンク先が置き換わり、リンクは残る（リンクを作れない環境では飛ばす）
- C22: `writeRejectsOtherFunctionSpaceAndDirectory`（他の機能ID領域） — 書けず、ファイルもできない
- C23: `writeRejectsOtherFunctionSpaceAndDirectory`（ディレクトリ、`overwrite` = true） — 書かず、ディレクトリが残る
- C24: `writeRejectsOtherFunctionSpaceAndDirectory`（ディレクトリ、`overwrite` = false） — 書かず、ディレクトリが残る
- C25: `writeChecksNullDataBeforePermission`（他の機能ID領域へ null） — 権限より先に `NullPointerException`
- C26: `writeChecksNullDataBeforePermission`（自分の機能ID領域へ null） — `NullPointerException` になり、ファイルはできない
- C27: `writeFailsWhenAtomicReplaceUnsupported`（既にある `a.txt`） — `SpaceIoException`（原因 `AtomicMoveNotSupportedException`）になり、既存の内容が残る。同じ例外（型と原因）を見るので 1 列
- C28: `writeFailsWhenAtomicReplaceUnsupported`（存在しない `b.txt`） — `SpaceIoException` になり、ファイルはできない

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [操作の対象]：IN-2.2（一時領域）は `write` の C13 だけで、`readAllBytes` は一時領域で確かめていません（C13 の中で読み返していますが、独立した列にはしていません）。
  - [対象の状態]：IN-3.4（領域ルート）・IN-3.7（FIFO など）に列がありません。IN-3.5（領域内のリンク）は `write` の C21 だけで、`readAllBytes` にはありません。
  - [内容]：IN-4.1（すべてのバイト値）・IN-4.2（長さ 0）は、読み・書きともにあります。
  - [確定の条件]：IN-7.3（直前に別の主体が作る）は、ハードリンクを使える場合（C18）と対応していない場合（C19）だけで、ファイルシステムが拒否する場合（IN-7.2.2）との組み合わせはありません。
- 1 つの `@Test` に入っている独立した検証を、列に分けました。17 メソッドで 28 列です。1 列にまとめた判断は対応表に書いています。
- C04・C21 は、シンボリックリンクを作れない環境では `assumeTrue` で飛ばします（OS による `@DisabledOnOs` ではありません）。
- C07〜C11 は、公開 API ではなく内部のメソッドで上限を確かめています。C10・C11 は、領域のファイルではなくメモリ上のストリームを読むので、[操作の対象]・[対象の状態] に ◯ がありません。C10 で確かめているのは内部の `IOException` までで、仕様 7.3 の「読む途中で上限を超えたら `SpaceIoException`」への変換は確かめていません。
- C16〜C19 は、差し替えの `LinkCreator` でハードリンクの作成の失敗と、別の主体による作成を模擬します。
- アサーションの弱い列：
  - C13 は、一時領域で親ディレクトリ `t` ができたことを直接は見ていません（読み返せることで間接に分かるだけです）。
  - C16・C17 は、切り替えたことを書けた結果で見ていて、ハードリンクを試みた後に移動の方法を使ったこと（回数など）は観測していません。OU-4.1 の `reservedEntries` は、2 列を合わせて 1 回見ています。C18・C19 の OU-4.1 も同じです。
  - C22 では、`write` の確定に使う一時名が他の機能ID領域に残っていないことは見ていません（`reservedEntries` は `FUNC_INGEST` の側だけです）。
  - C25 は、他の機能ID領域に `a.txt` ができていないことを見ていません。
- このクラスでは ◯ が付かない行：
  - IN-3.4（領域ルートへの `write` は `SpaceAccessDeniedException`、仕様 6.7）：【他クラス】`FileOperationsTest.writingToSpaceRootIsDenied` で確かめています（範囲：`write`・`newOutputStream` を、サブパスのある領域のルートには `overwrite` = true・false、サブパスが空の領域のルートには true だけ。ルートと中身が変わらず、一時名のものが残らないことも）。
  - IN-3.4（領域ルートへの `readAllBytes`）：【未作成】どのテストクラスにも列がありません。
  - IN-3.7（FIFO など）：【他クラス】`SpecialFileTest.fifoIsRejectedByReadAllBytesAndWriteWithoutBlocking` で確かめています（範囲：`readAllBytes`・`write`（`overwrite` = true・false）に FIFO を渡す組み合わせ。ブロックしないこと、FIFO が残り一時名のものが残らないことも）。FIFO を指す領域内のリンクは `SpecialFileTest.symbolicLinkToFifoIsRejectedByReadAllBytesAndWrite` です（`write` は `overwrite` = true だけ）。どちらも、POSIX で `mkfifo` が使える環境だけです。
