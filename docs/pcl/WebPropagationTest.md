# マトリクス型 PCL：`WebPropagationTest`（Web での機能ID の伝播）

対象：`src/test/java/cherry/filespace/WebPropagationTest.java`
仕様：`docs/specification.md` 9.2、10.9 の 8（`docs/design-notes.md` 6.1）

JDK 標準の `HttpServer` を仮想スレッドの実行器（`Executors.newVirtualThreadPerTaskExecutor()`）で動かします。リクエストのパス `/fn/{機能ID}/{リクエストID}` から機能ID を取り出して `ScopedValue`（`ExecutionContext.FUNCTION_ID`）に束縛し、`PropagationWorkload.process` を呼びます。1 回の処理は、一時領域を 2 つ払い出し、1 つ目に書いたファイルを 2 つ目へ copy し、自分の機能ID領域の `results/` へ move して読み返し、処理中に見えた機能ID を応答の本文で返します。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[機能ID]** |   |   |   |   |   |   |
| IN | IN-1.1 | └ 有効（`FUNC_INGEST` に束縛） | ◯ |   | ◯ | ◯ |   | ◯ |
| IN | IN-1.2 | └ 有効（`FUNC_SFTP_A_ROOT` に束縛） |   | ◯ | ◯ |   | ◯ | ◯ |
| IN | IN-1.3 | └ 無効（束縛なし） |   |   |   |   |   |   |
| IN | IN-2 | **[スレッド]** |   |   |   |   |   |   |
| IN | IN-2.1 | └ 仮想スレッド（`HttpServer` の実行器） | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-2.2 | └ プラットフォームスレッド |   |   |   |   |   |   |
| IN | IN-3 | **[リクエスト]** |   |   |   |   |   |   |
| IN | IN-3.1 | └ 2 つの機能ID にまたがる 30 件（機能IDごとに 15 件）を同時に送る | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-3.2 | └ リクエストのパスから機能ID を取り出して束縛する | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-4 | **[処理の内容]** |   |   |   |   |   |   |
| IN | IN-4.1 | └ 1 回の処理（一時領域 2 つの払い出し・書き・copy・move・読み・close） | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| OU | OU-1 | **[成功]** |   |   |   |   |   |   |
| OU | OU-1.1 | └ 応答が 200 | ◯ | ◯ |   |   |   |   |
| OU | OU-1.2 | └ 応答の本文が、リクエストの機能ID と同じ（処理中に見える機能ID が変わらない） | ◯ | ◯ |   |   |   |   |
| OU | OU-1.3 | └ 自分の機能ID領域の結果が、すべて自分の処理のもの（件数・名前・内容） |   |   |   | ◯ | ◯ |   |
| OU | OU-1.4 | └ リクエストが仮想スレッドで処理される |   |   | ◯ |   |   |   |
| OU | OU-2 | **[一時領域]** |   |   |   |   |   |   |
| OU | OU-2.1 | └ 払い出した一時領域の ID がすべて異なる（60 個） |   |   |   |   |   | ◯ |
| OU | OU-2.2 | └ 処理の後に、一時領域がすべて消えている |   |   |   |   |   | ◯ |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `concurrentRequestsOperateOnlyOnTheirOwnFunctionSpace`（`FUNC_INGEST` のリクエストの応答） — 15 件とも 200 で、本文が `FUNC_INGEST`。同じ応答を見るので 1 列（状態コード → 本文）
- C02: `concurrentRequestsOperateOnlyOnTheirOwnFunctionSpace`（`FUNC_SFTP_A_ROOT` のリクエストの応答） — 15 件とも 200 で、本文が `FUNC_SFTP_A_ROOT`。同じ応答を見るので 1 列（状態コード → 本文）
- C03: `concurrentRequestsOperateOnlyOnTheirOwnFunctionSpace`（スレッド） — すべてのリクエストが仮想スレッドで処理される
- C04: `concurrentRequestsOperateOnlyOnTheirOwnFunctionSpace`（`FUNC_INGEST` の領域） — 結果は 15 件とも `FUNC_INGEST` の処理のもの。同じ結果のファイルを見るので 1 列（件数 → 名前 → 内容）
- C05: `concurrentRequestsOperateOnlyOnTheirOwnFunctionSpace`（`FUNC_SFTP_A_ROOT` の領域） — 結果は 15 件とも `FUNC_SFTP_A_ROOT` の処理のもの。同じ結果のファイルを見るので 1 列（件数 → 名前 → 内容）
- C06: `concurrentRequestsOperateOnlyOnTheirOwnFunctionSpace`（一時領域） — 60 個の一時領域が払い出され、すべて消えている。一連の流れとして 1 列（処理の中の払い出し → ID の数 → 処理の後の一時領域のルート）

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [機能ID]：IN-1.3（束縛なし）には列がありません。
  - [スレッド]：IN-2.2（プラットフォームスレッド）は `BatchPropagationTest` の範囲です。
- `@Test` は 1 つだけです。その中の独立した検証を、検証の単位（機能IDごとの応答・スレッド・機能IDごとの結果・一時領域）で 6 列に分けています。1 列にまとめた判断は対応表に書いています。
- `assertTrue(futures.size() >= 20)` は、IN-3.1 の前提（同時に送った件数）を確かめるもので、OU の行にはしていません。
- アサーションの弱い列：
  - C01・C02 で、応答が 200 でないときの本文（例外の文字列）は、失敗の表示にだけ使っています。
  - C03 は、ハンドラの中で 1 件でも仮想スレッドでなければ偽になるフラグで見ています。
  - C04・C05 の OU-1.3 は、自分の機能ID領域の `results/` の中だけを見ています。相手の機能ID領域にファイルを作っていないことは、相手の列の検証で間接に分かります。
  - C06 の OU-2.1 は、ID の数（60）で見ていて、どのリクエストが払い出したかは区別していません。
  - 「同時に」処理されたこと（処理が重なったこと）自体は確かめていません。`PropagationWorkload` の `Thread.sleep(5)` で重なりやすくしているだけです。
- このクラスでは ◯ が付かない行：
  - IN-1.3（束縛なし）：【他クラス】`ExecutionContextTest.currentSpaceWithoutFunctionIdIsDenied` で確かめています（範囲：束縛なしの `currentSpace()` が `SpaceAccessDeniedException` になること。HTTP サーバは使いません）。
  - IN-1.3 のうち、このクラスのサーバに束縛なしで処理を呼ぶリクエストを送る組み合わせ：【未作成】どのテストクラスにも列がありません。
  - IN-2.2（プラットフォームスレッド）：【他クラス】`BatchPropagationTest.batchJobsOnPlatformThreadsOperateOnlyOnTheirOwnFunctionSpace` で確かめています（範囲：2 つのプラットフォームスレッドで別々の機能ID を束縛し、同じ `PropagationWorkload.process` を 10 回ずつ呼ぶ。HTTP サーバは使いません）。
