## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-04T19:46:50Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261204-temp-atomic-pkg/construction/code-generation/code-summary.md > オーバーヘッドの計測、docs/design-notes.md > 6.2 | copy のオーバーヘッドは素の Files の約 1.4 倍から約 4.36 倍に増えた（追加時間は約 75 µs から約 710 µs）。設計メモ 6.2 の表は変更前の数値のままで、新しい数値を反映するかは未決のままである。コード上の理由も 1 つ見える。`copy` は `ensureTransferable` でツリーを 1 回歩き、続けて `copyTree` でもう 1 回歩く。その後に一時名の作成、ハードリンク、削除が続く。PoC 要件 NFR2 は許容値を設けず計測と記録のみとしているので、4.36 倍は不合格ではない。ただし、設計メモは判断材料の記録であり、いまは古い数値を載せている。 | 承認の前に、新しい計測値を設計メモ 6.2 に記録するか、記録しないと決めるかを人が選ぶ。コストを下げたい場合は、予約名の検査を `copyTree` の走査に統合して歩く回数を 1 回にする案がある。 | Resolved (reviewer) |
| R-02 | Minor | src/main/java/cherry/filespace/DefaultFileSpaceManager.java > installFile / copyAtomically / ensureTransferable | ハードリンクの作成後に一時名を削除できなかった場合、コピー先は完成しているのに `SpaceIoException` を投げる。cross-FS の move フォールバックでは、この例外は `catch (IOException)` に捕まらずにそのまま伝わる。その結果、元は削除されず、宛先は残る。さらに一時名の残骸は、予約接頭辞のため API からは見えず、パス指定でも触れない。同じディレクトリを含む親ディレクトリは、以後の copy / move が `ensureTransferable` で拒否され続ける（親の `delete` は走査するので可能）。要件は異常終了時の残骸の掃除を対象外としており、`copyAtomically` は削除をもう一度試みるので、これは設計どおりの限界である。ただし設計メモが、この副作用（親ディレクトリが copy / move できなくなること）まで書いているかは確認していない。 | 設計メモの限界の記述に、次の 2 点が含まれているかを確かめ、足りなければ追記する。(1) 一時名の残骸があるディレクトリは copy / move できなくなる。(2) 削除失敗時は宛先が完成した状態で例外になる。 | Resolved (reviewer) |
| R-03 | Minor | src/main/java/cherry/filespace/SpacePathSupport.java > isReservedName | 予約接頭辞の判定は大文字小文字を区別する `startsWith` である。大文字小文字を区別しないファイルシステム（macOS の標準設定など）では、`.FILESPACE-TMP-<uuid>` が予約名と同じ実体を指す。ただし UUID は推測できないので、現実の悪用は考えにくい。検証は一時名の他の主体による再利用ではなく、名前の衝突だけを対象にしている。 | 対応は任意。気になる場合は、判定を大文字小文字無視にして、テストを 1 件足す。しないなら、設計メモに既知の限界として 1 行書く。 | Resolved (reviewer) |
| R-04 | Minor | src/main/java/cherry/filespace/DefaultFileSpaceManager.java > installFile（catch UnsupportedOperationException \| FileSystemException） | ハードリンクが失敗したときの切り替えは、`FileAlreadyExistsException` 以外のすべての `FileSystemException`（`AccessDeniedException` など）で起きる。切り替え先の「存在確認 → 付け替え」には、上書きが起きうる競合が残る。これは要件 FR2.2 の文言どおりであり、設計メモへ記録することも求めているので、不具合ではない。権限エラーのような、ハードリンク非対応と無関係な失敗でも、安全性の低い方法に静かに降りる点だけを、承認時に承知しておいてほしい。 | 現状のままでよい。気になる場合は、切り替えの条件を絞る案を別の作業で検討する。 | Unresolved |
| R-05 | Minor | src/test/java/cherry/filespace/AtomicCopyTest.java（予約名を扱うテスト全般） | R-03 の修正を確かめるテストがない。`src/test` の全体を大文字小文字を区別せず検索しても、`.filespace-tmp-` の大文字混じりの表記（例 `.FILESPACE-TMP-x`）は 1 件も出ない。`isReservedName` を元の `startsWith` に戻しても、テストは落ちない。 | `validate`（`ingest.path(".FILESPACE-TMP-x")` が `InvalidSpacePathException`）、`listFiles` の除外、配下に `.Filespace-Tmp-old` を含むディレクトリの copy / move の拒否について、大文字混じりの名前のテストを加える。 | New |

> R-01 Reviewer note: `copyTree` の走査の中で `rejectReserved` とシンボリックリンクの検査をするようになり、ツリーを 2 回歩かなくなった。送信元ルート自体は `dir.equals(src)` / `file.equals(src)` で除き、直下の子は検査の対象になる。拒否は一時名の作成より前、または一時名の中身をコピーしている最中に起きる。呼び出し側 `copyAtomically` の catch が削除するのは自分の `temp` だけで、宛先の最終名や他の主体のものには触れない。design-notes §6.2 の数値（約 4.4 倍）も更新されている。

> R-02 Reviewer note: design-notes §10.5 に、一時名の削除失敗（宛先は完成済みで、move のフォールバックでは送信元も残る）と、残骸のあるディレクトリの copy / move 拒否（回避は親の delete または作り直し）の 2 点が書かれた。コード（`installFile` の例外、`ensureTransferable`）の挙動と一致している。

> R-03 Reviewer note: `isReservedName` が `regionMatches(true, ...)` で大文字小文字を区別しない。使う箇所は `validate`、`listFiles` の除外、`rejectReserved`（`copyTree` と `ensureTransferable`）で、すべてこの 1 つの判定を通る。大文字小文字を区別する判定は残っていない。ただし、大文字小文字違いの名前を確かめるテストはない（下の新規指摘）。

> R-04 Reviewer note: `installFile` は、`FileAlreadyExistsException` 以外の `FileSystemException` で `installByMove`（存在確認してから移動）に切り替える。FR2.2 に従い意図して残したもので、変更は不要。

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| `./gradlew test --tests 'cherry.filespace.*'` | BUILD SUCCESSFUL（`:test` 実行、失敗なし） | 既存のテストはすべて通る。大文字小文字の違いを確かめるテストが無いことは、新規指摘のとおり。 |

### Summary

R-01〜R-03 の修正は実在し、走査の中の検査は一時名のみを後始末して宛先や他の主体のものに触れない。送信元ルート直下の子も検査される。大文字小文字を区別しない判定は 1 つのメソッドに集約されていて一貫している。残るのは R-03 に対応するテストが無いという Minor 1 件だけで、承認を妨げない。
