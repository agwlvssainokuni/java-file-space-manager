# 意図の記述：Spring Boot への組み込みの事例プロジェクト

## Sources

- [desc] Initial description: "本機能をSpring Bootのプロジェクトへ組み込むときの事例プロジェクトを作るのはあり？\n置き場所：同じリポジトリの examples/ (Recommended)\n範囲：最小限 (Recommended)"
- [Q1]〜[Q7]：`intent-capture-questions.md` の確認済みの回答

## Problem Statement

- 依頼は、この基盤を Spring Boot のプロジェクトへ組み込むときの事例プロジェクトを作ることである。置き場所は同じリポジトリの `examples/` で、範囲は最小限とする。[desc]
- 解決したい問題は、組み込み方が README の説明だけでは伝わりにくいことである。次の 3 つを、動くコードで示す。[Q1]
  - 設定から Bean を作る方法 [Q1]
  - リクエストごとに機能ID を束縛する方法 [Q1]
  - 例外を HTTP に変換する方法 [Q1]

## Target Customer

- この基盤を Spring Boot のアプリに組み込む開発者。基盤の開発者が、API の使い勝手を確かめる目的にも使う。[Q2]

## Success Metrics

- 事例アプリがビルドでき、MockMvc の結合テストと ArchUnit のルールのテストが合格する。[Q3]
- README から事例へたどれる。[Q3]
- 基盤の本体のビルドとテスト（229 件）が、変わらず合格する。[Q3]

## Initiative Trigger

- 使い勝手の改善と、利用者への説明（機会）である。[Q4]

## Initial Scope Signal

- Workflow-selected scope：`bugfix`（workflow-selected。承認した計画の土台）[scope]
- 今回入れないもの（本人が確認した製品の境界）：[Q7]
  - Spring Boot の自動設定ライブラリ（starter） [Q7]
  - WebFlux [Q7]
  - バッチの例 [Q7]
  - 画面 [Q7]
  - 認証 [Q7]
  - CI への組み込み [Q7]
  - 事例の公開・配布 [Q7]

## Assumptions & Open Questions

None.
