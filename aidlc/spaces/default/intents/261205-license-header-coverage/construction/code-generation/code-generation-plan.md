# コード作成の計画：ライセンスヘッダの追加と確認、カバレッジの計測

## Summary

- Builds: Spotless によるライセンスヘッダの付与と確認、全ソースへのヘッダの追加、JaCoCo によるカバレッジの計測と報告
- Touches: `build.gradle.kts`、`settings.gradle.kts`、`src/**` のすべての Java（ヘッダの追加だけ）、`src/test/resources/nullaway-probe/**`、`README.md`、`docs/design-notes.md`
- Tests: 新しいテストのファイルは作らない。確認は `spotlessCheck`（`check` に含まれる）、手での確認 4 点、報告の生成、既存の 203 件の合格で行う

## 前提

- 入力：`requirements.md`（FR1〜FR4、NFR1〜NFR4）、`functional-spec.md`（WF1〜WF6）、`rules.md`（BR1.1〜BR4.4）、`entities.md`。ユーザーストーリーはない（refactor）ので、各ステップは FR と BR に対応づける。
- Testing Contract：test-after、テスト戦略は Minimal。
  - この作業はビルドの構成だけを変え、新しい振る舞いのコードを書かない。
  - そのため、要件の確認は「ビルドの道具そのものの検査」と「手での確認」で行う。ビルドの道具そのものの検査とは、`spotlessCheck` と、報告ができることの確認である。
  - ヘッダの有無を調べる JUnit のテストは、`spotlessCheck` と同じことを二重に確かめるだけなので作らない。
- 使う版（固定。NFR3）：
  - Spotless の Gradle プラグイン `com.diffplug.spotless`：8.12.0（このマシンのキャッシュにある最新）。Gradle 9.9 で動かなければ、キャッシュにある 8.11.0、8.10.4 の順に試す。どれも動かなければ止めて本人に相談する。
  - JaCoCo：`toolVersion = "0.8.16"`（キャッシュにある）。Java 25 のクラスを扱えなければ止めて本人に相談する。
- コミット：チームのルールに従い、各ステップの終わりにコミットする（日本語のメッセージ。`aidlc/` と `.idea/` も含める）。
- 既存のファイルのうち変更するもの：
  - `build.gradle.kts`、`settings.gradle.kts`：作業の中心と、ヘッダの対象のため。
  - `src/**`：ヘッダの追加だけ。
  - `README.md`、`docs/design-notes.md`：要件 FR4.1、FR4.2 が変更を求めるため。

## ステップ

### Step 1: 変更前の所要時間を測り、既存のビルドとテストを確かめる（NFR4、NFR1／BR4.3）

- [x] `./gradlew clean build --offline` を実行し、成功することと、所要時間（Gradle が出す `BUILD SUCCESSFUL in ...`）を記録する。
- [x] テストが 203 件合格していることを確かめる（`build/test-results/test/*.xml` の集計）。
- [x] 記録は Step 7 で design-notes と code-summary.md に書く。コミットはしない（変更がないため）。

### Step 2: Spotless を設定する（FR1.1〜FR1.4、FR2.1、FR2.2／BR1.1〜BR1.5、BR2.1、BR2.2）

- [x] `build.gradle.kts` の `plugins` に `id("com.diffplug.spotless") version "8.12.0"` を加える（動かなければ前提のとおり版を下げる）。
- [x] ヘッダの定数を 1 か所で定義する（BR1.1、BR1.4）。
  - 中身は functional-spec.md の「ヘッダの形」のとおり。`$YEAR` は `\$YEAR` と書く。
  - 定数は ` */` の行のあとに空行 1 行を含めて終わる。
- [x] `spotless { }` に、3 つの format を設定する。どれも `licenseHeader` だけを置き、整形の手順は加えない（BR2.1）。
  - `java { }`：対象は Gradle のすべての Java のソースセット（Spotless の既定）。区切りは `(package |import |/\*\*|@)` のように、4 つの選択肢を 1 つのかっこでまとめる（BR1.3）。
  - `format("javaProbe") { }`：対象は `src/test/resources/nullaway-probe/**/*.java`。ヘッダと区切りは java と同じ。
  - `kotlinGradle { }`：対象はルートの `*.gradle.kts`。区切りは `(?!/\*)\S`（Spotless が先頭に行頭の記号を足す）。
- [x] 年を最新の年に書き換える設定（`updateYearWithLatest`）は使わない（BR1.2）。
- [x] `./gradlew spotlessCheck --offline` が動くことを確かめる（この時点では、ヘッダがないので失敗するのが正しい）。
- [x] コミットする。

### Step 3: すべての対象にヘッダを付ける（FR1.5、FR2.3／BR1.3、BR1.4、BR2.3）

