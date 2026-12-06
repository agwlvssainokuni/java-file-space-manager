# マトリクス型 PCL：`NullAwayProbeTest`（NullAway の効き目）

対象：`src/test/java/cherry/filespace/NullAwayProbeTest.java`
仕様：`docs/specification.md` 9.3、9.4（NullAway の行）

NullAway が実際に効いていることを、同じ構成の 2 つのソースをコンパイルして確かめます。2 つのソースは `src/test/resources/nullaway-probe/{clean,violation}/probe/` にあり、どちらも `package-info.java` に `@NullMarked` を付けています。違いは `Probe#value()` の戻り値だけです。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。テストの前提は次のとおりです。

- NullAway の設定は、`build.gradle.kts` の `nullAwayArgs`（`-Xep:NullAway:ERROR`、`-XepOpt:NullAway:OnlyNullMarked=true`、`-XepOpt:NullAway:JSpecifyMode=true`）を、システムプロパティ `filespace.nullaway.args` で受け取ります。本体のコンパイルと同じ値です。
- Error Prone のクラスパスと、コンパイルのクラスパス（本体のコンパイルのクラスパス）も、システムプロパティで受け取ります。どれかがなければ `fail` します。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[コンパイルするソース（`probe` パッケージ、`@NullMarked`）]** |   |   |   |   |
| IN | IN-1.1 | └ 比較用（`Probe#value()` が `"ok"` を返す） | ◯ |   |   |   |
| IN | IN-1.2 | └ 違反用（`Probe#value()` が `null` を返す） |   | ◯ | ◯ | ◯ |
| IN | IN-2 | **[NullAway の設定]** |   |   |   |   |
| IN | IN-2.1 | └ 本体（`compileJava`）と同じ設定（`build.gradle.kts` の `nullAwayArgs` をシステムプロパティで受け取る） | ◯ | ◯ | ◯ | ◯ |
| IN | IN-2.2 | └ testFixtures・テストの設定（`-Xep:NullAway:OFF`） |   |   |   |   |
| IN | IN-3 | **[実行環境]** |   |   |   |   |
| IN | IN-3.1 | └ `./gradlew test` で動かす（システムプロパティと JDK のコンパイラがある） | ◯ | ◯ | ◯ | ◯ |
| OU | OU-1 | **[比較用の結果]** |   |   |   |   |
| OU | OU-1.1 | └ エラーなくコンパイルできる | ◯ |   |   |   |
| OU | OU-2 | **[違反用の結果]** |   |   |   |   |
| OU | OU-2.1 | └ コンパイルが失敗する |   | ◯ |   |   |
| OU | OU-2.2 | └ エラーの診断が 1 件以上ある |   |   | ◯ |   |
| OU | OU-2.3 | └ エラーの診断がすべて `[NullAway]` のものである |   |   |   | ◯ |
| OU | OU-3 | **[そのほかの設定の効き目]** |   |   |   |   |
| OU | OU-3.1 | └ testFixtures・テストでは、同じ違反がエラーにならない |   |   |   |   |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `nullAwayRejectsViolationAndAcceptsClean`（比較用） — 比較用のソースはエラーなくコンパイルできる（確認の仕組みが壊れていない）
- C02: `nullAwayRejectsViolationAndAcceptsClean`（違反用の成否） — 違反用のソースはコンパイルが失敗する
- C03: `nullAwayRejectsViolationAndAcceptsClean`（違反用の診断の件数） — エラーの診断がある
- C04: `nullAwayRejectsViolationAndAcceptsClean`（違反用の診断の種類） — エラーはすべて NullAway のもの

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [NullAway の設定]：本体と同じ設定（IN-2.1）だけです。9.4 の「testFixtures とテストでは `-Xep:NullAway:OFF`」（IN-2.2・OU-3.1）は、このクラスでは確かめていません。
- 1 つの `@Test` に入っている独立した検証を、列に分けました。1 メソッドで 4 列です。
  - C01 は、確認の仕組み（コンパイラ・クラスパス・Error Prone の読み込み）が壊れていないことの確認です。C02〜C04 が意味を持つための前提でもあります。
  - JDK のコンパイラが取れること・テストのリソースがあること・システムプロパティがあることの assert（`assertNotNull`・`fail`）は、テストの前提の確認なので列にしていません。
- アサーションの弱い列：
  - C04：診断のすべてが `[NullAway]` を含むことを確かめるループです。診断が 0 件なら必ず通りますが、C03 で 1 件以上あることを確かめているので、組み合わせとしては足ります。
  - C02〜C04：違反の種類は「`@NullMarked` のパッケージで null を返す」1 つだけです。`JSpecifyMode`・`OnlyNullMarked` の設定がそれぞれ効いていることを区別して確かめてはいません。
- このクラスでは ◯ が付かない行：
  - IN-2.2・OU-3.1（testFixtures・テストでの NullAway の無効化）：【対象外】仕様 9.4 がテストで確かめると定めているのは、本体の設定で NullAway が効いていることだけです。この無効化は `build.gradle.kts` の設定で指定しているだけです。
