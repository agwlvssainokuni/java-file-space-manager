# Intent Capture — 確認事項

## Sources

- [desc] Initial description: "本機能をSpring Bootのプロジェクトへ組み込むときの事例プロジェクトを作るのはあり？\n置き場所：同じリポジトリの examples/ (Recommended)\n範囲：最小限 (Recommended)"
- [scope] Workflow-selected scope: `bugfix`.
- [memory:M1] `aidlc/spaces/default/memory/team.md#Corrections`: "選択肢を示すときは、AI の推奨（Recommended）とその理由もあわせて示す。 (learned 2026-12-04)"

依頼と、チャットで合意したこと（置き場所は `examples/`、範囲は最小限、Spring MVC）を意図として記録するための確認です。各問に、私の推奨（Recommended）とその理由を付けています（[memory:M1]）。Spring Boot の版や Filter の作りなど、組み込み方の細かな決めごとは、要件定義と設計で確認します。

## Q1. [プロダクト] 解決したい問題

A. この基盤を Spring Boot のアプリに組み込む方法を、動くコードで示す。具体的には、設定から Bean を作る方法、リクエストごとに機能ID を束縛する方法、例外を HTTP に変換する方法。今は README の説明しかなく、組み込み方が伝わりにくい。 — (Recommended) チャットで、組み込み方の「答え合わせ」と、API の使い勝手の確認を目的にすると合意したため。
B. Spring Boot との統合ライブラリ（自動設定）を作る。
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q2. [プロダクト] 誰のためか

A. この基盤を Spring Boot のアプリに組み込む開発者（基盤の利用者）。基盤の開発者が API の使い勝手を確かめる目的にも使う。 — (Recommended) 事例は利用者が真似るためのもので、作る過程で API の使い勝手も確かめられるため。
B. 基盤の開発者だけ（内部の検証用）。
C. Not identified
X. Other (please specify)

[Answer]: A

## Q3. [プロダクト] 成功の基準

A. 次の 3 点を満たすこと。 — (Recommended) 事例が「動き」「正しく使われていることが確かめられ」「本体に影響しない」ことを、すべて確かめられるため。
   - 事例アプリがビルドでき、結合テスト（MockMvc）と ArchUnit のルールのテストが合格する。
   - README から事例へたどれる。
   - 基盤の本体のビルドとテスト（229 件）が、変わらず合格する。
B. 事例アプリがビルドできて起動すること（テストは問わない）。
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [プロダクト] きっかけ

A. 使い勝手の改善と、利用者への説明（機会）。 — (Recommended) 不具合や外部の要請ではなく、導入しやすくするための追加だから。
B. 特定のプロジェクトへの導入が決まっている。
C. Not applicable
X. Other (please specify)

[Answer]: A

## Q5. [プロダクト] 関係者と、決める人

A. 依頼者本人だけ。本人が範囲と優先度を決める。 — (Recommended) これまでのワークフローと同じであるため。
B. ほかの関係者がいる（Other に書いてください）。
C. Not identified
X. Other (please specify)

[Answer]: A

## Q6. [プロダクト] 報告の決まり

A. None（承認の段階ごとの確認だけ）。 — (Recommended) これまでどおり、段階ごとの承認で足りるため。
B. 定期的な報告が要る。
X. Other (please specify)

[Answer]: A

## Q7. [プロダクト] 今回入れないもの

A. 次のものは入れない。 — (Recommended) チャットで範囲を「最小限」と合意したため。保守の手間を小さく保つため。
   - Spring Boot の自動設定ライブラリ（starter）
   - WebFlux
   - バッチやスケジュール処理の例
   - 画面（UI）
   - 認証（機能ID は簡単な方法で受け取る）
   - CI への組み込み
   - 事例の公開・配布
B. None（入れないものは特にない）
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- 問題（Q1）：この基盤を Spring Boot のアプリに組み込む方法（設定から Bean、リクエストごとの機能ID の束縛、例外の HTTP への変換）を、動くコードで示す。
- 対象（Q2）：基盤を Spring Boot に組み込む開発者。基盤の開発者が API の使い勝手を確かめる目的にも使う。
- 成功の基準（Q3）：事例アプリがビルドでき、MockMvc と ArchUnit のテストが合格する。README から事例へたどれる。基盤の本体の 229 件が変わらず合格する。
- きっかけ（Q4）：使い勝手の改善と、利用者への説明。
- 関係者（Q5）：依頼者本人だけで、本人が範囲と優先度を決める。
- 報告（Q6）：なし（段階ごとの承認だけ）。
- 入れないもの（Q7）：自動設定ライブラリ（starter）、WebFlux、バッチの例、画面、認証、CI への組み込み、公開・配布。

- Looks correct
- Request changes

[Answer]: Looks correct