- [x] `./gradlew spotlessApply --offline` を実行する。
- [x] `git diff` で、すべての変更が「先頭のヘッダと空行 1 行の追加」だけであることを確かめる。
- [x] 4 つの `package-info.java` で、Javadoc・`@NullMarked`・`package`・`import` の行が残っていることを確かめる。
  - main：`src/main/java/cherry/filespace/package-info.java`、`src/main/java/cherry/filespace/config/package-info.java`
  - nullaway-probe：`src/test/resources/nullaway-probe/clean/probe/package-info.java`、`src/test/resources/nullaway-probe/violation/probe/package-info.java`
- [x] Gradle 自身のファイル（`gradlew`、`gradlew.bat`、`gradle/wrapper/**`）と Markdown が変わっていないことを確かめる（BR1.5）。
- [x] `./gradlew spotlessCheck --offline` が合格することを確かめる。
- [x] `./gradlew build --offline` が成功し、203 件が合格することを確かめる。特に、`NullAwayProbeTest` と本体の NullAway の検査（`compileJava`）が通ること。
- [x] コミットする。

### Step 4: ヘッダの確認の効き目を手で確かめる（FR2.2／BR1.2、BR2.4）

functional-spec.md の WF3 の 3 点を、1 つずつ行う。どの確認の後も、ソースを元に戻す。
- [x] 1 ファイルのヘッダを消すと、`spotlessCheck` が失敗し、そのファイル名が出ること。
- [x] 1 ファイルのヘッダの年を 2027 に替えても、`spotlessCheck` が合格すること。
- [x] 1 ファイルの著作者名を替えると、`spotlessCheck` が失敗すること。
- [x] すべて元に戻し、`git status` で差分がないことを確かめる。結果は Step 7 で記録する。

### Step 5: JaCoCo を設定してカバレッジを測る（FR3.1〜FR3.5／BR3.1〜BR3.5）

- [ ] `plugins` に `jacoco` を加え、`jacoco { toolVersion = "0.8.16" }` を設定する。
- [ ] `tasks.test` で、次の 2 つを設定する（既存の設定はそのまま残す。BR3.5）。
  - JaCoCo のエージェントの `includes` を `cherry.filespace.*` にする（BR3.1）。
  - `finalizedBy(tasks.jacocoTestReport)` にする（BR3.3）。
- [ ] `tasks.jacocoTestReport` で、報告の形式を `html` と `xml` だけにする（csv は作らない。BR3.2）。対象のクラスは既定（main のソースセット）のまま。
- [ ] カバレッジの下限の検査（`jacocoTestCoverageVerification`）は設定しない（BR3.4）。
- [ ] `./gradlew test --offline` を実行し、次のことを確かめる。
  - 203 件が合格する。
  - `build/reports/jacoco/test/html/index.html` と `build/reports/jacoco/test/jacocoTestReport.xml` ができる。
  - 報告に載るパッケージが `cherry.filespace` と `cherry.filespace.config` だけである。
- [ ] 報告から、行と分岐のカバレッジの値を読み取る（Step 7 で記録する）。
- [ ] コミットする。

### Step 6: 変更後の所要時間を測る（NFR4／BR4.3）

- [ ] `./gradlew clean build --offline` を実行し、所要時間を記録する（Spotless と JaCoCo を合わせたもの）。
- [ ] Step 1 と比べ、2 倍を超えていれば本人に報告する（失敗の基準ではない）。結果は Step 7 で記録する。

### Step 7: 文書を書く（FR4.1、FR4.2／BR4.1、BR4.2）

- [ ] `README.md` のビルドの節に、次の 2 つを書く。
  - ヘッダ：`./gradlew check` で確かめられること。付けるときは `./gradlew spotlessApply` を使うこと。
  - カバレッジ：`./gradlew test` のあとに報告ができること。HTML と XML の場所。
- [ ] `docs/design-notes.md` に、新しい章を加える。中身は次のとおり。
  - ヘッダの文面と対象と区切り（`package-info.java` を守る理由、空行を定数に含める理由、`$YEAR`）
  - Spotless を選んだ理由
  - 静的解析ツールを加えなかった理由
  - カバレッジの方針（main だけ、下限なし、計測を `cherry.filespace.*` に限る）と理由
  - 今回測った値（行と分岐の割合）。今後、下限を決めるときの基準値になる。
  - Step 4 の確認の結果
  - Step 1 と Step 6 の所要時間
- [ ] `./gradlew spotlessCheck --offline` が合格することを確かめる（Markdown は対象外なので、変わらないはず）。
- [ ] コミットする。

### Step 8: 全体を確かめる（NFR1〜NFR3／BR4.4）

