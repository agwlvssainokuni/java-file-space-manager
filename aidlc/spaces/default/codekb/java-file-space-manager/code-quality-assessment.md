# Code Quality Assessment — java-file-space-manager

## テスト

- テストクラス 18 個（`NullAwayProbeTest`、`archunit/FileSpaceArchRulesTest` を含む）。テストのアノテーション（`@Test`・`@ParameterizedTest`）は 141 個、展開後のテスト数は 203（`docs/design-notes.md` 13.5）。
- 対象：要件 FR1〜FR9、NFR1（トラバーサル攻撃パターン）、レビュー指摘 R-01〜R-07 の回帰、NullAway の効き目、配布用 ArchUnit ルールの検出。
- 実ファイルシステムを使う（`@TempDir`、シンボリックリンク、POSIX 権限、`mkfifo`）。前提がない環境では `assumeTrue` でスキップされる。
- カバレッジ：JaCoCo で報告する（下限なし）。2026-12-05 の計測で、main 全体の行 92.1%、分岐 87.7%（`docs/design-notes.md` 13.5）。

## リンター・静的解析

- `-Xlint:all -Werror`（全 `JavaCompile`）。Error Prone の標準チェックは全ソースセット、NullAway は main だけ。
- Spotless の `licenseHeader` で、すべてのソースのライセンスヘッダを検査する（`spotlessCheck` は `check` に含まれる）。コードの整形は加えていない。
- `@SuppressWarnings`、TODO / FIXME / HACK：なし。

## CI/CD

パイプラインの定義はない。ビルドとテストは手元の `./gradlew build` で行う（`README.md`）。

## ドキュメント

良い。`README.md` と `docs/design-notes.md`（設計判断、計測結果、既知の限界）があり、公開型・公開メソッドのすべてに日本語の Javadoc がある。

## 品質の簡易評価

| 観点 | 評価 | 根拠 |
|------|------|------|
| 命名 | good | 役割どおりの名前（`resolveFollowing`、`copyAtomically`、`ensureTransferable`） |
| 関数の大きさ | fair | `DefaultFileSpaceManager#checkTransfer`（約 45 行）、`#listFiles`（約 40 行）、`#move`（約 35 行）は長め |
| エラー処理 | good | `IOException` は必ず `SpaceIoException` に包み原因を保持。後始末の失敗は suppressed。握りつぶしはない |
| テストの有無 | good | 主要な経路と攻撃パターン、割り込みの模擬にテストがある |
| 重複 | fair | ツリー削除（`DefaultFileSpaceManager#deleteTree` と `OverheadBenchmark`） |
| 未使用のコード | fair | `TransferPolicy#allows` / `#hasAnyRule` の引数 `currentFunctionId` は判定に使わない（互換のため） |

## 技術的負債

1. `DefaultFileSpaceManager`（636 行）に責務が集まっている。2 メソッドを足すとさらに増える。
2. `Path#getParent()` / `#getFileName()` の null 確認が不揃い（`DefaultFileSpaceManager.java:131,140,465` は確認なし、`:191-192` と `PathGuard.java:56-58` は確認あり）。
3. `cherry.filespace` と `cherry.filespace.config` が相互に参照している。
4. 既知の限界：TOCTOU（`docs/design-notes.md` 8.2）、ディレクトリ付け替えの確認と移動の競合（10.2）、一時名の残骸の掃除なし（10.5）。
5. CI がない。

## このワークフローに関わる所見

このワークフロー（`bytes-extension-api`）の後続ステージのために、現状を記録する。行番号はコミット `abc3477` 時点のもの。

### A. `SpacePath` と `fileName()`（`extension()` / `baseName()` の土台）

- `SpacePath` は sealed で、許可する実装は `SpacePathSupport.DefaultSpacePath`（record）だけ（`SpacePath.java:31`、`SpacePathSupport.java:118`）。抽象メソッドを足しても利用側の実装は壊れない。`fileName()` から計算するなら、`SpacePath` の default メソッドにして実装を 1 か所にする選択肢もある。
- `fileName()` は最後の `/` の後ろの文字列で、領域ルートでは空文字（`SpacePathSupport.java:126-129`、`SpacePathTest.java:45`）。
- 要素の検証（`SpacePathSupport.java:63-94`）により、要素は空・`.`・`..` にならず、`/`・バックスラッシュ・NUL を含まず、予約接頭辞 `.filespace-tmp-`（大文字小文字を区別しない）で始まらない。一方、`.hidden`、`a..b`、`c...`、`a.` のような名前は作れる（`SpacePathTest.java:95` の `allowsDotsInsideNames`）。
- 合意した規則（最後のドットで分ける。先頭がドットの名前は拡張子なし。末尾が `.` の名前は拡張子なしで、`baseName` は `fileName` と同じ）に当てはめた例：

| `fileName()` | 拡張子 | `baseName()` |
|---|---|---|
| `report.csv` | `csv` | `report` |
| `archive.tar.gz` | `gz` | `archive.tar` |
| `README` | なし | `README` |
| `.hidden` | なし | `.hidden` |
| `.hidden.txt` | `txt` | `.hidden` |
| `a.` / `c...` | なし | `a.` / `c...` |
| `a..b` | `b` | `a.` |
| （領域ルート）空文字 | なし | 空文字 |

