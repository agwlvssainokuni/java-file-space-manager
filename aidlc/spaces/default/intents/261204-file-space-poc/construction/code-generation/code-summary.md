# コード作成の要約：領域ベース・ファイル操作基盤 PoC

## 作成・変更したファイル

- ビルド：`settings.gradle.kts`、`build.gradle.kts`（Java 25 ツールチェーン、`version = "0.0.0"`、`-Xlint:all -Werror`、テスト依存は JUnit BOM 5.13.4 のみ、`benchmark` タスク）、Gradle Wrapper 一式（`gradlew`、`gradlew.bat`、`gradle/wrapper/*`、Gradle 9.9.0）
- `.gitignore`：末尾に `.gradle/` と `build/` を追記した。既存の行は変えていない（計画 Step 1 のとおり）。`LICENSE` には触れていない。
- 本体 `src/main/java/com/example/filespace/`：
  - 例外：`SpaceException`、`InvalidSpacePathException`、`SpaceAccessDeniedException`、`SpaceIoException`
  - 領域とパス：`ExecutionContext`、`Space`、`TempSpace`、`FunctionSpace`、`SpacePath`、`SpacePathSupport`、`SpaceEntry`、`FileSpaceManager`
  - 実装：`TransferPolicy`、`PathGuard`、`AtomicMover`、`FileSpaces`、`DefaultFileSpaceManager`
  - 設定 `config/`：`FileSpacesConfig`、`BaseDirectory`、`SpaceDefinition`、`TransferRule`、`TransferAction`
- テスト `src/test/java/com/example/filespace/`：
  - テストクラス：`SpacePathTest`、`config/FileSpacesConfigTest`、`TransferPolicyTest`、`FileSpacesInitTest`、`ExecutionContextTest`、`TempSpaceLifecycleTest`、`AccessControlTest`、`FileOperationsTest`、`CopyMoveTest`、`TraversalAttackTest`、`WebPropagationTest`、`BatchPropagationTest`
  - 補助：`TestConfigs`、`SpaceTestSupport`、`PropagationWorkload`
  - 計測：`OverheadBenchmark`
- 文書：`README.md`、`docs/design-notes.md`

## 実装上の主な判断

- **R-07（領域内に置かれた、領域外を指すリンクの delete）**：親ディレクトリだけを実パスに解決し、末尾の要素はたどらずに対象にする（`PathGuard.resolveEntry`）。リンク自体だけを削除し、リンク先には触れない。copy / move の送信元がリンクの場合は拒否する。
- **リンク先が存在しないシンボリックリンク**は拒否する。経路の途中にこうしたリンクがあると、実パスの解決で失敗する。これを許すと、領域外を指すリンクへの書き込みで領域外にファイルが作られるため。領域内を指すものも拒否する（安全側に倒した判断）。
- **書き込みのストリーム**は `NOFOLLOW_LINKS` を付けて開く。
- **領域どうしの重なりは拒否する**（`IllegalArgumentException`）。検査は 2 か所で行う。
  - 設定の構築時：同じ基底ディレクトリの中で、サブパスを要素単位で比べる。
  - 初期化時：実パスで比べる。
  - あわせて、サブパスがシンボリックリンクで基底ディレクトリの外に出る場合も拒否する。
- **`@temp` の定義は任意**にした。定義がなければ `createTempSpace()` が `SpaceAccessDeniedException` になる。
- **機能IDが束縛されていない場合**は、自分が払い出した一時領域だけが自領域になる。
- **`TransferPolicy`** は 1 つの表で持つ。各行に「有効になる機能ID」の条件があり、自動の `@temp`⇔機能ID領域 の行だけがこの条件を持つ。明示ルールがある `(送信元, 送信先)` には、自動ルールを入れない。
- **`listFiles`**：
  - 他の機能ID領域を一覧できる条件は、次のどちらか。現在の機能IDとの間にルールがあること、または `@temp` との間にルールがあり、このインスタンスが一時領域を払い出していること。
  - リンク・特殊ファイル・`SpacePath` で表せない名前は、一覧に含めない。
- **`move`**：アトミックな移動では配下のリンクもそのまま運ばれる。そのため、移動の前に配下を調べ、リンクがあれば拒否する。コピーへの切り替えは `AtomicMoveNotSupportedException` のときだけで、それ以外の I/O エラーは `SpaceIoException` にする。
- **コピー失敗時の後始末**：消すのは宛先そのものだけ。新たに作った親ディレクトリは残る。
- **`close()`**：先に閉じた状態にしてから、すべての一時領域の削除を試みる。失敗は最初の 1 件を原因にし、残りを suppressed に加えて、最後に投げる。
- **限界**：検証してから操作するまでの間に、ファイルを差し替えられる可能性（TOCTOU）は扱っていない。設計メモ 3 章に記録した。

## コードレビュー指摘の反映（Step 15、本人の Request Changes による）

- **R-01**（利用側が `SpacePath` を独自に実装して渡すと、領域ルートを削除・移動できた穴）は、次の 3 段で塞いだ。
  1. `SpacePath` を `sealed interface ... permits SpacePathSupport.DefaultSpacePath` にした。メソッドは仕様書 3 のまま。
  2. `DefaultFileSpaceManager` は、受け取ったすべての `SpacePath` の `relativePath()` を `SpacePathSupport.validate` にかけ直す（`revalidate`）。
  3. `PathGuard.resolveEntry` は、末尾の要素が `.` / `..` なら `InvalidSpacePathException` で拒否する。
