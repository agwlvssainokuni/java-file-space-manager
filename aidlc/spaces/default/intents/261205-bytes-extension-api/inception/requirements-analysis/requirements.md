# 要件定義：SpacePath の拡張子メソッドと、FileSpaceManager の全部読む・全部書くメソッド

## 出典

- 本人の依頼（`aidlc/spaces/default/intents/261205-bytes-extension-api/project-description.json`）：「メソッド追加検討。SpacePath でファイル名の拡張子のみ、拡張子なしを取得するメソッド。FileSpaceManagerに全部読んでbyte[]返却、byte[]を全部書くメソッド。推奨どおりでワークフロー始めて」
- 意図の記述：`ideation/intent-capture/intent-statement.md`
  - 問題：呼び出し側の定型のコードを減らす
  - 成功の基準：メソッドの追加、既存のテストの合格、新しい振る舞いのテスト
  - 入れないもの：`readString` / `writeString`、サイズ上限の引数、既存のストリームのメソッドの変更
  - 意図のレビュー指摘 R-01・R-02 は、本ステージで扱う（Q6 と NFR2）。
- 既存コードの解析結果：`aidlc/spaces/default/codekb/java-file-space-manager/code-quality-assessment.md` の「このワークフローに関わる所見」A〜E
- 本ステージの確認事項：`requirements-analysis-questions.md`（以下 Q1〜Q6。すべて推奨の A）
- この計画（poc）には機能設計の段階がないため、振る舞いの細かな決まりも本書で決める。

## 1. 意図の分析

- 今は、ファイルを全部読む・全部書くにもストリームを開いて閉じる必要がある。拡張子を取り出すにも、`fileName()` の文字列を自分で切る必要がある。4 つのメソッドで、これらを 1 回の呼び出しにする（意図の記述）。
- 基盤の安全性（自領域だけの操作、領域外への到達の拒否、シンボリックリンクの扱い）は、既存のストリームのメソッドと同じ水準を保つ（意図の記述の成功の基準）。

## 2. 機能要件

### FR1 `SpacePath#extension()`（依頼、Q1、Q2）

- **FR1.1** `String extension()` を `SpacePath` に追加する。`fileName()` の拡張子を、ドットを含めずに返す。拡張子がなければ空文字を返す（Q1）。
- **FR1.2** 拡張子は、`fileName()` の最後のドットより後ろの文字列とする（Q2）。ただし、次の場合は拡張子なし（空文字）とする。
  - ドットがない（`README`）
  - 最後のドットが先頭にある（`.hidden`）
  - 最後のドットが末尾にある（`a.`、`c...`）
  - 領域ルート（`fileName()` が空文字）
- **FR1.3** 大文字と小文字は変えずに返す（`IMAGE.PNG` → `PNG`）（Q1）。
- **受け入れ条件**：次の表のとおりの値を返すことを、テストで確かめる。

| `fileName()` | `extension()` | `baseName()` |
|---|---|---|
| `report.csv` | `csv` | `report` |
| `archive.tar.gz` | `gz` | `archive.tar` |
| `IMAGE.PNG` | `PNG` | `IMAGE` |
| `README` | 空文字 | `README` |
| `.hidden` | 空文字 | `.hidden` |
| `.hidden.txt` | `txt` | `.hidden` |
| `a.` | 空文字 | `a.` |
| `c...` | 空文字 | `c...` |
| `a..b` | `b` | `a.` |
| 領域ルート（空文字） | 空文字 | 空文字 |
| `dir/report.csv`（途中にディレクトリがある） | `csv` | `report` |

### FR2 `SpacePath#baseName()`（依頼、Q1、Q2）

- **FR2.1** `String baseName()` を `SpacePath` に追加する。`fileName()` から、拡張子とその前のドットを除いた文字列を返す。
- **FR2.2** 拡張子が空文字のときは、`fileName()` と同じ値を返す（Q2）。拡張子があるときは、`baseName() + "." + extension()` が `fileName()` と等しい。
- **受け入れ条件**：FR1 の表のとおりの値を返す。表のすべての行で、FR2.2 の関係が成り立つ。