- 要件で決めること：拡張子を返す型（「なし」を空文字で表すか `Optional<String>` か）、拡張子にドットを含めるか、大文字小文字をそのまま返すか、領域ルートで例外にするか。既存の `fileName()` は領域ルートで空文字を返し例外にしないので、それに揃えるのが一貫する。
- テストは `SpacePathTest`（`@Test`・`@ParameterizedTest` 12 個）に足すのが自然。

### B. 読み込みの経路（`readAllBytes` の土台）

- `newInputStream`（`DefaultFileSpaceManager.java:157-176`）の手順：`requireDirect`（閉じていないか・再検証・自領域か、`:378-385`）→ `PathGuard.resolveFollowing`（実パスで境界を検証。リンクは領域内ならたどる）→ `readAttributes(real, NOFOLLOW)` → 通常のファイルでなければ `SpaceAccessDeniedException` → `Files.newInputStream(real, NOFOLLOW)`。存在しないファイルは属性の読み込みで `NoSuchFileException` になり、`SpaceIoException` に包まれる（`FileOperationsTest.java:108-115`）。
- 読み込みは自領域だけ（他の機能ID領域は `listFiles` しかできない）。`readAllBytes` も同じ権限にするのが一貫する。
- 2GB の判定には、手順の途中で読む `BasicFileAttributes#size()` が使える。検査と開く処理を private メソッドにまとめると、`newInputStream` と `readAllBytes` で共有できる。
- 注意：
  1. `InputStream#readAllBytes` と `Files#readAllBytes` は、配列の上限（JDK の実質の上限は `Integer.MAX_VALUE - 8`）を超えると `IOException` ではなく `OutOfMemoryError` を投げる。合意した「2GB を超えるファイルは `SpaceIoException`」は、読む前の明示的な判定で実現する必要がある。境界値（`Integer.MAX_VALUE` と `Integer.MAX_VALUE - 8` のどちらか）を要件で決める。
  2. サイズを見てから読み終わるまでの間にファイルが伸びる場合（TOCTOU）の扱いを決める。上限を超えたら打ち切って `SpaceIoException` にする読み方なら、`OutOfMemoryError` を避けられる。
  3. `SpaceIoException` は原因の `IOException` を必須にする（`SpaceIoException.java:35-37`。null なら `NullPointerException`）。2GB 超えのように I/O 例外が起きていない拒否でも、原因として `IOException` を作って渡す必要がある（`listFiles` が `NoSuchFileException` を作って渡すのと同じ形、`DefaultFileSpaceManager.java:122-127`）。
  4. 2GB を超えるファイルを実際に書くテストは重い。疎なファイル（サイズだけを伸ばす）を作るか、上限をパッケージ内で差し替えられるようにするかを、テストの方針で決める。テストのコードは `cherry.filespace` パッケージにあり、ArchUnit の配布ルールの検査対象（main と testFixtures の出力）には入らないので、テストで `Files` や `RandomAccessFile` を使うのは問題ない。

### C. 書き込みとアトミックなコピーの経路（`write(SpacePath, byte[], boolean)` の土台）

- `newOutputStream`（`DefaultFileSpaceManager.java:178-199`）の手順：`requireDirect` → `PathGuard.resolveFollowing` → 既存の対象が通常のファイルでなければ `SpaceAccessDeniedException`（`:183-185`）→ 親ディレクトリを作る（`:191-194`）→ `overwrite` なら `CREATE`・`TRUNCATE_EXISTING`・`WRITE`・`NOFOLLOW`、そうでなければ `CREATE_NEW`・`WRITE`・`NOFOLLOW` で開く。アトミックではなく、書きかけの内容が最終名で見える。
- copy のアトミックな経路（`copyAtomically`、`:491-510`）：
  - 一時名：`dst.resolveSibling(RESERVED_PREFIX + UUID.randomUUID())`（`:492`）。最終名と同じディレクトリに置くので、付け替えは同じファイルシステムの中の操作になる。`listFiles` は予約名を一覧に出さない（`:131-133`）。
  - ファイルの付け替え：`installFile`（`:519-533`）。`LinkCreator` で最終名を「無ければ作る」ハードリンクにし（既にあれば `FileAlreadyExistsException` で失敗、方法は切り替えない）、一時名を削除する。ハードリンク不可（`UnsupportedOperationException`、そのほかの `FileSystemException`）なら `installByMove` に切り替える。一時名の削除に失敗すると、最終名は完成したまま `SpaceIoException` になる（`docs/design-notes.md` 10.5）。
  - `installByMove`（`:539-544`）：最終名がないことを確かめてから `AtomicMover` で移す（確認と移動の間の競合は既知の限界、10.2）。
  - 失敗時：`IOException | RuntimeException` を捕まえ、一時名が残っていれば `deleteTree` で消し、後始末の失敗は suppressed に足して投げ直す（`:500-509`）。
  - `installFile` と `installByMove` は `Path` だけを取る private メソッドで、`copyTree` に依存しない。`write` の一時ファイルを `CREATE_NEW`・`WRITE`・`NOFOLLOW` で作って `byte[]` を書けば、`overwrite=false` の付け替えにはそのまま使える。
