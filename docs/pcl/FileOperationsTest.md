# マトリクス型 PCL：`FileOperationsTest`（ファイル操作）

対象：`src/test/java/cherry/filespace/FileOperationsTest.java`
仕様：`docs/specification.md` 3.5（`listFiles`・`newInputStream`・`newOutputStream`・`createDirectories`・`delete`）、6.2〜6.5、6.7、7.1・7.2・7.4・7.6

すべての列で、機能ID は設定にある値（ほとんどが `FUNC_INGEST`、C17 だけ `FUNC_SFTP_A_ROOT`）に束縛し、自分の機能ID領域を操作します。アクセス制御（他の領域への操作）は `AccessControlTest` の範囲なので、ここでは行を立てません。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。

- `FUNC_INGEST` の領域ルートは、基底ディレクトリ `app` の下のサブパス `functions/FUNC_INGEST` です。
- `FUNC_SFTP_A_ROOT` の領域ルートは、サブパスが空で、基底ディレクトリ `sftp-partner-a` 自体です。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 | C12 | C13 | C14 | C15 | C16 | C17 | C18 | C19 | C20 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[操作]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ `listFiles` | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |
| IN | IN-1.2 | └ `newInputStream` |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   | ◯ |   |   |
| IN | IN-1.3 | └ `newOutputStream` |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.4 | └ `createDirectories` |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |
| IN | IN-1.5 | └ `delete` |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ |   |   | ◯ |
| IN | IN-2 | **[操作の対象]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ 自分の機能ID領域（サブパスあり） | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   | ◯ | ◯ | ◯ |
| IN | IN-2.2 | └ 自分の機能ID領域（サブパスが空。基底ディレクトリ自体が領域ルート） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |
| IN | IN-2.3 | └ 自分が払い出した一時領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3 | **[対象の状態]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ 存在しない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1.1 | 　└ 親ディレクトリもない（途中のディレクトリがない） |   |   |   |   | ◯ |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1.2 | 　└ 親ディレクトリはある |   |   | ◯ |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |
| IN | IN-3.2 | └ 通常のファイル |   |   |   | ◯ |   | ◯ | ◯ |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |
| IN | IN-3.3 | └ ディレクトリ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.3.1 | 　└ 空 |   |   |   |   |   |   |   |   | ◯ |   | ◯ |   |   |   |   |   |   |   |   |   |
| IN | IN-3.3.2 | 　└ 配下にファイル・サブディレクトリがある |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |
| IN | IN-3.4 | └ 領域ルート | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |
| IN | IN-3.5 | └ 領域内を指すシンボリックリンク |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.5.1 | 　└ ファイルを指す |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |
| IN | IN-3.5.2 | 　└ ディレクトリを指す |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |
| IN | IN-3.6 | └ 通常のファイルでもディレクトリでもないもの（FIFO など） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4 | **[一覧するディレクトリの中身（`listFiles`）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1 | └ 中身のある通常のファイル | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.2 | └ 空の通常のファイル | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.3 | └ ディレクトリ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.4 | └ 領域内を指すシンボリックリンク |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.5 | └ 領域外を指すシンボリックリンク |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.6 | └ 予約接頭辞 `.filespace-tmp-` で始まる名前 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.7 | └ 通常のファイルでもディレクトリでもないもの（FIFO など） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.8 | └ `SpacePath` で表せない名前（バックスラッシュを含むなど） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5 | **[上書き指定（`newOutputStream`）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1 | └ `overwrite` = true |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.2 | └ `overwrite` = false |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1 | **[成功]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ 例外にならず、操作が完了する |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |
| OU | OU-1.2 | └ 書いた内容を読み出せる |   |   |   |   | ◯ |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.3 | └ 対象（途中のディレクトリを含む）ができる |   |   |   |   | ◯ |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.4 | └ 対象が消える（ディレクトリは配下ごと） |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |
| OU | OU-1.5 | └ リンク自体だけが消え、リンク先は残る |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| OU | OU-1.6 | └ 領域ルートは残る |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |
| OU | OU-1.7 | └ リンク先のファイルの内容を読める |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |
| OU | OU-2 | **[一覧の結果]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ 名前の昇順で並ぶ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.2 | └ ファイルは `FILE` と大きさ、ディレクトリは `DIRECTORY` と `0` | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.3 | └ シンボリックリンクを含めない |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.4 | └ 予約接頭辞で始まる名前・特殊ファイル・表せない名前を含めない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.5 | └ 返すリストは変更できない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.6 | └ リンク先のディレクトリの要素を返す |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |
| OU | OU-3 | **[拒否]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3.1 | └ `SpaceAccessDeniedException` になる |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ | ◯ |   |   |   |
| OU | OU-3.2 | └ 対象とその中身が残る |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |
| OU | OU-4 | **[入出力の失敗]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-4.1 | └ `SpaceIoException` になる |   |   | ◯ | ◯ |   | ◯ |   | ◯ |   |   |   | ◯ |   |   | ◯ |   |   |   |   |   |
| OU | OU-4.2 | └ 原因が `NoSuchFileException` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-4.3 | └ 原因が `NotDirectoryException` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-4.4 | └ 原因が `FileAlreadyExistsException` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-4.5 | └ 既存の内容が変わらない |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `listFilesReturnsSortedEntriesWithTypeAndSize` — 中身のあるファイル・空のファイル・ディレクトリを、名前の順に種別と大きさつきで返す
- C02: `listFilesExcludesSymbolicLinks` — 領域内・領域外を指すリンクは一覧に入らない
- C03: `listFilesOnMissingOrNonDirectoryFails`（存在しないディレクトリ） — `SpaceIoException` になる
- C04: `listFilesOnMissingOrNonDirectoryFails`（ファイルを指定） — `SpaceIoException` になる
- C05: `newOutputStreamCreatesParentsAndHonoursOverwrite`（`x/y/z.txt` への最初の書き込み） — 途中のディレクトリを作って書け、読み出せる
- C06: `newOutputStreamCreatesParentsAndHonoursOverwrite`（既にあるファイルへ `overwrite` = false） — `SpaceIoException` になり、内容は変わらない
- C07: `newOutputStreamCreatesParentsAndHonoursOverwrite`（既にあるファイルへ `overwrite` = true） — 内容が置き換わる
- C08: `newInputStreamOnMissingFileOrDirectoryFails`（存在しないファイル） — `SpaceIoException` になる
- C09: `newInputStreamOnMissingFileOrDirectoryFails`（ディレクトリ） — `SpaceAccessDeniedException` になる
- C10: `createDirectoriesCreatesIntermediateDirectories`（`a/b/c` の作成） — 途中のディレクトリを含めて作る
- C11: `createDirectoriesCreatesIntermediateDirectories`（同じ `a/b/c` をもう一度） — 既にあれば何もせず成功する
- C12: `createDirectoriesCreatesIntermediateDirectories`（通常のファイル `file` を指定） — `SpaceIoException` になる
- C13: `deleteRemovesFilesAndDirectoriesRecursively`（ファイル） — ファイルが消える
- C14: `deleteRemovesFilesAndDirectoriesRecursively`（ディレクトリ `tree`） — 配下ごと消え、領域ルートは残る
- C15: `deleteRemovesFilesAndDirectoriesRecursively`（存在しない対象） — `SpaceIoException` になる
- C16: `deleteOfSpaceRootIsDenied`（`FUNC_INGEST` のルート） — 領域ルートは消せない
- C17: `deleteOfSpaceRootIsDenied`（サブパスが空の `FUNC_SFTP_A_ROOT` のルート） — 基底ディレクトリ自体の領域ルートも消せず、中身も残る
- C18: `symbolicLinkInsideSpaceIsUsable`（ファイルを指すリンクの読み込み） — リンク先の内容を読める
- C19: `symbolicLinkInsideSpaceIsUsable`（ディレクトリを指すリンクの一覧） — リンク先のディレクトリを一覧できる
- C20: `symbolicLinkInsideSpaceIsUsable`（ディレクトリを指すリンクの削除） — リンクだけが消え、リンク先は残る

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [操作の対象]：C17 を除くすべての列が IN-2.1 です。IN-2.3（一時領域）には列がありません。
  - [対象の状態]：IN-3.6（FIFO など）には列がありません。IN-3.3（ディレクトリ）を `newOutputStream` に渡す組み合わせもありません。
  - [一覧するディレクトリの中身]：IN-4.6〜4.8 が空です。
  - [上書き指定]：IN-5.1（true）は既にあるファイルへの C07 だけで、存在しないファイルへの true はありません。
  - [一覧の結果]：OU-2.4・OU-2.5 が空です。
  - [入出力の失敗]：`SpaceIoException` の原因（OU-4.2〜4.4）は、どの列も確かめていません。
- 1 つの `@Test` に入っている独立した検証を、列に分けました。9 メソッドで 20 列です。C05〜C07 は同じファイルを使いますが、C06・C07 はそれぞれ「既にあるファイル」を前提とする独立した検証なので分けています。
- アサーションの弱い列：
  - C11 は、2 回目の `createDirectories` が例外にならないことだけを見ています（OU-1.1）。
  - C19 は、リンク先のディレクトリの一覧の件数（1 件）だけを見ていて、要素の名前・`path()` は確かめていません。
  - C14 の OU-1.6（領域ルートは残る）は、テストの最後にルートのディレクトリがあることを見ているだけです。
- このクラスでは ◯ が付かない行：
  - IN-2.3（一時領域）：書き（`newOutputStream`）と読み（`newInputStream`）は、`TempSpaceLifecycleTest.tempSpaceWorksWithoutFunctionId`（束縛なし）と `TempSpacePermissionTest.tempAndOwnFunctionNeedNoRule`（束縛あり）で確かめています。`listFiles`・`createDirectories`・`delete` を自分の一時領域に使う組み合わせは、どのテストクラスにも列がありません。
  - IN-3.6・IN-4.7（FIFO など）：`newInputStream`・`newOutputStream`（`overwrite` = true・false）に FIFO を渡す組み合わせは、`SpecialFileTest.fifoIsRejectedWithoutBlocking` で確かめています（POSIX で `mkfifo` が使える環境だけ）。`listFiles` が FIFO を一覧に含めないこと（IN-4.7）と、`delete` で FIFO を消せること（仕様 6.4）は、どのテストクラスにも列がありません。
  - IN-4.6・OU-2.4 のうち予約接頭辞の名前は `AtomicCopyTest`（`listFilesHidesReservedNames` など）で確かめています。IN-4.8（`SpacePath` で表せない名前）を一覧から除くことは、どのテストクラスにも列がありません。バックスラッシュを含む名前は、`SpacePathTest` などでパスの拒否として確かめているだけです。
  - OU-2.5（変更できないリスト）：どのテストクラスにも列がありません。
  - OU-4.2〜4.4（原因の種類）：基盤のテストで原因を確かめているのは、`readAllBytes` の `NoSuchFileException`（`BytesOperationsTest.readAllBytesOfMissingFileFails`）と `write` の `FileAlreadyExistsException`（`BytesOperationsTest.writeWithoutOverwriteFailsWhenFileExists`）だけです。`listFiles` の `NotDirectoryException` は、事例の `FileApiIntegrationTest.listingAFileIs400` が 400 になることで間接に確かめています。`listFiles`・`newInputStream`・`delete` の `NoSuchFileException` と、`newOutputStream` の `FileAlreadyExistsException` は、どのテストクラスにも列がありません。
- 仕様にあって、このクラスに列のない組み合わせ：
  - `newOutputStream` の対象がディレクトリ・領域ルート（`SpaceAccessDeniedException`、仕様 6.4・6.7）：ディレクトリは `SpecialFileTest.directoryIsRejectedForInputAndOutput` で確かめています（`overwrite` = true・false。ディレクトリが残ることも）。領域ルートは、どのテストクラスにも列がありません。
  - `newOutputStream` で `overwrite` = true、対象が存在しない
  - `createDirectories` に領域ルートを指定する（成功する、仕様 3.5）
  - `delete` の対象がファイルを指すシンボリックリンク、領域外を指すシンボリックリンク（リンク先は残る、仕様 6.3）