### FR3 `FileSpaceManager#readAllBytes`（依頼、Q3、Q5）

- **FR3.1** `byte[] readAllBytes(SpacePath file)` を、`FileSpaceManager` の抽象メソッドとして追加する（Q5）。ファイルの内容をすべて読んで返す。
- **FR3.2** 権限・検査・例外は、`newInputStream` と同じにする（所見 B）。
  - 自機能ID領域と自一時領域のファイルだけを読める。それ以外は `SpaceAccessDeniedException`。
  - 実パスで領域内であることを確かめる。領域外に到達する場合（シンボリックリンクなど）は `SpaceAccessDeniedException`。
  - 通常のファイルでない（ディレクトリ、FIFO など）場合は `SpaceAccessDeniedException`。
  - ファイルがない、または読めない場合は `SpaceIoException`。
  - 閉じた後の呼び出しと、偽造された `SpacePath` の扱いは、既存のメソッドと同じにする。
- **FR3.3** 大きさの上限（Q3）：
  - 読む前に大きさを見る。`Integer.MAX_VALUE - 8` バイトを超えていれば、読まずに `SpaceIoException` にする。
  - 読む途中でファイルが伸びて上限を超えた場合も、そこで打ち切って `SpaceIoException` にする。
  - `OutOfMemoryError` を、上限の超過で投げない。
  - `SpaceIoException` の原因には、理由が分かる `IOException` を付ける（`SpaceIoException` は原因を必須とするため。所見 B-3）。
- **FR3.4** 空のファイルでは、長さ 0 の配列を返す。
- **受け入れ条件**：テストで次を確かめる。
  - 書いた内容（空、小さな内容、バイナリを含む）と同じバイト列が返る。
  - 権限のない領域、領域外、ディレクトリ、存在しないファイルで、FR3.2 の例外になる。
  - 上限を超えるファイルで `SpaceIoException` になる。2GB を超えるファイルを実際に作るのは重いので、上限をテストから小さく差し替えられるようにするか、疎なファイルを使うかは、コード作成の計画で決める。

### FR4 `FileSpaceManager#write`（依頼、Q4、Q5）

- **FR4.1** `void write(SpacePath file, byte[] data, boolean overwrite)` を、`FileSpaceManager` の抽象メソッドとして追加する（Q5）。`data` の内容をすべて書く。
- **FR4.2** 権限・検査・例外は、`newOutputStream` と同じにする（所見 C）。
  - 自機能ID領域と自一時領域のファイルだけに書ける。それ以外は `SpaceAccessDeniedException`。
  - 実パスで領域内であることを確かめる。領域外に到達する場合は `SpaceAccessDeniedException`。
  - 既存の対象が通常のファイルでない場合は `SpaceAccessDeniedException`。
  - 親ディレクトリがなければ作る。
  - 書けない場合は `SpaceIoException`。
  - 閉じた後の呼び出しと、偽造された `SpacePath` の扱いは、既存のメソッドと同じにする。
- **FR4.3** アトミックな書き方（Q4）：
  - 必ず、最終名と同じディレクトリの一時名（予約接頭辞 `.filespace-tmp-`）に書いてから、最終名に確定する。
  - 読む側は、最終名で書きかけの内容を見ない。
- **FR4.4** 上書きの扱い（Q4）：
  - `overwrite=false`：コピーと同じ付け替えで確定する。最終名が既にあれば `SpaceIoException` にし、既存の内容は変えない。
  - `overwrite=true`：最終名を一度の操作で置き換える。最終名がなければ作る。
  - 置き換えでは、ファイルの実体が新しくなる。既存ファイルの権限・所有者・ほかのハードリンクは引き継がない。このことを Javadoc に書く。
