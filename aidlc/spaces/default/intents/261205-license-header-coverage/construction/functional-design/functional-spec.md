# 機能仕様：ライセンスヘッダの追加と確認、カバレッジの計測

この作業は refactor です。基盤の振る舞いは変えません。この仕様では、ビルドの流れ（ヘッダの付与と確認、カバレッジの計測と報告）を決めます。データは `entities.md`、判断のルールは `rules.md` が正本です。ここでの図とルールの一覧は、それらの写しです。

ユーザーストーリーの段階は refactor の計画では行わないので、この段階は要件定義の FR を直接満たします。

## Sources

- `inception/requirements-analysis/requirements.md`（FR1〜FR4、NFR1〜NFR4）
- `construction/functional-design/functional-design-questions.md`（Q1 とまとめの確認）
- `entities.md`、`rules.md`（この段階）
- コード知識ベース：`aidlc/spaces/default/codekb/java-file-space-manager/code-quality-assessment.md`（所見 A〜C）
- `LICENSE` の付録、既存の `build.gradle.kts`

## 1. 構成の全体

```mermaid
flowchart LR
  H["LicenseHeader\n（build.gradle.kts の定数）"]
  subgraph spotless["Spotless（licenseHeader だけ）"]
    J["java\nすべての Java のソースセット"]
    P["javaProbe\nnullaway-probe の Java"]
    K["kotlinGradle\nルートの *.gradle.kts"]
  end
  H --> J
  H --> P
  H --> K
  subgraph test["test タスク"]
    A["JaCoCo のエージェント\nincludes = cherry.filespace.*"]
  end
  A --> R["jacocoTestReport\nmain だけ、HTML と XML"]
  C["check"] --> SC["spotlessCheck"]
  C --> test
```

テキストでの説明：ヘッダの文面は 1 か所で定義し、Spotless の 3 つの対象（java、javaProbe、kotlinGradle）が使います。`check` は `spotlessCheck` と `test` を含みます。`test` には JaCoCo のエージェントが付き、終わると `jacocoTestReport` が main だけの報告を作ります。

### ヘッダの形

Java と Kotlin スクリプトで共通の形です（`$YEAR` は Spotless が年に置き換えます）。

```
/*
 * Copyright $YEAR agwlvssainokuni
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
```

- 許諾文の文言と URL は、`LICENSE` の付録と一字一句同じにします。
- 先頭は `/*` です。`/**`（Javadoc）にはしません。区切りの判定（BR1.3）と混ざらないようにするためです。
- **空行はヘッダの定数の一部です**（R-01）。Spotless は空行を足さず、「ヘッダの文字列 + 区切りの行から後ろ」を組み立てます。そこで定数は、` */` の行のあとに空行 1 行を含めて終わらせます。これで、付けるときも確かめるときも、ヘッダと本文の間はちょうど空行 1 行になります。
- **`$YEAR` のエスケープ**（R-03）：`build.gradle.kts` の Kotlin の文字列では `$` がテンプレートとして読まれます。定数の中では `\$YEAR` と書きます。

### 対象と区切り

| 対象（format） | ファイル | 区切り（ヘッダの後ろに残す最初の行） |
|---|---|---|
| java | Gradle のすべての Java のソースセット（今は main、testFixtures、test） | 行の先頭が `package `、`import `、`/**`、`@` のどれか。4 つの選択肢を 1 つのかっこでまとめた正規表現にする（R-02。Spotless は先頭に行頭の記号を 1 つ足すだけなので、かっこがないと行頭の指定が最初の選択肢にしか効かない） |
| javaProbe | `src/test/resources/nullaway-probe/**/*.java` | java と同じ |
| kotlinGradle | ルートの `*.gradle.kts` | 行の先頭が空白でなく、`/*` で始まらない最初の行（正規表現の例：`^(?!/\*)\S`） |

