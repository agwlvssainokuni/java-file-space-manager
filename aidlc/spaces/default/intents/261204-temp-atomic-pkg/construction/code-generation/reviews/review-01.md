## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-04T19:28:33Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261204-temp-atomic-pkg/construction/code-generation/code-summary.md > オーバーヘッドの計測、docs/design-notes.md > 6.2 | copy のオーバーヘッドは素の Files の約 1.4 倍から約 4.36 倍に増えた（追加時間は約 75 µs から約 710 µs）。設計メモ 6.2 の表は変更前の数値のままで、新しい数値を反映するかは未決のままである。コード上の理由も 1 つ見える。`copy` は `ensureTransferable` でツリーを 1 回歩き、続けて `copyTree` でもう 1 回歩く。その後に一時名の作成、ハードリンク、削除が続く。PoC 要件 NFR2 は許容値を設けず計測と記録のみとしているので、4.36 倍は不合格ではない。ただし、設計メモは判断材料の記録であり、いまは古い数値を載せている。 | 承認の前に、新しい計測値を設計メモ 6.2 に記録するか、記録しないと決めるかを人が選ぶ。コストを下げたい場合は、予約名の検査を `copyTree` の走査に統合して歩く回数を 1 回にする案がある。 | New |
| R-02 | Minor | src/main/java/cherry/filespace/DefaultFileSpaceManager.java > installFile / copyAtomically / ensureTransferable | ハードリンクの作成後に一時名を削除できなかった場合、コピー先は完成しているのに `SpaceIoException` を投げる。cross-FS の move フォールバックでは、この例外は `catch (IOException)` に捕まらずにそのまま伝わる。その結果、元は削除されず、宛先は残る。さらに一時名の残骸は、予約接頭辞のため API からは見えず、パス指定でも触れない。同じディレクトリを含む親ディレクトリは、以後の copy / move が `ensureTransferable` で拒否され続ける（親の `delete` は走査するので可能）。要件は異常終了時の残骸の掃除を対象外としており、`copyAtomically` は削除をもう一度試みるので、これは設計どおりの限界である。ただし設計メモが、この副作用（親ディレクトリが copy / move できなくなること）まで書いているかは確認していない。 | 設計メモの限界の記述に、次の 2 点が含まれているかを確かめ、足りなければ追記する。(1) 一時名の残骸があるディレクトリは copy / move できなくなる。(2) 削除失敗時は宛先が完成した状態で例外になる。 | New |
| R-03 | Minor | src/main/java/cherry/filespace/SpacePathSupport.java > isReservedName | 予約接頭辞の判定は大文字小文字を区別する `startsWith` である。大文字小文字を区別しないファイルシステム（macOS の標準設定など）では、`.FILESPACE-TMP-<uuid>` が予約名と同じ実体を指す。ただし UUID は推測できないので、現実の悪用は考えにくい。検証は一時名の他の主体による再利用ではなく、名前の衝突だけを対象にしている。 | 対応は任意。気になる場合は、判定を大文字小文字無視にして、テストを 1 件足す。しないなら、設計メモに既知の限界として 1 行書く。 | New |
| R-04 | Minor | src/main/java/cherry/filespace/DefaultFileSpaceManager.java > installFile（catch UnsupportedOperationException \| FileSystemException） | ハードリンクが失敗したときの切り替えは、`FileAlreadyExistsException` 以外のすべての `FileSystemException`（`AccessDeniedException` など）で起きる。切り替え先の「存在確認 → 付け替え」には、上書きが起きうる競合が残る。これは要件 FR2.2 の文言どおりであり、設計メモへ記録することも求めているので、不具合ではない。権限エラーのような、ハードリンク非対応と無関係な失敗でも、安全性の低い方法に静かに降りる点だけを、承認時に承知しておいてほしい。 | 現状のままでよい。気になる場合は、切り替えの条件を絞る案を別の作業で検討する。 | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| `./gradlew test --tests 'cherry.filespace.*'` | BUILD SUCCESSFUL（`:test` が実行され、失敗なし） | 単体テストの手順に書かれたコマンドをそのまま実行して成功した。コンパイルは UP-TO-DATE で、`:test` は実行された。 |
| `git grep -n 'com\.example' -- . ':!aidlc'` | 0 件 | `aidlc/` の外には旧パッケージ名が残っていない。FR3.3 の受け入れ条件を満たす。 |
| 権限判定のコード確認（`checkTransfer`、`isOwn`、`isListableOther`、`rootOf`、`TransferPolicy`、`FileSpacesConfig`） | 問題なし | 手作りの `TempSpace`（他インスタンス、未払い出し）は `issuedTemps` にないため拒否される。機能ID未束縛では、一時領域と機能ID領域の間は拒否され、一時領域どうしだけ通る。`@temp` を含む許可ルールは設定の構築で `IllegalArgumentException` になる。`listFiles` は現在の機能IDとの間のルールだけで判定する。他の機能ID領域への bypass は見つからなかった。 |

### Summary

一時領域の権限判定、一時名を経由するアトミックなコピー、パッケージ名の変更は、要件 FR1〜FR3 のとおりに実装されており、テストも成功した。権限の迂回、削除してはいけないものを消す後始末、予約接頭辞の抜け道は、コードを読んだ範囲では見つからなかった。指摘は Minor だけである。人が確認するのは、copy のオーバーヘッド増（約 4.36 倍）を設計メモにどう記録するかと、一時名の残骸の副作用を限界として書くかどうかである。
