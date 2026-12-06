# マトリクス型 PCL：`FileAccessArchTest`（ファイル API の直接の使用の禁止）

対象：`examples/spring-boot-sample/src/test/java/cherry/filespace/example/FileAccessArchTest.java`
仕様：`examples/spring-boot-sample/README.md` の「ArchUnit のルールと、その例外」

基盤が配る ArchUnit のルール `FileSpaceArchRules.NO_DIRECT_FILE_ACCESS`（基盤の外でファイル API を直接使わない）を、事例の本体のクラスに当てます。`BaseDirectoryInitializer` だけは、起動時に基底ディレクトリを作るために `Files#createDirectories` を直接使うので、独自の `ImportOption`（`ExcludeBaseDirectoryInitializer`）で検査の対象から外します。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[取り込み（`ImportOption`）]** |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ テストのクラスを外す（`DoNotIncludeTests`） | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-1.2 | └ `BaseDirectoryInitializer` を外す（`ExcludeBaseDirectoryInitializer`） | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |
| IN | IN-1.3 | └ `BaseDirectoryInitializer` を外さない |   |   |   |   |   | ◯ | ◯ | ◯ |
| IN | IN-2 | **[対象のクラス（`cherry.filespace.example`）]** |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ `BaseDirectoryInitializer`（`Files#createDirectories` を直接使う） |   | ◯ |   |   |   | ◯ |   |   |
| IN | IN-2.2 | └ `BaseDirectoryInitializer` のネストした型（`BaseDirectoryInitializer$...`） |   |   |   |   |   |   |   |   |
| IN | IN-2.3 | └ `FileController` | ◯ |   | ◯ |   |   |   | ◯ |   |
| IN | IN-2.4 | └ `FileSpacesConfiguration` | ◯ |   |   | ◯ |   |   |   | ◯ |
| IN | IN-2.5 | └ `FunctionIdFilter` | ◯ |   |   |   | ◯ |   |   |   |
| IN | IN-2.6 | └ そのほかの本体のクラス（`ApiExceptionHandler`・`SampleProperties`・`SampleApplication`） | ◯ |   |   |   |   |   |   |   |
| IN | IN-2.7 | └ テストのクラス |   |   |   |   |   |   |   |   |
| IN | IN-3 | **[検査]** |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ 取り込んだクラスを調べる |   | ◯ | ◯ | ◯ | ◯ |   |   |   |
| IN | IN-3.2 | └ ルール `FileSpaceArchRules.NO_DIRECT_FILE_ACCESS` を当てる | ◯ |   |   |   |   | ◯ | ◯ | ◯ |
| OU | OU-1 | **[取り込みの結果]** |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ 取り込まれない |   | ◯ |   |   |   |   |   |   |
| OU | OU-1.2 | └ 取り込まれる |   |   | ◯ | ◯ | ◯ |   |   |   |
| OU | OU-2 | **[ルールの結果]** |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ 違反がない | ◯ |   |   |   |   |   |   |   |
| OU | OU-2.2 | └ 違反になる（`AssertionError`） |   |   |   |   |   | ◯ |   |   |
| OU | OU-2.3 | └ 違反の文に、クラス名が出る |   |   |   |   |   | ◯ |   |   |
| OU | OU-2.4 | └ 違反の文に、クラス名が出ない |   |   |   |   |   |   | ◯ | ◯ |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `noDirectFileAccess`（`@ArchTest`） — `BaseDirectoryInitializer` を除いた本体のクラスは、ルールに反しない
- C02: `excludesOnlyBaseDirectoryInitializer`（`BaseDirectoryInitializer`） — 除外の `ImportOption` で、`BaseDirectoryInitializer` が取り込まれない
- C03: `excludesOnlyBaseDirectoryInitializer`（`FileController`） — `FileController` は取り込まれる
- C04: `excludesOnlyBaseDirectoryInitializer`（`FileSpacesConfiguration`） — `FileSpacesConfiguration` は取り込まれる
- C05: `excludesOnlyBaseDirectoryInitializer`（`FunctionIdFilter`） — `FunctionIdFilter` は取り込まれる
- C06: `baseDirectoryInitializerViolatesRuleWithoutExclusion`（`BaseDirectoryInitializer`） — 除外しなければ、ルールに反し、違反の文に `BaseDirectoryInitializer` が出る。同じ違反を見るので 1 列（`AssertionError` になる → 違反の文にクラス名が出る）
- C07: `baseDirectoryInitializerViolatesRuleWithoutExclusion`（`FileController`） — 違反の文に `FileController` は出ない
- C08: `baseDirectoryInitializerViolatesRuleWithoutExclusion`（`FileSpacesConfiguration`） — 違反の文に `FileSpacesConfiguration` は出ない

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [対象のクラス]：取り込まれることと違反の文に出ないことを、クラスごとに確かめているのは `FileController`・`FileSpacesConfiguration` だけです。`FunctionIdFilter` は取り込み（C05）だけで、違反の文に出ないことは確かめていません。`ApiExceptionHandler`・`SampleProperties`・`SampleApplication`（IN-2.6）は、C01 でルールを当てる対象に入るだけです。
  - [取り込み]：テストのクラスが取り込みから外れること（IN-2.7）を確かめる列がありません。
- 1 つの `@Test` に入っている独立した assert を、クラスごとに列に分けました。2 メソッドと 1 つの `@ArchTest` で 8 列です。1 列にまとめた判断は対応表に書いています。
- C01 は、ルールが成功すること（OU-2.1）だけを見ます。どのクラスが対象に入ったかは、C03〜C05 で確かめています。
- このクラスでは ◯ が付かない行：
  - IN-2.2（`BaseDirectoryInitializer` のネストした型）：【対象外】`BaseDirectoryInitializer` にはネストした型がなく（README は、このクラスにネストした型やラムダを持たせないとしています）、確かめる対象のクラスがありません。除外の正規表現（`BaseDirectoryInitializer(\$[^/]*)?\.class`）はネストした型も外します。
  - IN-2.7（テストのクラス）：【対象外】テストのクラスを外すのは ArchUnit の `ImportOption.DoNotIncludeTests` の振る舞いで、基盤の外のライブラリのものです。なお、テストのクラスはファイル API を使う（`StartupValidationTest` の `Files.createFile` など）ので、取り込まれれば `noDirectFileAccess`（C01）が違反になり、C01 が通ることで外れていると間接に分かります。
