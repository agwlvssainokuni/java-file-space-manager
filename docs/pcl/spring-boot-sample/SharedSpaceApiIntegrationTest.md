# マトリクス型 PCL：`SharedSpaceApiIntegrationTest`（共用領域の API の通しの動き）

対象：`examples/spring-boot-sample/src/test/java/cherry/filespace/example/SharedSpaceApiIntegrationTest.java`
仕様：`examples/spring-boot-sample/README.md` の「設定の書き方」「エンドポイントと `curl` の例」「共用領域の 404 と 403」「失敗したときの応答」（共用領域のアクセス制御は `docs/specification.md` 5.2・5.8）

`@SpringBootTest` と MockMvc で、共用領域の 3 つのエンドポイントを通しで動かします。`{p}` は URL の接頭辞で、設定は `application.yml` のものです。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。

- 接頭辞 `ingest` → 機能ID `func-ingest`、`report` → `func-report`
- 共用領域 `exchange`：サブパス `shared/exchange`、使ってよい機能ID は `func-ingest` だけ
- 失敗の応答はどれも、補助の `expectProblem` で、状態コード・`application/problem+json`・本文の `status`・本文に基底ディレクトリのパスと `shared/exchange` が出ないこと（OU-1.3.1〜1.3.4）を確かめます。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 | C12 | C13 | C14 | C15 | C16 | C17 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[エンドポイント]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ `PUT /{p}/shared/{sharedId}/files/{path}`（共用領域に書く） | ◯ |   | ◯ |   | ◯ |   |   |   | ◯ |   |   |   |   | ◯ | ◯ |   |   |
| IN | IN-1.2 | └ `GET /{p}/shared/{sharedId}/files/{path}`（共用領域のファイルを読む） | ◯ |   | ◯ |   |   | ◯ |   |   |   | ◯ |   |   |   |   |   | ◯ |   |
| IN | IN-1.3 | └ `GET /{p}/shared/{sharedId}/files?dir=...`（共用領域の中を一覧する） |   | ◯ |   |   |   |   | ◯ | ◯ |   |   | ◯ | ◯ | ◯ |   |   |   | ◯ |
| IN | IN-1.4 | └ `GET /{p}/files/{path}`（機能ID の領域のファイルを読む） |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2 | **[機能ID（URL の接頭辞）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ `ingest`（`func-ingest`。`exchange` を使ってよい） | ◯ | ◯ | ◯ | ◯ |   |   |   |   | ◯ | ◯ | ◯ | ◯ |   | ◯ | ◯ | ◯ | ◯ |
| IN | IN-2.2 | └ `report`（`func-report`。`exchange` を使ってよくない） |   |   |   |   | ◯ | ◯ | ◯ | ◯ |   |   |   |   | ◯ |   |   |   |   |
| IN | IN-3 | **[共用領域の ID（`sharedId`）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ 設定にある（`exchange`） | ◯ | ◯ | ◯ |   | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ |
| IN | IN-3.2 | └ 設定にない（`unknown`） |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   | ◯ |   |   |   |   |
| IN | IN-3.3 | └ 設定にない。機能ID と同じ文字列（`func-ingest`） |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |
| IN | IN-4 | **[パス]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1 | └ 規則に合う |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1.1 | 　└ 1 階層 | ◯ | ◯ |   |   |   |   | ◯ |   | ◯ | ◯ |   |   |   |   |   |   |   |
| IN | IN-4.1.2 | 　└ ディレクトリを含む |   |   | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |
| IN | IN-4.2 | └ `..`（一覧の `dir`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| IN | IN-4.3 | └ そのほかの規則違反（絶対パス、空の要素など） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5 | **[操作の対象]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1 | └ ファイル（書く・読む） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1.1 | 　└ ない | ◯ |   | ◯ |   | ◯ |   |   |   |   |   |   |   |   |   |   | ◯ |   |
| IN | IN-5.1.2 | 　└ 既にある |   |   |   |   |   | ◯ |   |   |   |   |   |   |   | ◯ | ◯ |   |   |
| IN | IN-5.1.3 | 　└ 共用領域にだけ、同じ相対パスのファイルがある |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1.4 | 　└ ディレクトリである |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.2 | └ 一覧の `dir` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.2.1 | 　└ ファイルとサブディレクトリを含むディレクトリ |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.2.2 | 　└ 省略（共用領域のルート） |   |   |   |   |   |   |   | ◯ |   |   | ◯ | ◯ | ◯ |   |   |   |   |
| IN | IN-5.2.3 | 　└ ファイル |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.2.4 | 　└ ない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.2.5 | 　└ ファイルだけを含むディレクトリ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6 | **[リクエスト]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.1 | └ `overwrite` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.1.1 | 　└ 省略（`false`） | ◯ |   | ◯ |   | ◯ |   |   |   | ◯ |   |   |   |   | ◯ |   |   |   |
| IN | IN-6.1.2 | 　└ `true` |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |
| OU | OU-1 | **[レスポンス]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ ステータス |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1.1 | 　└ 200 | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1.2 | 　└ 204 | ◯ |   | ◯ |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |
| OU | OU-1.1.3 | 　└ 400 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| OU | OU-1.1.4 | 　└ 403 |   |   |   |   | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1.5 | 　└ 404 |   |   |   | ◯ |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ |   |   | ◯ |   |
| OU | OU-1.1.6 | 　└ 409 |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |
| OU | OU-1.2 | └ 本文（成功） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.2.1 | 　└ `Content-Type` が `application/octet-stream` | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.2.2 | 　└ 読んだ本文が、書いた内容と同じ | ◯ |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.2.3 | 　└ `Content-Type` が JSON |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.2.4 | 　└ 一覧の要素の数 |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.2.5 | 　└ 一覧の要素ごとの名前と種別（`FILE`・`DIRECTORY`） |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.3 | └ 本文（失敗：`ProblemDetail`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.3.1 | 　└ `Content-Type` が `application/problem+json` |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   | ◯ | ◯ |
| OU | OU-1.3.2 | 　└ `status` が状態コードと同じ |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   | ◯ | ◯ |
| OU | OU-1.3.3 | 　└ 基底ディレクトリのパスが出ない |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   | ◯ | ◯ |
| OU | OU-1.3.4 | 　└ 共用領域のサブパス（`shared/exchange`）が出ない |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   | ◯ | ◯ |
| OU | OU-1.3.5 | 　└ `detail` が定型の文 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2 | **[ファイルの状態]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ 共用領域の実際の置き場所（`app/shared/exchange`）に書かれる | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.2 | └ 上書きで、中身が新しい本文になる |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |
| OU | OU-2.3 | └ 409 の後、既存のファイルの中身が変わらない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.4 | └ 403 の後、共用領域にファイルができない |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.5 | └ 共用領域に書いたファイルが、機能ID の領域の同じパスに現れない |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `permittedPrefixWritesAndReads` — 使ってよい機能ID は、共用領域に書いて読め、ファイルは `app/shared/exchange` に置かれる。一連の流れとして 1 列（書く → 読む → 置き場所のファイルを見る）
- C02: `permittedPrefixWritesNestedPathAndLists`（一覧） — 共用領域の一覧は、要素ごとの名前と種別の JSON を返す。一連の流れとして 1 列（ファイルとサブディレクトリの中に書く → 一覧する）。一覧の assert は同じ一覧を見るので 1 列
- C03: `permittedPrefixWritesNestedPathAndLists`（深い階層のファイルを読む） — 深い階層のパスに書いたファイルを読める。一連の流れとして 1 列（深い階層に書く → 読む）
- C04: `sharedSpaceIsSeparateFromFunctionSpace` — 共用領域に書いたファイルは、機能ID の領域の同じパスには現れない（404）。一連の流れとして 1 列（共用領域に書く → 機能ID の領域の同じパスを読む）
- C05: `nonPermittedPrefixIs403ForWriteReadAndList`（書く） — 使ってよくない機能ID の書きは 403 で、ファイルはできない。一連の流れとして 1 列（`report` で書く → 置き場所にファイルがないことを見る）
- C06: `nonPermittedPrefixIs403ForWriteReadAndList`（読む） — 使ってよくない機能ID の読みは 403。一連の流れとして 1 列（`ingest` で書く → `report` で読む）
- C07: `nonPermittedPrefixIs403ForWriteReadAndList`（`dir=deny` の一覧） — 使ってよくない機能ID の一覧は 403。一連の流れとして 1 列（`ingest` で `deny` の中に書く → `report` で一覧する）
- C08: `nonPermittedPrefixIs403ForWriteReadAndList`（`dir` を省いた一覧） — 共用領域のルートの一覧も 403
- C09: `undefinedSharedSpaceIs404`（書く） — 設定にない共用領域への書きは 404
- C10: `undefinedSharedSpaceIs404`（読む） — 設定にない共用領域の読みは 404
- C11: `undefinedSharedSpaceIs404`（一覧） — 設定にない共用領域の一覧は 404
- C12: `undefinedSharedSpaceIs404`（`sharedId` に機能ID `func-ingest`） — 機能ID を共用領域の ID として指定しても 404
- C13: `undefinedSharedSpaceIs404`（`report` から `unknown`） — 使ってよくない側でも、設定にない共用領域は 403 ではなく 404
- C14: `otherStatusesMatchFileApi`（`overwrite` なしで既存のファイルに書く） — 409。一連の流れとして 1 列（書く → `overwrite` なしで書く）
- C15: `otherStatusesMatchFileApi`（`overwrite=true`） — 上書きでき、新しい中身を読める。一連の流れとして 1 列（書く → `overwrite=true` で書く → 読む）
- C16: `otherStatusesMatchFileApi`（ないファイルを読む） — 404
- C17: `otherStatusesMatchFileApi`（`dir=..` の一覧） — 400

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [機能ID]・[共用領域の ID]：使ってよい側（IN-2.1）と使ってよくない側（IN-2.2）の両方に、書く・読む・一覧の列があります。使ってよくない側 × 設定にない共用領域は、一覧（C13）だけです。
  - [パス]：パスの規則違反は、一覧の `dir=..`（C17）だけです。書く・読むのパスに `..` を含む列はありません。
  - [操作の対象]：ディレクトリを読む（IN-5.1.4）、一覧の `dir` がファイル（IN-5.2.3）・ない（IN-5.2.4）の列がありません。README は「そのほか（400、404、409）は既存のファイル API と同じ」としていますが、共用領域で確かめているのは 409・404（ないファイル）・400（`..`）だけです。
- 1 つの `@Test` に入っている独立したリクエストを、列に分けました。6 メソッドで 17 列です（C02・C03、C05〜C08、C09〜C13、C14〜C17 を分割）。1 列にまとめた判断は対応表に書いています。
- アサーションの弱い列：
  - C14 は、409 の後に既存のファイルの中身が変わらないこと（OU-2.3）を確かめていません。続く C15 が上書きするので、409 の直後の中身は見ていません。
  - C15 は、上書きの後の読みの状態コードを確かめていません（中身だけ）。
  - C03 は、読みの状態コードと `Content-Type` を確かめていません（中身だけ）。
- このクラスでは ◯ が付かない行：
  - IN-4.3（`..` 以外のパスの規則違反）：【他クラス】基盤の `SpacePathTest.rejectsInvalidPatterns` で確かめています（範囲：絶対パス・空の要素などを `InvalidSpacePathException` で拒否すること）。
  - IN-4.3（`..` 以外のパスの規則違反。エンドポイントを通した 400）：【未作成】どのテストクラスにも列がありません（`FileApiIntegrationTest` にもありません）。
  - IN-5.1.4（ディレクトリを読む）：【他クラス】機能ID の領域で、`FileApiIntegrationTest.readingADirectoryIs403`（403）と、基盤の `BytesOperationsTest.readAllBytesRejectsDirectory`（`SpaceAccessDeniedException`）で確かめています（範囲：機能ID の領域だけ）。
  - IN-5.1.4（共用領域のディレクトリを読む）：【未作成】どのテストクラスにも列がありません。
  - IN-5.2.3（一覧の `dir` がファイル）：【他クラス】機能ID の領域で、`FileApiIntegrationTest.listingAFileIs400`（400）と、基盤の `FileOperationsTest.listFilesOnMissingOrNonDirectoryFails`（原因 `NotDirectoryException`）で確かめています（範囲：機能ID の領域だけ）。
  - IN-5.2.3（共用領域の一覧の `dir` がファイル）：【未作成】どのテストクラスにも列がありません。
  - IN-5.2.4（一覧の `dir` がない）：【他クラス】基盤の `FileOperationsTest.listFilesOnMissingOrNonDirectoryFails` で確かめています（範囲：機能ID の領域で、`SpaceIoException`（原因 `NoSuchFileException`）になること）。
  - IN-5.2.4（一覧の `dir` がない。エンドポイントを通した 404）：【未作成】共用領域・機能ID の領域とも、どのテストクラスにも列がありません。
  - OU-1.3.5（`detail` が定型の文）：【未作成】どのテストクラスにも列がありません。
  - OU-2.3（409 の後、既存のファイルの中身が変わらない）：【他クラス】機能ID の領域で、`FileApiIntegrationTest.writingExistingFileWithoutOverwriteIs409` と、基盤の `BytesOperationsTest.writeWithoutOverwriteFailsWhenFileExists` で確かめています（範囲：機能ID の領域だけ）。
  - OU-2.3（共用領域で、409 の後に中身が変わらない）：【未作成】どのテストクラスにも列がありません。
- 共用領域の ID の有無が、使ってよくない機能ID にも 404 と 403 の違いで分かることは、README の注意書きどおりの動きです。C08 と C13 の対で確かめています。
