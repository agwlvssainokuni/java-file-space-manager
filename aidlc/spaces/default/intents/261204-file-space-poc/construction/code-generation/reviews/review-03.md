## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-04T18:27:54Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | src/main/java/com/example/filespace/SpacePath.java > `public interface SpacePath`（非 sealed）／ src/main/java/com/example/filespace/PathGuard.java > `resolveEntry`, `checkInside` | `SpacePath` は誰でも実装できる公開インターフェースで、`..` などの検証（FR1.2）は `SpacePathSupport.create` の中にしかない。マネージャ側は受け取った `relativePath()` を再検証しない。コードを追った限り（実行はしていない）、利用側が `relativePath()` に `a/..` を返す独自実装を渡すと、`delete` の `resolveEntry` は親 `a` を解決したあと末尾 `..` を字句的に連結するだけで `checkInside` を通る。`root.equals(entry)` も字句比較なので `root/a/..` は領域ルートと判定されず、ルートの中身とルート自体を削除できる。`move` の送信元でも同様に領域ルート禁止（FR5.6）をすり抜けうる。「アプリ層に不正な SpacePath を作らせない」という構造的排除が、型の閉じ方に依存している。NFR1 のテストにこの経路はない。 | `SpacePath` を sealed にして実装を `SpacePathSupport` の中に閉じる（仕様書 3 のシグネチャから `sealed` を足すだけで済む）。できない場合は、`DefaultFileSpaceManager` が受け取った `SpacePath` の `relativePath()` を `SpacePathSupport.validate` で再検証する。あわせて `PathGuard.resolveEntry` で末尾要素が `.` または `..` なら拒否する。回帰テストとして、独自実装の `SpacePath`（`a/..`）で `delete` / `move` がルートに届かないことを加える。 | Resolved (reviewer) |
| R-02 | Minor | src/main/java/com/example/filespace/DefaultFileSpaceManager.java > `newInputStream` / `newOutputStream`（`Files.newInputStream(real, NOFOLLOW)`） | 開く対象が通常ファイルかを確かめていない。領域内に FIFO やデバイスファイルが置かれていると、`newInputStream` が無期限にブロックしうる。`listFiles` と `copyTree` は通常ファイル以外を除外・拒否しているので、扱いが揃っていない。領域内に書き込めるのがこのアプリだけなら起きにくい。 | 開く前に `BasicFileAttributes.isRegularFile()` を確かめて、通常ファイル以外は拒否する。見送るなら、設計メモの限界（TOCTOU の節）に、特殊ファイルを開く場合の挙動を 1 行足す。 | Resolved (reviewer) |
| R-03 | Minor | src/main/java/com/example/filespace/DefaultFileSpaceManager.java > `close()` | 削除に失敗した一時領域も `issuedTemps.clear()` で表から消える。`SpaceIoException` を受けた呼び出し側が再試行する手段がなく、残ったディレクトリは `@temp` 配下に残り続ける。FR2.5 の文面（残りを試みて最後に例外）は満たしている。 | PoC では許容できる。本番化する場合に備えて、設計メモの判断材料に「削除失敗時に残る一時領域の掃除方法（起動時の掃除など）」を足す。 | Resolved (reviewer) |
| R-04 | Minor | src/main/java/com/example/filespace/PathGuard.java > `resolveEntry` の Javadoc | 追記した「多重の防御」の段落が `@param relativePath` と `@return` の間に挟まっており、Javadoc の構造が崩れている。`@return` の説明が段落の後ろにずれて読める。動作には影響しない。 | 段落を `@param` より前（説明文の部分）へ移す。 | Resolved (reviewer) |
| R-05 | Minor | src/main/java/com/example/filespace/DefaultFileSpaceManager.java > `newInputStream` / `newOutputStream` | 通常ファイルの確認から open までの間に対象を FIFO やリンクへ差し替える競合（TOCTOU）は残る。`NOFOLLOW` でリンクは防げるが、FIFO への差し替えはブロックの可能性がある。同じ領域を同時に書き換える別プロセスがいる場合の話で、PoC の脅威モデルの外と考えられる。 | design-notes の限界に 1 行記録する程度でよい（任意）。 | Resolved (reviewer) |

> R-04 Reviewer note: `PathGuard.resolveEntry` の Javadoc で「多重の防御」の段落が説明部（`@param` の前）に移っている。`@param`、`@return`、`@throws` の順も正しい。

> R-05 Reviewer note: `docs/design-notes.md` §8.2 の「限界」に、確認から open までの TOCTOU が残ること、PoC の脅威の外であることが 1 行で書かれ、3 章の TOCTOU への参照もある。

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| `./gradlew test --tests 'com.example.filespace.*'` | BUILD SUCCESSFUL in 539ms。`:test UP-TO-DATE`（compileJava、compileTestJava も UP-TO-DATE） | 入力に変更がないため、Gradle が前回の成功結果を再利用した。今回の実行でテストを走らせ直してはいない。Step 16 は Javadoc とドキュメントだけの変更で、ふるまいを変えていない。 |

### Summary

R-04 と R-05 はどちらも反映済みで、新しい指摘はない。テストの実行結果は Gradle のキャッシュによる UP-TO-DATE なので、最新の実行ではないことを承認時に踏まえてほしい。
