# マトリクス型 PCL：`BackupApiIntegrationTest`（退避の API の通しの動き）

対象：`examples/spring-boot-sample/src/test/java/cherry/filespace/example/BackupApiIntegrationTest.java`
仕様：`examples/spring-boot-sample/README.md` の「設定の書き方」「エンドポイントと `curl` の例」「退避のエンドポイント」「失敗したときの応答」（基盤の判定と退避は `docs/specification.md` 5.10、7.12）

`@SpringBootTest` と MockMvc で、`application.yml` の設定（接頭辞 `ingest`・`report`・`batch`、共用領域 `exchange` は `func-ingest` だけに許可、機能ID `func-batch` の実行領域 `run-1`・`run-2`、許可ルール `func-ingest → func-batch`）を使います。基底ディレクトリは JUnit の一時ディレクトリの中に置き、テストクラスの中で共有します。退避は領域の中身をすべて移すので、各列は自分の置いたファイルだけを確かめます。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[接頭辞（束縛する機能ID）]** |     |     |     |     |     |     |     |     |     |
| IN | IN-1.1 | └ `ingest`（`func-ingest`） | ◯ | ◯ |     |     | ◯ |     | ◯ |     |     |
| IN | IN-1.2 | └ `report`（`func-report`） |     |     |     |     |     | ◯ |     |     | ◯ |
| IN | IN-1.3 | └ `batch`（`func-batch`） |     |     | ◯ | ◯ |     |     |     | ◯ |     |
| IN | IN-2 | **[エンドポイント]** |     |     |     |     |     |     |     |     |     |
| IN | IN-2.1 | └ `POST /{p}/backup` | ◯ |     |     |     |     |     |     |     |     |
| IN | IN-2.2 | └ `POST /{p}/shared/{sharedId}/backup` |     | ◯ |     |     |     | ◯ | ◯ |     |     |
| IN | IN-2.3 | └ `POST /{p}/runs/{functionId}/{runName}/backup` |     |     | ◯ | ◯ | ◯ |     |     | ◯ | ◯ |
| IN | IN-3 | **[対象と、その中身]** |     |     |     |     |     |     |     |     |     |
| IN | IN-3.1 | └ 自分の機能ID の領域（`PUT` で `fn/in/a.csv` を書いてある） | ◯ |     |     |     |     |     |     |     |     |
| IN | IN-3.2 | └ 共用領域 `exchange`（`func-ingest` に許可。`PUT` で `sh/e.txt` を書いてある） |     | ◯ |     |     |     |     |     |     |     |
| IN | IN-3.3 | └ 共用領域 `exchange`（`func-report` には許可していない。`deny/keep.txt` を直接置いてある） |     |     |     |     |     | ◯ |     |     |     |
| IN | IN-3.4 | └ 実行領域 `func-batch/run-1`（`work/w1.txt` を直接置いてある） |     |     | ◯ |     |     |     |     |     |     |
| IN | IN-3.5 | └ 実行領域 `func-batch/run-2`（`work/w2.txt` を直接置いてある） |     |     |     | ◯ |     |     |     |     |     |
| IN | IN-3.6 | └ 他の機能ID の実行領域 `func-batch/run-1`（`func-ingest → func-batch` の許可ルールあり。`deny/keep.txt` を直接置いてある） |     |     |     |     | ◯ |     |     |     |     |
| IN | IN-3.7 | └ 設定にない共用領域 `unknown` |     |     |     |     |     |     | ◯ |     |     |
| IN | IN-3.8 | └ 設定にない組 `func-batch/run-9` |     |     |     |     |     |     |     | ◯ |     |
| IN | IN-3.9 | └ 設定にない組 `func-report/run-1` |     |     |     |     |     |     |     |     | ◯ |
| OU | OU-1 | **[成功の応答]** |     |     |     |     |     |     |     |     |     |
| OU | OU-1.1 | └ 201、`application/json`、本文の `backup` が `backup/yyyy-MM-dd_HHmmssSSS` の形の文字列 | ◯ | ◯ | ◯ | ◯ |     |     |     |     |     |
| OU | OU-2 | **[領域]** |     |     |     |     |     |     |     |     |     |
| OU | OU-2.1 | └ ファイルが、本文の退避先の下の同じ相対パスにあり、内容が同じ | ◯ | ◯ | ◯ | ◯ |     |     |     |     |     |
| OU | OU-2.2 | └ 元のディレクトリが残る | ◯ | ◯ | ◯ |     |     |     |     |     |     |
| OU | OU-2.3 | └ 元からファイルが消える | ◯ | ◯ | ◯ | ◯ |     |     |     |     |     |
| OU | OU-2.4 | └ `GET /{p}/files/<退避先>/...` で、退避したファイルを読める | ◯ |     |     |     |     |     |     |     |     |
| OU | OU-2.5 | └ 置いてあったファイルが変わらない |     |     |     |     | ◯ | ◯ |     |     |     |
| OU | OU-2.6 | └ `backup` が新たに作られない |     |     |     |     | ◯ |     |     |     |     |
| OU | OU-2.7 | └ `runs/batch/run-9` が作られない |     |     |     |     |     |     |     | ◯ |     |
| OU | OU-3 | **[失敗の応答]** |     |     |     |     |     |     |     |     |     |
| OU | OU-3.1 | └ 403、`ProblemDetail`（`application/problem+json`、`status` が 403） |     |     |     |     | ◯ | ◯ |     |     |     |
| OU | OU-3.2 | └ 404、`ProblemDetail`（`application/problem+json`、`status` が 404） |     |     |     |     |     |     | ◯ | ◯ | ◯ |
| OU | OU-3.3 | └ 本文に一時ディレクトリのパス（実パスに解決したものを含む）がない |     |     |     |     | ◯ | ◯ | ◯ | ◯ | ◯ |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `backupOfFunctionSpaceMovesFilesAndKeepsDirectories` — 自分の機能ID の領域を退避し、退避先と元の状態を確かめ、退避先のファイルをファイル API で読む。書く・退避する・読むを、一連の流れとして 1 列にしています
- C02: `backupOfSharedSpaceMovesFiles` — 使ってよい共用領域を退避する
- C03: `batchCanBackUpItsRunSpaces`（`run-1`） — 接頭辞 `batch` から `func-batch/run-1` を退避する
- C04: `batchCanBackUpItsRunSpaces`（`run-2`） — 同じく `func-batch/run-2` を退避する
- C05: `otherFunctionRunSpaceIs403` — `ingest` から `func-batch/run-1` の退避は、許可ルールがあっても 403 で、何も変わらない
- C06: `unpermittedSharedSpaceIs403` — `report` から共用領域 `exchange` の退避は 403 で、中身は変わらない
- C07: `undefinedSharedOrRunSpaceIs404`（`/ingest/shared/unknown/backup`） — 設定にない共用領域は 404
- C08: `undefinedSharedOrRunSpaceIs404`（`/batch/runs/func-batch/run-9/backup`） — 設定にない組の実行領域は 404 で、ディレクトリは作られない
- C09: `undefinedSharedOrRunSpaceIs404`（`/report/runs/func-report/run-1/backup`） — 実行領域を定義していない機能ID の組も 404

