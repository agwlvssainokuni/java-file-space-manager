# マトリクス型 PCL：`BatchPropagationTest`（バッチでの機能ID の伝播）

対象：`src/test/java/cherry/filespace/BatchPropagationTest.java`
仕様：`docs/specification.md` 9.2、10.9 の 6・7（`docs/design-notes.md` 6.1）

プラットフォームスレッドで機能ID を `ScopedValue`（`ExecutionContext.FUNCTION_ID`）に束縛し、`PropagationWorkload.process` を呼びます。1 回の処理は、`FileSpaceManager` を開き、`currentSpace()` で自分の機能ID領域を得て、一時領域を 2 つ払い出し、1 つ目に書いたファイルを 2 つ目へ copy し、自分の機能ID領域の `results/` へ move して読み返し、処理中に見えた機能ID を返して閉じます。`bindingDoesNotPropagateToOtherThreads` だけは、束縛したスコープの中から `ExecutorService` に処理を渡し、渡した先のスレッドで機能ID が見えないことを確かめます。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[機能ID]** |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ 有効（`FUNC_INGEST` に束縛） | ◯ | ◯ |   | ◯ | ◯ |   | ◯ | ◯ |
| IN | IN-1.2 | └ 有効（`FUNC_SFTP_A_ROOT` に束縛） | ◯ |   | ◯ | ◯ |   |   |   |   |
| IN | IN-1.3 | └ 無効（束縛のスコープを抜けた後） |   |   |   |   |   | ◯ |   |   |
| IN | IN-2 | **[スレッド]** |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ プラットフォームスレッド |   |   |   |   |   |   |   |   |
| IN | IN-2.1.1 | 　└ 呼び出し元の 1 スレッド |   |   |   |   | ◯ | ◯ |   |   |
| IN | IN-2.1.2 | 　└ 2 スレッドで同時に、異なる機能ID | ◯ | ◯ | ◯ | ◯ |   |   |   |   |
| IN | IN-2.2 | └ 仮想スレッド |   |   |   |   |   |   |   |   |
| IN | IN-2.3 | └ 束縛したスレッドから、別のスレッドへ処理を渡す（`ExecutorService#submit`） |   |   |   |   |   |   |   |   |
| IN | IN-2.3.1 | 　└ 渡す先がプラットフォームスレッド（`newSingleThreadExecutor`） |   |   |   |   |   |   | ◯ |   |
| IN | IN-2.3.2 | 　└ 渡す先が仮想スレッド（`newVirtualThreadPerTaskExecutor`） |   |   |   |   |   |   |   | ◯ |
| IN | IN-3 | **[処理の内容]** |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ 1 回の処理（一時領域 2 つの払い出し・書き・copy・move・読み・close） | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |
| IN | IN-3.2 | └ 同じ処理を 1 スレッドで 10 回くり返す | ◯ | ◯ | ◯ | ◯ |   |   |   |   |
| IN | IN-3.3 | └ 渡した先のスレッドで、自分の `FileSpaceManager` を開き、`currentSpace()` と、束縛した機能ID の領域への `write` を試す |   |   |   |   |   |   | ◯ | ◯ |
| OU | OU-1 | **[成功]** |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ 処理が例外なく終わる | ◯ |   |   |   |   |   |   |   |
| OU | OU-1.2 | └ 処理中に見える機能ID が、束縛したものと同じ（途中で変わらない） |   | ◯ | ◯ |   | ◯ |   |   |   |
| OU | OU-1.3 | └ 自分の機能ID領域の結果が、すべて自分の処理のもの（件数・名前・内容） |   | ◯ | ◯ |   |   |   |   |   |
| OU | OU-1.4 | └ プラットフォームスレッドで動く | ◯ |   |   |   |   |   |   |   |
| OU | OU-1.5 | └ 束縛したスレッドでは、`currentSpace()` が束縛した機能ID の領域を返す |   |   |   |   |   |   | ◯ | ◯ |
| OU | OU-2 | **[一時領域]** |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ 払い出した一時領域の ID がすべて異なる（件数が合う） |   |   |   | ◯ |   |   |   |   |
| OU | OU-2.2 | └ 処理の後に、一時領域がすべて消えている |   |   |   | ◯ |   |   |   |   |
| OU | OU-3 | **[束縛の範囲]** |   |   |   |   |   |   |   |   |
| OU | OU-3.1 | └ スコープを抜けると、機能ID は束縛されていない |   |   |   |   |   | ◯ |   |   |
| OU | OU-3.2 | └ 渡した先のスレッドでは、機能ID が束縛されていない |   |   |   |   |   |   | ◯ | ◯ |
| OU | OU-3.3 | └ 渡した先のスレッドでは、`currentSpace()` が `SpaceAccessDeniedException` になる |   |   |   |   |   |   | ◯ | ◯ |
| OU | OU-3.4 | └ 渡した先のスレッドでは、束縛した機能ID の領域へ書けず（`SpaceAccessDeniedException`）、ファイルもできない |   |   |   |   |   |   | ◯ | ◯ |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `batchJobsOnPlatformThreadsOperateOnlyOnTheirOwnFunctionSpace`（両方のジョブ） — 2 つのプラットフォームスレッドの処理が、例外なく終わる。同じ失敗の記録を見るので 1 列（スレッドの中の失敗を集める → 失敗がない）
- C02: `batchJobsOnPlatformThreadsOperateOnlyOnTheirOwnFunctionSpace`（`FUNC_INGEST` のジョブ） — 処理中の機能ID が変わらず、自分の機能ID領域の結果は 10 件とも自分のもの。同じジョブの結果を見るので 1 列（処理中に見えた機能ID → 結果のファイルの件数・名前・内容）
- C03: `batchJobsOnPlatformThreadsOperateOnlyOnTheirOwnFunctionSpace`（`FUNC_SFTP_A_ROOT` のジョブ） — 同上。同じジョブの結果を見るので 1 列（処理中に見えた機能ID → 結果のファイルの件数・名前・内容）
- C04: `batchJobsOnPlatformThreadsOperateOnlyOnTheirOwnFunctionSpace`（一時領域） — 40 個の一時領域が払い出され、すべて消えている。一連の流れとして 1 列（処理の中の払い出し → ID の数 → 処理の後の一時領域のルート）
- C05: `bindingDoesNotLeakOutsideTheScope`（スコープの中） — 処理中に束縛した機能ID が見える
- C06: `bindingDoesNotLeakOutsideTheScope`（スコープを抜けた後） — 機能ID は束縛されていない
- C07: `bindingDoesNotPropagateToOtherThreads`（プラットフォームスレッドへ渡す） — 渡した先では機能ID が束縛されておらず、`currentSpace()` も、束縛した機能ID の領域への書き込みも拒否される。一連の流れとして 1 列（束縛したスレッドで `currentSpace()` → 別のスレッドへ渡す → 渡した先の束縛の有無・`currentSpace()` の拒否・`write` の拒否 → ファイルができない）
- C08: `bindingDoesNotPropagateToOtherThreads`（仮想スレッドへ渡す） — 同上。一連の流れとして 1 列（束縛したスレッドで `currentSpace()` → 別のスレッドへ渡す → 渡した先の束縛の有無・`currentSpace()` の拒否・`write` の拒否 → ファイルができない）

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [機能ID]：束縛のない状態（IN-1.3）は、束縛が漏れないことを見る C06 だけで、束縛なしで処理を呼ぶ列はありません。C07・C08 の渡した先のスレッドは束縛のない状態ですが、束縛したのは親のスレッドなので、IN-1.1 に ◯ を付けています。
  - [スレッド]：IN-2.2（仮想スレッド）で `PropagationWorkload.process` を動かすのは `WebPropagationTest` の範囲です。IN-2.3（別のスレッドへ渡す）は C07・C08 で、`ExecutorService#submit` だけです。
