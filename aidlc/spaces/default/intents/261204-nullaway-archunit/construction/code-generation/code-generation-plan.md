# コード作成の計画：JSpecify・NullAway の導入と、ファイル操作を基盤に限る ArchUnit ルール

## Summary

- Builds: JSpecify の注釈、Error Prone と NullAway によるコンパイル時の検査、testFixtures で配る ArchUnit ルール、それぞれを確かめるテスト
- Touches: `build.gradle.kts`、`src/main/java/cherry/filespace/**`（注釈と指摘の修正）、新規 `src/testFixtures/java/cherry/filespace/archunit/`、新規 `src/test/java/cherry/filespace/archunit/**`、新規 `src/test/resources/nullaway-probe/**`、`README.md`、`docs/design-notes.md`
- Tests: 新しいテスト 13 件（ArchUnit ルール 12 件、NullAway の効き目 1 件）と、既存の 190 件をすべて合格のまま保つ

## 前提

- 入力：`requirements.md`（FR1〜FR5、NFR1〜NFR3）、`functional-spec.md`（WF1〜WF5）、`rules.md`（BR1.1〜BR5.2）、`entities.md`。ユーザーストーリーはない（refactor）ので、各ステップは FR と BR に対応づける。
- テストの進め方：Testing Contract は test-after、テスト戦略は Minimal。各層を作ってから、その層のテストを書いて動かす。
- 使うバージョン（すべて固定。NFR3）：
  - Error Prone の Gradle プラグイン `net.ltgt.errorprone` 5.2.0
  - Error Prone `com.google.errorprone:error_prone_core` 2.53.0
  - NullAway `com.uber.nullaway:nullaway` 0.14.4
  - JSpecify `org.jspecify:jspecify` 1.0.0
  - ArchUnit `com.tngtech.archunit:archunit-junit5` 1.5.1
- コミット：チームのルールに従い、各ステップの終わりにコミットする（日本語のメッセージ。`aidlc/` と `.idea/` も含める）。
- 既存のファイルのうち変更するもの：
  - `build.gradle.kts`：作業の中心のため。
  - `README.md`、`docs/design-notes.md`：要件 FR5.1、FR5.2 が変更を求めるため。

## ステップ

### Step 1: ビルドの構成を整え、Error Prone と NullAway が Java 25 で動くことを確かめる（FR1.1、FR2.1、FR2.2、FR3.1、FR4.1、NFR2、NFR3／BR1.1、BR2.1、BR2.2、BR2.5、BR3.1、BR3.3、BR4.1）

- [x] `build.gradle.kts` の `plugins` を次のとおりにする。
  - `java` を `java-library` に替える。
  - `java-test-fixtures` と `net.ltgt.errorprone`（5.2.0）を加える。
- [x] 依存を加える。
  - `api("org.jspecify:jspecify:1.0.0")`
  - `errorprone("com.google.errorprone:error_prone_core:2.53.0")`
  - `errorprone("com.uber.nullaway:nullaway:0.14.4")`
  - `testFixturesApi("com.tngtech.archunit:archunit-junit5:1.5.1")`
- [x] NullAway の設定を、Error Prone の引数の列として 1 か所で定義する（BR2.5）。中身は `-Xep:NullAway:ERROR`、`-XepOpt:NullAway:OnlyNullMarked=true`、`-XepOpt:NullAway:JSpecifyMode=true`。
- [x] コンパイルの設定を、ソースセットごとに分ける。
  - `compileJava`：上の列を Error Prone の引数に渡す。
  - `compileTestFixturesJava`、`compileTestJava`：NullAway だけを無効にする（`-Xep:NullAway:OFF`）。Error Prone のほかのチェックは残す（BR2.1、BR3.1）。
  - すべてのソースセットで、`-Xlint:all -Werror` を残す。
- [x] 依存の方針のコメント（「本体は JDK 以外に依存しない」）を、「JSpecify だけを例外とする」に書き換える。
- [x] `./gradlew compileJava` を動かし、Error Prone と NullAway が起動することを確かめる。
  - JDK の内部 API へのアクセスで失敗する場合は、`--add-exports` / `--add-opens` を渡す（通常の設定作業）。
  - それでも起動しない場合は、ここで作業を止めて本人に相談する（BR3.3）。
  - この時点では、NullAway の指摘で失敗してよい（Step 2 で直す）。
- [x] コミットする。

### Step 2: 本体に null 注釈を付け、NullAway と Error Prone の指摘を直す（FR1.2、FR1.3、FR1.4、FR2.3、FR3.1、FR3.2／BR1.2、BR1.3、BR1.4、BR2.3、BR3.1、BR3.2）

- [x] `package-info.java` を作り、`@NullMarked` を付ける。対象は次の 2 つ。
  - `src/main/java/cherry/filespace/package-info.java`
  - `src/main/java/cherry/filespace/config/package-info.java`
