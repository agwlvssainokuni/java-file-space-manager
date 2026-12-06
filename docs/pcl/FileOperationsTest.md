# マトリクス型 PCL：`FileOperationsTest`（ファイル操作）

対象：`src/test/java/cherry/filespace/FileOperationsTest.java`
仕様：`docs/specification.md` 3.5（`listFiles`・`newInputStream`・`newOutputStream`・`write`・`createDirectories`・`delete`・`copy`・`move`）、6.2〜6.5、6.7、7.1・7.2・7.4・7.6〜7.8

すべての列で、機能ID は設定にある値（ほとんどが `FUNC_INGEST`、C17・C22・C23 だけ `FUNC_SFTP_A_ROOT`）に束縛し、自分の機能ID領域を操作します。copy / move の列（C24〜C27）だけは、送信先に `FUNC_SFTP_A_ROOT` の領域ルートも使います（`FUNC_INGEST` → `FUNC_SFTP_A_ROOT` は `COPY`・`MOVE`）。アクセス制御（他の領域への操作）は `AccessControlTest` の範囲なので、許可されない組み合わせの行は立てません。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。

- `FUNC_INGEST` の領域ルートは、基底ディレクトリ `app` の下のサブパス `functions/FUNC_INGEST` です。
- `FUNC_SFTP_A_ROOT` の領域ルートは、サブパスが空で、基底ディレクトリ `sftp-partner-a` 自体です。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 | C12 | C13 | C14 | C15 | C16 | C17 | C18 | C19 | C20 | C21 | C22 | C23 | C24 | C25 | C26 | C27 | C28 | C29 | C30 | C31 | C32 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[操作]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ `listFiles` | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |
| IN | IN-1.2 | └ `newInputStream` |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |
| IN | IN-1.3 | └ `newOutputStream` |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   | ◯ |   |   |   |   |   |   |   |   |
| IN | IN-1.4 | └ `write` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   | ◯ |   |   |   |   |   |   |   |
| IN | IN-1.5 | └ `createDirectories` |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.6 | └ `delete` |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| IN | IN-1.7 | └ `copy` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   | ◯ |   |   |   |   |
| IN | IN-1.8 | └ `move` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   | ◯ |   |   |   |
| IN | IN-2 | **[操作の対象・送信先]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ 自分の機能ID領域（サブパスあり） | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   | ◯ | ◯ | ◯ | ◯ |   |   | ◯ | ◯ |   |   | ◯ | ◯ | ◯ |
| IN | IN-2.2 | └ 自分の機能ID領域（サブパスが空。基底ディレクトリ自体が領域ルート） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |
| IN | IN-2.3 | └ 他の機能ID領域（サブパスが空。F → X のルールで `COPY`・`MOVE` を許可。送信先だけ） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |
| IN | IN-2.4 | └ 自分が払い出した一時領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3 | **[対象・送信先の状態]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ 存在しない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1.1 | 　└ 親ディレクトリもない（途中のディレクトリがない） |   |   |   |   |   |   | ◯ |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1.2 | 　└ 親ディレクトリはある |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.2 | └ 通常のファイル |   |   |   | ◯ |   |   |   | ◯ | ◯ |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.3 | └ ディレクトリ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.3.1 | 　└ 空 |   |   |   |   |   |   |   |   |   |   | ◯ |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.3.2 | 　└ 配下にファイル・サブディレクトリがある |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.4 | └ 領域ルート | ◯ | ◯ |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |
| IN | IN-3.5 | └ 領域内を指すシンボリックリンク |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.5.1 | 　└ ファイルを指す |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |
| IN | IN-3.5.2 | 　└ ディレクトリを指す |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |
| IN | IN-3.6 | └ 通常のファイルでもディレクトリでもないもの（FIFO など） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4 | **[一覧するディレクトリの中身（`listFiles`）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1 | └ 中身のある通常のファイル | ◯ | ◯ |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.2 | └ 空の通常のファイル | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.3 | └ ディレクトリ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.4 | └ 領域内を指すシンボリックリンク |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.5 | └ 領域外を指すシンボリックリンク |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.6 | └ 予約接頭辞 `.filespace-tmp-` で始まる名前 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.7 | └ 通常のファイルでもディレクトリでもないもの（FIFO など） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.8 | └ `SpacePath` で表せない名前（バックスラッシュを含むなど） |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5 | **[上書き指定（`newOutputStream`・`write`）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1 | └ `overwrite` = true |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   | ◯ |   | ◯ |   | ◯ | ◯ |   |   |   |   |   |   |   |
| IN | IN-5.2 | └ `overwrite` = false |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   | ◯ |   |   |   |   |   |   |   |   |   |
| IN | IN-6 | **[送信元（copy / move）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.1 | └ 自分の機能ID領域の通常のファイル |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ |   |   |   |
| OU | OU-1 | **[成功]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ 例外にならず、操作が完了する |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.2 | └ 書いた内容を読み出せる |   |   |   |   |   |   | ◯ |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.3 | └ 対象（途中のディレクトリを含む）ができる |   |   |   |   |   |   | ◯ |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.4 | └ 対象が消える（ディレクトリは配下ごと） |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.5 | └ リンク自体だけが消え、リンク先は残る |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| OU | OU-1.6 | └ 領域ルートは残る |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.7 | └ リンク先のファイルの内容を読める |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |
| OU | OU-2 | **[一覧の結果]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ 名前の昇順で並ぶ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.2 | └ ファイルは `FILE` と大きさ、ディレクトリは `DIRECTORY` と `0` | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.3 | └ シンボリックリンクを含めない |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.4 | └ 予約接頭辞で始まる名前・特殊ファイル・表せない名前を含めない |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.5 | └ 返すリストは変更できない |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.6 | └ リンク先のディレクトリの要素を返す |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |
| OU | OU-3 | **[拒否]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3.1 | └ `SpaceAccessDeniedException` になる |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |
| OU | OU-4 | **[入出力の失敗]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-4.1 | └ `SpaceIoException` になる |   |   | ◯ | ◯ |   |   |   | ◯ |   | ◯ |   |   |   | ◯ |   |   | ◯ |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ |   |   |   |
| OU | OU-4.2 | └ 原因が `NoSuchFileException` |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-4.3 | └ 原因が `NotDirectoryException` |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-4.4 | └ 原因が `FileAlreadyExistsException` |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ |   |   |   |
| OU | OU-5 | **[拒否・失敗の後の状態]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-5.1 | └ 対象・送信先（領域ルートを含む）が残り、中にあるものも変わらない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |
| OU | OU-5.2 | └ 既存のファイルの内容が変わらない |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |
| OU | OU-5.3 | └ 一時名のもの（予約接頭辞の名前）が残らない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |
| OU | OU-5.4 | └ move の送信元のファイルが残る |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   | ◯ |   |   |   |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `listFilesReturnsSortedEntriesWithTypeAndSize` — 中身のあるファイル・空のファイル・ディレクトリを、名前の順に種別と大きさつきで返す
- C02: `listFilesExcludesSymbolicLinks` — 領域内・領域外を指すリンクは一覧に入らない
- C03: `listFilesOnMissingOrNonDirectoryFails`（存在しないディレクトリ） — `SpaceIoException`（原因 `NoSuchFileException`）になる。同じ例外（型と原因）を見るので 1 列
- C04: `listFilesOnMissingOrNonDirectoryFails`（ファイルを指定） — `SpaceIoException`（原因 `NotDirectoryException`）になる。同じ例外（型と原因）を見るので 1 列
- C05: `listFilesReturnsUnmodifiableList` — 返すリストに要素を足す・除くと `UnsupportedOperationException` になり、要素は変わらない。一連の流れとして 1 列（一覧 → 要素の追加・削除を試みる → 件数を見る）
- C06: `listFilesHidesNamesThatSpacePathCannotRepresent` — バックスラッシュを含む名前のファイル・ディレクトリを一覧に含めない（POSIX のときだけ）
- C07: `newOutputStreamCreatesParentsAndHonoursOverwrite`（`x/y/z.txt` への最初の書き込み） — 途中のディレクトリを作って書け、読み出せる。一連の流れとして 1 列（書き（途中のディレクトリを作る）→ 読み返し）
- C08: `newOutputStreamCreatesParentsAndHonoursOverwrite`（既にあるファイルへ `overwrite` = false） — `SpaceIoException`（原因 `FileAlreadyExistsException`）になり、内容は変わらない。一連の流れとして 1 列（`overwrite` = false で開く（失敗）→ 原因を見る → 読み返し）
- C09: `newOutputStreamCreatesParentsAndHonoursOverwrite`（既にあるファイルへ `overwrite` = true） — 内容が置き換わる。一連の流れとして 1 列（`overwrite` = true で書く → 読み返し）
- C10: `newInputStreamOnMissingFileOrDirectoryFails`（存在しないファイル） — `SpaceIoException` になる
- C11: `newInputStreamOnMissingFileOrDirectoryFails`（ディレクトリ） — `SpaceAccessDeniedException` になる
- C12: `createDirectoriesCreatesIntermediateDirectories`（`a/b/c` の作成） — 途中のディレクトリを含めて作る
- C13: `createDirectoriesCreatesIntermediateDirectories`（同じ `a/b/c` をもう一度） — 既にあれば何もせず成功する
- C14: `createDirectoriesCreatesIntermediateDirectories`（通常のファイル `file` を指定） — `SpaceIoException` になる
- C15: `deleteRemovesFilesAndDirectoriesRecursively`（ファイル） — ファイルが消える
- C16: `deleteRemovesFilesAndDirectoriesRecursively`（ディレクトリ `tree`） — 配下ごと消え、領域ルートは残る
- C17: `deleteRemovesFilesAndDirectoriesRecursively`（存在しない対象） — `SpaceIoException`（原因 `NoSuchFileException`）になる
- C18: `deleteOfSpaceRootIsDenied`（`FUNC_INGEST` のルート） — 領域ルートは消せない
- C19: `deleteOfSpaceRootIsDenied`（サブパスが空の `FUNC_SFTP_A_ROOT` のルート） — 基底ディレクトリ自体の領域ルートも消せず、中身も残る
- C20: `writingToSpaceRootIsDenied`（`FUNC_INGEST` のルートへ `newOutputStream`、`overwrite` = true） — 領域ルートには書けず、ルートと中身が残る
- C21: `writingToSpaceRootIsDenied`（`FUNC_INGEST` のルートへ `newOutputStream`、`overwrite` = false） — 同じく書けない
- C22: `writingToSpaceRootIsDenied`（`FUNC_INGEST` のルートへ `write`、`overwrite` = true） — `write` でも書けない
- C23: `writingToSpaceRootIsDenied`（`FUNC_INGEST` のルートへ `write`、`overwrite` = false） — 同じく書けない
- C24: `writingToSpaceRootIsDenied`（サブパスが空の `FUNC_SFTP_A_ROOT` のルートへ `newOutputStream`、`overwrite` = true） — 基底ディレクトリ自体の領域ルートにも書けない
- C25: `writingToSpaceRootIsDenied`（サブパスが空の `FUNC_SFTP_A_ROOT` のルートへ `write`、`overwrite` = true） — 同じく書けない
- C26: `transferToSpaceRootFails`（`FUNC_INGEST` のルートへ copy） — 既に存在するので `SpaceIoException` になる。同じ例外（型と原因）を見るので 1 列
- C27: `transferToSpaceRootFails`（`FUNC_INGEST` のルートへ move） — 同じく失敗し、送信元は残る。同じ例外（型と原因）を見るので 1 列
- C28: `transferToSpaceRootFails`（サブパスが空の `FUNC_SFTP_A_ROOT` のルートへ copy） — 他の領域のルートへも、`SpaceIoException` になる。同じ例外（型と原因）を見るので 1 列
- C29: `transferToSpaceRootFails`（サブパスが空の `FUNC_SFTP_A_ROOT` のルートへ move） — 同じく失敗し、ルートと中身が残る。同じ例外（型と原因）を見るので 1 列
- C30: `symbolicLinkInsideSpaceIsUsable`（ファイルを指すリンクの読み込み） — リンク先の内容を読める
- C31: `symbolicLinkInsideSpaceIsUsable`（ディレクトリを指すリンクの一覧） — リンク先のディレクトリを一覧できる
- C32: `symbolicLinkInsideSpaceIsUsable`（ディレクトリを指すリンクの削除） — リンクだけが消え、リンク先は残る

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [操作]：IN-1.4（`write`）は C22・C23・C25、IN-1.7（`copy`）は C26・C28、IN-1.8（`move`）は C27・C29 だけで、どれも領域ルートを対象・送信先にする列です。そのほかの組み合わせは、`BytesOperationsTest`・`CopyMoveTest` の範囲です。
  - [操作の対象・送信先]：IN-2.2 は C19・C24・C25、IN-2.3 は C28・C29 で、ほかの列はすべて IN-2.1 です。IN-2.4（一時領域）には列がありません。
  - [対象・送信先の状態]：IN-3.6（FIFO など）には列がありません。IN-3.3（ディレクトリ）を `newOutputStream`・`write` に渡す組み合わせもありません。
  - [一覧するディレクトリの中身]：IN-4.6・IN-4.7 が空です。IN-4.8 は C06 だけです。
  - [上書き指定]：IN-5.1（true）は、既にあるファイル（C09）と領域ルート（C20・C22・C24・C25）だけで、存在しないファイルへの true はありません。
  - [一覧の結果]：OU-2.4 は、表せない名前（C06）だけです。
  - [入出力の失敗]：`SpaceIoException` の原因は、`listFiles`（C03・C04）、`newOutputStream`（C08）、`delete`（C17）、copy / move（C26〜C29）で確かめています。`newInputStream`（C10）と `createDirectories`（C14）は、例外の型だけです。
- 1 つの `@Test` に入っている独立した検証を、列に分けました。13 メソッドで 32 列です。C07〜C09 は同じファイルを使いますが、C08・C09 はそれぞれ「既にあるファイル」を前提とする独立した検証なので分けています。1 列にまとめた判断は対応表に書いています。
- C06 は、バックスラッシュを含む名前を作れる POSIX の環境だけで走ります（`assumeTrue`）。
- C20〜C25 と C26〜C29 の後の状態（OU-5.x）は、テストの最後にまとめて確かめます。各列に ◯ を付けていますが、どの操作で崩れたかは区別できません。
- アサーションの弱い列：
  - C05 は、変更を試みた後に要素が 1 件のままであることを見ていて、要素の中身は確かめていません。
  - C13 は、2 回目の `createDirectories` が例外にならないことだけを見ています（OU-1.1）。
  - C31 は、リンク先のディレクトリの一覧の件数（1 件）だけを見ていて、要素の名前・`path()` は確かめていません。
  - C16 の OU-1.6（領域ルートは残る）は、テストの最後にルートのディレクトリがあることを見ているだけです。
  - C18 の OU-5.1 は、`FUNC_INGEST` のルートのディレクトリがあることだけを見ています。中身は確かめていません。
- このクラスでは ◯ が付かない行：
  - IN-2.4（自分が払い出した一時領域）：【他クラス】`TempSpacePermissionTest.ownTempSupportsEveryDirectOperationWithoutFunctionId` で確かめています（範囲：束縛なしで、`createDirectories`・`write`・`newOutputStream`・`listFiles`・`newInputStream`・`readAllBytes`・`delete` が成功すること）。束縛ありでの書き・読みは `TempSpacePermissionTest.tempAndOwnFunctionNeedNoRule`、束縛ありでの `write` と `readAllBytes` は `BytesOperationsTest.writeThenReadReturnsSameContent` です。
  - IN-3.6（通常のファイルでもディレクトリでもないもの）：【他クラス】`SpecialFileTest.fifoIsRejectedWithoutBlocking`・`SpecialFileTest.fifoIsRejectedByReadAllBytesAndWriteWithoutBlocking`（読み・書きの拒否）、`SpecialFileTest.copyOfDirectoryContainingFifoFails`・`SpecialFileTest.moveAcrossFileSystemsOfDirectoryContainingFifoFails`（配下に FIFO があるディレクトリの copy / move）、`SpecialFileTest.deleteRemovesFifo`（`delete` で消せる）で確かめています（範囲：FIFO だけ。POSIX で `mkfifo` が使える環境だけ）。
  - IN-4.6（予約接頭辞 `.filespace-tmp-` で始まる名前）：【他クラス】`AtomicCopyTest.listFilesHidesReservedNames` と `AtomicCopyTest.reservedNamesInOtherCaseAreHiddenAndDenied`（大文字を交えた名前）で確かめています。
  - IN-4.7（一覧するディレクトリの中の FIFO など）：【他クラス】`SpecialFileTest.listFilesHidesFifo` で確かめています（範囲：FIFO だけ。POSIX で `mkfifo` が使える環境だけ）。
- 仕様にあって、このクラスに列のない組み合わせ：
  - `newOutputStream` の対象がディレクトリ（`SpaceAccessDeniedException`、仕様 6.4）：`SpecialFileTest.directoryIsRejectedForInputAndOutput` で確かめています（`overwrite` = true・false。ディレクトリが残ることも）。
  - `newInputStream` の存在しない対象の原因 `NoSuchFileException`：基盤のテストで確かめているのは、`readAllBytes`（`BytesOperationsTest.readAllBytesOfMissingFileFails`）だけです。
  - `newOutputStream` で `overwrite` = true、対象が存在しない
  - `createDirectories` に領域ルートを指定する（成功する、仕様 3.5）
  - `delete` の対象がファイルを指すシンボリックリンク、領域外を指すシンボリックリンク（リンク先は残る、仕様 6.3）