**区切りの理由（BR1.3）**：Spotless は、区切りに当たる最初の行より前を「ヘッダ」とみなし、定義のヘッダに置き換えます。
- 普通のクラスでは、`package` の行が区切りになります。
- `package-info.java` では、`package` の前に Javadoc（`/**`）と `@NullMarked` があります。区切りが `package ` だけだと、これらがヘッダとして消えてしまいます。そこで、`/**` と `@` も区切りに含めます。
  - main の 2 ファイルは `/**` で始まるので、Javadoc から後ろが残ります。
  - `nullaway-probe` の 2 ファイルも、1 行の Javadoc（`/**`）から後ろが残ります。
- ヘッダ自身の行は `/*`、` *`、` */` で始まるので、どの区切りにも当たりません。
- Kotlin スクリプトでは、ヘッダより後ろの最初の行が `import` や `rootProject` などさまざまなので、「コメントでも空行でもない最初の行」を区切りにします。

## 2. ワークフロー

### WF1 ヘッダを付ける（BR1.1〜BR1.5、BR2.1、BR2.3）

1. `build.gradle.kts` に、Spotless のプラグインと、ヘッダの定数と、3 つの対象を設定する。
2. `./gradlew spotlessApply` を実行する。
3. Spotless が、対象のファイルのうちヘッダのないものの先頭に、ヘッダ（年は実行した年）を加える。ヘッダの定数は空行 1 行で終わるので、ヘッダと本文の間は空行 1 行になる。区切りから後ろの中身は変えない。
4. `git diff` で、変更がヘッダと空行 1 行の追加だけであることを確かめる。特に、4 つの `package-info.java` の Javadoc・`@NullMarked`・`package`・`import` が残っていることを確かめる（FR1.5 の受け入れ条件）。
5. `./gradlew spotlessCheck` が合格することを確かめる。

`build.gradle.kts` と `settings.gradle.kts` 自身も kotlinGradle の対象なので、手順 2 でヘッダが付きます。

### WF2 ヘッダを確かめる（BR1.2、BR2.2）

1. `./gradlew check`（または `build`）を実行すると、`spotlessCheck` が動く。
2. 対象のファイルごとに、先頭のヘッダを定義と比べる。年の位置は 4 桁の西暦ならどの年でも受け入れ、年以外は完全に一致することを求める。
3. 1 つでも合わなければ、`spotlessCheck` は失敗する。メッセージには、そのファイル名と、直すには `spotlessApply` を実行すればよいことが出る。

### WF3 確認の効き目を確かめる（BR2.4）

Code Generation で手で 1 回ずつ行い、結果を記録します（ソースは最後に元に戻します）。

| 確かめること | 操作 | 期待 |
|---|---|---|
| 付け忘れを見つける | 1 ファイルのヘッダを消す | `spotlessCheck` が失敗し、そのファイル名が出る |
| 年の混在を受け入れる | 1 ファイルの年を 2027 に替える | `spotlessCheck` が合格する |
| 文面の誤りを見つける | 1 ファイルの著作者名を替える | `spotlessCheck` が失敗する |
| 差分がヘッダだけである | `spotlessApply` のあとの `git diff` を見る | 各ファイルの差分が、先頭のヘッダと空行 1 行の追加だけである（R-01） |

### WF4 カバレッジを測って報告する（BR3.1〜BR3.5）

1. `./gradlew test` を実行すると、`test` タスクに JaCoCo のエージェントが付く。
   - エージェントが仕掛けを入れるのは、`cherry.filespace.*`（サブパッケージを含む）のクラスだけである。`NullAwayProbeTest` の中で動く javac・Error Prone・NullAway には入れない。
   - 既存の設定（システムプロパティ、`jvmArgumentProviders`、`jvmArgs`）は残る。
2. テストが終わると（失敗したときも含む）、`jacocoTestReport` が動く。
3. `jacocoTestReport` は、main のクラスだけを対象に、次の 2 つを作る。
   - HTML：`build/reports/jacoco/test/html/index.html`
   - XML：`build/reports/jacoco/test/jacocoTestReport.xml`
4. カバレッジの値は、ビルドの合否に影響しない（下限はない）。

**JaCoCo の版**：Gradle の `jacoco` プラグインの既定の版が Java 25 のクラスファイルに対応していない可能性があるので、`toolVersion` で固定の版を指定します。このマシンの Gradle のキャッシュには 0.8.16 があります。実装の時点で、その版が Java 25 に対応していることを確かめます。

