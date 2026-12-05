# 要件定義：ライセンスヘッダの追加と確認、カバレッジの計測

## 出典

- 本人の依頼：「ライセンスヘッダ追加。agwlvssainokuniで。ライセンスヘッダありのチェックツールってある？あと、ソースの静的解析ツール入れたいけど、意味あるかな？ 1. カバレッジ追加。」（`aidlc/spaces/default/intents/261205-license-header-coverage/project-description.json`）
- チャットでの合意（依頼の直後）：
  - ヘッダの確認には Spotless の `licenseHeader` を使い、コードの整形はしない。
  - カバレッジは JaCoCo で測る。
  - 静的解析ツールは追加しない。Error Prone・NullAway・`-Xlint:all -Werror`・ArchUnit で足りるため。
- 既存コードの解析結果（コード知識ベース `aidlc/spaces/default/codekb/java-file-space-manager/`）：
  - `code-quality-assessment.md` の「このワークフローに関わる所見」A〜C
  - `code-structure.md`
  - `technology-stack.md`
- 本ステージの確認事項：`requirements-analysis-questions.md`（以下 Q1〜Q5）
- 要件定義のレビュー指摘 R-01〜R-05：本人の Request Changes で、私の案どおり反映した。
- 分析者による追加：FR4（文書）と NFR4（所要時間）は依頼の文面にない。判断を `docs/design-notes.md` に残すこれまでの習慣と、ビルドを遅くしないために加えた（R-02）。
- `LICENSE`（Apache License 2.0）。付録に、各ファイルに付ける定型文がある。
- これまでの要件（ここに書かない振る舞いは変えない。refactor）：
  - `aidlc/spaces/default/intents/261204-file-space-poc/`
  - `aidlc/spaces/default/intents/261204-temp-atomic-pkg/`
  - `aidlc/spaces/default/intents/261204-nullaway-archunit/`

## 1. 意図の分析

- **ライセンスヘッダ**：このプロジェクトは Apache License 2.0 だが、どのソースにもヘッダがない（所見 A）。ファイル単体で取り出されても、著作者とライセンスが分かるようにする。付け忘れはツールで機械的に検出する（本人の依頼）。
- **カバレッジ**：テストが本体のどこを通っているかを数値で把握できるようにする（本人の依頼）。今回は測って報告するだけで、下限は設けない（Q4）。

## 2. 機能要件

### FR1 ライセンスヘッダ（本人の依頼、Q1、Q2）

- **FR1.1** ヘッダの文面は、`LICENSE` の付録の定型文に従う。中身は次の 2 つ。
  - 著作権表示：`Copyright 2026 agwlvssainokuni`
  - 許諾文：`Licensed under the Apache License, Version 2.0 (the "License"); ...` から始まる定型文（付録の文面どおり）

  Java と Kotlin スクリプトでは、`/* ... */` のブロックコメントとしてファイルの先頭に置く。
- **FR1.2** 年は、ファイルを作った年で固定する（Q1）。
  - 今回付けるヘッダの年は 2026 とする。
  - 今後の新しいファイルには、そのときの年を入れる。
  - すでにヘッダのあるファイルの年は、ツールで書き換えない。
  - 確認（FR2.2）では、年は 4 桁の西暦であればどの年でも受け入れ、年以外の文面は FR1.1 と完全に一致することを求める（R-01）。
- **FR1.3** ヘッダを付ける対象は次のとおり（Q2、R-03）。
  - Gradle のすべての Java のソースセットの Java ソース。今は main、testFixtures、test で、今後加わるソースセットも自動で対象になる。
  - `src/test/resources/nullaway-probe/**/*.java`（NullAway の確認用ソース）
  - プロジェクトのルートの `*.gradle.kts`（今は `build.gradle.kts`、`settings.gradle.kts`）

  これ以外の場所に置いた Java や Kotlin スクリプト（たとえばリソースの中のもの）は、対象を広げる要件が出たときに加える。
- **FR1.4** 次は対象外とし、変更しない。
  - Gradle 自身のファイル（`gradlew`、`gradlew.bat`、`gradle/wrapper/**`）
  - Markdown（`README.md`、`docs/**`）
  - `LICENSE`、`.gitignore`、`.idea/**`、AI-DLC のファイル（`.claude/**`、`aidlc/**`）
- **FR1.5** FR1.3 の対象のすべてに、ヘッダを付ける。
  - ヘッダより後ろの中身は変えない。特に `package-info.java` の 4 ファイル（main に 2、`nullaway-probe` に 2）では、`package` の前にある Javadoc と `@NullMarked` を残す（所見 A-1）。
  - **受け入れ条件**：
    - 対象のファイルの変更は、先頭にヘッダが加わったことだけである（`git diff` で確かめる）。ヘッダと本文の間に空行を 1 行置くことは認める（R-05）。
    - 4 つの `package-info.java` で、Javadoc・`@NullMarked`・`package`・`import` の行が変わっていない。
    - `NullAwayProbeTest` と、本体の NullAway の検査（指摘 0 件でのコンパイル）が、これまでどおり通る。

### FR2 ヘッダの確認（チャットでの合意）

- **FR2.1** ヘッダの確認には、Spotless の Gradle プラグインの `licenseHeader` を使う。
  - コードの整形の手順（google-java-format など）は加えない。ヘッダ以外の中身には手を入れない。
  - 対象は FR1.3 と同じにする。