## 3. 変換メモ・抜け漏れ/要確認事項

- 1 つのメソッドで独立した複数のリクエストを送るもの（C03・C04、C07〜C09）は、リクエストごとに列を分けています。
- C04 は、元のディレクトリ（`run-2/work`）が残ることを確かめていません。
- C05 の OU-2.6 は、テストの前に `backup` があったかどうかを記録し、退避の後も同じであることを確かめています。同じクラスのほかのテスト（C03）が先に `run-1` を退避していると、`backup` は既にあります。
- 退避先の名前の時刻そのもの（サーバーの既定のタイムゾーン）は確かめず、形だけを確かめています。時刻とタイムゾーンは【他クラス】`BackupFailureTest`（`nameIsZeroPaddedFormOfClock`、`nameUsesTimeZoneOfClock`）で扱います。
- 同じ時刻の 2 回目の 409、`backup` がディレクトリでない 400、途中の失敗の状態コードは、どのテストクラスにも列がありません【未作成】。状態コードの対応そのものは、既存の `ApiExceptionHandler` の対応と同じで、ほかのエンドポイントの 409・400・404 は【他クラス】`FileApiIntegrationTest`・`RunSpaceApiIntegrationTest` で扱います。
- 構造の細部（リンク・特殊ファイル・除外）は【他クラス】`BackupStructureTest` で扱います。
- このクラスでは ◯ のない行はありません。
