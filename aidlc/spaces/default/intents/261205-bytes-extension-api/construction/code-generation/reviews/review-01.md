## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-05T01:36:00Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | src/test/java/cherry/filespace/BytesOperationsTest.java 全体、docs/design-notes.md 14.3 の最後の項目 | design-notes 14.3 は「対象が領域内のシンボリックリンクなら、リンク先のファイルを置き換える（リンク自体は残る）」と明記しているが、これを確かめるテストがない。実装は `PathGuard.resolveFollowing` が実パスを返すので、リンク先のファイルを置き換えてリンクは残り、`newOutputStream` と同じ振る舞いになる（コードを読んで確認）。ただし、文書に書いた約束がテストで守られていない。 | 領域内のファイルを指すシンボリックリンクに `write(..., true)` するテストを 1 件足す（リンクが残り、リンク先の内容が置き換わり、一時名が残らないことを確かめる）。足さない場合は、文書の記述を弱める。 | New |
| R-02 | Minor | src/test/java/cherry/filespace/BytesOperationsTest.java、src/main/java/cherry/filespace/DefaultFileSpaceManager.java の `writeAtomically` | 一時名の後始末のテストは、付け替えが失敗する経路（`AtomicMover` の差し替え）だけである。`Files.write` 自体が失敗する経路（一時名の作成後の書き込み失敗）の後始末は、テストされていない。実装は `catch (IOException or RuntimeException)` で一時名を削除するので正しく見えるが、FR4.5 の「どの失敗でも一時名を消す」を直接確かめるものがない。 | 書き込みの失敗を模擬する手段（例：一時名と同じ名前が既にある、または書き込み権限のないディレクトリ）で、一時名が残らないことを確かめるテストを足すか、この経路を未テストと記録する。 | New |
| R-03 | Minor | src/main/java/cherry/filespace/DefaultFileSpaceManager.java の `writeAtomically` の catch 節 | 後始末の対象が `IOException` と `RuntimeException` だけで、`Error`（`OutOfMemoryError` など）では一時名が残る。巨大な `data` の書き込み中に起きうる。一時名の残骸は design-notes 14.6 の限界（以後のその階層の copy と move の拒否）につながる。 | `Error` でも後始末するよう `Throwable` で受けて再送出する形にするか、`Error` では後始末しないことを 14.6 に一文で書く。 | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| `./gradlew test --offline --tests 'cherry.filespace.SpacePathTest' --tests 'cherry.filespace.BytesOperationsTest'` | BUILD SUCCESSFUL（タスクは UP-TO-DATE。直前の実行結果を再利用） | 新しいテストは合格している。UP-TO-DATE のため再実行はしていないが、ソースとテストに変更がないことの確認になる。 |
| 静的確認（`git diff 9804759..HEAD`、`SuppressWarnings` と `NullAway` の検索） | 抑制の追加なし | 変更したメインコードとテストに NullAway や Error Prone の抑制はない。 |

### Summary

セキュリティと原子性の観点で重大な欠陥は見つからなかった。`write` は `PathGuard.resolveFollowing` で実パスを解決してから領域ルートを検査し、一時名を実パスの親ディレクトリに作る（`resolveSibling`）ので、移動は同じディレクトリ内で完結して領域外へ出ない。領域ルートは、既存ディレクトリ判定で `SpaceAccessDeniedException` になる。R-03 の順序（`data` の null 検査が先）、R-01（置き換えの失敗は `SpaceIoException` で、フォールバックなし）、R-04（上限の差し替えはパッケージ内のみ）は計画どおり実装されている。`readUpTo` は上限と同じ長さ（成功）、上限より 1 長い（失敗）、上限 0 のどの境界でも正しく、`SpaceIoException` の原因は常に非 null である。`newInputStream` の分割は、例外の種類とメッセージを変えていない。指摘は、文書の約束とテストの隔たりに関する Minor 3 件だけである。