**Spotless の版**：このマシンのキャッシュには、Gradle プラグインの 8.10.4、8.11.0、8.12.0 があります。実装の時点で、Gradle 9.9 で動く固定の版を選びます。

どちらかが動かない場合は、実装をそこで止めて本人に相談します（NFR3）。

### WF5 文書と記録（BR4.1〜BR4.3）

- README のビルドの節に、次の 2 つを書く。
  - ヘッダ：`./gradlew check` で確かめられる。付けるときは `./gradlew spotlessApply`。
  - カバレッジ：`./gradlew test` のあとに報告ができる。HTML と XML の場所。
- design-notes に、次のことを書く。
  - ヘッダの文面と対象と区切り（理由を含む）
  - Spotless を選んだ理由
  - 静的解析ツールを加えなかった理由
  - カバレッジの方針（main だけ、下限なし、計測を `cherry.filespace.*` に限る）
  - 今回測った値（行と分岐の割合）
  - WF3 の結果
- `./gradlew clean build` の所要時間を、Spotless と JaCoCo を加える前と後で 1 回ずつ測る。結果は design-notes と code-summary.md に書く。

### WF6 全体の確認（BR4.4、NFR1〜NFR3。R-04）

Code Generation の最後と Build and Test で行います。

1. `./gradlew clean build` が警告なしで成功し、テストがすべて合格する（今は 203 件）。`-Xlint:all -Werror` は残したまま。
2. `./gradlew dependencies --configuration runtimeClasspath` の結果が、`org.jspecify:jspecify` だけである（本体の依存に Spotless や JaCoCo が入っていない）。
3. Spotless のプラグインと JaCoCo の版が、`build.gradle.kts` に固定の値で書かれている。

## 3. エラーの扱い

| 場面 | 振る舞い | 種類 |
|---|---|---|
| ヘッダがない、または文面が違う | `spotlessCheck` が失敗し、ファイル名を出す | ビルドの失敗。`spotlessApply` で直す |
| Spotless が Gradle 9.9 で動かない、または JaCoCo が Java 25 のクラスを扱えない | 実装を止めて本人に相談する | 致命（NFR3） |
| テストが失敗した | `jacocoTestReport` は、それまでの実行データで報告を作る（finalizedBy）。ビルドはテストの失敗で失敗する | テストの失敗 |
| 所要時間が 2 倍を超えた | 本人に報告し、絞り込みを検討する | 報告（失敗ではない） |

## 4. ER 図（entities.md からの写し）

```mermaid
erDiagram
  LicenseHeader ||--|{ HeaderTarget : "使う"
  HeaderTarget }o--o{ ExcludedFile : "含まない"
  CoverageAgent ||--|| CoverageReport : "実行データを渡す"
```

テキストでの説明：1 つのヘッダの定義を、3 つの対象が使います。対象には、対象外のファイルは含まれません。カバレッジのエージェントは、1 つの報告に実行データを渡します。

## 5. ルールの一覧（rules.md からの写し）

| ID | 内容 |
|---|---|
| BR1.1〜BR1.5 | ヘッダの定義、年、区切り、空行、対象 |
| BR2.1〜BR2.4 | Spotless は licenseHeader だけ、`check` に含める、`spotlessApply`、効き目の確認 |
| BR3.1〜BR3.5 | JaCoCo の版と計測の対象、報告、タイミング、下限なし、既存の設定との共存 |
| BR4.1〜BR4.4 | README、design-notes、所要時間、全体の確認 |

## 6. レビュー指摘の反映

機能設計のレビュー指摘 R-01〜R-04 は、本人の Request Changes で、次のとおり反映しました。
- R-01：空行をヘッダの定数に含める（BR1.4、「ヘッダの形」、WF1、WF3）。
- R-02：区切りの選択肢をかっこでまとめる（BR1.3、「対象と区切り」）。
- R-03：`$YEAR` をエスケープする（BR1.1、「ヘッダの形」）。
- R-04：全体の確認を WF6 と BR4.4 に加え、NFR1〜NFR3 を追跡表に載せる。
