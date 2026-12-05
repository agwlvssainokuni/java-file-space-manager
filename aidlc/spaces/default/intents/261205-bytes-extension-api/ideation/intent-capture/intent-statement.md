# 意図の記述：SpacePath の拡張子メソッドと、FileSpaceManager の全部読む・全部書くメソッド

## Sources

- [desc] Initial description: "メソッド追加検討。SpacePath でファイル名の拡張子のみ、拡張子なしを取得するメソッド。FileSpaceManagerに全部読んでbyte[]返却、byte[]を全部書くメソッド。\n推奨どおりでワークフロー始めて"
- [scope] Workflow-selected scope: `poc`.
- [Q1]〜[Q7]：`intent-capture-questions.md` の確認済みの回答

## Problem Statement

- 依頼は、`SpacePath` にファイル名の拡張子だけを返すメソッドと拡張子を除いた名前を返すメソッドを、`FileSpaceManager` にファイルを全部読んで `byte[]` を返すメソッドと `byte[]` を全部書くメソッドを、それぞれ追加することである。[desc]
- 解決したい問題は、呼び出し側の定型のコードである。全部読む・全部書くにもストリームを開いて閉じる必要があり、拡張子を取り出すにもファイル名の文字列を自分で切る必要がある。[Q1]

## Target Customer

- この基盤を使うアプリの開発者（API を呼ぶ側）。[Q2]

## Success Metrics

- 4 つのメソッドが追加されている。[Q3]
- 既存のテストがすべて合格する。[Q3]
- 新しいメソッドの振る舞い（拡張子の切り方、全部読む・全部書く、権限と領域外への到達の拒否）が、テストで確かめられている。[Q3]

## Initiative Trigger

- 使い勝手の改善（機会）である。不具合への対応ではない。[Q4]

## Initial Scope Signal

- Workflow-selected scope：`poc`（workflow-selected）[scope]
- 今回入れないもの（本人が確認した製品の境界）：文字コードを指定して文字列で読み書きするメソッド（`readString` / `writeString`）、読み込みのサイズ上限を渡す引数、既存のストリームのメソッドの変更。[Q7]

## Assumptions & Open Questions

None.
