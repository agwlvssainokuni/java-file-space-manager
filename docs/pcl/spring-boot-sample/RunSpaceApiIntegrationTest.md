# マトリクス型 PCL：`RunSpaceApiIntegrationTest`（実行領域へ送る・受け取る API の通しの動き）

対象：`examples/spring-boot-sample/src/test/java/cherry/filespace/example/RunSpaceApiIntegrationTest.java`
仕様：`examples/spring-boot-sample/README.md` の「設定の書き方」「エンドポイントと `curl` の例」「実行領域の 404 と 403」「失敗したときの応答」（基盤の判定は `docs/specification.md` 5.5）

`@SpringBootTest` と MockMvc で、`application.yml` の設定（機能ID `func-batch` の実行領域 `run-1`・`run-2`、許可ルール `func-ingest → func-batch`・`func-batch → func-report`。どちらも `copy` だけ）を使います。基底ディレクトリは JUnit の一時ディレクトリの中に置きます。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 | C12 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[接頭辞（機能ID）]** |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-1.1 | └ `ingest`（`func-ingest`） | ◯ |    |    | ◯ | ◯ | ◯ |    | ◯ |    | ◯ | ◯ |    |
| IN | IN-1.2 | └ `report`（`func-report`） |    | ◯ | ◯ |    |    |    | ◯ |    | ◯ |    |    | ◯ |
| IN | IN-2 | **[エンドポイント]** |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.1 | └ 送る（`POST /{p}/runs/{functionId}/{runName}/send/{path}`） | ◯ |    | ◯ |    | ◯ | ◯ |    | ◯ |    | ◯ | ◯ |    |
| IN | IN-2.2 | └ 受け取る（`POST /{p}/runs/{functionId}/{runName}/receive/{path}`） |    | ◯ |    | ◯ |    |    | ◯ |    | ◯ |    |    | ◯ |
| IN | IN-3 | **[実行領域の組]** |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-3.1 | └ 設定にある（`func-batch/run-1`・`func-batch/run-2`） | ◯ | ◯ | ◯ | ◯ |    |    |    | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-3.2 | └ 設定にない実行識別名（`func-batch/run-9`） |    |    |    |    | ◯ |    | ◯ |    |    |    |    |    |
| IN | IN-3.3 | └ 実行領域を持たない機能ID（`func-report/run-1`） |    |    |    |    |    | ◯ |    |    |    |    |    |    |
| IN | IN-4 | **[許可ルール]** |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-4.1 | └ ある向き（`ingest` が送る、`report` が受け取る） | ◯ | ◯ |    |    |    |    |    | ◯ | ◯ | ◯ |    |    |
| IN | IN-4.2 | └ ない向き（`report` が送る、`ingest` が受け取る） |    |    | ◯ | ◯ |    |    |    |    |    |    |    |    |
| IN | IN-5 | **[送信元・送信先]** |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-5.1 | └ 送信元がある | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |    |    |    | ◯ |    |    |
| IN | IN-5.2 | └ 送信元がない |    |    |    |    |    |    |    | ◯ | ◯ |    |    |    |
| IN | IN-5.3 | └ 送信先が既にある |    |    |    |    |    |    |    |    |    | ◯ |    |    |
| IN | IN-5.4 | └ パスに `..` を含む（`%2e%2e` を URI のまま渡す） |    |    |    |    |    |    |    |    |    |    | ◯ | ◯ |
| OU | OU-1 | **[成功]** |    |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-1.1 | └ 201 | ◯ | ◯ |    |    |    |    |    |    |    |    |    |    |
| OU | OU-1.2 | └ 送信先（実行領域の実際のディレクトリ）にファイルができる | ◯ |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-1.3 | └ 送信元が残る | ◯ | ◯ |    |    |    |    |    |    |    |    |    |    |
| OU | OU-1.4 | └ 同じ機能ID の別の実行の実行領域には現れない | ◯ |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-1.5 | └ 受け取った側で読める |    | ◯ |    |    |    |    |    |    |    |    |    |    |
| OU | OU-2 | **[失敗の応答]** |    |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-2.1 | └ 403 |    |    | ◯ | ◯ |    |    |    |    |    |    |    |    |
| OU | OU-2.2 | └ 404 |    |    |    |    | ◯ | ◯ | ◯ | ◯ | ◯ |    |    |    |
| OU | OU-2.3 | └ 409 |    |    |    |    |    |    |    |    |    | ◯ |    |    |
| OU | OU-2.4 | └ 400 |    |    |    |    |    |    |    |    |    |    | ◯ | ◯ |
| OU | OU-2.5 | └ 本文が `ProblemDetail`（`status` が状態コード） |    |    | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| OU | OU-2.6 | └ 本文に、一時ディレクトリのパスと実行領域の置き場（`runs/batch`）を含まない |    |    | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| OU | OU-2.7 | └ 送信先が作られない、または変わらない |    |    | ◯ | ◯ | ◯ |    |    |    |    | ◯ |    |    |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `sendCopiesToRunSpaceAndKeepsSource` — `ingest` に書いたファイルを `func-batch/run-1` へ送ると 201 で、実行領域にファイルができ、送信元が残り、`run-2` には現れない。一連の流れとして 1 列（書く → 送る → 3 つの確認）
- C02: `receiveCopiesFromRunSpaceAndKeepsSource` — `func-batch/run-2` に直接置いたファイルを `report` が受け取ると 201 で、`report` のファイル API で読め、実行領域のファイルが残る。一連の流れとして 1 列
- C03: `transferWithoutRuleIs403`（`report` が送る） — 403。実行領域に作られない
- C04: `transferWithoutRuleIs403`（`ingest` が受け取る） — 403。`ingest` の領域に作られない
- C05: `undefinedRunSpaceIs404`（`ingest` が `func-batch/run-9` へ送る） — 404。`run-9` のディレクトリが作られない
- C06: `undefinedRunSpaceIs404`（`ingest` が `func-report/run-1` へ送る） — 404
- C07: `undefinedRunSpaceIs404`（`report` が `func-batch/run-9` から受け取る） — 404
- C08: `missingSourceIs404`（送る） — 送信元がないので 404
- C09: `missingSourceIs404`（受け取る） — 送信元がないので 404
- C10: `existingTargetIs409` — 1 回目の送信の後に送信元を書き換えてもう一度送ると 409 で、実行領域のファイルは 1 回目の内容のまま。一連の流れとして 1 列
- C11: `invalidPathIs400`（送る、`%2e%2e/secret.txt`） — 400
- C12: `invalidPathIs400`（受け取る、`a/%2e%2e/%2e%2e/x.txt`） — 400

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [許可ルール]：`move` は事例の API にないので、`copy` だけのルールで `move` が拒否されることは、基盤の `RunSpaceTransferTest.md` で扱います。
  - [実行領域の組]：設定にない組の列（C05〜C07）は、ハンドルを取る段階の 404 だけで、許可ルールの有無は関係しません。
- 1 つの `@Test` に入っている独立した検証は、列に分けています。7 メソッドで 12 列です。1 列にまとめた判断は対応表に書いています。
- C08・C09・C11・C12 は、状態コードと本文の形だけを確かめ、送信先が作られないことは確かめていません。
- このクラスでは ◯ のない行はありません。実行領域の設定の誤りで起動に失敗することは `StartupValidationTest.md` で扱います。
