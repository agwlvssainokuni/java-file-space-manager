# マトリクス型 PCL：`ApiExceptionHandlerTest`（例外の変換）

対象：`examples/spring-boot-sample/src/test/java/cherry/filespace/example/ApiExceptionHandlerTest.java`
仕様：`examples/spring-boot-sample/README.md` の「失敗したときの応答」「機能ID の決め方」（例外体系は `docs/specification.md` 8）

Spring を起動せず、`ApiExceptionHandler` のメソッドに例外を直接渡して、返る `ProblemDetail` を確かめます。行は README の「失敗したときの応答」の対応表から立てています。大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[例外]** |   |   |   |   |
| IN | IN-1.1 | └ `InvalidSpacePathException` |   |   |   |   |
| IN | IN-1.2 | └ `SpaceAccessDeniedException` | ◯ | ◯ |   |   |
| IN | IN-1.3 | └ `SpaceIoException`（原因の型） |   |   |   |   |
| IN | IN-1.3.1 | 　└ `NoSuchFileException` |   |   |   |   |
| IN | IN-1.3.2 | 　└ `FileAlreadyExistsException` |   |   |   |   |
| IN | IN-1.3.3 | 　└ `NotDirectoryException` |   |   |   |   |
| IN | IN-1.3.4 | 　└ そのほかの `IOException`（メッセージに絶対パス） |   |   | ◯ |   |
| IN | IN-1.4 | └ `ResponseStatusException`（許していない拡張子 400、設定にない接頭辞・共用領域 404） |   |   |   |   |
| IN | IN-1.5 | └ Spring MVC の標準の例外（本文がない、型の変換の失敗など） |   |   |   |   |
| IN | IN-1.6 | └ 上の表にない例外（メッセージにパス） |   |   |   | ◯ |
| IN | IN-2 | **[機能ID]** |   |   |   |   |
| IN | IN-2.1 | └ 有効（束縛あり） | ◯ |   |   |   |
| IN | IN-2.2 | └ 無効（束縛なし） |   | ◯ |   |   |
| OU | OU-1 | **[レスポンス]** |   |   |   |   |
| OU | OU-1.1 | └ ステータス |   |   |   |   |
| OU | OU-1.1.1 | 　└ 400 |   |   |   |   |
| OU | OU-1.1.2 | 　└ 403 | ◯ |   |   |   |
| OU | OU-1.1.3 | 　└ 404 |   |   |   |   |
| OU | OU-1.1.4 | 　└ 409 |   |   |   |   |
| OU | OU-1.1.5 | 　└ 500 |   | ◯ | ◯ | ◯ |
| OU | OU-1.2 | └ 本文（`ProblemDetail`） |   |   |   |   |
| OU | OU-1.2.1 | 　└ `detail` に、例外・原因のメッセージ（パス）が出ない |   |   | ◯ | ◯ |
| OU | OU-1.2.2 | 　└ `detail` が定型の文 |   |   |   |   |
| OU | OU-2 | **[ログ]** |   |   |   |   |
| OU | OU-2.1 | └ 500 にした例外を、サーバのログに残す |   |   |   |   |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `accessDeniedIs403WhenFunctionIdIsBound` — 機能ID が束縛されていれば、`SpaceAccessDeniedException` は 403
- C02: `accessDeniedIs500WhenFunctionIdIsNotBound` — 機能ID が束縛されていなければ、`SpaceAccessDeniedException` は 500
- C03: `otherIoFailureIs500WithoutCauseMessage` — 原因がほかの `IOException` の `SpaceIoException` は 500 で、`detail` に原因のパスが出ない。同じ `ProblemDetail` を見るので 1 列（状態コード → `detail`）
- C04: `unexpectedExceptionIs500WithoutMessage` — 表にない例外は 500 で、`detail` に例外のメッセージが出ない。同じ `ProblemDetail` を見るので 1 列（状態コード → `detail`）

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [例外]：このクラスが扱うのは、事例の URL からは起こしにくい 403・束縛なしの 500・I/O の 500・表にない例外の 500 だけです（クラスの Javadoc のとおり）。対応表のほかの行（IN-1.1、IN-1.3.1〜1.3.3、IN-1.4、IN-1.5）には列がありません。
  - [機能ID]：束縛の有無で分けているのは `SpaceAccessDeniedException`（C01・C02）だけです。C03・C04 は束縛なしで呼んでいますが、結果は束縛に関係しないので、IN-2 に ◯ を付けていません。
- 各 `@Test` は 1 列です。1 列にまとめた判断は対応表に書いています。
- アサーションの弱い列：
  - C01・C02 は状態コードだけで、`detail` の文を確かめていません。C02 では、束縛がないときの 500 の本文に例外のメッセージが出ないことも確かめていません。
  - どの列も、500 にした例外をサーバのログに残すこと（OU-2.1）を確かめていません。
- このクラスでは ◯ が付かない行：
  - IN-1.1、OU-1.1.1（`InvalidSpacePathException` → 400）：【他クラス】`FileApiIntegrationTest.encodedDotDotPathIs400`（`GET`・`PUT`）と `SharedSpaceApiIntegrationTest.otherStatusesMatchFileApi`（一覧の `dir=..`）で、通しで確かめています。
  - IN-1.3.1、OU-1.1.3（`NoSuchFileException` → 404）：【他クラス】`FileApiIntegrationTest.missingFileIs404`・`prefixesAreIsolatedByFunctionId` と `SharedSpaceApiIntegrationTest.otherStatusesMatchFileApi` で、通しで確かめています（範囲：どれも読み）。
  - IN-1.3.2、OU-1.1.4（`FileAlreadyExistsException` → 409）：【他クラス】`FileApiIntegrationTest.writingExistingFileWithoutOverwriteIs409`（書き）・`importToExistingTargetIs409`（取り込みの move）と `SharedSpaceApiIntegrationTest.otherStatusesMatchFileApi` で、通しで確かめています。
  - IN-1.3.3（`NotDirectoryException` → 400）：【他クラス】`FileApiIntegrationTest.listingAFileIs400` で、通しで確かめています。
  - IN-1.4（`ResponseStatusException`）：【他クラス】通しで確かめています。許していない拡張子・拡張子なしの 400 は `FileApiIntegrationTest.importWithDisallowedExtensionIs400AndNotImported`・`importWithoutExtensionIs400`、設定にない接頭辞・接頭辞のない URL の 404 は `FileApiIntegrationTest.unknownPrefixIs404`・`urlWithoutPrefixIs404`、設定にない共用領域の 404 は `SharedSpaceApiIntegrationTest.undefinedSharedSpaceIs404` です。
  - IN-1.5（Spring MVC の標準の例外）：【未作成】どのテストクラスにも列がありません。
  - OU-1.2.2（`detail` が定型の文）：【未作成】どのテストクラスにも列がありません。
  - OU-2.1（500 にした例外をログに残す）：【未作成】どのテストクラスにも列がありません。
