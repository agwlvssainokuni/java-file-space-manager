# 開発者のコードスキャン — java-file-space-manager（spring-boot-example）

- 実施日：2026-12-05
- コミット：`bd1cabd433bfef6f1ae26eddde1104624c2dafe7`
- 種類：リポジトリ全体の再スキャン（深さ Minimal）。ビルド・テスト・プログラムは実行していない

## Developer Code Scan Results

### Scan Coverage
- **Analyzed deeply**:
  - `src/main/java/cherry/filespace/`（公開 API・実装・例外の全ファイル）
  - `src/main/java/cherry/filespace/config/`（設定の record と enum）
  - `src/testFixtures/java/cherry/filespace/archunit/FileSpaceArchRules.java`
  - `build.gradle.kts`
  - `settings.gradle.kts`
  - `gradle/wrapper/gradle-wrapper.properties`
  - `README.md`
  - `docs/design-notes.md`（5 章・7 章・12.5 章は本文、そのほかは見出しと要点）
  - `.gitignore`（プロジェクト自身の部分）
  - `src/test/java/cherry/filespace/WebPropagationTest.java`（Web での束縛の例として本文）
- **Skimmed only**:
  - `src/test/java/`（ほかのテストはクラスの一覧とテストの注釈の数まで）
  - `src/test/resources/nullaway-probe/`
  - `gradlew`、`gradlew.bat`、`gradle/wrapper/gradle-wrapper.jar`、`LICENSE`
- **Left out**:
  - `build/`
  - `.gradle/`
  - `.idea/`（存在だけを確認。中は見ていない）
  - `.git/`
  - AI-DLC 自身のインストール：`.claude/`、`aidlc/`、`aidlc.settings.local.json`、`.gitignore` の AI-DLC ブロック

### Packages Found
- `cherry.filespace` — ライブラリ（本体） — Java 25 — 領域ベースのファイル操作の公開 API と実装
- `cherry.filespace.config` — ライブラリ（本体） — Java 25 — 設定の `record` と `TransferAction`
- `cherry.filespace.archunit` — testFixtures — Java 25 — 利用側に配る ArchUnit ルール `NO_DIRECT_FILE_ACCESS`
- `examples/` — まだ存在しない（本ワークフローで新設する予定の場所）

### Build System
- **Type**: Gradle 9.9.0（Wrapper）、Kotlin DSL、単一プロジェクト
- **Config Files**: `settings.gradle.kts`（`rootProject.name = "java-file-space-manager"`、L17）、`build.gradle.kts`、`gradle/wrapper/gradle-wrapper.properties`（L3）
- **Build Dependencies**: main → `org.jspecify:jspecify:1.0.0`（`api`、L47）。testFixtures → main、`com.tngtech.archunit:archunit-junit5:1.5.1`（`testFixturesApi`、L52）。test → main・testFixtures・JUnit 5.13.4（BOM）。座標は `cherry.filespace:java-file-space-manager:0.0.0`（`group` L28、`version` L29）

### APIs Discovered
- Java ライブラリ API — `cherry.filespace` — 入口 `FileSpaces`（`initialize`、`openManager`、`config`、`policy`）、`FileSpaceManager` 12 メソッド（`createTempSpace`、`currentSpace`、`space`、`listFiles`、`newInputStream`、`readAllBytes`、`newOutputStream`、`write`、`createDirectories`、`delete`、`copy`、`move`）＋ `close`
- Java ライブラリ API — `cherry.filespace.config` — `record` 4 つと `enum` 1 つ（構築時に検証）
- ArchUnit ルール — `cherry.filespace.archunit.FileSpaceArchRules.NO_DIRECT_FILE_ACCESS` — 1 件
- HTTP エンドポイント — なし（ライブラリのため）

### Frameworks & Libraries
- JDK — 25（ツールチェーン、`build.gradle.kts` L31-35） — `ScopedValue`（Java 25 で正式機能）、`record`、`sealed`
- JSpecify — 1.0.0 — null 注釈（`api`）
- ArchUnit（archunit-junit5） — 1.5.1 — testFixtures のルール
- JUnit Jupiter — 5.13.4（BOM） — テスト
- Error Prone — 2.53.0 / NullAway — 0.14.4 — コンパイル時の検査（Gradle プラグイン `net.ltgt.errorprone` 5.2.0）
- Spotless — 8.12.0 — ライセンスヘッダのみ
- JaCoCo — 0.8.16 — カバレッジの報告（下限なし）
- Spring 系 — 使っていない（リポジトリのどこにもない）