- [ ] `./gradlew clean build --offline --warning-mode all` が警告なしで成功し、テストが 203 件合格することを確かめる。
- [ ] `./gradlew dependencies --offline --configuration runtimeClasspath -q` の結果が `org.jspecify:jspecify:1.0.0` だけであることを確かめる。
- [ ] Spotless と JaCoCo の版が `build.gradle.kts` に固定の値で書かれていることを確かめる。
- [ ] コミットする（変更がある場合）。

## FR と ステップの対応

| FR / NFR | ステップ |
|---|---|
| FR1.1〜FR1.4 | Step 2 |
| FR1.5 | Step 3 |
| FR2.1 | Step 2 |
| FR2.2 | Step 2、Step 4 |
| FR2.3 | Step 3 |
| FR3.1〜FR3.5 | Step 5 |
| FR4.1、FR4.2 | Step 7 |
| NFR1 | Step 1、Step 3、Step 8 |
| NFR2、NFR3 | Step 8（NFR3 は Step 2、Step 5 でも） |
| NFR4 | Step 1、Step 6 |

## Testing Contract

```json
{
  "version": 1,
  "methodology": "test-after",
  "source": "org",
  "ordering": "implement each applicable testable layer, then write and run that layer's tests.",
  "scope": "refactor",
  "test_strategy": "minimal",
  "project_type": "brownfield",
  "applicable_notes": [
    {
      "layer": "org",
      "text": "We treat tests as a first-class deliverable in every Bolt. The specific\nmethodology (TDD, BDD, ATDD, or classic test-after) is affirmed at\npractices-discovery and recorded in `team.md` under this heading with explicit\n`Methodology` and `Ordering` fields; Code Generation resolves those fields\nindependently from coverage, tooling, and scope notes.\n\nWhen no posture has been affirmed, our default per scope is:\n- **Methodology**: test-after\n- **Ordering**: implement each applicable testable layer, then write and run\n  that layer's tests.\n- `mvp`, `enterprise`, `feature`, `infra` add an 80% line-coverage\n  floor and CI execution before merge.\n- `bugfix`, `security-patch` add a targeted regression for the specific\n  bug/vulnerability and require the existing suite to remain green.\n- `express` uses the Minimal strategy: requirement-driven unit tests (one per\n  requirement, with a happy-path floor per component); existing tests remain\n  green.\n- `poc`, `refactor`, `workshop`, `classic` add no extra new-test floor and require the\n  existing suite to remain green.\n\nThe active `Test Strategy` still applies in every scope and determines test\nvolume/types. Scope floors are additive; they never reduce or replace the\nselected strategy.\n\nBuild and Test verifies defined coverage floors and affirmed quality targets;\nthey may not be weakened to make a step pass.\n\nAffirm a stricter posture in `team.md` if the team commits to one."
    }
  ],
  "obligations": {
    "strategy": "minimal",
    "strategy_volume": [
      "One verifiable test per requirement at the narrowest effective level.",
      "At least one happy-path unit test per component.",
      "Unit tests are the default; a bugfix/security scope floor may require an integration or E2E regression when that is the narrowest level that reproduces the defect."
    ],
    "scope_floor": [
      "Keep the existing test suite green.",
      "This scope adds no extra new-test floor beyond the selected test strategy."
    ],
    "combination_rule": "Apply every selected-strategy obligation and every scope-floor obligation; neither replaces the other, and a targeted scope regression may add the narrowest necessary test type beyond the strategy default."
  },
  "plan_profile": {
    "methodology": "test-after",
    "runner_step": "Verify the existing test runner/configuration and record the exact unit-scoped command.",
    "runner_ready_before_first_test": true,
    "testable_layers": [
      "Data model / database behavior",
      "Repository / data access",
      "Business logic",
      "API / endpoint",
      "Frontend behavior"
    ],
    "steps": [
      "Project structure and production configuration skeleton.",
      "Verify the existing test runner/configuration and record the exact unit-scoped command.",
      "Data model / database behavior - implement.",
      "Data model / database behavior - write and run its tests after implementation.",
      "Repository / data access - implement.",
      "Repository / data access - write and run its tests after implementation.",
      "Business logic - implement.",
      "Business logic - write and run its tests after implementation.",
      "API / endpoint - implement.",
      "API / endpoint - write and run its tests after implementation.",
      "Frontend behavior - implement.",
      "Frontend behavior - write and run its tests after implementation.",
      "Environment/build configuration.",
      "Documentation and traceability."
    ]
  },
  "input_sha256": "sha256:0d8b164a5bff2fb518cf2ac27a960cbd6832c6fafd6d7d614ae84333bd43b828",
  "contract_sha256": "sha256:0dee2cfbc94226c7ee8301c26c6f7af074674b22285ec8dbda397dbb28e59908"
}
```