- **FR2.2** `./gradlew check`（`build` を含む）で、ヘッダを確かめる。
  - ヘッダがない、または FR1.1 の文面と違うファイルがあれば、ビルドを失敗させる。
  - 失敗のメッセージには、そのファイルの名前が出る。
  - **受け入れ条件**：
    - 対象のファイルを 1 つ選び、ヘッダを消すと `./gradlew check` が失敗し、メッセージにそのファイルが出る。元に戻すと合格する。
    - 1 つのファイルのヘッダの年を 2027 に替えても、`./gradlew spotlessCheck` は合格する（年の混在を受け入れる。R-01）。年以外の文面（たとえば著作者名）を替えると失敗する。
    - これらの確認は手で 1 回ずつ行い、結果を記録する（実施は Code Generation、記録先は `code-summary.md` と設計メモ）。
- **FR2.3** `./gradlew spotlessApply` で、ヘッダのない対象のファイルにヘッダを付けられる。
  - FR1.5 のヘッダの追加にも、このコマンドを使う。
  - **受け入れ条件**：`spotlessApply` のあと、`spotlessCheck` が合格する。

### FR3 カバレッジの計測（本人の依頼、Q3〜Q5）

- **FR3.1** Gradle の `jacoco` プラグインで、`test` タスクのカバレッジを測る。
- **FR3.2** 報告には、本体（main）のクラスだけを含める（Q3）。形式は HTML と XML とする。
  - **受け入れ条件**：`build/reports/jacoco/test/html/index.html` と `build/reports/jacoco/test/jacocoTestReport.xml` ができる（R-04）。報告に載るパッケージは、`cherry.filespace` と `cherry.filespace.config` だけである。
- **FR3.3** 報告は、`test` タスクのあとに自動で作る（Q5）。
  - **受け入れ条件**：`./gradlew test` だけを実行しても、FR3.2 の報告ができる。
- **FR3.4** カバレッジの下限は設けない（Q4）。下限の検査（`jacocoTestCoverageVerification` など）は、`check` に入れない。
- **FR3.5** 既存の `test` タスクの設定と共存させる。既存の設定とは、`NullAwayProbeTest` 用のシステムプロパティ、JVM 引数（`--add-exports` / `--add-opens`）、`useJUnitPlatform` である。
  - **受け入れ条件**：計測を有効にした状態で、全テストが合格する。`NullAwayProbeTest` と `FileSpaceArchRulesTest` の結果は変わらない。

### FR4 文書（分析者による追加。判断を残すため）

- **FR4.1** `README.md` のビルドの節に、次のことを書く。
  - ライセンスヘッダの確認：`./gradlew check` に含まれること。付けるときは `./gradlew spotlessApply` を使うこと。
  - カバレッジの報告：`./gradlew test` で作られること。報告のある場所。
- **FR4.2** `docs/design-notes.md` に、次のことを記録する。
  - ヘッダの文面と対象、Spotless を選んだ理由
  - `package-info.java` での注意（所見 A-1）
  - 静的解析ツールを追加しなかった理由（チャットでの判断）
  - カバレッジの方針（main だけ、下限なし）と、その理由
  - 今回測ったカバレッジの値（行・分岐）。下限を決めるときの基準値として残す。
  - FR2.2 の手での確認の結果

## 3. 非機能要件

- **NFR1 ビルドとテスト**：`./gradlew clean build` が警告なしで成功する（`-Xlint:all -Werror` は残す）。既存のテスト（203 件）はすべて合格のままである。
- **NFR2 依存**：本体（main）の実行時の依存は、JSpecify だけのままである。Spotless と JaCoCo は、ビルドの道具としてだけ使う。
  - **受け入れ条件**：`./gradlew dependencies --configuration runtimeClasspath` の結果が JSpecify だけである。
- **NFR3 環境**：Java 25 のみ、Gradle Wrapper、プロジェクトのバージョン 0.0.0（プロジェクトのルール）は変えない。
  - 加えるプラグイン（Spotless）と JaCoCo の版は、実装の時点で固定の安定版を指定する。
  - Spotless が Gradle 9.9 で動くこと、JaCoCo が Java 25 のクラスファイルを扱えることを確かめる。
  - 動かない場合は、実装をそこで止めて本人に相談する。回避策（Java を下げる、計測を外すなど）を勝手に採らない。
- **NFR4 所要時間**（分析者による追加）：ヘッダの確認と計測を加えても、`./gradlew clean build` の所要時間が大きく延びないこと。
  - **受け入れ条件**：Spotless と JaCoCo を加える前と後の所要時間（両方を合わせたもの）を、同じマシンで 1 回ずつ測って記録する。
  - 後が前の 2 倍を超える場合は、計測の対象の絞り込み（所見 C-1）を検討し、本人に報告する。「2 倍」はビルドを失敗させる基準ではなく、報告の目安である（R-02）。

## 4. 制約

- 本体・テストのコードの中身（ヘッダより後ろ）は変えない。外から見た振る舞いも変えない。
- バージョンは `build.gradle.kts` に直接書く（今の方式のまま。バージョンカタログは使わない）。

## 5. 前提

- ヘッダの著作者名は `agwlvssainokuni` とする（本人の依頼）。
- カバレッジの数値は、実行環境によって揺れることがある。POSIX や root を前提とするテストが、環境によって飛ばされるためである（所見 C-3）。今回の基準値は、このマシン（macOS）で測った値とする。

## 6. 対象外

- 静的解析ツールの追加（SpotBugs、PMD、Checkstyle など）。チャットでの判断による。
- コードの整形（Spotless のフォーマッタ）。
- カバレッジの下限と、その検査（Q4）。
- testFixtures のカバレッジの報告（Q3）。
- Markdown、`.idea`、Gradle 自身のファイルへのヘッダ（Q2）。
- IDE（IntelliJ IDEA）の著作権プロファイルの設定。
- CI の設定。
- 成果物の公開。

## 7. 未解決事項

なし。
