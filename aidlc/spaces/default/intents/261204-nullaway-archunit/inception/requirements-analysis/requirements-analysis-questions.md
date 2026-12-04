# Requirements Analysis — 確認事項

依頼は 2 点です。
- JSpecify と NullAway を追加する。
- ArchUnit を追加し、この基盤（ファイル操作基盤）以外でのファイル操作を禁止するルールを作る。

コード知識ベース（`code-quality-assessment.md` の「このワークフローに関わる所見」）でわかった決めどころだけを確認します。各問には私の推奨（Recommended）と理由を付けています。

## Q1. [アーキテクト] ArchUnit ルールの目的と配り方

「本機能以外でのファイル操作 NG」を、誰に対するルールにするかで作り方が変わります。この基盤はライブラリなので、利用側のアプリにもルールを配れます。

A. このリポジトリの中だけの制約にする。本体のうち、ファイル操作をしてよいのは許可したクラスだけ、とする。
B. 利用側のアプリに配る、再利用できるルールを提供する。例：「`cherry.filespace` 以外のクラスはファイル API を直接使ってはならない」という `ArchRule`。ArchUnit への依存は本体（main）に入れず、Gradle の `testFixtures` として別に配布する。このリポジトリでも同じルールを自分に適用する。 — (Recommended) 依頼の「本機能以外でのファイル操作 NG」は、利用するアプリがこの基盤を迂回しないための守りとして最も価値があるため。また、`testFixtures` に分ければ、本体が JDK 以外に依存しない方針（前回までの NFR）を保てるため。
C. 利用側のアプリに配るルールだけを提供し、このリポジトリの中の制約は作らない。
D. Not yet defined
X. Other (please specify)

[Answer]: B

## Q2. [アーキテクト] 禁止するファイル API の範囲

今のコードは `java.nio.file.Files` だけでファイルを操作しています。`java.io.File` 系や `FileChannel` などは、どこにも使われていません。ルールで禁止する範囲を決めます。

A. 次をすべて禁止する。
   - `java.nio.file.Files`
   - `java.io.File` とそのストリーム（`FileInputStream` / `FileOutputStream` / `FileReader` / `FileWriter` / `RandomAccessFile`）
   - `FileChannel` / `AsynchronousFileChannel`
   - `Path#toFile`、`Path#toRealPath`
   - `FileSystems` / `FileSystemProvider`

   `Path` 型を持つこと、`Path.of` / `resolve` などの文字列操作は禁止しない。 — (Recommended) 境界検証を迂回して実体に触れる経路をまとめて塞げるため。`Path` 型そのものは設定（`BaseDirectory`）でも使うので、禁止すると基盤が使えなくなるため。
B. `java.nio.file.Files` と `java.io.File` 系だけを禁止する。
C. A に加えて、`Path` 型を引数・フィールドに持つことも禁止する（設定クラスは例外）。
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q3. [開発者] JSpecify の依存の種類

null 注釈（`@NullMarked`、`@Nullable`）は公開 API にも付きます。本体は JDK 以外に依存しない方針なので、依存の種類を決めます。

A. `api` で依存する。JSpecify だけを例外として認め、方針を書き換える。 — (Recommended) 利用側のアプリの IDE や NullAway が、公開 API の null 情報を読めるため。JSpecify は依存を持たない小さな注釈だけのライブラリで、例外として認めても実害がほぼないため。
B. `compileOnly` で依存する。本体の実行時の依存はゼロのまま。ただし利用側でコンパイルすると、注釈のクラスが見つからないという警告が出ることがある。
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [開発者] NullAway を掛ける範囲

テストは、拒否されることを確かめるために、わざと `null` を渡すことがあります（例：`SpacePathTest#rejectsNull`）。

A. 本体（main）だけに掛け、テストには掛けない — (Recommended) テストでわざと null を渡すたびに抑止の注釈が要り、得られるものが少ないため
B. 本体とテストの両方に掛ける
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q5. [開発者] Error Prone の、NullAway 以外の標準チェック

NullAway は Error Prone の上で動きます。Error Prone には NullAway 以外にも多数の標準チェックがあります。今のビルドは `-Xlint:all -Werror` なので、警告もビルド失敗になります。

A. 標準チェックも有効のままにし、出た指摘はこの作業で直す — (Recommended) 追加の費用がほぼなく、品質の底上げになるため。指摘が多すぎる場合は、個別に無効にしてその理由を記録する。
B. 標準チェックはすべて無効にし、NullAway だけを有効にする
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- ArchUnit ルール（Q1）：利用側のアプリに配る、再利用できるルールを作る。内容は「`cherry.filespace` 以外のクラスはファイル API を直接使ってはならない」。配り方は Gradle の `testFixtures` で、本体（main）は ArchUnit に依存しない。このリポジトリでも同じルールを自分に適用する。
- 禁止する範囲（Q2）：次を禁止する。`Path` 型を持つことと、`Path.of` などの文字列操作は許可する。
  - `java.nio.file.Files`
  - `java.io.File` とそのストリーム（`FileInputStream` / `FileOutputStream` / `FileReader` / `FileWriter` / `RandomAccessFile`）
  - `FileChannel` / `AsynchronousFileChannel`
  - `Path#toFile`、`Path#toRealPath`
  - `FileSystems` / `FileSystemProvider`
- JSpecify（Q3）：`api` で依存する。本体は JDK 以外に依存しないという方針に、JSpecify だけを例外として加える。
- NullAway の範囲（Q4）：本体（main）だけに掛け、テストには掛けない。
- Error Prone（Q5）：NullAway 以外の標準チェックも有効のままにし、出た指摘はこの作業で直す。指摘が多すぎる場合は、個別に無効にしてその理由を記録する。

- Looks correct
- Request changes

[Answer]: Looks correct
