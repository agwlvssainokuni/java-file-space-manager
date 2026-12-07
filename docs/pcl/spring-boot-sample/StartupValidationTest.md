# マトリクス型 PCL：`StartupValidationTest`（起動時の検査と既定値）

対象：`examples/spring-boot-sample/src/test/java/cherry/filespace/example/StartupValidationTest.java`
仕様：`examples/spring-boot-sample/README.md` の「設定の書き方」（基盤の設定の検査は `docs/specification.md` 4.1・4.2）

`ApplicationContextRunner` で、設定と Bean の組み立ての部分（`SampleProperties`・`FileSpacesConfiguration`・`BaseDirectoryInitializer`）だけを起動します。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。多くの列は、補助の `withValidSettings` の設定を元に、1 つの値だけを変えています。

- `withValidSettings`：`base-directory` は一時ディレクトリの中（まだない）、`spaces` は `func-a: functions/a`・`func-b: functions/b`、`prefixes` は `a: func-a`・`b: func-b`。`temp-space`・`allowed-extensions`・`shared-spaces`・`run-spaces`・`transfers` は省略
- IN-2 の行には、その列で設定に書いた値（省略を含む）に ◯ を付けます。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[起動の範囲]** |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-1.1 | └ 設定と Bean の組み立て（`SampleProperties`・`FileSpacesConfiguration`・`BaseDirectoryInitializer`） | ◯ | ◯ | ◯ | ◯ |    | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-1.2 | └ 設定の値だけ（`SampleProperties`） |    |    |    |    | ◯ |    |    |    |    |    |    |
| IN | IN-2 | **[設定（`sample.*`）]** |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.1 | └ `base-directory` |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.1.1 | 　└ まだない（親のディレクトリもない） | ◯ |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.1.2 | 　└ まだない（親のディレクトリはある） |    | ◯ | ◯ | ◯ |    | ◯ | ◯ | ◯ | ◯ |    | ◯ |
| IN | IN-2.1.3 | 　└ 既にある |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.1.4 | 　└ 作れない（親が通常のファイル） |    |    |    |    |    |    |    |    |    | ◯ |    |
| IN | IN-2.1.5 | 　└ 省略 |    |    |    |    | ◯ |    |    |    |    |    |    |
| IN | IN-2.2 | └ `spaces` |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.2.1 | 　└ 重ならないサブパス（`functions/a`・`functions/b`） | ◯ | ◯ |    | ◯ |    | ◯ | ◯ |    |    | ◯ | ◯ |
| IN | IN-2.2.2 | 　└ 一時領域と重なるサブパス（`temp/a`） |    |    |    |    |    |    |    | ◯ |    |    |    |
| IN | IN-2.2.3 | 　└ 不正なサブパス（`../outside`） |    |    |    |    |    |    |    |    | ◯ |    |    |
| IN | IN-2.2.4 | 　└ 省略 |    |    | ◯ |    | ◯ |    |    |    |    |    |    |
| IN | IN-2.3 | └ `temp-space` |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.3.1 | 　└ 省略 | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |    | ◯ | ◯ | ◯ | ◯ |
| IN | IN-2.3.2 | 　└ 空文字 |    |    |    |    |    |    | ◯ |    |    |    |    |
| IN | IN-2.4 | └ `prefixes` |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.4.1 | 　└ どれも `spaces` にある機能ID を指す | ◯ |    |    | ◯ |    |    | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-2.4.2 | 　└ 複数の接頭辞が同じ機能ID を指す |    | ◯ |    |    |    |    |    |    |    |    |    |
| IN | IN-2.4.3 | 　└ `spaces` にない機能ID を指す |    |    |    |    |    | ◯ |    |    |    |    |    |
| IN | IN-2.4.4 | 　└ 省略 |    |    | ◯ |    | ◯ |    |    |    |    |    |    |
| IN | IN-2.5 | └ `allowed-extensions` |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.5.1 | 　└ 省略 | ◯ | ◯ | ◯ |    | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-2.5.2 | 　└ 大文字・先頭のドット・前後の空白を含む（`CSV, .Txt ,json`） |    |    |    | ◯ |    |    |    |    |    |    |    |
| IN | IN-2.6 | └ `shared-spaces` |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.6.1 | 　└ 省略 | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-2.6.2 | 　└ 正しい定義 |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.6.3 | 　└ `sub-path` を省く |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.6.4 | 　└ `function-ids` が空 |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.6.5 | 　└ `function-ids` に `spaces` にない機能ID を書く |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.7 | └ `run-spaces` |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.7.1 | 　└ 省略 | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |    |
| IN | IN-2.7.2 | 　└ 正しい定義 |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.7.3 | 　└ `function-id` に `spaces` にない機能ID を書く |    |    |    |    |    |    |    |    |    |    | ◯ |
| IN | IN-2.7.4 | 　└ 同じ組を 2 つ書く |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.8 | └ `transfers` |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.8.1 | 　└ 省略 | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-2.8.2 | 　└ 正しい定義 |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-1 | **[成功]** |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-1.1 | └ 起動に成功する | ◯ | ◯ | ◯ | ◯ |    |    |    |    |    |    |    |
| OU | OU-1.2 | └ `FileSpaces` の Bean が 1 つある | ◯ |    |    |    |    |    |    |    |    |    |    |
| OU | OU-1.3 | └ 基底ディレクトリができる | ◯ |    |    |    |    |    |    |    |    |    |    |
| OU | OU-2 | **[設定の値]** |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-2.1 | └ `spaces` が空 |    |    | ◯ |    |    |    |    |    |    |    |    |
| OU | OU-2.2 | └ `temp-space` が `temp` |    |    | ◯ |    |    |    |    |    |    |    |    |
| OU | OU-2.3 | └ `prefixes` が空 |    |    | ◯ |    |    |    |    |    |    |    |    |
| OU | OU-2.4 | └ `allowed-extensions` が `csv`・`txt` |    |    | ◯ |    |    |    |    |    |    |    |    |
| OU | OU-2.5 | └ `allowed-extensions` が小文字・ドットなしにそろう |    |    |    | ◯ |    |    |    |    |    |    |    |
| OU | OU-2.6 | └ `base-directory` が `build/sample-data/app` |    |    |    |    | ◯ |    |    |    |    |    |    |
| OU | OU-2.7 | └ `shared-spaces` が空 |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-2.8 | └ `run-spaces`・`transfers` が空 |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-3 | **[起動の失敗]** |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-3.1 | └ 原因の型 |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-3.1.1 | 　└ 根本原因が `IllegalArgumentException` |    |    |    |    |    | ◯ | ◯ | ◯ |    |    | ◯ |
| OU | OU-3.1.2 | 　└ スタックトレースに `IllegalArgumentException` を含む |    |    |    |    |    |    |    |    | ◯ |    |    |
| OU | OU-3.1.3 | 　└ `IllegalStateException`（基底ディレクトリを作れない） |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-3.2 | └ メッセージ |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-3.2.1 | 　└ 接頭辞と、その対応先の機能ID を示す |    |    |    |    |    | ◯ |    |    |    |    |    |
| OU | OU-3.2.2 | 　└ 一時領域が定義されていない |    |    |    |    |    |    | ◯ |    |    |    |    |
| OU | OU-3.2.3 | 　└ 領域が重なっている |    |    |    |    |    |    |    | ◯ |    |    |    |
| OU | OU-3.2.4 | 　└ 領域のサブパスが不正 |    |    |    |    |    |    |    |    | ◯ |    |    |
| OU | OU-3.2.5 | 　└ 基底ディレクトリを作れない |    |    |    |    |    |    |    |    |    | ◯ |    |
| OU | OU-3.2.6 | 　└ 共用領域の設定の誤り |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-3.2.7 | 　└ 実行領域の機能ID が、定義済みの機能ID でない |    |    |    |    |    |    |    |    |    |    | ◯ |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `startsWithoutExistingBaseDirectory` — 基底ディレクトリが親ごとなくても起動し、`FileSpaces` の Bean ができ、ディレクトリができる。同じ起動の結果を見るので 1 列（起動の成功 → Bean → 基底ディレクトリ）
- C02: `allowsSeveralPrefixesForOneFunctionId` — 複数の接頭辞が同じ機能ID を指しても起動する
- C03: `omittedValuesGetDefaults` — 省略した値に既定値が入る（`spaces`・`temp-space`・`prefixes`・`allowed-extensions`）。同じ起動の結果の設定の値を見るので 1 列（起動の成功 → 4 つの既定値）
- C04: `allowedExtensionsAreNormalized` — 許す拡張子を、小文字・ドットなしにそろえて受け取る。同じ起動の結果を見るので 1 列（起動の成功 → 許す拡張子）
- C05: `defaultBaseDirectoryIsAppUnderBuild` — `base-directory` の既定値は `build/sample-data/app`
- C06: `failsWhenPrefixPointsToUndefinedFunctionId` — 接頭辞の対応先の機能ID が `spaces` になければ、起動に失敗する。同じ起動の失敗を見るので 1 列（根本原因の型 → メッセージ）
- C07: `failsWithoutTempSpace` — `temp-space` が空なら、起動に失敗する。同じ起動の失敗を見るので 1 列（根本原因の型 → メッセージ）
- C08: `failsOnLibraryConfigErrorOverlappingSpaces` — 領域が一時領域と重なれば、基盤の検査で起動に失敗する。同じ起動の失敗を見るので 1 列（根本原因の型 → メッセージ）
- C09: `failsOnLibraryConfigErrorInvalidSubPath` — 領域のサブパスが不正なら、基盤の検査で起動に失敗する。同じ起動の失敗を見るので 1 列（スタックトレースの例外の型 → メッセージ）
- C10: `failsWhenBaseDirectoryCannotBeCreated` — 基底ディレクトリを作れなければ、起動に失敗する
- C11: `failsOnLibraryConfigErrorRunSpaceWithUndefinedFunctionId` — 実行領域の `function-id` が `spaces` になければ、基盤の検査で起動に失敗する。同じ起動の失敗を見るので 1 列（根本原因の型 → メッセージ）

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [設定]の `shared-spaces`（IN-2.6）は、どの列も省略（IN-2.6.1）です。正しい定義での起動（IN-2.6.2）と、README が起動の失敗として挙げる定義の誤り（IN-2.6.3〜2.6.5）の列がありません。
  - [設定]の `run-spaces`（IN-2.7）は、定義の誤りのうち、`spaces` にない機能ID（C11）だけに列があります。`transfers`（IN-2.8）は、どの列も省略です。
  - [設定]の `base-directory` が既にある場合（IN-2.1.3）の列がありません。
  - [起動の失敗]：基底ディレクトリを作れない場合（C10）は、メッセージだけを確かめ、原因の型（OU-3.1.3、`IllegalStateException`）を確かめていません。
