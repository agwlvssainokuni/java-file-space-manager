# Intent Capture — 確認事項

## Sources

- [desc] Initial description: "メソッド追加検討。SpacePath でファイル名の拡張子のみ、拡張子なしを取得するメソッド。FileSpaceManagerに全部読んでbyte[]返却、byte[]を全部書くメソッド。\n推奨どおりでワークフロー始めて"
- [scope] Workflow-selected scope: `poc`.
- [memory:M1] `aidlc/spaces/default/memory/team.md#Corrections`: "- 選択肢を示すときは、AI の推奨（Recommended）とその理由もあわせて示す。 (learned 2026-12-04) <!-- cid:261204-file-space-poc:intent-capture:2bca4cced6f0d85c20a4fa4d60a93099b330b8560dc4afe3c37627d545b71b7a -->"

依頼の内容と、チャットで合意した推奨（拡張子の切り方、全部読む・全部書くメソッドの方針）を、意図として記録するための確認です。各問に私の推奨（Recommended）と理由を付けています（[memory:M1]）。細かな仕様（空ファイル、上書き、2GB を超える場合など）は、次の要件定義で確認します。

## Q1. [プロダクト] 解決したい問題

A. 呼び出し側の定型のコードを減らす。今は、全部読む・全部書くにもストリームを開いて閉じる必要があり、拡張子を取り出すにも `fileName()` の文字列を自分で切る必要がある。 — (Recommended) 依頼の 4 つのメソッドが、どれもこの手間を減らすものだから。
B. 既存の API に不具合があり、それを直す。
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q2. [プロダクト] 誰のためか

A. この基盤を使うアプリの開発者（API を呼ぶ側）。 — (Recommended) 追加するのは公開 API で、使うのはアプリの開発者だから。
B. 基盤そのものの開発者（内部の整理）。
C. Not identified
X. Other (please specify)

[Answer]: A

## Q3. [プロダクト] 成功の基準

A. 4 つのメソッドが追加され、既存のテストがすべて合格し、新しいメソッドの振る舞い（拡張子の切り方、全部読む・全部書く、権限と領域外への到達の拒否）がテストで確かめられていること。 — (Recommended) 確かめられる基準で、基盤の安全性（権限、トラバーサル耐性）を保つことも含むため。
B. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [プロダクト] きっかけ

A. 使い勝手の改善（機会）。 — (Recommended) 不具合や外部の要請ではなく、使いやすくするための追加だから。
B. 不具合や技術的負債への対応。
C. Not applicable
X. Other (please specify)

[Answer]: A

## Q5. [プロダクト] 関係者と、決める人

A. 依頼者本人だけ。本人が範囲と優先度を決める。 — (Recommended) これまでのワークフローも、本人だけで進めてきたため。
B. ほかの関係者がいる（Other に書いてください）。
C. Not identified
X. Other (please specify)

[Answer]: A

## Q6. [プロダクト] 報告の決まり

A. None（承認の段階ごとの確認だけ）。 — (Recommended) これまでどおり、各段階の承認で足りるため。
B. 定期的な報告が要る。
X. Other (please specify)

[Answer]: A

## Q7. [プロダクト] 今回入れないもの

A. 文字コードを指定して文字列で読み書きするメソッド（`readString` / `writeString`）、読み込みのサイズ上限を渡す引数、既存のストリームのメソッドの変更、は入れない。 — (Recommended) チャットで、必要になったら足すと合意したため。既存の API を変えないことで、利用側への影響をなくせるため。
B. None（入れないものは特にない）
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- 問題（Q1）：呼び出し側の定型のコード（ストリームの開閉、拡張子の切り出し）を減らす。
- 対象（Q2）：この基盤を使うアプリの開発者。
- 成功の基準（Q3）：4 つのメソッドが追加され、既存のテストがすべて合格し、新しいメソッドの振る舞い（拡張子の切り方、全部読む・全部書く、権限と領域外への到達の拒否）がテストで確かめられていること。
- きっかけ（Q4）：使い勝手の改善。
- 関係者（Q5）：依頼者本人だけで、本人が範囲と優先度を決める。
- 報告（Q6）：なし（段階ごとの承認だけ）。
- 入れないもの（Q7）：`readString` / `writeString`、読み込みのサイズ上限の引数、既存のストリームのメソッドの変更。

- Looks correct
- Request changes

[Answer]: Looks correct
