# マトリクス型 PCL：`FileSpaceArchRulesTest`（利用側に配る ArchUnit ルール）

対象：`src/test/java/cherry/filespace/archunit/FileSpaceArchRulesTest.java`
仕様：`docs/specification.md` 9.5、10.10 の 2・3

`testFixtures` で配る `FileSpaceArchRules.NO_DIRECT_FILE_ACCESS` を確かめます。このルールは、パッケージが `cherry.filespace`・`cherry.filespace.config` のどちらとも完全に一致しないクラス（サブパッケージは対象に入る）が、ファイル API を直接使うことを禁じます。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。テストの前提は次のとおりです。

- サンプルは `cherry.filespace.archunit.samples`（検査の対象になるサブパッケージ）にあり、取り込むだけで実行しません。
- main・testFixtures・test は同じパッケージ名を共有するので、パッケージ名では取り込まず、クラスそのもの、またはクラスの場所（出力ディレクトリか JAR）で取り込みます。
- サンプルごとの依存の形（IN-4）は、サンプルのソースから読み取ったものです。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 | C12 | C13 | C14 | C15 | C16 | C17 | C18 | C19 | C20 | C21 | C22 | C23 | C24 | C25 | C26 | C27 | C28 | C29 | C30 | C31 | C32 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[取り込むクラス]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ 違反用サンプル 1 つ（`cherry.filespace.archunit.samples`） | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   | ◯ | ◯ | ◯ |   |   |   |   |
| IN | IN-1.2 | └ 違反しないサンプル（`UsesPathOnly`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |
| IN | IN-1.3 | └ 本体（main）の出力のクラスすべて |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |
| IN | IN-1.4 | └ testFixtures の出力のクラスすべて（ルールのクラス自身を含む） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |
| IN | IN-2 | **[クラスのパッケージ]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ `cherry.filespace`・`cherry.filespace.config` のどちらか（検査の対象外） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |
| IN | IN-2.2 | └ そのサブパッケージ（検査の対象） | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   | ◯ | ◯ |
| IN | IN-2.3 | └ ほかのパッケージ（検査の対象） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.4 | └ 検査の対象が 0 件 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |
| IN | IN-3 | **[使う API]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ `java.nio.file.Files` | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |
| IN | IN-3.2 | └ `java.nio.file.FileSystems` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.3 | └ `java.nio.file.spi.FileSystemProvider` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |
| IN | IN-3.4 | └ `java.io` のファイル系 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.4.1 | 　└ `File` |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.4.2 | 　└ `FileInputStream` |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.4.3 | 　└ `FileOutputStream`・`FileReader`・`FileWriter`・`RandomAccessFile` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.5 | └ ファイルのチャネル |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.5.1 | 　└ `FileChannel` |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.5.2 | 　└ `AsynchronousFileChannel` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.6 | └ `Path` の禁止メソッド |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.6.1 | 　└ `toFile()` |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.6.2 | 　└ `toRealPath(...)` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.7 | └ 許可する `Path` の使い方（`Path.of`・`Path#resolve`・`Path` 型の引数と戻り値） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |
| IN | IN-4 | **[依存の形]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1 | └ メソッドの呼び出し | ◯ | ◯ | ◯ |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |
| IN | IN-4.2 | └ インスタンスの生成 |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.3 | └ 引数の型 |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |
| IN | IN-4.4 | └ 戻り値の型 |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |
| IN | IN-4.5 | └ フィールドの参照・フィールドの型 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.6 | └ 継承 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5 | **[ルールの当て方]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1 | └ `evaluate`（結果を調べる） | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |
| IN | IN-5.2 | └ `check`（違反で `AssertionError` を投げる） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| OU | OU-1 | **[違反の報告]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ 違反がある（`hasViolation`） | ◯ |   |   | ◯ |   |   | ◯ |   |   | ◯ |   |   | ◯ |   |   | ◯ |   |   | ◯ |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.2 | └ 違反の詳細に、違反したクラスの名前が出る |   | ◯ |   |   | ◯ |   |   | ◯ |   |   | ◯ |   |   | ◯ |   |   | ◯ |   |   | ◯ |   |   | ◯ |   |   |   |   |   |   |   |   |   |
| OU | OU-1.3 | └ 違反の詳細に、使った API の名前が出る |   |   | ◯ |   |   | ◯ |   |   | ◯ |   |   | ◯ |   |   | ◯ |   |   | ◯ |   |   | ◯ |   |   | ◯ |   |   |   |   |   |   |   |   |
| OU | OU-1.4 | └ `check` が `AssertionError` になる |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |
| OU | OU-1.5 | └ メッセージに説明文が出る |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |
| OU | OU-1.6 | └ メッセージに、違反したクラスの名前が出る |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |
| OU | OU-1.7 | └ メッセージに、使った API の名前が出る |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |
| OU | OU-2 | **[違反なし]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ 違反がない（`hasViolation` が false） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |
| OU | OU-2.2 | └ `check` が例外にならない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   | ◯ |
| OU | OU-3 | **[取り込みの前提]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3.1 | └ 取り込んだクラスが空でない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |
| OU | OU-3.2 | └ 取り込んだクラスに `FileSpaceArchRules` が含まれる |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `reportsViolation`（`UsesFiles`、`hasViolation`） — 違反が報告される
- C02: `reportsViolation`（`UsesFiles`、詳細のクラス名） — 詳細に `UsesFiles` の名前が出る
- C03: `reportsViolation`（`UsesFiles`、詳細の API 名） — 詳細に `java.nio.file.Files` が出る
- C04: `reportsViolation`（`UsesFileStream`、`hasViolation`） — 違反が報告される
- C05: `reportsViolation`（`UsesFileStream`、詳細のクラス名） — 詳細に `UsesFileStream` の名前が出る
- C06: `reportsViolation`（`UsesFileStream`、詳細の API 名） — 詳細に `java.io.FileInputStream` が出る
- C07: `reportsViolation`（`HasFileParameter`、`hasViolation`） — 違反が報告される
- C08: `reportsViolation`（`HasFileParameter`、詳細のクラス名） — 詳細に `HasFileParameter` の名前が出る
- C09: `reportsViolation`（`HasFileParameter`、詳細の API 名） — 詳細に `java.io.File` が出る
- C10: `reportsViolation`（`UsesFileChannel`、`hasViolation`） — 違反が報告される
- C11: `reportsViolation`（`UsesFileChannel`、詳細のクラス名） — 詳細に `UsesFileChannel` の名前が出る
- C12: `reportsViolation`（`UsesFileChannel`、詳細の API 名） — 詳細に `java.nio.channels.FileChannel` が出る
- C13: `reportsViolation`（`CallsToFile`、`hasViolation`） — 違反が報告される
- C14: `reportsViolation`（`CallsToFile`、詳細のクラス名） — 詳細に `CallsToFile` の名前が出る
- C15: `reportsViolation`（`CallsToFile`、詳細の API 名） — 詳細に `java.nio.file.Path.toFile()` が出る
- C16: `reportsViolation`（`CallsToRealPath`、`hasViolation`） — 違反が報告される
- C17: `reportsViolation`（`CallsToRealPath`、詳細のクラス名） — 詳細に `CallsToRealPath` の名前が出る
- C18: `reportsViolation`（`CallsToRealPath`、詳細の API 名） — 詳細に `java.nio.file.Path.toRealPath(` が出る
- C19: `reportsViolation`（`UsesFileSystems`、`hasViolation`） — 違反が報告される
- C20: `reportsViolation`（`UsesFileSystems`、詳細のクラス名） — 詳細に `UsesFileSystems` の名前が出る
- C21: `reportsViolation`（`UsesFileSystems`、詳細の API 名） — 詳細に `java.nio.file.FileSystems` が出る
- C22: `reportsViolation`（`UsesFileSystemProvider`、`hasViolation`） — 違反が報告される
- C23: `reportsViolation`（`UsesFileSystemProvider`、詳細のクラス名） — 詳細に `UsesFileSystemProvider` の名前が出る
- C24: `reportsViolation`（`UsesFileSystemProvider`、詳細の API 名） — 詳細に `java.nio.file.spi.FileSystemProvider` が出る
- C25: `allowsPathOnly` — `Path.of` と `Path#resolve` だけを使い、`Path` 型の引数を持つクラスは違反にならない
- C26: `messageContainsDescriptionClassAndApi`（説明文） — メッセージに説明文が出る
- C27: `messageContainsDescriptionClassAndApi`（クラス名） — メッセージに `UsesFiles` の名前が出る
- C28: `messageContainsDescriptionClassAndApi`（API 名） — メッセージに `java.nio.file.Files` が出る
- C29: `mainClassesHaveNoViolation`（`isEmpty`） — 本体のクラスを取り込めている
- C30: `mainClassesHaveNoViolation`（`check`） — 検査の対象が 0 件でも失敗せず、違反は 0 件
- C31: `ruleClassesHaveNoViolation`（`contain`） — ルールのクラスを取り込めている
- C32: `ruleClassesHaveNoViolation`（`check`） — ルールのクラス自身は違反しない

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [使う API]：9.5 の禁止の 5 分類すべてに列があります。分類の中では、`FileOutputStream`・`FileReader`・`FileWriter`・`RandomAccessFile`（IN-3.4.3）と `AsynchronousFileChannel`（IN-3.5.2）の列がありません。
  - [依存の形]：9.5 は「呼び出し、生成、フィールドの参照、引数・戻り値・フィールドの型、継承」を禁止に含めますが、フィールド（IN-4.5）と継承（IN-4.6）の列がありません。戻り値の型（IN-4.4）は `UsesFileChannel` だけで、呼び出しと同じサンプルなので、戻り値の型だけで検出されることは確かめていません。引数の型（IN-4.3）は `HasFileParameter` で、型だけで検出されることを確かめています。
  - [クラスのパッケージ]：検査の対象は、サブパッケージ（IN-2.2）の列だけです。`cherry.filespace` で始まらないパッケージ（IN-2.3）の列はありません。また、`cherry.filespace` 直下に置いた違反用のクラスが対象外になること（IN-2.1 × 違反あり）を直接確かめる列もありません。C29・C30 は、本体のクラスがすべて対象外のパッケージにあることに頼っています。