- 各 `@Test` は 1 列です。1 列にまとめた判断は対応表に書いています。
- アサーションの弱い列：
  - C02 は、起動に成功することだけで、追加した接頭辞（`c`）の対応が設定に入ったことは確かめていません。
  - C03 は `shared-spaces`・`run-spaces`・`transfers` の既定値（空）を確かめていません（OU-2.7・OU-2.8）。
  - C09・C10 はスタックトレースの文字列で確かめていて、根本原因の型は確かめていません（C09 は、原因が `InvalidSpacePathException` であることをコメントで述べているだけ）。基盤では、規則違反のサブパスの `IllegalArgumentException` に原因 `InvalidSpacePathException` が付くことを、`FileSpacesConfigTest.invalidSubPathCarriesInvalidSpacePathCause` で確かめています。
- このクラスでは ◯ が付かない行：
  - IN-2.1.3（`base-directory` が既にある）：【未作成】どのテストクラスにも列がありません。このクラスと `FileApiIntegrationTest`・`SharedSpaceApiIntegrationTest`・`RunSpaceApiIntegrationTest` は、どれもまだない基底ディレクトリで起動します。
  - IN-2.6.2（`shared-spaces` の正しい定義）：【他クラス】`SharedSpaceApiIntegrationTest.permittedPrefixWritesAndReads` で確かめています（範囲：`application.yml` の `exchange` の定義で起動し、`app/shared/exchange` に書けること）。
  - IN-2.6.3（`sub-path` を省く）：【未作成】事例のテストにも、基盤のテストにも列がありません（基盤の `SharedSpaceDefinition` のサブパスが `null` の場合の拒否を確かめるテストがありません）。
  - IN-2.6.4（`function-ids` が空）：【他クラス】基盤の `SharedSpaceConfigTest.definitionRejectsEmptySetAndNullElement` で確かめています（範囲：`SharedSpaceDefinition` が空の集合を `IllegalArgumentException` で拒否すること）。
  - IN-2.6.5（`function-ids` に `spaces` にない機能ID を書く）：【他クラス】基盤の `SharedSpaceConfigTest.rejectsFunctionIdsThatAreNotDefinedFunctions` で確かめています（範囲：`FileSpacesConfig` が `IllegalArgumentException` で拒否すること）。
  - IN-2.6.4・IN-2.6.5（事例の起動の失敗として出ること）、OU-3.2.6（共用領域の設定の誤りのメッセージ）：【未作成】事例のテストに列がありません。
  - IN-2.7.2（`run-spaces` の正しい定義）：【他クラス】`RunSpaceApiIntegrationTest.sendCopiesToRunSpaceAndKeepsSource` で確かめています（範囲：`application.yml` の `func-batch` の実行領域の定義で起動し、`app/runs/batch/run-1` にファイルができること）。
  - IN-2.7.4（`run-spaces` に同じ組を 2 つ書く）：【他クラス】基盤の `RunSpaceConfigTest.rejectsDuplicatePair` で確かめています（範囲：`FileSpacesConfig` が `IllegalArgumentException` で拒否すること）。事例の起動の失敗として出ることは【未作成】です。
  - IN-2.8.2（`transfers` の正しい定義）：【他クラス】`RunSpaceApiIntegrationTest.sendCopiesToRunSpaceAndKeepsSource`・`receiveCopiesFromRunSpaceAndKeepsSource`・`transferWithoutRuleIs403` で確かめています（範囲：`application.yml` の 2 つのルールの向きのとおりに、送る・受け取るが 201 か 403 になること）。
  - OU-2.7（`shared-spaces` の既定値が空）、OU-2.8（`run-spaces`・`transfers` の既定値が空）：【未作成】どのテストクラスにも列がありません。
  - OU-3.1.3（基底ディレクトリを作れないときの `IllegalStateException`）：【未作成】どのテストクラスにも列がありません。