- `overwrite=true` の注意：
  1. 既存の `installFile` / `installByMove` は、どちらも最終名があれば失敗する。置き換えには別の付け替えが要る。
  2. `AtomicMover.DEFAULT` は `Files.move(..., ATOMIC_MOVE)` で `REPLACE_EXISTING` を付けない（`AtomicMover.java:36`）。`Files.move` の仕様では、`ATOMIC_MOVE` で移動先が既にあるとき置き換えるか失敗するかは実装依存である（POSIX の `rename` は通常のファイルを置き換える）。置き換えの方法を設計で決め、テストでは `AtomicMover` の差し替えで割り込みや失敗を模擬できる（`AtomicCopyTest.java:90-120` の観測用の差し替えが参考になる）。
  3. 置き換えでは実体（inode）が変わる。`newOutputStream(file, true)` の「その場で切り詰める」と違い、既存のファイルの権限・所有者・ほかのハードリンクは引き継がれない。
  4. 既存の対象が通常のファイルでない（ディレクトリ・FIFO など）場合は、`newOutputStream` に合わせて `SpaceAccessDeniedException` にするのが一貫する（`SpecialFileTest.java:68-77` と同じ形のテストが書ける）。
  5. 対象が領域内のシンボリックリンクの場合、`resolveFollowing` はリンク先の実パスを返すので、一時名はリンク先のディレクトリにでき、置き換わるのはリンク先のファイルである（リンク自体は残る）。`newOutputStream` と同じ結果になる。
- 例外の対応：既にある（`overwrite=false`）・書けない・付け替えの失敗は `SpaceIoException`、権限・領域外・通常のファイルでないものは `SpaceAccessDeniedException`、パスの規則違反は `InvalidSpacePathException`（`FileSpaceManager.java:87-96` の `newOutputStream` と同じ並び）。
- 永続性（`fsync`）は copy も行っていない。`write` で行うかは要件で決める。

### D. 新しいコードが満たす制約

| 制約 | 内容 | 根拠 |
|------|------|------|
| NullAway | main は `@NullMarked`（`package-info.java`）、`OnlyNullMarked=true`・`JSpecifyMode=true` で `ERROR`。null を返しうる値・変数には `@Nullable` を付け、使う前に確かめる。`Path#getParent()` などは既存コードに合わせて null を確かめる形にすると安全 | `build.gradle.kts:61-65,204-206`、`DefaultFileSpaceManager.java:191-192` |
| Error Prone と `-Xlint:all -Werror` | 警告 1 つでもビルドが失敗する。test と testFixtures でも Error Prone の標準チェックは有効（NullAway だけ `OFF`） | `build.gradle.kts:144-147,209-213` |
| Spotless のライセンスヘッダ | 新しいファイル（テストを含む）には `Copyright 2026 agwlvssainokuni` の Apache-2.0 ヘッダが要る。`./gradlew spotlessApply` で付けられる。既存ファイルへのメソッドの追加には影響しない | `build.gradle.kts:153-201` |
| ArchUnit | 許可するパッケージは `cherry.filespace` と `cherry.filespace.config` の完全一致。新しいコードを `DefaultFileSpaceManager`（`cherry.filespace`）に置けば違反しない。サブパッケージ（`cherry.filespace.io` など）に `Files` を使うクラスを作ると、`mainClassesHaveNoViolation` が失敗する | `FileSpaceArchRules.java:36`、`FileSpaceArchRulesTest.java:111` |
| JaCoCo | 下限はない。poc のスコープは新しいテストの下限を足さず、既存のテストが通ることを求める | `build.gradle.kts:116-128`、org の Testing Posture |
| Javadoc | 公開メソッドにはすべて日本語の Javadoc があり、例外の `@throws` を書いている。新しいメソッドも揃える | `FileSpaceManager.java` |

### E. 使えるテストの部品

- `SpaceTestSupport`：`runAs`/`callAs`（機能IDの束縛）、`write`/`read`（ストリーム経由の文字列の読み書き、`:94-108`）、`writeRaw`（基盤を通さない書き込み、`:110`）、`reservedEntries`（一時名が残っていないことの確認、`:126`）、`CROSS_FS`（別 FS の模擬、`:49`）、`chmod`/`isPosix`。
- `FileSpaces#openManager(AtomicMover, LinkCreator)`（パッケージ内）で、付け替えの差し替え・観測ができる。
- 近いテスト：`FileOperationsTest`（直接操作）、`SpecialFileTest`（ディレクトリ・FIFO の拒否）、`AtomicCopyTest`（一時名・付け替え・割り込み）、`AccessControlTest`・`TraversalAttackTest`・`ForgedSpacePathTest`（権限・領域外・不正な `SpacePath`）。