- [x] `@Nullable`（`org.jspecify.annotations.Nullable`）を付ける。
  - `DefaultFileSpaceManager#ownFunctionId` の戻り値
  - `FileSpaces` のコンストラクタの中のローカル変数 `tempRoot`。フィールドが null を取りうるなら、そのフィールドと、それを返すメソッドにも付ける。
  - `TransferPolicy#allows` / `#hasAnyRule` の引数 `currentFunctionId`
  - `DefaultFileSpaceManager` の `postVisitDirectory` の引数 `exc`
  - そのほか、NullAway が指摘した箇所のうち、実際に null を取りうるもの（`Path#getFileName`、`Path#getParent`、`Map#get` の戻り値を受ける変数など）
- [x] null を取りえないのに NullAway が指摘する箇所は、コードで非 null を示す。示せない箇所に限り、理由をコメントに書いて抑止する（BR2.3）。
- [x] 引数の null を実行時に拒否する既存の検査は、そのまま残す（BR1.4）。
- [x] Error Prone の標準チェックの指摘（main と test）を直す。
  - 直すのが妥当でないものは、チェックを個別に無効にする。名前と理由を `build.gradle.kts` のコメントに書き、Step 7 で design-notes にも書く（BR3.2）。
- [x] `./gradlew compileJava compileTestJava` が警告なしで成功することを確かめる。
- [x] コミットする。

### Step 3: 既存のテストを動かす（NFR1、FR1.4）

- [x] `./gradlew test` を動かし、既存の 190 件がすべて合格することを確かめる（注釈と指摘の修正で、振る舞いが変わっていないことの確認）。
- [x] 失敗したら、Step 2 の変更を直す（テストは変えない）。
- [x] コミットする（変更がある場合）。

### Step 4: 配る ArchUnit ルールを作る（FR4.1〜FR4.3／BR4.1〜BR4.6、BR4.8）

- [x] `src/testFixtures/java/cherry/filespace/archunit/FileSpaceArchRules.java` を作る。
  - インスタンスを作れない `final` クラスにする。
  - `public static final ArchRule NO_DIRECT_FILE_ACCESS` を 1 つ置く。
  - 対象：パッケージが `cherry.filespace` と `cherry.filespace.config` のどちらとも完全に一致しないクラス（サブパッケージは対象に含める）（BR4.2）。
  - 禁止：
    - 次の型への依存：`java.nio.file.Files`、`java.io.File`、`FileInputStream`、`FileOutputStream`、`FileReader`、`FileWriter`、`RandomAccessFile`、`java.nio.channels.FileChannel`、`AsynchronousFileChannel`、`java.nio.file.FileSystems`、`java.nio.file.spi.FileSystemProvider`
    - 次のメソッドの呼び出し：`Path#toFile`、`Path#toRealPath`（BR4.3）
  - `Path` 型と、それ以外の `Path` のメソッドは禁止しない（BR4.4）。
  - 説明文を付ける（例：「基盤（cherry.filespace）の外のクラスはファイル API を直接使ってはならない」）。理由（because）も付ける（BR4.5）。
  - 検査対象が 0 件でも失敗しないようにする（`allowEmptyShould(true)`）（BR4.6）。
- [x] このクラス自身は、ファイル API を使わない（BR4.8）。
- [x] `./gradlew compileTestFixturesJava` が警告なしで成功することを確かめる。
- [x] コミットする。

### Step 5: ArchUnit ルールのテストを書いて動かす（FR4.4、FR4.5／BR4.5〜BR4.8）

- [x] `src/test/java/cherry/filespace/archunit/samples/` に、サンプルのクラスを置く。どれもテストの中で取り込むだけで、実行はしない（ファイルには触れない）。
  - 違反するもの 8 つ（FR4.2 の 5 分類をすべて含む）：
    - `UsesFiles`（`Files` のメソッドを呼ぶ）
    - `UsesFileStream`（`FileInputStream` を生成する）
    - `HasFileParameter`（`java.io.File` 型の引数を持つだけ）
    - `UsesFileChannel`（`FileChannel` を開く）
    - `CallsToFile`（`Path#toFile` を呼ぶ）
    - `CallsToRealPath`（`Path#toRealPath` を呼ぶ）
    - `UsesFileSystems`（`FileSystems` を使う）
    - `UsesFileSystemProvider`（`FileSystemProvider` を使う）
  - 違反しないもの 1 つ：`UsesPathOnly`（`Path.of` と `Path#resolve` だけを使い、`Path` 型の引数を持つ）
  - Error Prone の標準チェック（戻り値を使わない、など）に掛からないように書く。
- [x] `src/test/java/cherry/filespace/archunit/FileSpaceArchRulesTest.java` を作る。テストは 12 件。
  - 検出の確認：違反するサンプル 8 つについて、それぞれ違反が報告されること（8 件。分類 5 つをすべて確かめる）
  - 違反しないこと：`UsesPathOnly`（1 件）
  - メッセージ：`UsesFiles` の違反メッセージに、説明文、`cherry.filespace.archunit.samples.UsesFiles`、`java.nio.file.Files` が含まれること（1 件。BR4.5）
  - 回帰の見張り：main の出力ディレクトリ（`FileSpaceManager` のクラスの場所）から取り込み、1 件以上取り込めて、違反 0 件で合格すること（1 件）。コメントに、「現時点では検査対象が 0 件で、基盤の外のパッケージが本体に加わったときの見張りである」と書く（BR4.7）。
  - ルールのクラス自身：testFixtures の出力ディレクトリ（`FileSpaceArchRules` のクラスの場所）から取り込み、1 件以上取り込めて、違反 0 件であること（1 件。BR4.8）
