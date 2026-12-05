# Developer Code Scan — java-file-space-manager

- 実施日：2026-12-05
- コミット：`efc780f90623a7b3bccd2418aba47ed1c7072b82`
- 種類：リポジトリ全体の再スキャン（`./`）。深さ Minimal
- ビルド・テスト・プログラムは実行していない

## Developer Code Scan Results

### Scan Coverage
- **Analyzed deeply**:
  - `build.gradle.kts`
  - `settings.gradle.kts`
  - `gradle/wrapper/gradle-wrapper.properties`
  - `src/main/java/`（25 ファイル。全ファイルを読んだ）
  - `src/testFixtures/java/`（1 ファイル）
  - `src/test/java/`（31 ファイル。全ファイルの先頭と構成を確認し、`archunit/`、`NullAwayProbeTest`、`SpaceTestSupport`、`OverheadBenchmark` は本文も読んだ）
  - `src/test/resources/nullaway-probe/`（4 ファイル）
  - `README.md`、`docs/design-notes.md`（見出しとビルド節）
  - `.gitignore`（プロジェクト自身の部分）
- **Skimmed only**:
  - `gradlew`、`gradlew.bat`（先頭の Gradle 自身のライセンスヘッダだけを確認）
  - `gradle/wrapper/gradle-wrapper.jar`（バイナリ。存在だけを確認）
  - `LICENSE`（Apache License 2.0。付録の定型文を確認）
- **Left out**:
  - `build/`（ビルド出力）
  - `.gradle/`（Gradle のキャッシュ）
  - `.idea/`（IDE の設定。中身は読んでいない。一覧上 `copyright/` はない）
  - AI-DLC 自身のインストール：`.claude/`、`aidlc/`、`aidlc.settings.local.json`、`.gitignore` の AI-DLC ブロック

### Packages Found
- `cherry.filespace` — ライブラリ（main） — Java 25 — 公開 API と実装（入口 `FileSpaces`、`FileSpaceManager`、`SpacePath`、例外ほか）
- `cherry.filespace.config` — ライブラリ（main） — Java 25 — 設定の `record` と `TransferAction`
- `cherry.filespace.archunit` — testFixtures — Java 25 — 利用側に配る ArchUnit ルール `FileSpaceArchRules`
- `cherry.filespace`、`cherry.filespace.config`、`cherry.filespace.archunit(.samples)` — test — Java 25 — JUnit 5 のテスト、テスト支援、計測、ArchUnit 用サンプル
- `probe` — test のリソース（Gradle のソースではない） — Java — `NullAwayProbeTest` が実行時にコンパイルする小さなソース

### Build System
- **Type**: Gradle Wrapper 9.9.0（Kotlin DSL、単一プロジェクト）
- **Config Files**: `build.gradle.kts`（117 行）、`settings.gradle.kts`（1 行）、`gradle/wrapper/gradle-wrapper.properties`
- **Build Dependencies**: プラグインは `java-library`、`java-test-fixtures`、`net.ltgt.errorprone` 5.2.0 の 3 つ。ソースセットは main → testFixtures（`testFixturesApi` に ArchUnit）→ test。独自の構成 `nullawayProbe`（`errorprone` を継承）、独自タスク `benchmark`（`JavaExec`）

### APIs Discovered
- Java ライブラリ API — `src/main/java/cherry/filespace/` — 公開型 20（interface 3、record 7、class 8、enum 2）。`FileSpaceManager` のメソッド 11
- 配布用 ArchUnit ルール — `src/testFixtures/java/cherry/filespace/archunit/FileSpaceArchRules.java` — 定数 1（`NO_DIRECT_FILE_ACCESS`）
- Gradle タスク — `build.gradle.kts` — 独自タスク 1（`benchmark`）
- HTTP・CLI の公開エンドポイントはない

### Frameworks & Libraries
- JSpecify — 1.0.0 — null 注釈（`api`）
- Error Prone — 2.53.0 — コンパイル時の静的検査（`errorprone`）
- NullAway — 0.14.4 — null 安全の検査（main のみ）
- ArchUnit（`archunit-junit5`） — 1.5.1 — 配布用ルール（`testFixturesApi`）
- JUnit（BOM） — 5.13.4 — テスト（jupiter、params、platform-launcher）

