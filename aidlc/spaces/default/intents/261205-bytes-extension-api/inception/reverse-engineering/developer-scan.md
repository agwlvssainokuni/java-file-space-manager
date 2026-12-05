# Developer Code Scan — java-file-space-manager

- 対象：リポジトリ `java-file-space-manager`（ワークスペースのルート、単一リポジトリ）
- コミット：`abc3477df308b02105de16ffddb094d504016fe7`（2026-12-05）
- 種類：全体の再スキャン（深さ Minimal）。ビルド・テスト・プログラムは実行していない
- 意図：`bytes-extension-api`（`SpacePath.extension()` / `baseName()`、`FileSpaceManager.readAllBytes` / `write(SpacePath, byte[], boolean)` の追加）

## Developer Code Scan Results

### Scan Coverage
- **Analyzed deeply**:
  - `src/main/java/cherry/filespace/`（18 ファイル＋`package-info.java`。特に `SpacePath.java`、`SpacePathSupport.java`、`FileSpaceManager.java`、`DefaultFileSpaceManager.java`、`PathGuard.java`、`AtomicMover.java`、`LinkCreator.java`、例外 4 種）
  - `src/main/java/cherry/filespace/config/`（6 ファイル）
  - `src/testFixtures/java/cherry/filespace/archunit/FileSpaceArchRules.java`
  - `src/test/java/cherry/filespace/`（`SpaceTestSupport`、`SpacePathTest`、`FileOperationsTest`、`SpecialFileTest`、`AtomicCopyTest` は本文まで。そのほかのテストクラス、`config/`、`archunit/`、`archunit/samples/` は Javadoc とテストメソッドの一覧まで）
  - `src/test/resources/nullaway-probe/`
  - `build.gradle.kts`、`settings.gradle.kts`、`gradle/wrapper/gradle-wrapper.properties`、`.gitignore`（プロジェクト自身の 2 行）
  - `README.md`（構成と主な型）、`docs/design-notes.md`（見出し、8.2、10 章、13.5）
- **Skimmed only**:
  - `gradlew`、`gradlew.bat`、`gradle/wrapper/gradle-wrapper.jar`（Gradle の生成物・第三者のファイル）
  - `LICENSE`（Apache License 2.0 の全文）
- **Left out**:
  - `build/`（ビルド出力、`.gitignore` で除外）
  - `.gradle/`（Gradle のキャッシュ、`.gitignore` で除外）
  - `.idea/`（IDE の設定）
  - `.git/`
  - AI-DLC 自身のインストール：`.claude/`、`aidlc/`、`aidlc.settings.local.json`、`.gitignore` の AI-DLC ブロック

### Packages Found
- `cherry.filespace` — ライブラリ（main） — Java 25 — 公開 API（`FileSpaces`、`FileSpaceManager`、`Space` 系、`SpacePath`、例外）とパッケージ内の実装（`DefaultFileSpaceManager`、`PathGuard`、`AtomicMover`、`LinkCreator`）。`@NullMarked`
- `cherry.filespace.config` — ライブラリ（main） — Java 25 — 設定の record と `TransferAction`。`@NullMarked`
- `cherry.filespace.archunit` — testFixtures — Java 25 — 利用側に配る ArchUnit ルール `FileSpaceArchRules`
- `cherry.filespace`、`cherry.filespace.config`、`cherry.filespace.archunit(.samples)` — test — Java 25 — テスト・テスト支援・計測
- `probe` — test のリソース — Java — `NullAwayProbeTest` が実行時にコンパイルするソース

### Build System
- **Type**: Gradle Wrapper 9.9.0（Kotlin DSL）、単一プロジェクト
- **Config Files**: `build.gradle.kts`（213 行）、`settings.gradle.kts`、`gradle/wrapper/gradle-wrapper.properties`
- **Build Dependencies**: main → testFixtures → test（`java-test-fixtures`）。プラグインは `java-library`、`java-test-fixtures`、`net.ltgt.errorprone` 5.2.0、`com.diffplug.spotless` 8.12.0、`jacoco`（0.8.16）。全 `JavaCompile` に `-Xlint:all -Werror`。NullAway は `compileJava` だけ有効

### APIs Discovered
- Java ライブラリ API — `src/main/java/cherry/filespace/FileSpaceManager.java` — 11 メソッド（`createTempSpace`、`currentSpace`、`space`、`listFiles`、`newInputStream`、`newOutputStream`、`createDirectories`、`delete`、`copy`、`move`、`close`）
- Java ライブラリ API — `src/main/java/cherry/filespace/SpacePath.java` — 5 抽象メソッド（`space`、`relativePath`、`fileName`、`parent`、`resolve`）＋ static 2（`root`、`of`）
- ArchUnit ルール — `src/testFixtures/java/cherry/filespace/archunit/FileSpaceArchRules.java` — 定数 1（`NO_DIRECT_FILE_ACCESS`）
- HTTP・CLI のエンドポイントはない

### Frameworks & Libraries
- JSpecify — 1.0.0 — null 注釈（main の唯一の依存、`api`）
- Error Prone — 2.53.0 — コンパイル時の静的検査（全ソースセット）
- NullAway — 0.14.4 — null 安全の検査（main のみ。`OnlyNullMarked=true`、`JSpecifyMode=true`）
- ArchUnit（`archunit-junit5`） — 1.5.1 — 配布用ルール（`testFixturesApi`）
- JUnit Jupiter — BOM 5.13.4 — テスト
- Spotless Gradle プラグイン — 8.12.0 — ライセンスヘッダの付与と検査
- JaCoCo — 0.8.16 — カバレッジの報告（下限なし）

