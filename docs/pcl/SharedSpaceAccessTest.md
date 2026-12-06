# マトリクス型 PCL：`SharedSpaceAccessTest`（共用領域の直接操作）

対象：`src/test/java/cherry/filespace/SharedSpaceAccessTest.java`
仕様：`docs/specification.md` 2.2、5.1〜5.3、5.6〜5.8、6.6、6.7、7.10、10.2 の 5〜11・17

「使ってよい／使ってよくない」は、現在の機能ID から見た区別です。機能ID が無効（束縛なし・設定にない値）なら、どの共用領域も「使ってよくない」側として読みます（仕様 5.1・5.6）。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。テストの設定（`SharedSpaceTestConfigs`）は次のとおりです。

- 機能ID：`a`・`b`（基底ディレクトリ `app`）、`c`（基底ディレクトリ `partner`）
- 共用領域：`s1`（`app/shared/s1`。`a`・`b` に許可）、`s2`（`partner/shared/s2`。`a` に許可）
- 許可ルール：`a` → `c`：`COPY`・`MOVE`
- 各テストの前に、`s1` に `keep.txt` と `dir/inner.txt` を基盤を通さずに置く

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 | C12 | C13 | C14 | C15 | C16 | C17 | C18 | C19 | C20 | C21 | C22 | C23 | C24 | C25 | C26 | C27 | C28 | C29 | C30 | C31 | C32 | C33 | C34 | C35 | C36 | C37 | C38 | C39 | C40 | C41 | C42 | C43 | C44 | C45 | C46 | C47 | C48 | C49 | C50 | C51 | C52 | C53 | C54 | C55 | C56 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[機能ID]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ 有効（設定にある機能ID に束縛） | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-1.2 | └ 無効（束縛なし） |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.3 | └ 無効（設定にない値に束縛） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2 | **[操作の対象]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ 使ってよい共用領域 | ◯ | ◯ | ◯ |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |
| IN | IN-2.2 | └ 使ってよくない共用領域（設定にある） |   |   |   | ◯ | ◯ |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| IN | IN-2.3 | └ 設定にない ID の `SharedSpace` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3 | **[ハンドル]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ `new SharedSpace(id)` で作ったもの | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-3.2 | └ `sharedSpace(id)` で得たもの |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4 | **[対象のパス]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1 | └ 領域の中のファイル・ディレクトリ | ◯ | ◯ | ◯ |   | ◯ | ◯ |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   | ◯ |   |   |   |   | ◯ |
| IN | IN-4.2 | └ 領域ルート |   | ◯ |   | ◯ |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |
| IN | IN-4.3 | └ 検証を経ない `SpacePath`（`..` を含む） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ |   |
| IN | IN-5 | **[操作]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1 | └ 読み |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1.1 | 　└ `newInputStream` |   | ◯ |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1.2 | 　└ `readAllBytes` | ◯ |   |   |   | ◯ | ◯ |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.2 | └ 書き |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.2.1 | 　└ `newOutputStream` |   | ◯ |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |
| IN | IN-5.2.2 | 　└ `write` | ◯ |   | ◯ |   |   | ◯ |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   | ◯ |   |   |   | ◯ |   |   |   | ◯ | ◯ |
| IN | IN-5.3 | └ `createDirectories` |   | ◯ |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |
| IN | IN-5.4 | └ `delete` | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   | ◯ | ◯ |   | ◯ |   |   |   |   |
| IN | IN-5.5 | └ `listFiles` |   | ◯ |   | ◯ |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |
| IN | IN-5.6 | └ `sharedSpace(id)` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.7 | └ `close()` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |
| IN | IN-6 | **[転送ルール（一覧のとき）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.1 | └ 現在の機能ID と、その共用領域を使ってよい機能ID の間にルールがある |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.2 | └ 現在の機能ID と、その共用領域を使ってよい機能ID の間にルールがない |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7 | **[ファイルの置き主]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.1 | └ 自分の処理が置いたもの | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.2 | └ 使ってよい別の機能ID の処理が置いたもの | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-8 | **[インスタンスの状態]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-8.1 | └ 閉じている（`close()` 済み） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |
| OU | OU-1 | **[成功]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ 例外にならず、操作が完了する |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.2 | └ 書いた内容を読み出せる | ◯ | ◯ |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.3 | └ 上書き（`overwrite` が true）した内容を読み出せる | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.4 | └ `delete` で対象が消える | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.5 | └ `listFiles` が共用領域の要素を名前の順に返す |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.6 | └ `close()` の後も、共用領域のルートと中身が残る |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |
| OU | OU-2 | **[拒否]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ `SpaceAccessDeniedException` になる |   |   |   | ◯ | ◯ |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   | ◯ |
| OU | OU-2.2 | └ `InvalidSpacePathException` になる |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ |   |
| OU | OU-2.3 | └ 共用領域の既存のファイルが変わらない |   |   |   |   |   |   |   |   |   |   | ◯ |   | ◯ |   |   |   |   | ◯ |   | ◯ |   |   |   |   | ◯ |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   | ◯ |   |
| OU | OU-2.4 | └ 共用領域・領域外に、新しいファイル・ディレクトリができない |   |   |   |   |   |   |   |   |   | ◯ |   | ◯ |   |   |   |   | ◯ |   | ◯ |   |   |   |   | ◯ |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |
| OU | OU-2.5 | └ 設定にない共用領域のディレクトリが作られない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.6 | └ 領域ルートが残る |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |
| OU | OU-2.7 | └ 文が「共用領域 <ID> の使用は許可されていません（機能ID: <束縛された値>）」 |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| OU | OU-2.8 | └ 文が「機能ID が束縛されていないため、共用領域 <ID> は使えません」 |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.9 | └ 拒否の文に、設定の中身（使ってよい機能ID）や実パスが出ない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| OU | OU-2.10 | └ 文が「閉じた FileSpaceManager は使えません」 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `membersShareFilesAndCanOverwriteAndDeleteEachOthers`（`a`・`b` の読み・上書き・削除の一連） — 使ってよい機能ID どうしは、互いのファイルを読み、上書きし、削除できる。一連の流れとして 1 列（`a` が書く → `b` が読み、上書きし、別のファイルを書く → `a` が読み、`b` のファイルを削除する → 消えたことと上書きした内容を確かめる）
- C02: `memberCanUseStreamsDirectoriesAndList`（`b` のディレクトリ作成・ストリーム・一覧・削除の一連） — 使ってよい機能ID は、ストリームでの読み書き・ディレクトリ作成・一覧・削除ができる。一連の流れとして 1 列（`createDirectories` → `newOutputStream` で書く → `newInputStream` で読む → `listFiles` → `delete` → 消えたことを確かめる）
- C03: `permissionIsPerSharedSpace`（`a` が `s2` に `write`） — `a` は `s2` に書ける
- C04: `permissionIsPerSharedSpace`（`b` が `s2` を `listFiles`） — `s1` を使ってよい `b` でも、`s2` は一覧できない
- C05: `permissionIsPerSharedSpace`（`b` が `s2` を `readAllBytes`） — `b` は `s2` のファイルを読めない
- C06: `handcraftedHandleWorksForMember` — 手作りのハンドルでも、使ってよい機能ID なら読み書きできる。一連の流れとして 1 列（手作りのハンドルで読む → 書く → 書いた内容を基盤を通さずに読み返す）
- C07: `nonMemberIsDeniedEverything`（`listFiles`（ルート）） — 使ってよくない `c` は拒否され、文に機能ID が出る。同じ例外の型と文を見るので 1 列
- C08: `nonMemberIsDeniedEverything`（`newInputStream`） — 使ってよくない `c` は拒否され、文に機能ID が出る。同じ例外の型と文を見るので 1 列
- C09: `nonMemberIsDeniedEverything`（`readAllBytes`） — 使ってよくない `c` は拒否され、文に機能ID が出る。同じ例外の型と文を見るので 1 列
- C10: `nonMemberIsDeniedEverything`（`newOutputStream`（`new.txt`）） — 使ってよくない `c` は拒否され、文に機能ID が出る。一連の流れとして 1 列（`newOutputStream` → 拒否と文 → `new.txt` ができていないことを確かめる）
- C11: `nonMemberIsDeniedEverything`（`write`（`keep.txt` に上書き）） — 使ってよくない `c` は拒否され、文に機能ID が出る。一連の流れとして 1 列（`write` → 拒否と文 → `keep.txt` が変わらないことを確かめる）
- C12: `nonMemberIsDeniedEverything`（`createDirectories`（`newdir`）） — 使ってよくない `c` は拒否され、文に機能ID が出る。一連の流れとして 1 列（`createDirectories` → 拒否と文 → `newdir` ができていないことを確かめる）
- C13: `nonMemberIsDeniedEverything`（`delete`（`keep.txt`）） — 使ってよくない `c` は拒否され、文に機能ID が出る。一連の流れとして 1 列（`delete` → 拒否と文 → `keep.txt` が残ることを確かめる）
- C14: `unboundIsDeniedEverything`（`listFiles`（ルート）） — 束縛なしでは拒否され、束縛なしの文になる。同じ例外の型と文を見るので 1 列
- C15: `unboundIsDeniedEverything`（`newInputStream`） — 束縛なしでは拒否され、束縛なしの文になる。同じ例外の型と文を見るので 1 列
- C16: `unboundIsDeniedEverything`（`readAllBytes`） — 束縛なしでは拒否され、束縛なしの文になる。同じ例外の型と文を見るので 1 列
- C17: `unboundIsDeniedEverything`（`newOutputStream`（`new.txt`）） — 束縛なしでは拒否され、束縛なしの文になる。一連の流れとして 1 列（`newOutputStream` → 拒否と文 → `new.txt` ができていないことを確かめる）
- C18: `unboundIsDeniedEverything`（`write`（`keep.txt` に上書き）） — 束縛なしでは拒否され、束縛なしの文になる。一連の流れとして 1 列（`write` → 拒否と文 → `keep.txt` が変わらないことを確かめる）
- C19: `unboundIsDeniedEverything`（`createDirectories`（`newdir`）） — 束縛なしでは拒否され、束縛なしの文になる。一連の流れとして 1 列（`createDirectories` → 拒否と文 → `newdir` ができていないことを確かめる）
- C20: `unboundIsDeniedEverything`（`delete`（`keep.txt`）） — 束縛なしでは拒否され、束縛なしの文になる。一連の流れとして 1 列（`delete` → 拒否と文 → `keep.txt` が残ることを確かめる）
- C21: `unknownFunctionIdIsDeniedEverything`（`listFiles`（ルート）） — 設定にない機能ID `zzz` は、使ってよくない機能ID と同じ文で拒否される。同じ例外の型と文を見るので 1 列
- C22: `unknownFunctionIdIsDeniedEverything`（`newInputStream`） — 設定にない機能ID `zzz` は、使ってよくない機能ID と同じ文で拒否される。同じ例外の型と文を見るので 1 列
- C23: `unknownFunctionIdIsDeniedEverything`（`readAllBytes`） — 設定にない機能ID `zzz` は、使ってよくない機能ID と同じ文で拒否される。同じ例外の型と文を見るので 1 列
- C24: `unknownFunctionIdIsDeniedEverything`（`newOutputStream`（`new.txt`）） — 設定にない機能ID `zzz` は、使ってよくない機能ID と同じ文で拒否される。一連の流れとして 1 列（`newOutputStream` → 拒否と文 → `new.txt` ができていないことを確かめる）
- C25: `unknownFunctionIdIsDeniedEverything`（`write`（`keep.txt` に上書き）） — 設定にない機能ID `zzz` は、使ってよくない機能ID と同じ文で拒否される。一連の流れとして 1 列（`write` → 拒否と文 → `keep.txt` が変わらないことを確かめる）
- C26: `unknownFunctionIdIsDeniedEverything`（`createDirectories`（`newdir`）） — 設定にない機能ID `zzz` は、使ってよくない機能ID と同じ文で拒否される。一連の流れとして 1 列（`createDirectories` → 拒否と文 → `newdir` ができていないことを確かめる）
- C27: `unknownFunctionIdIsDeniedEverything`（`delete`（`keep.txt`）） — 設定にない機能ID `zzz` は、使ってよくない機能ID と同じ文で拒否される。一連の流れとして 1 列（`delete` → 拒否と文 → `keep.txt` が残ることを確かめる）
- C28: `handcraftedUndefinedSharedSpaceIsDenied`（`a` で `listFiles`（ルート）） — 設定にない ID の `SharedSpace` は、`a` でも 5.8 の文で拒否され、ディレクトリもできない。一連の流れとして 1 列（`listFiles` → 拒否と文 → `app/shared/nope` ができていないことを確かめる）
- C29: `handcraftedUndefinedSharedSpaceIsDenied`（`a` で `newInputStream`） — 設定にない ID の `SharedSpace` は、`a` でも 5.8 の文で拒否され、ディレクトリもできない。一連の流れとして 1 列（`newInputStream` → 拒否と文 → `app/shared/nope` ができていないことを確かめる）
- C30: `handcraftedUndefinedSharedSpaceIsDenied`（`a` で `readAllBytes`） — 設定にない ID の `SharedSpace` は、`a` でも 5.8 の文で拒否され、ディレクトリもできない。一連の流れとして 1 列（`readAllBytes` → 拒否と文 → `app/shared/nope` ができていないことを確かめる）
- C31: `handcraftedUndefinedSharedSpaceIsDenied`（`a` で `newOutputStream`（`new.txt`）） — 設定にない ID の `SharedSpace` は、`a` でも 5.8 の文で拒否され、ディレクトリもできない。一連の流れとして 1 列（`newOutputStream` → 拒否と文 → `app/shared/nope` ができていないことを確かめる）
- C32: `handcraftedUndefinedSharedSpaceIsDenied`（`a` で `write`（`keep.txt` に上書き）） — 設定にない ID の `SharedSpace` は、`a` でも 5.8 の文で拒否され、ディレクトリもできない。一連の流れとして 1 列（`write` → 拒否と文 → `app/shared/nope` ができていないことを確かめる）
- C33: `handcraftedUndefinedSharedSpaceIsDenied`（`a` で `createDirectories`（`newdir`）） — 設定にない ID の `SharedSpace` は、`a` でも 5.8 の文で拒否され、ディレクトリもできない。一連の流れとして 1 列（`createDirectories` → 拒否と文 → `app/shared/nope` ができていないことを確かめる）
- C34: `handcraftedUndefinedSharedSpaceIsDenied`（`a` で `delete`（`keep.txt`）） — 設定にない ID の `SharedSpace` は、`a` でも 5.8 の文で拒否され、ディレクトリもできない。一連の流れとして 1 列（`delete` → 拒否と文 → `app/shared/nope` ができていないことを確かめる）
- C35: `handcraftedUndefinedSharedSpaceIsDenied`（束縛なしで `listFiles`（ルート）） — 設定にない ID の `SharedSpace` は、束縛なしでは束縛なしの文で拒否され、ディレクトリもできない。一連の流れとして 1 列（`listFiles` → 拒否と文 → `app/shared/nope` ができていないことを確かめる）
- C36: `handcraftedUndefinedSharedSpaceIsDenied`（束縛なしで `newInputStream`） — 設定にない ID の `SharedSpace` は、束縛なしでは束縛なしの文で拒否され、ディレクトリもできない。一連の流れとして 1 列（`newInputStream` → 拒否と文 → `app/shared/nope` ができていないことを確かめる）
- C37: `handcraftedUndefinedSharedSpaceIsDenied`（束縛なしで `readAllBytes`） — 設定にない ID の `SharedSpace` は、束縛なしでは束縛なしの文で拒否され、ディレクトリもできない。一連の流れとして 1 列（`readAllBytes` → 拒否と文 → `app/shared/nope` ができていないことを確かめる）
- C38: `handcraftedUndefinedSharedSpaceIsDenied`（束縛なしで `newOutputStream`（`new.txt`）） — 設定にない ID の `SharedSpace` は、束縛なしでは束縛なしの文で拒否され、ディレクトリもできない。一連の流れとして 1 列（`newOutputStream` → 拒否と文 → `app/shared/nope` ができていないことを確かめる）
- C39: `handcraftedUndefinedSharedSpaceIsDenied`（束縛なしで `write`（`keep.txt` に上書き）） — 設定にない ID の `SharedSpace` は、束縛なしでは束縛なしの文で拒否され、ディレクトリもできない。一連の流れとして 1 列（`write` → 拒否と文 → `app/shared/nope` ができていないことを確かめる）
- C40: `handcraftedUndefinedSharedSpaceIsDenied`（束縛なしで `createDirectories`（`newdir`）） — 設定にない ID の `SharedSpace` は、束縛なしでは束縛なしの文で拒否され、ディレクトリもできない。一連の流れとして 1 列（`createDirectories` → 拒否と文 → `app/shared/nope` ができていないことを確かめる）
- C41: `handcraftedUndefinedSharedSpaceIsDenied`（束縛なしで `delete`（`keep.txt`）） — 設定にない ID の `SharedSpace` は、束縛なしでは束縛なしの文で拒否され、ディレクトリもできない。一連の流れとして 1 列（`delete` → 拒否と文 → `app/shared/nope` ができていないことを確かめる）
- C42: `closedManagerIsDenied`（`sharedSpace("s1")`） — 閉じた後はハンドルも得られない
- C43: `closedManagerIsDenied`（`listFiles`（ルート）） — 閉じた後は、使ってよい共用領域でも拒否される
- C44: `closedManagerIsDenied`（`newInputStream`） — 閉じた後は、使ってよい共用領域でも拒否される
- C45: `closedManagerIsDenied`（`readAllBytes`） — 閉じた後は、使ってよい共用領域でも拒否される
- C46: `closedManagerIsDenied`（`newOutputStream`（`new.txt`）） — 閉じた後は、使ってよい共用領域でも拒否される
- C47: `closedManagerIsDenied`（`write`（`keep.txt` に上書き）） — 閉じた後は、使ってよい共用領域でも拒否される
- C48: `closedManagerIsDenied`（`createDirectories`（`newdir`）） — 閉じた後は、使ってよい共用領域でも拒否される
- C49: `closedManagerIsDenied`（`delete`（`keep.txt`）） — 閉じた後は、使ってよい共用領域でも拒否される
- C50: `rootCannotBeDeletedAndContentsSurviveClose`（ルートの `delete`） — 共用領域のルートは削除できない。一連の流れとして 1 列（ルートの `delete` → 拒否 → `close()` の後にルートが残ることを確かめる）
- C51: `rootCannotBeDeletedAndContentsSurviveClose`（書いてから `close()`） — `close()` の後も共用領域のルートと中身が残る。一連の流れとして 1 列（`write` → `close()` → ルートと中身が残ることを確かめる）
- C52: `forgedPathIsRejected`（`dir/..` の `delete`） — 偽造したパスでは削除されず、`dir/inner.txt` が残る。一連の流れとして 1 列（`delete` → `InvalidSpacePathException` → `dir/inner.txt` が残ることを確かめる）
- C53: `forgedPathIsRejected`（`../escaped.txt` の `newOutputStream`） — 領域の外にファイルができない。一連の流れとして 1 列（`newOutputStream` → `InvalidSpacePathException` → 領域の外に `escaped.txt` ができていないことを確かめる）
- C54: `forgedPathIsRejected`（`..` の `listFiles`） — 偽造したパスでは一覧できない
- C55: `forgedPathIsRejected`（`a/../keep.txt` の `write`） — 偽造したパスでは書けず、`keep.txt` は変わらない。一連の流れとして 1 列（`write` → `InvalidSpacePathException` → `keep.txt` が変わらないことを確かめる）
- C56: `denialMessageHasNoMemberListOrRealPath` — `b` が `s2` に書くと拒否され、文に使ってよい機能ID（`a`）も実パスも出ない。同じ例外の型と文を見るので 1 列

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [機能ID]：IN-1.2（束縛なし）は拒否の列（C14〜C20、C35〜C41）だけ、IN-1.3（設定にない値）は拒否の列（C21〜C27）だけです。束縛なし・設定にない値のときの拒否は、7 つの直接操作すべてで確かめています。束縛なしは、設定にある共用領域（`s1`）と設定にない ID（`nope`）の両方で確かめています。
  - [ハンドル]：すべての列が IN-3.1（`new SharedSpace(id)` で作ったもの）です。テストのフィールド `s1`・`s2` も `new SharedSpace(...)` なので、C06（`handcraftedHandleWorksForMember`）はほかの許可の列と条件が変わりません。IN-3.2（`sharedSpace(id)` で得たハンドルでの操作）には列がありません（下記）。仕様では両者は等しい record なので、実害は小さいです。
  - [操作]：IN-5.6（`sharedSpace(id)`）は閉じた後の C42 だけです。開いているときの `sharedSpace(id)` は、このクラスでは確かめていません。`SharedSpaceInitTest.sharedSpaceReturnsHandleRegardlessOfPermission`（ハンドルを返す）と `rejectsUndefinedIdsAndCrossKindLookups`（拒否）で確かめています。
  - [転送ルール]：IN-6.1 は C07（`c` の一覧。ルール `a` → `c` があっても拒否）だけ、IN-6.2 は C04 だけです。
  - [ファイルの置き主]：IN-7.2（別の機能ID が置いたもの）は C01 だけです。
- `allOperations` の 7 つの操作は、ループの中の独立した assert なので、操作ごとに列を分けました（`assertAllDenied` の C07〜C13、C14〜C20、C21〜C27、設定にない ID の C28〜C34、C35〜C41、閉じた後の C43〜C49）。`keep.txt` が変わらないこと・`new.txt` と `newdir` ができないことは、ループの後でまとめて確かめています。OU-2.3・OU-2.4 は、その確認に関係する操作（`newOutputStream`・`write`・`createDirectories`・`delete`）の列にだけ ◯ を付けました。C28〜C41 の OU-2.5（`app/shared/nope` ができない）も、2 つのループの後でまとめて確かめているので、14 列すべてに付けました。
- 13 メソッドで 56 列です。1 列にまとめた判断は対応表に書いています。
- アサーションの弱い列：
  - C03（`a` が `s2` に書く）は、例外が出ないことしか確かめていません。書いた内容を読み出していません。
  - C02 の `createDirectories("made/deep")` は、一覧に `made` が出ることでしか確かめていません。`delete("dir")` は、配下ごと消えたことを `dir` がないことで確かめています。
  - C42〜C49（閉じた後）は、例外の型だけを確かめています。仕様 3.5 の文「閉じた FileSpaceManager は使えません」（OU-2.10）は確かめていません。共用領域の中身が変わらないことも確かめていません。
- このクラスでは ◯ が付かない行：
  - IN-3.2（`sharedSpace(id)` で得たハンドルでの操作）：【他クラス】`SharedSpaceApiIntegrationTest.permittedPrefixWritesAndReads`・`permittedPrefixWritesNestedPathAndLists`・`nonPermittedPrefixIs403ForWriteReadAndList` で確かめています（範囲：組み込みの事例のコントローラが `sharedSpace(id)` で得たハンドルでの `write`・`readAllBytes`・`listFiles`。許可と拒否の両方）。
  - IN-3.2（`sharedSpace(id)` で得たハンドルでの操作）：【未作成】`newInputStream`・`newOutputStream`・`createDirectories`・`delete` を、`sharedSpace(id)` で得たハンドルで使う列は、どのテストクラスにもありません。
  - OU-2.10（閉じたときの拒否の文「閉じた FileSpaceManager は使えません」）：【未作成】どのテストクラスにも、この文を確かめる列がありません。
- 設定にない ID の `SharedSpace` への操作の拒否の文：仕様 5.8 に、手作りした `SharedSpace` の ID が設定にないときも、自領域でないので 5.8 の表の文で拒否すると書いています（「設定にない共用領域です: <id>」は `sharedSpace(id)` だけの文）。C28〜C34（`a` に束縛。「共用領域 nope の使用は許可されていません（機能ID: a）」）と C35〜C41（束縛なし。「機能ID が束縛されていないため、共用領域 nope は使えません」）で、7 つの操作それぞれの文を確かめています。設定にない機能ID に束縛して `nope` を操作する組み合わせには列がありません。
- 仕様 10.2 のうち、このクラスに列のないもの：
  - 15（`sharedSpace(id)` は、使ってよくない機能ID・束縛なしでもハンドルを返す。設定にない ID などは拒否）：`SharedSpaceInitTest.sharedSpaceReturnsHandleRegardlessOfPermission`（束縛なし・使ってよい `a`・使ってよくない `c` で、ハンドルを返す）と `rejectsUndefinedIdsAndCrossKindLookups`（設定にない ID・機能ID・`@temp` は文まで、null は例外の型だけ。どれも `a` に束縛）で確かめています。束縛なしで、拒否される ID を渡す組み合わせは、どのテストクラスにも列がありません。
  - 16（`new SharedSpace(null)`・`new SharedSpace("")` の例外、`FunctionSpace` との区別）：`SharedSpaceInitTest.handleValidatesIdAndDiffersFromFunctionSpace` で、3 つとも確かめています。