- **R-02**（通常のファイル以外を開いてしまう）：
  - `newInputStream` は、通常のファイルでなければ `SpaceAccessDeniedException` で拒否する。属性はリンクをたどらずに読む。
  - `newOutputStream` は、既にある対象が通常のファイルでなければ同じ例外で拒否する。
  - これに合わせて、ディレクトリを読もうとしたときの例外を `SpaceIoException` から `SpaceAccessDeniedException` に変えた（`FileOperationsTest` の期待値を 1 か所変更）。対象が存在しない場合は、これまでどおり `SpaceIoException`。
- **R-03**：コードは変えていない。`docs/design-notes.md` の 7 章に、次の 2 点を追記した。
  - `close()` で削除に失敗した一時領域は、`@temp` 配下に残る。
  - 本番化するときの掃除方法の候補：起動時の掃除、古いものを消す定期ジョブ、ログと監視。
- 設計メモに 8 章（R-01 / R-02 の問題・対処・理由・確かめたテスト）を足した。
- 追加したテスト：`ForgedSpacePathTest`（20 件）、`SpecialFileTest`（4 件、FIFO を含む）。

## 2 回目のコードレビュー指摘の反映（Step 16、本人の Request Changes による）

- **R-04**：`PathGuard.resolveEntry` の Javadoc で、`@param` と `@return` の間にあった「多重の防御」の段落を、説明文の末尾へ移した。文言とコードは変えていない。
- **R-05**：`docs/design-notes.md` の 8.2 節「限界」に 1 行追記した。内容は、通常のファイルかを確かめてから開くまでの間に、別のプロセスが対象を FIFO などに差し替える競合（TOCTOU）が残ること。これは PoC の想定する脅威の外である。コードは変えていない。
- `./gradlew build` と `./gradlew javadoc` は警告なしで成功し、テストは 155 件すべて合格した。

## テストの結果

- `./gradlew build`：警告なしで成功した。テストは 155 件すべて合格（失敗 0、スキップ 0）。最初のビルドの 131 件に、Step 15 の 24 件を加えた数。`./gradlew javadoc` もエラー・警告なしで通る（最初のビルド時点）。

| テストクラス | 件数 |
|---|---:|
| SpacePathTest | 28 |
| FileSpacesConfigTest | 20 |
| TransferPolicyTest | 6 |
| FileSpacesInitTest | 6 |
| ExecutionContextTest | 7 |
| TempSpaceLifecycleTest | 5 |
| AccessControlTest | 8 |
| FileOperationsTest | 9 |
| CopyMoveTest | 14 |
| TraversalAttackTest | 25 |
| WebPropagationTest | 1 |
| BatchPropagationTest | 2 |
| ForgedSpacePathTest | 20 |
| SpecialFileTest | 4 |

- `WebPropagationTest`：2 つの機能IDにまたがる 30 件のリクエストを、仮想スレッドで同時に処理した。全件が自分の機能IDを返し、一時領域 60 個はすべて消えた。
- テストが検査を実際に確かめていることも確認した。一時的に境界検査を無効にすると、`TraversalAttackTest` のシンボリックリンク系 5 件が失敗した（確認後に元に戻した。コミットには含まれていない）。

## 実行していないテスト

- なし。FIFO のテスト（`SpecialFileTest`）は `mkfifo` が使える環境だけで動く作りで、この環境では実行された。修正前のコードで、新しい回帰テストが失敗することは確かめていない（作業ツリーを戻さない方針のため）。コードを読んだ限りでは、修正前は `a/..` を渡した `delete` で領域ルートが消えるので、このテストは失敗するはず。権限で失敗を模擬する 3 件は、POSIX でない環境や root で実行した場合だけ `assumeTrue` でスキップする作りだが、この環境ではすべて実行された。
- CI の設定はない（`poc` プランに CI Pipeline のステージはない）。テストはローカルの `./gradlew build` で実行した。

## オーバーヘッドの計測（NFR2、`./gradlew benchmark`）

- 条件：1 KiB のファイル。ウォームアップ 2,000 回の後、2,000 回 × 5 ラウンドを計測した。
- 環境：Java 25.0.5（Temurin）、macOS（aarch64、8 CPU）、APFS。
- 結果（基盤経由 / 素の `Files` の µs/op、比率）は 2 回測定した。
  - write：323.07 / 359.68（0.90）と 178.97 / 158.34（1.13）。ばらつきが大きく、追加の時間はそれに埋もれる程度。
  - read：55.75 / 27.06（2.06）と 39.60 / 19.25（2.06）
  - list（20 件）：125.89 / 102.44（1.23）と 124.10 / 103.21（1.20）
  - copy：288.76 / 210.17（1.37）と 287.54 / 214.36（1.34）
- 1 操作あたりの追加の時間は、おおむね 20〜80 µs。詳細は `docs/design-notes.md` の 6 章にある。

## 計画との違い

1. `config.BaseDirectory` record を加えた。計画の型表にはないが、FR6.1 が「基底ディレクトリを record で表す」と定めているため。データモデルの要素ではない。
2. `FileSpaces#openManager()` を Step 8 で加えた（計画では Step 7）。`DefaultFileSpaceManager` に依存するので、各ステップのコミットがコンパイルできる状態を保つためにずらした。
3. 計画の一覧にないテストクラス `FileSpacesInitTest` を加えた（FR6.6、FR7.5 の初期化を確かめるもの）。
4. 次の補強は計画にない追加である。どれも拒否を増やす方向。
   - 領域の重なりの禁止
   - 基底ディレクトリの外に出る領域ルートの拒否
   - `SpaceDefinition` の一時領域フラグと ID の整合チェック
5. ステップごとのコミットは、本人の指示で途中から始めた。Step 1〜3 は 1 つのコミットにまとめた。