- 1 つの `@Test` に入っている独立した検証と、パラメータ化テストの値を、列に分けました。5 メソッドで 32 列です。
  - `reportsViolation`（C01〜C24）は、8 つのサンプルそれぞれについて、違反の有無・詳細のクラス名・詳細の API 名の 3 つの assert を分けています。
  - `messageContainsDescriptionClassAndApi`（C26〜C28）は、`assertThrows` で受けたメッセージに対する 3 つの assert を分けました。`AssertionError` になること（OU-1.4）は、3 列とも前提として ◯ を付けています。
- アサーションの弱い列：
  - C09：API 名の確認は文字列の部分一致です。`java.io.File` は `java.io.FileInputStream` などにも一致するので、`File` 型そのものの依存が報告されたことまでは区別できません（取り込むのは `HasFileParameter` だけなので、実際には問題になりにくい）。
  - C30：検査の対象が 0 件で合格することを確かめていますが、0 件であること自体は assert していません（`allowEmptyShould(true)` の確認としては間接的です）。
  - C26：説明文は確かめていますが、9.5 の理由の文（「ファイルの操作を基盤の領域に限り、…」）がメッセージに出ることは確かめていません。仕様は、メッセージに理由を含めるとは定めていません。
- このクラスでは ◯ が付かない行：
  - IN-2.3（`cherry.filespace` で始まらないパッケージ）：【未作成】どのテストクラスにも列がありません。事例の `FileAccessArchTest.baseDirectoryInitializerViolatesRuleWithoutExclusion` は事例のクラスで違反を検出しますが、パッケージは `cherry.filespace.example`（サブパッケージ）です。
  - IN-3.4.3（`FileOutputStream`・`FileReader`・`FileWriter`・`RandomAccessFile`）：【未作成】どのテストクラスにも列がありません。
  - IN-3.5.2（`AsynchronousFileChannel`）：【未作成】どのテストクラスにも列がありません。
  - IN-4.5・IN-4.6（フィールドの参照・フィールドの型、継承）：【未作成】どのテストクラスにも列がありません。違反用のサンプルに、フィールドや継承で依存するものがありません。
- 9.5 の「ルールのクラス自身はファイル API に依存しない（禁止する型は完全修飾名の文字列で指定する）」は、C31・C32 で違反 0 件として確かめています。文字列で指定していることそのものは確かめていません。
