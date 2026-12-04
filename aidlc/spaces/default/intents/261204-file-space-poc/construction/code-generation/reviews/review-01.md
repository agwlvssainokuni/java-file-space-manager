## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-04T18:06:54Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | src/main/java/com/example/filespace/SpacePath.java > `public interface SpacePath`（非 sealed）／ src/main/java/com/example/filespace/PathGuard.java > `resolveEntry`, `checkInside` | `SpacePath` は誰でも実装できる公開インターフェースで、`..` などの検証（FR1.2）は `SpacePathSupport.create` の中にしかない。マネージャ側は受け取った `relativePath()` を再検証しない。コードを追った限り（実行はしていない）、利用側が `relativePath()` に `a/..` を返す独自実装を渡すと、`delete` の `resolveEntry` は親 `a` を解決したあと末尾 `..` を字句的に連結するだけで `checkInside` を通る。`root.equals(entry)` も字句比較なので `root/a/..` は領域ルートと判定されず、ルートの中身とルート自体を削除できる。`move` の送信元でも同様に領域ルート禁止（FR5.6）をすり抜けうる。「アプリ層に不正な SpacePath を作らせない」という構造的排除が、型の閉じ方に依存している。NFR1 のテストにこの経路はない。 | `SpacePath` を sealed にして実装を `SpacePathSupport` の中に閉じる（仕様書 3 のシグネチャから `sealed` を足すだけで済む）。できない場合は、`DefaultFileSpaceManager` が受け取った `SpacePath` の `relativePath()` を `SpacePathSupport.validate` で再検証する。あわせて `PathGuard.resolveEntry` で末尾要素が `.` または `..` なら拒否する。回帰テストとして、独自実装の `SpacePath`（`a/..`）で `delete` / `move` がルートに届かないことを加える。 | New |
| R-02 | Minor | src/main/java/com/example/filespace/DefaultFileSpaceManager.java > `newInputStream` / `newOutputStream`（`Files.newInputStream(real, NOFOLLOW)`） | 開く対象が通常ファイルかを確かめていない。領域内に FIFO やデバイスファイルが置かれていると、`newInputStream` が無期限にブロックしうる。`listFiles` と `copyTree` は通常ファイル以外を除外・拒否しているので、扱いが揃っていない。領域内に書き込めるのがこのアプリだけなら起きにくい。 | 開く前に `BasicFileAttributes.isRegularFile()` を確かめて、通常ファイル以外は拒否する。見送るなら、設計メモの限界（TOCTOU の節）に、特殊ファイルを開く場合の挙動を 1 行足す。 | New |
| R-03 | Minor | src/main/java/com/example/filespace/DefaultFileSpaceManager.java > `close()` | 削除に失敗した一時領域も `issuedTemps.clear()` で表から消える。`SpaceIoException` を受けた呼び出し側が再試行する手段がなく、残ったディレクトリは `@temp` 配下に残り続ける。FR2.5 の文面（残りを試みて最後に例外）は満たしている。 | PoC では許容できる。本番化する場合に備えて、設計メモの判断材料に「削除失敗時に残る一時領域の掃除方法（起動時の掃除など）」を足す。 | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| `./gradlew test --tests 'com.example.filespace.*'` | BUILD SUCCESSFUL（`compileJava` 等は UP-TO-DATE、`:test` は実行）。`build/test-results/test/*.xml` の集計は 131 件・skipped 0・failures 0・errors 0 | 報告されたテスト件数と一致する。NFR1 の攻撃パターン（`../`、デコード後 `..`、先頭 `/`、領域外リンク、他機能ID領域・第3領域間・他インスタンス一時領域・領域ルートの削除と move・リンクを含む再帰 copy / move）は、テストが通っていることを確認した。独自実装の `SpacePath` を渡すテストはない（`implements SpacePath` は `SpacePathSupport` の 1 件のみ）。 |
| ステージ定義の検証ツール | なし | 該当なし |

### Summary

境界検証は実パス基準（`toRealPath` ＋ 配下判定、存在しない対象は最も近い祖先まで解決）で、自領域の判定・転送の許可テーブル・領域ルートの削除/move 拒否・他インスタンスの一時領域の拒否・リンクを含む再帰 copy / move の拒否は、コード上も要件どおり実装されており、テスト 131 件は全件合格している。承認前に判断すべき点は、`SpacePath` が非 sealed のため FR1.2 の検証を迂回した独自実装を受け付けてしまい、`a/..` 経由でルート削除に届きうる 1 件（Major）で、sealed 化か再検証で小さく塞げる。TOCTOU は文書化済みの限界として評価対象から外した。Major が 2 件以下で Critical がないため、判定は READY とする。