### Test Coverage
- **Test Directories**: `src/test/java/cherry/filespace/`（31 ファイル、3,834 行）、`src/test/resources/nullaway-probe/`
- **Test Frameworks**: JUnit 5（`@Test` / `@ParameterizedTest` 141 個、展開後 203 件）、ArchUnit
- **Coverage Config**: あり（`jacoco`、`tasks.test` の `includes = cherry.filespace.*`、HTML と XML の報告、下限なし。`build.gradle.kts:106-128`）

### Code Quality Indicators
- **Linting**: `-Xlint:all -Werror`、Error Prone、NullAway（main）、Spotless の `licenseHeader`（`spotlessCheck` は `check` に含まれる。`build.gradle.kts:149-201`）
- **CI/CD**: パイプラインの定義はない
- **Documentation**: `README.md`、`docs/design-notes.md`。公開型・公開メソッドすべてに日本語の Javadoc（要件ID・レビュー指摘IDを参照）

### Technical Debt Signals
- `DefaultFileSpaceManager.java`（636 行）に権限判定・パス解決・ツリー操作が集中している
- `Path#getParent()` / `getFileName()` の null 確認が箇所により不揃い（`DefaultFileSpaceManager.java:131,140,465` は確認なし、`:191-192` と `PathGuard.java:56-58` は確認あり）
- `TransferPolicy#allows` / `#hasAnyRule` の引数 `currentFunctionId` は判定に使わない（互換のため）
- 既知の限界：TOCTOU（`docs/design-notes.md` 8.2）、ディレクトリ付け替えの確認と移動の競合（10.2）、一時名の残骸の掃除なし（10.5）
- TODO / FIXME / `@SuppressWarnings` はない

## Handoff Summary
- **Intent-relevant finding**:
  - `SpacePath` は sealed で、実装は `SpacePathSupport.DefaultSpacePath`（record）だけ（`SpacePath.java:31`、`SpacePathSupport.java:118`）。`fileName()` は最後の `/` の後ろで、領域ルートでは空文字（`SpacePathSupport.java:126-129`）。要素の検証で `.`・`..`・空要素は作れないが、`.hidden`、`a..b`、`c...`、`a.` のような名前は作れる（`SpacePathTest.java:95`）。したがって `extension()` / `baseName()` は `fileName()` だけから決まり、境界の例は「先頭がドット」「末尾がドット」「ドットが連続」「領域ルート（空文字）」である。
  - `newInputStream` は `requireDirect`（自領域のみ）→ `PathGuard.resolveFollowing` → `NOFOLLOW` で属性を読み、通常のファイル以外は `SpaceAccessDeniedException` → `Files.newInputStream(real, NOFOLLOW)`（`DefaultFileSpaceManager.java:157-176`）。このとき読んだ `BasicFileAttributes#size()` を、`readAllBytes` の 2GB 判定に使える。
  - copy のアトミックな経路は `copyAtomically`（`:491-510`）：送信先と同じディレクトリの `.filespace-tmp-<UUID>` に作り、ファイルは `installFile`（`LinkCreator` の「無ければ作る」ハードリンク → 一時名を削除。ハードリンク不可なら `installByMove`、`:519-533`）、ディレクトリは `installByMove`（存在確認 → `AtomicMover`、`:539-544`）で付け替え、失敗時は自分の一時名だけを消して例外の suppressed に後始末の失敗を足す。`installFile` と `installByMove` は `Path` だけを取る private メソッドなので、`write` の `overwrite=false` にそのまま使える。
  - `SpaceIoException` は原因の `IOException` を必須にする（`SpaceIoException.java:35-37`）。2GB 超えの拒否のように I/O 例外が起きていない場合も、原因の `IOException` を作って渡す必要がある。
- **Risks / follow-up**:
  - `overwrite=true` の付け替えは、既存の `installFile` / `installByMove` がどちらも「最終名があれば失敗」なので使えない。`AtomicMover.DEFAULT`（`ATOMIC_MOVE`、`REPLACE_EXISTING` なし）で既存のファイルを置き換えるかは、`Files.move` の仕様上「実装依存」である（POSIX の `rename` は置き換える）。置き換えの方法と、そのテストでの模擬（`AtomicMover` の差し替え）を設計で決める必要がある。
  - `overwrite=true` で置き換えると、ファイルの実体（inode）が変わる。既存の `newOutputStream(file, true)` の「その場で切り詰める」とは違い、既存のハードリンク・権限・所有者は引き継がれない。
  - 既存の対象が通常のファイルでない（ディレクトリ・FIFO など）場合の扱いは、`newOutputStream` に合わせて `SpaceAccessDeniedException` にするのが一貫する（`:183-185`）。
  - `InputStream#readAllBytes` と `Files#readAllBytes` は、配列の上限を超えると `IOException` ではなく `OutOfMemoryError` を投げる。2GB の判定は読む前に明示的に行い、境界値（`Integer.MAX_VALUE` か、JDK の配列の実質の上限 `Integer.MAX_VALUE - 8` か）を要件で決める。判定から読み終わりまでの間にファイルが伸びる場合の扱いも決める。
  - 2GB を超えるファイルのテストは、実際に書くと重い。疎なファイル（サイズだけ大きくする）を作るか、上限をパッケージ内で差し替えられるようにするかを、テストの方針で決める。
  - 新しいコードは `cherry.filespace` パッケージに置く（ArchUnit の許可は完全一致の 2 パッケージだけ。`FileSpaceArchRules.java:36`、`FileSpaceArchRulesTest.java:111`）。新しいファイルにはライセンスヘッダが要る（`spotlessCheck`）。