### Test Coverage
- **Test Directories**: `src/test/java/cherry/filespace/`、`src/test/java/cherry/filespace/config/`、`src/test/java/cherry/filespace/archunit/`（`samples/` を含む）、`src/test/resources/nullaway-probe/`
- **Test Frameworks**: JUnit 5（`@Test` / `@ParameterizedTest` の注釈が 158 個。ブリーフの記載ではテストは 229 件）
- **Coverage Config**: あり（JaCoCo、`build.gradle.kts` L106-128。対象は `cherry.filespace.*`、下限なし）

### Code Quality Indicators
- **Linting**: `-Xlint:all -Werror`（L144-147）、Error Prone（全ソースセット）、NullAway（main だけ、L204-213）、Spotless の licenseHeader（L180-201）
- **CI/CD**: なし（パイプラインのファイルは見つからない）
- **Documentation**: README（使い方・includeBuild・ArchUnit の章あり）、`docs/design-notes.md`（設計判断）、公開 API には日本語の Javadoc がそろっている

### Technical Debt Signals
- TODO / FIXME / HACK / `@SuppressWarnings` は `src/` に 0 件
- `TransferPolicy#allows` / `#hasAnyRule` の `currentFunctionId` 引数は判定に使わない（互換のために残す。`TransferPolicy.java` L72-102）
- `close()` で消せなかった一時領域と、copy の一時名の残骸は掃除の仕組みがない（`docs/design-notes.md` 7 章、10.5）
- `SpaceIoException` の原因（`NoSuchFileException` など）には実パス（絶対パス）が入る（`DefaultFileSpaceManager.java` L127、L190、L323、L546）

## Handoff Summary
- **Intent-relevant finding**: Spring Boot への組み込みに必要な部品は、ライブラリ側にすべてそろっている。機能IDは `ExecutionContext.FUNCTION_ID`（`ScopedValue<String>`、`ExecutionContext.java` L29）に、同じスレッドで束縛すればよく、束縛がなければ `currentSpace()` が `SpaceAccessDeniedException` を投げる（`DefaultFileSpaceManager.java` L96-98）。`FileSpaces` は不変でシングルトンにでき（`FileSpaces.java` L49、L73）、`FileSpaceManager` は処理単位ごとに開いて閉じる（スレッドセーフでない、`FileSpaceManager.java` L33、`close()` L207 で払い出した一時領域を消す）。includeBuild で取り込む座標は `cherry.filespace:java-file-space-manager`（`build.gradle.kts` L28-29、`settings.gradle.kts` L17）で、testFixtures を取り込むと ArchUnit も一緒に入る（L52）。ライブラリのビルドの Spotless・JaCoCo・ソースセットは `examples/` を拾わない（Spotless の `kotlinGradle` の既定の対象はルートの `*.gradle.kts` だけ）。
- **Risks / follow-up**:
  - 設定の record を Spring のプロパティから直接バインドすると、省略したリスト（たとえば `transfers`）が null になって `IllegalArgumentException` で起動に失敗する（`FileSpacesConfig.java` L122-125）。`@temp` は YAML で引用が要り、`ephemeral` との組み合わせを利用者が書く必要がある。アプリ側のプロパティの record から組み立てる層を挟むのが扱いやすい。
  - `FileSpaces.initialize` は基底ディレクトリが存在しないと失敗する（`FileSpaces.java` L77-80）。サンプルの起動とテストでは、ディレクトリを先に用意する必要がある。
  - Servlet Filter で `ScopedValue.where(...).call(...)` を使うと、`doFilter` の 2 つのチェック例外（`IOException`、`ServletException`）を 1 つの型パラメータでは通せないので、包み直しが要る。Spring MVC の非同期処理（`StreamingResponseBody`、`DeferredResult` など）は別スレッドで動くため、束縛も `FileSpaceManager` も引き継がれない。
  - HTTP への対応づけでは、`SpaceIoException` を原因の型（`NoSuchFileException` → 404、`FileAlreadyExistsException` → 409）で分ける必要がある。原因のメッセージには絶対パスが入るので、応答に出さない。
  - ArchUnit のルールは `MultipartFile.transferTo(Path)` や Spring の `FileSystemResource` を検出しない（禁止の型に入っていない。`FileSpaceArchRules.java` L39-50）。サンプルでは使わないこと。
  - `examples/` は独立したビルドにするので、自前の `settings.gradle.kts` が必要（ないと Gradle がルートの設定を見つけてしまう）。Wrapper はルートのもの（`./gradlew -p examples/...`）を使うか、別に置くかを決める。Spotless のヘッダの確認はルートのビルドでは効かない。
  - Spring Boot の版は Java 25 に対応したものを選ぶ必要がある（ライブラリのツールチェーンは Java 25 固定、`build.gradle.kts` L31-35）。
