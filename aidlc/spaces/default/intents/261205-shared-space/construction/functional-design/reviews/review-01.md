## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-05T00:00:00Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261205-shared-space/construction/functional-design/functional-spec.md > WF5 事例 手順 1 | 例の `function-ids: [ingest]` の `ingest` は URL の接頭辞で、機能ID ではない。事例の機能ID は `func-ingest`、`func-report`（application.yml の `sample.spaces`）で、Q4 と BR7.1 は機能ID を書くと決めている。例のとおりに書くと、BR1.5 で起動に失敗する。 | 例を `function-ids: [func-ingest]` に直す。接頭辞との対応（`ingest` → `func-ingest`）を 1 行添える。 | New |
| R-02 | Minor | aidlc/spaces/default/intents/261205-shared-space/construction/functional-design/rules.md > BR4.7 と functional-spec.md > §1 型で分岐する箇所の一覧、WF3 | BR4.7 は共用領域に専用の拒否メッセージ（共用領域の ID と現在の機能ID だけ）を求める。ところが、拒否の文を出している `requireDirect`、`listFiles`、`checkTransfer` ①' の変更箇所が §1 の表にも WF3 にもない。実コードの `requireDirect` と `listFiles` の文は共通で、共用領域用に出し分ける場所が決まっていない。このままでは BR4.7 を満たす場所が実装者に伝わらず、テスト（§7 の「メッセージに一覧とパスが含まれない」）の対象も曖昧になる。 | 専用メッセージを出す場所（例：`requireDirect`、`listFiles`、手順 ①'）を §1 の変更箇所に書く。または、既存の共通メッセージのままにして BR4.7 を緩める。 | New |
| R-03 | Minor | aidlc/spaces/default/intents/261205-shared-space/construction/functional-design/functional-spec.md > WF3 と WF4 の判定表、§7 テストの方針 | §7 は「両方の表の各行をテストにする」と書くが、表に次の組み合わせがない。(a) 手で作った、設定にない ID の `SharedSpace`、(b) 閉じたマネージャでの `sharedSpace` と共用領域の操作と転送、(c) 許可された S と、設定にない機能ID の `FunctionSpace` の間の転送（`rootOf` で拒否される）、(d) S と他人の一時領域の間の転送（手順 ① で拒否される）、(e) 束縛されているが設定にない機能ID から S を操作する場合の転送。実コードでは拒否側に倒れるが、表に無いのでテストに落ちない。 | WF3 と WF4 の表に上の行を加える（結果と、拒否する手順）。 | New |
| R-04 | Minor | aidlc/spaces/default/intents/261205-shared-space/construction/functional-design/functional-spec.md > WF5 手順 3、rules.md > BR7.3 | `sharedSpace(id)` は許可を見ずにハンドルを返すので、事例では未定義が 404、許可されていないが 403 になる。許可されていない機能ID でも、共用領域の ID が存在するかを 404 と 403 の違いで調べられる。FR6.3 が決めた挙動で、基盤の安全性は損なわないが、ID の存在が漏れることは文書のどこにも書かれていない。 | design-notes か事例の README に、404 と 403 の分け方では共用領域の ID の存在が分かることを書く。実際のアプリでは、必要なら両方を同じ状態コードにするよう勧める。 | New |
| R-05 | Minor | aidlc/spaces/default/intents/261205-shared-space/construction/functional-design/traceability.json > upstream_ids と coverage | FR は全件が載っているが、NFR1〜NFR5 が一つも載っていない。NFR2（既存のテストが変更なしで合格）、NFR3（公開 API の差分と design-notes の記載）、NFR4（拒否側に倒れる）には、それぞれ BR1.9、§8、BR5.1 などの対応がある。NFR1（静的検査）と NFR3 の「公開 API の差分で確かめる」を受ける規則はない。 | NFR1〜NFR5 を `upstream_ids` と `coverage` に加え、対応する規則を書く。NFR1 と NFR3 の API 差分の確認は、規則（BR8 など）か検証の項目として置く。 | New |
| R-06 | Minor | aidlc/spaces/default/intents/261205-shared-space/construction/functional-design/rules.md > BR1.3 | 「null の要素を含めば拒否（IllegalArgumentException）」と書くが、`Set.copyOf` は null の要素に対して `NullPointerException` を投げる。検査の順を決めずに実装すると、例外の型が規則と食い違う。 | `Set.copyOf` の前に null の要素を検査して `IllegalArgumentException` にする、と順を書く。または、例外の型を `NullPointerException` と書き直す。 | New |

### Summary

実コードと突き合わせた結果、転送の判定（手順 ①' を ② の前に置くこと、④ の一般化、③ を一時領域どうしに限ること）に、許可の穴は見つかりませんでした。自領域でない共用領域は ①' で、設定にない ID や未束縛は `isOwn` が false になることで、拒否側に倒れます。型で分岐する箇所は、`switch` が 2 つと `instanceof` が 3 つで、実コードの一覧と一致します。設定の検証の順、ID の衝突、`@` の予約、種類をまたぐ重なりの検査も整合しています。指摘はすべて Minor で、事例の設定例の誤り、メッセージの変更箇所、表の行の不足、NFR の追跡の欠落です。実装の前に直せるので、READY とします。