- **FR4.5** 失敗したときは、一時名のファイルを消す。消すのにも失敗した場合は、その例外を元の例外に付け足して投げる（コピーと同じ）。
- **FR4.6** `fsync`（ディスクへの書き出しの保証）はしない（コピーと同じ）（Q4）。
- **FR4.7** 長さ 0 の配列を書くと、空のファイルになる。`data` が null なら `NullPointerException` にする。
- **受け入れ条件**：テストで次を確かめる。
  - 書いた内容を `readAllBytes` で読むと、同じバイト列になる。
  - `overwrite=false` で既にあると `SpaceIoException` になり、既存の内容が残る。
  - `overwrite=true` で既存の内容が置き換わる。
  - 親ディレクトリが作られる。
  - 権限のない領域、領域外、ディレクトリで、FR4.2 の例外になる。
  - 確定の途中で失敗させても（付け替えの差し替えで模擬する）、最終名は元のままで、一時名が残らない。
  - 成功後も、一時名が残らない。

### FR5 文書（Q6、意図のレビュー指摘 R-01）

- **FR5.1** 新しい 4 つのメソッドに、日本語の Javadoc（引数、戻り値、`@throws`）を付ける。既存のメソッドと同じ書き方にする。
- **FR5.2** `README.md` に、新しいメソッドを使うと 1 行で読み書きと拡張子の取り出しができる例を載せる（Q6）。
- **FR5.3** `docs/design-notes.md` に、次を記録する。
  - 拡張子の切り方の規則と、その理由
  - `readAllBytes` の上限の理由
  - `write` のアトミックな書き方と上書きの扱い（実体が変わること）
  - 抽象メソッドとして足したことによる、独自実装への影響

## 3. 非機能要件

- **NFR1 ビルドとテスト**：`./gradlew clean build` が警告なしで成功する。既存のテスト（203 件）と新しいテストがすべて合格する。
- **NFR2 互換性**（意図のレビュー指摘 R-02）：既存の公開メソッドのシグネチャと振る舞いは変えない。
  - 既存の利用側（呼び出す側）は、変更なしでコンパイルでき、動く。
  - 例外：`FileSpaceManager` を自分で実装している利用者の実装は、抽象メソッドの追加でコンパイルできなくなる。これは Q5 で受け入れた。
- **NFR3 依存**：新しい依存を加えない。本体の実行時の依存は JSpecify だけのままにする。
  - **受け入れ条件**：`./gradlew dependencies --configuration runtimeClasspath` の結果が JSpecify だけである。
- **NFR4 既存の検査**：既存の検査をすべて通す。緩めない。
  - NullAway（指摘 0 件）、Error Prone、`-Xlint:all -Werror`
  - Spotless のライセンスヘッダ（新しいファイルにも付ける）
  - ArchUnit のルール
  - 新しいコードは `cherry.filespace` パッケージに置く（所見 D）。
- **NFR5 環境**：Java 25、Gradle Wrapper、プロジェクトのバージョン 0.0.0 は変えない。

## 4. 制約

- 既存のストリームのメソッド（`newInputStream`、`newOutputStream`）の振る舞いは変えない（意図の記述の「入れないもの」）。内部の処理を共通のメソッドにまとめ直すことはしてよいが、外から見た振る舞いは変えない。

## 5. 前提

- 一時名は、既存の予約接頭辞の仕組みに従う。`listFiles` に出ず、利用者は予約名のパスを作れない（所見 C）。
- `overwrite=true` の置き換えには、アトミックな移動の置き換えを使う。今のコピーの付け替えは、最終名があると失敗するためである（所見 C-1、C-2）。どう組み立てるかは、コード作成の計画で決める。

## 6. 対象外

- `readString` / `writeString`（文字コードを指定する読み書き）（意図の記述の「入れないもの」）
- 読み込みのサイズ上限を渡す引数（同上）
- 既存のストリームのメソッドの変更（同上）
- `fsync`（FR4.6）
- 拡張子の大文字・小文字をそろえる処理（FR1.3）

## 7. 未解決事項

なし。
