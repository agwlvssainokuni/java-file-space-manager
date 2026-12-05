# Requirements Analysis — 確認事項

依頼は、次の 4 つのメソッドを追加することです。
- `SpacePath` に、拡張子だけを返すメソッドと、拡張子を除いた名前を返すメソッド。
- `FileSpaceManager` に、ファイルを全部読んで `byte[]` を返すメソッドと、`byte[]` を全部書くメソッド。

チャットでは推奨どおりに進めることで合意しています。この計画（poc）には機能設計の段階がないので、細かな決まりもここで決めます。コード知識ベースの所見（`code-quality-assessment.md` の「このワークフローに関わる所見」A〜E）で分かった決めどころを確認します。各問には、私の推奨（Recommended）と理由を付けています。

## Q1. [アーキテクト] `extension()` / `baseName()` の形

A. 戻り値は `String` にする。拡張子がなければ空文字を返す。拡張子にドットは含めない（`txt`）。大文字と小文字はそのまま返す。領域ルートでは、どちらも空文字を返す（例外にしない）。 — (Recommended) チャットで合意した形で、既存の `fileName()`（領域ルートで空文字、例外にしない）と揃うため。
B. `extension()` は `Optional<String>` を返す（拡張子がなければ空）。ほかは A と同じ。
C. 拡張子にドットを含める（`.txt`）。ほかは A と同じ。
X. Other (please specify)

[Answer]: A

## Q2. [アーキテクト] 切り方の規則（先頭のドット、末尾のドット）

最後のドットで分けます（`archive.tar.gz` → 拡張子 `gz`、名前 `archive.tar`）。そのうえで、ドットが端にある名前の扱いを決めます。

A. 先頭がドットだけの名前（`.hidden`）は拡張子なしとし、`baseName()` は `.hidden` を返す。`.hidden.txt` は拡張子 `txt`、名前 `.hidden`。末尾がドットの名前（`a.`、`c...`）は拡張子なしとし、`baseName()` は `fileName()` と同じ値を返す。 — (Recommended) チャットで合意した規則で、「拡張子が空なら `baseName()` は `fileName()` と同じ」という分かりやすい決まりを保てるため（Python の `splitext` と同じ考え方）。
B. 先頭のドットも区切りとみなす（`.hidden` は拡張子 `hidden`、名前は空文字。Guava の `getFileExtension` と同じ）。
X. Other (please specify)

[Answer]: A

## Q3. [開発者] `readAllBytes` の大きさの扱い

`byte[]` には上限があります。何もしないと、大きすぎるファイルで `OutOfMemoryError` になります。

A. 読む前にファイルの大きさを見て、`Integer.MAX_VALUE - 8` バイト（JDK の配列の実際の上限）を超えていれば `SpaceIoException` にする。読んでいる間にファイルが伸びて上限を超えた場合も、そこで打ち切って `SpaceIoException` にする。それ以外の大きさの上限は設けない。 — (Recommended) チャットで合意した「2GB を超えるファイルは `SpaceIoException`」を、JDK の実際の上限に合わせて確実に実現できるため。読む途中の打ち切りで、`OutOfMemoryError` を必ず避けられるため。
B. 上限を `Integer.MAX_VALUE`（2GB ちょうど）にし、それ以外は A と同じ。
C. 上限の判定はせず、JDK の動き（`OutOfMemoryError`）に任せる。
X. Other (please specify)

[Answer]: A

## Q4. [アーキテクト] `write` のアトミックな書き方と上書き

A. 必ず同じディレクトリの一時名（`.filespace-tmp-…`）に書いてから、最終名に確定する。
   - `overwrite=false`：コピーと同じ付け替えを使う。最終名が既にあれば `SpaceIoException`。
   - `overwrite=true`：最終名を一度で置き換える（アトミックな移動で置き換え）。置き換えでファイルの実体が新しくなるので、既存ファイルの権限・所有者・ほかのハードリンクは引き継がれない。このことは Javadoc に書く。
   - 失敗したら、一時名を消す。
   - `fsync`（ディスクへの書き出しの保証）はしない（コピーと同じ）。

   — (Recommended) チャットで合意したとおり、読む側が書きかけの内容を見ないことを、上書きのときも保証できるため。今あるコピーの仕組みの多くを使い回せるため。
B. `overwrite=false` だけをアトミックにし、`overwrite=true` は `newOutputStream` と同じく、その場で書き換える（権限などは引き継がれるが、書きかけが見える）。
C. どちらもアトミックにしない（`newOutputStream` で書くのと同じ）。
X. Other (please specify)

[Answer]: A

## Q5. [アーキテクト] `FileSpaceManager` へのメソッドの足し方

`FileSpaceManager` は公開インターフェースです。利用者が自分で実装している場合、抽象メソッドを足すとその実装はコンパイルできなくなります（基盤が作る実装 `DefaultFileSpaceManager` は内部のクラスです）。

A. 抽象メソッドとして足し、`DefaultFileSpaceManager` で実装する。 — (Recommended) 利用者は `FileSpaces` から実装を受け取る作りで、自分で実装する想定がないため。版も 0.0.0 で、互換性の約束がないため。アトミックな書き込みは内部の仕組みを使うので、default メソッドでは書けないため。
B. default メソッドとして足す。default の中身はストリームで書く（アトミックではない）。`DefaultFileSpaceManager` では、アトミックな書き方で上書きする。
X. Other (please specify)

[Answer]: A

## Q6. [プロダクト] 「定型のコードが減った」ことの確かめ方（意図の段階のレビュー指摘）

A. README に、新しいメソッドを使うと 1 行で読み書きと拡張子の取り出しができる例を載せ、それで確かめたことにする。数値では測らない。 — (Recommended) 定型のコードの削減は、呼び出し例を見れば一目で分かるため。数値で測る手間に見合わないため。
B. 確かめない（成功の基準は、メソッドの追加とテストだけ）。
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- `extension()` / `baseName()` の形（Q1）：`String` を返す。拡張子がなければ空文字。拡張子にドットは含めない。大文字と小文字はそのまま。領域ルートでは、どちらも空文字。
- 切り方（Q2）：最後のドットで分ける。先頭がドットだけの名前（`.hidden`）と、末尾がドットの名前（`a.`）は拡張子なしで、`baseName()` は `fileName()` と同じ。`.hidden.txt` は拡張子 `txt`、名前 `.hidden`。
- `readAllBytes` の大きさ（Q3）：読む前に大きさを見て、`Integer.MAX_VALUE - 8` バイトを超えていれば `SpaceIoException`。読む途中で伸びて超えた場合も、打ち切って `SpaceIoException`。ほかの上限はなし。
- `write` の書き方（Q4）：必ず一時名に書いてから確定する。`overwrite=false` はコピーと同じ付け替え（既にあれば `SpaceIoException`）。`overwrite=true` は一度で置き換え（権限・所有者・ハードリンクは引き継がない。Javadoc に書く）。失敗したら一時名を消す。`fsync` はしない。
- メソッドの足し方（Q5）：`FileSpaceManager` に抽象メソッドとして足し、`DefaultFileSpaceManager` で実装する。
- 定型のコードの削減の確かめ方（Q6）：README に 1 行で使える例を載せる。数値では測らない。

- Looks correct
- Request changes

[Answer]: Looks correct