### Test Coverage
- **Test Directories**: `src/test/java/`、`src/test/resources/nullaway-probe/`
- **Test Frameworks**: JUnit 5（Jupiter、`@ParameterizedTest`）、ArchUnit
- **Coverage Config**: absent（JaCoCo などの設定はない）。テストのアノテーションは 141 個（`@Test` 130、`@ParameterizedTest` 11）。展開後のテスト数は 203（ブリーフの値。実行はしていない）

### Code Quality Indicators
- **Linting**: `-Xlint:all -Werror`（全 `JavaCompile`、`build.gradle.kts:102-105`）、Error Prone の標準チェック（全ソースセット）、NullAway（main のみ、`build.gradle.kts:108-110`）。フォーマッター・ライセンスヘッダの検査（Spotless、Checkstyle など）、`.editorconfig` はない
- **CI/CD**: なし（`.github/` などのパイプライン定義はない）
- **Documentation**: 良い。`README.md`、`docs/design-notes.md`、全公開型に日本語の Javadoc

### Technical Debt Signals
- ライセンスヘッダが、人が書いたソースのどれにもない（`src/**` の 61 ファイル、`*.gradle.kts` の 2 ファイル）。`LICENSE` は Apache-2.0
- カバレッジの計測がない
- `DefaultFileSpaceManager`（620 行）に責務が集まっている
- `DefaultFileSpaceManager` 115・124 行（`child.getFileName()`）、449 行（`dst.getParent()`）は null 確認なしで使う（NullAway の JDK のモデルでは指摘されていない）
- パッケージ `cherry.filespace` と `cherry.filespace.config` の相互参照
- TODO / FIXME / HACK、`@SuppressWarnings`：なし

## Handoff Summary
- **Intent-relevant finding**: ライセンスヘッダはどのソースにもなく（Java 61 ファイルの先頭は `package` 57 ファイル、`/**` Javadoc＋`@NullMarked`＋`package` の `package-info.java` 4 ファイル）、`build.gradle.kts` にヘッダの検査（Spotless など）もカバレッジ（JaCoCo）の設定もない（`build.gradle.kts:3-7` のプラグインは 3 つだけ）。`gradlew`・`gradlew.bat` だけが Gradle 自身の Apache-2.0 ヘッダ（Copyright 2015 the original authors）を持つ。
- **Risks / follow-up**:
  1. `package-info.java`（main 2、`nullaway-probe` 2）は `package` の前に Javadoc と `@NullMarked` がある。ヘッダ検査ツールが「`package` より前はすべてヘッダ」とみなす設定だと、Javadoc と注釈を消してしまう。区切りの設定を確かめる必要がある。
  2. `src/test/resources/nullaway-probe/**/*.java` は Gradle の Java ソースセットに入らないため、ツールの既定の対象から外れる。対象に含めるかを決める。ヘッダを足しても `NullAwayProbeTest` は行番号に依存しないので壊れない。
  3. `gradlew`、`gradlew.bat`、`gradle/wrapper/` は第三者（Gradle）のファイルなので、対象から外す。
  4. `*.gradle.kts` の先頭は `import`（`build.gradle.kts`）と `rootProject.name`（`settings.gradle.kts`）で異なる。Kotlin 用の区切りの設定が要る。
  5. カバレッジは `tasks.test`（`build.gradle.kts:70-86`）に掛かる。この JVM には `--add-exports` と、`NullAwayProbeTest` 用のシステムプロパティがすでにある。`NullAwayProbeTest` は Error Prone と javac をテストの JVM の中で動かすので、エージェントがそれらのクラスも計測し、遅くなりうる。
  6. `benchmark` は `JavaExec` で、`Test` ではないため、カバレッジの対象にならない。計測の対象（main だけか、testFixtures も含めるか）を決める必要がある。
  7. Java 25 のクラスファイルに対応した JaCoCo と、Gradle 9.9 に対応した Spotless の版を、導入時に確かめる。