- 1 つの `@Test` に入っている独立した検証は、列に分けています。3 メソッドで 8 列です。1 列にまとめた判断は対応表に書いています。C01〜C04 は 1 回の実行の結果を、検証の単位（全体の成否・機能IDごとの結果・一時領域）ごとに分けています。C07・C08 は、渡す先の実行器ごとに分けています。
- C01 の OU-1.4 は、スレッドの中の `assertFalse(isVirtual())` の失敗を `failure` に集めて、`assertNull(failure.get())` で見ています。
- アサーションの弱い列：
  - C02・C03 の OU-1.3 は、自分の機能ID領域の `results/` の中だけを見ています。相手の機能ID領域にファイルを作っていないことは、相手の列の検証（相手の領域の結果がすべて相手のもの）で間接に分かります。
  - C04 の OU-2.1 は、ID の数（40）で見ていて、どの処理が払い出したかは区別していません。
  - C05 は、処理の戻り値（処理中の機能ID）だけを見ていて、ファイルの結果は見ていません。
  - C07・C08 の OU-3.3・3.4 は、例外の型だけを見ていて、拒否の文は確かめていません。OU-3.4 のファイルができないことは、2 列の後にまとめて 1 回だけ確かめます。
- このクラスでは ◯ が付かない行：
  - IN-2.2（仮想スレッド）：【他クラス】`WebPropagationTest.concurrentRequestsOperateOnlyOnTheirOwnFunctionSpace` で確かめています（範囲：仮想スレッドの実行器で動く `HttpServer` に、2 つの機能ID の 30 件のリクエストを同時に送る。処理は同じ `PropagationWorkload.process`）。
