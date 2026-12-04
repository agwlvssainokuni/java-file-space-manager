## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-04T18:22:30Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | src/main/java/com/example/filespace/SpacePath.java > `public interface SpacePath`（非 sealed）／ src/main/java/com/example/filespace/PathGuard.java > `resolveEntry`, `checkInside` | `SpacePath` は誰でも実装できる公開インターフェースで、`..` などの検証（FR1.2）は `SpacePathSupport.create` の中にしかない。マネージャ側は受け取った `relativePath()` を再検証しない。コードを追った限り（実行はしていない）、利用側が `relativePath()` に `a/..` を返す独自実装を渡すと、`delete` の `resolveEntry` は親 `a` を解決したあと末尾 `..` を字句的に連結するだけで `checkInside` を通る。`root.equals(entry)` も字句比較なので `root/a/..` は領域ルートと判定されず、ルートの中身とルート自体を削除できる。`move` の送信元でも同様に領域ルート禁止（FR5.6）をすり抜けうる。「アプリ層に不正な SpacePath を作らせない」という構造的排除が、型の閉じ方に依存している。NFR1 のテストにこの経路はない。 | `SpacePath` を sealed にして実装を `SpacePathSupport` の中に閉じる（仕様書 3 のシグネチャから `sealed` を足すだけで済む）。できない場合は、`DefaultFileSpaceManager` が受け取った `SpacePath` の `relativePath()` を `SpacePathSupport.validate` で再検証する。あわせて `PathGuard.resolveEntry` で末尾要素が `.` または `..` なら拒否する。回帰テストとして、独自実装の `SpacePath`（`a/..`）で `delete` / `move` がルートに届かないことを加える。 | Resolved (reviewer) |
| R-02 | Minor | src/main/java/com/example/filespace/DefaultFileSpaceManager.java > `newInputStream` / `newOutputStream`（`Files.newInputStream(real, NOFOLLOW)`） | 開く対象が通常ファイルかを確かめていない。領域内に FIFO やデバイスファイルが置かれていると、`newInputStream` が無期限にブロックしうる。`listFiles` と `copyTree` は通常ファイル以外を除外・拒否しているので、扱いが揃っていない。領域内に書き込めるのがこのアプリだけなら起きにくい。 | 開く前に `BasicFileAttributes.isRegularFile()` を確かめて、通常ファイル以外は拒否する。見送るなら、設計メモの限界（TOCTOU の節）に、特殊ファイルを開く場合の挙動を 1 行足す。 | Resolved (reviewer) |
| R-03 | Minor | src/main/java/com/example/filespace/DefaultFileSpaceManager.java > `close()` | 削除に失敗した一時領域も `issuedTemps.clear()` で表から消える。`SpaceIoException` を受けた呼び出し側が再試行する手段がなく、残ったディレクトリは `@temp` 配下に残り続ける。FR2.5 の文面（残りを試みて最後に例外）は満たしている。 | PoC では許容できる。本番化する場合に備えて、設計メモの判断材料に「削除失敗時に残る一時領域の掃除方法（起動時の掃除など）」を足す。 | Resolved (reviewer) |
| R-04 | Minor | src/main/java/com/example/filespace/PathGuard.java > `resolveEntry` の Javadoc | 追記した「多重の防御」の段落が `@param relativePath` と `@return` の間に挟まっており、Javadoc の構造が崩れている。`@return` の説明が段落の後ろにずれて読める。動作には影響しない。 | 段落を `@param` より前（説明文の部分）へ移す。 | New |
| R-05 | Minor | src/main/java/com/example/filespace/DefaultFileSpaceManager.java > `newInputStream` / `newOutputStream` | 通常ファイルの確認から open までの間に対象を FIFO やリンクへ差し替える競合（TOCTOU）は残る。`NOFOLLOW` でリンクは防げるが、FIFO への差し替えはブロックの可能性がある。同じ領域を同時に書き換える別プロセスがいる場合の話で、PoC の脅威モデルの外と考えられる。 | design-notes の限界に 1 行記録する程度でよい（任意）。 | New |

> R-01 Reviewer note: 3 重で塞がれている。(1) `SpacePath` は `sealed` で、`permits` は `SpacePathSupport.DefaultSpacePath` のみ。この record のコンストラクタはパッケージ内限定なので、パッケージ外から検証を経ない値は作れない。(2) `DefaultFileSpaceManager` の `requireDirect` / `listFiles` / `checkTransfer` はすべて `revalidate` を通り、`relativePath()` が実パスへ届く前に必ず `SpacePathSupport.validate` で再検証される（source / target 両方）。(3) `PathGuard.resolveEntry` は末尾が `.` / `..` なら `InvalidSpacePathException` で拒否する。`relativePath()` をファイルシステムに渡す他の経路（`resolveFollowing` の呼び出し元）もすべて上記のいずれかを経由しており、再検証なしで届く場所は見つからなかった。`ForgedSpacePathTest` が delete / move / copy / newOutputStream / listFiles と `resolveEntry` 単体を回帰テストしている。

> R-02 Reviewer note: `newInputStream` は `readAttributes(NOFOLLOW)` で通常ファイルでなければ `SpaceAccessDeniedException`、`newOutputStream` は既存の対象が通常ファイルでなければ拒否する。`SpecialFileTest` が FIFO・ディレクトリ・FIFO へのリンクをブロックなしで拒否することを確かめている（`mkfifo` がない環境ではスキップ）。確認と open の間の差し替え（TOCTOU）は残るが、PoC の範囲では許容できる。

> R-03 Reviewer note: `docs/design-notes.md` の「限界（一時領域の残骸）」に、起動時の `@temp` 掃除、古いディレクトリの定期削除、`close()` 例外のログと監視、という 3 つの掃除方法を判断材料として追記済み。

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| `./gradlew test --tests 'com.example.filespace.*'` | `BUILD SUCCESSFUL in 2s`（`:test` 実行。`build/test-results/test` の XML 集計で tests=155, skipped=0, failures=0, errors=0） | 全テスト合格。ForgedSpacePathTest と SpecialFileTest を含む。 |
| 検証ツール | なし（ステージ定義に指定なし） | - |

### Summary

R-01 は sealed 化・管理側の再検証・`resolveEntry` の末尾要素拒否の 3 重で実際に塞がれており、他の `relativePath()` 経路にも再検証なしでファイルシステムに届く場所はなかった。R-02 / R-03 も反映済みで、テストは全件合格している。残るのは Javadoc の体裁と TOCTOU の記録のみ（いずれも Minor）。