- [x] `./gradlew test --tests 'cherry.filespace.archunit.*'` を動かし、合格することを確かめる。
- [x] コミットする。

### Step 6: NullAway の効き目の確認を作って動かす（FR2.4／BR2.4、BR2.5）

- [x] `src/test/resources/nullaway-probe/` に、2 つのソースを置く。どちらも同じ構成で、違いは `value()` メソッドの戻り値だけ（R-04）。
  - `clean/probe/package-info.java`（`@NullMarked`）と `clean/probe/Probe.java`（`value()` が `"ok"` を返す）
  - `violation/probe/package-info.java`（`@NullMarked`）と `violation/probe/Probe.java`（`value()` が `null` を返す）
- [x] `build.gradle.kts` を変更する。
  - Error Prone と NullAway の実行に要るクラスパスを、専用の構成（例：`nullawayProbe`）から作る。
  - `test` タスクに、システムプロパティを 3 つ渡す。
    - `filespace.nullaway.args`：Step 1 で定義した列を、空白区切りの 1 つの文字列にしたもの
    - `filespace.errorprone.path`：上のクラスパス
    - `filespace.probe.classpath`：JSpecify のクラスパス
  - `test` タスクに、JDK のコンパイラの内部パッケージを開く JVM 引数（`--add-exports` / `--add-opens`）を渡す。
- [x] `src/test/java/cherry/filespace/NullAwayProbeTest.java` を作る（1 件）。
  - システムプロパティを 3 つ読む。どれかがなければ失敗させる。
  - `ToolProvider.getSystemJavaCompiler()` を使う。取得できなければ失敗させる。
  - 引数は、`-XDcompilePolicy=simple`、`--should-stop=ifError=FLOW`、`-processorpath`、`-classpath`、`-d <一時ディレクトリ>`、`-Xplugin:ErrorProne <列>`。
  - 比較用がエラーなくコンパイルできることと、違反用が `[NullAway]` の印のあるエラーで失敗することを、両方確かめる。
  - 一時ディレクトリは JUnit の `@TempDir` を使う。
- [x] `./gradlew test --tests 'cherry.filespace.NullAwayProbeTest'` を動かし、合格することを確かめる。
- [x] NullAway の列を一時的に `-Xep:NullAway:OFF` に替えると、このテストが失敗することを手で確かめる。確かめたら元に戻し、その結果を code-summary.md に書く（FR2.4 の受け入れ条件）。
- [x] コミットする。

### Step 7: 文書を書く（FR5.1、FR5.2／BR5.1、BR5.2）

- [ ] `README.md` に、次の 2 節を加える。
  - null 注釈：公開 API は `@NullMarked`。`null` を取りうる箇所は `@Nullable`。
  - ArchUnit ルールの使い方：
    - `includeBuild` またはプロジェクト依存で、`testImplementation(testFixtures(...))` を加える例
    - `ImportOption.DoNotIncludeTests` を使うテストの例（WF5 の例）
    - 成果物の公開は別の作業であること
- [ ] `docs/design-notes.md` に、次を加える。
  - 本体の依存の方針の変更（JSpecify だけを例外とする）
  - 無効にした Error Prone のチェックと理由（あれば。なければ「なし」と書く）
  - ArchUnit のルールの考え方と、禁止範囲の理由
  - 網羅を目指さないこと、対象外の経路の例、検出の限界（ローカル変数の型、リフレクション）
  - NullAway の効き目の確認の仕組み
- [ ] コミットする。

### Step 8: 全体のビルドと依存を確かめる（NFR1、NFR2）

- [ ] `./gradlew clean build` が警告なしで成功し、テストが 203 件（既存 190 件＋新規 13 件）合格することを確かめる。
- [ ] `./gradlew dependencies --configuration runtimeClasspath` の結果が JSpecify だけであることを確かめる（NFR2）。
- [ ] コミットする（変更がある場合）。

## FR と ステップの対応

| FR / NFR | ステップ |
|---|---|
| FR1.1 | Step 1 |
| FR1.2、FR1.3、FR1.4 | Step 2、Step 3 |
| FR2.1、FR2.2 | Step 1 |
| FR2.3 | Step 2 |
| FR2.4 | Step 1（設定の定義）、Step 6 |
| FR3.1、FR3.2 | Step 1、Step 2、Step 7 |
| FR4.1〜FR4.3 | Step 4 |
| FR4.4、FR4.5 | Step 5 |
| FR5.1、FR5.2 | Step 7 |
| NFR1、NFR2 | Step 3、Step 8 |
| NFR3 | Step 1 |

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
