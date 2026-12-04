# Developer Code Scan — java-file-space-manager

- 対象：プロジェクトルート（未登録の単一リポジトリ）、全体の再スキャン（スナップショットのパス `./`）
- コミット：`82dd02e6c569ee3e4eb1102420bedee266c55c8f`
- 深さ：Minimal
- 方法：ファイルツールで 1 フォルダずつ列挙し、`.gitignore` と「What to Skip」に従って除外した。ビルド・テスト・プログラムは実行していない。

## Developer Code Scan Results

### Scan Coverage
- **Analyzed deeply**:
  - `build.gradle.kts`
  - `settings.gradle.kts`
  - `gradle/wrapper/gradle-wrapper.properties`
  - `src/main/java/cherry/filespace/`（18 ファイル）
  - `src/main/java/cherry/filespace/config/`（5 ファイル）
  - `src/test/java/cherry/filespace/`（20 ファイル）
  - `src/test/java/cherry/filespace/config/`（1 ファイル）
  - `README.md`
  - `docs/design-notes.md`
  - `.gitignore`（AI-DLC の印の付いたブロックを除く、プロジェクト自身の 2 行）
- **Skimmed only**:
  - `gradlew`、`gradlew.bat`（Gradle Wrapper が生成するスクリプト。存在だけ確認）
  - `gradle/wrapper/gradle-wrapper.jar`（バイナリ。開いていない）
  - `LICENSE`（先頭だけ確認：Apache License 2.0）
- **Left out**:
  - `build/`（ビルド出力。`.gitignore` で除外）
  - `.gradle/`（Gradle のキャッシュ。`.gitignore` で除外）
  - `.idea/`（IDE の設定）
  - `.claude/`、`aidlc/`、`aidlc.settings.local.json`、`.gitignore` の AI-DLC ブロック（AI-DLC 自身のインストール）

### Packages Found
- `cherry.filespace` — ライブラリ（本体） — Java 25 — 領域ベースのファイル操作基盤。公開 API、権限判定、境界検証、ファイル操作の実装
- `cherry.filespace.config` — ライブラリ（設定） — Java 25 — 設定の `record` と構築時の検証
- `cherry.filespace`（テスト） — テスト — Java 25 / JUnit 5 — 本体と同じパッケージに置いた JUnit テスト、テスト支援、計測プログラム
- `cherry.filespace.config`（テスト） — テスト — Java 25 / JUnit 5 — 設定の検証テスト

### Build System
- **Type**: Gradle（Kotlin DSL）、Gradle Wrapper 9.9.0、単一プロジェクト
- **Config Files**: `build.gradle.kts`、`settings.gradle.kts`、`gradle/wrapper/gradle-wrapper.properties`
- **Build Dependencies**: `cherry.filespace` → `cherry.filespace.config`（設定の型）、`cherry.filespace.config` → `cherry.filespace`（`SpaceDefinition` が `SpacePathSupport.validate` と `InvalidSpacePathException` を使う。パッケージ間の相互参照）。main の外部依存はなし（JDK のみ）。テストだけ JUnit 5

### APIs Discovered
- Java ライブラリ API（公開型） — `src/main/java/cherry/filespace/` — `FileSpaceManager` の 10 メソッド（`createTempSpace`、`currentSpace`、`space`、`listFiles`、`newInputStream`、`newOutputStream`、`createDirectories`、`delete`、`copy`、`move`）と `close`、`FileSpaces` の 4 公開メソッド
- Java ライブラリ API（設定） — `src/main/java/cherry/filespace/config/` — `record` 4 つと enum 1 つ
- HTTP / CLI の公開エンドポイント — なし（`WebPropagationTest` がテスト内で JDK の `HttpServer` を立てるだけ）
- Gradle タスク — `build.gradle.kts` — 独自タスク `benchmark`（`JavaExec`、`OverheadBenchmark` を実行）

### Frameworks & Libraries
- JDK — 25（Gradle ツールチェーン） — `ScopedValue`（Java 25 で正式機能）、`java.nio.file`、sealed interface、record、パターンマッチの `switch`
- JUnit BOM — 5.13.4 — テストのバージョン管理
- `org.junit.jupiter:junit-jupiter` — BOM 管理 — テスト（`@TempDir`、`@ParameterizedTest` を含む）
- `org.junit.platform:junit-platform-launcher` — BOM 管理 — テスト実行（testRuntimeOnly）
- `com.sun.net.httpserver.HttpServer` / `java.net.http.HttpClient` — JDK 同梱 — Web 伝播テストでのみ使用

### Test Coverage
- **Test Directories**: `src/test/java/cherry/filespace/`、`src/test/java/cherry/filespace/config/`
- **Test Frameworks**: JUnit Jupiter 5.13.4（`@TempDir`、`@ParameterizedTest`/`@ValueSource`、`assumeTrue`、`assertTimeoutPreemptively`）
- **Coverage Config**: absent（JaCoCo などの設定はない）

### Code Quality Indicators
- **Linting**: 専用のリンター・フォーマッターの設定はない。`build.gradle.kts` の `tasks.withType<JavaCompile>().configureEach` で `-Xlint:all -Werror` を指定（警告でビルド失敗）。Checkstyle・Spotless・Error Prone はない
- **CI/CD**: パイプラインのファイルはない（`.github/` などなし）
- **Documentation**: `README.md`（使い方・設定・ビルド手順）と `docs/design-notes.md`（設計判断・計測結果・既知の限界）が充実。全公開型・公開メソッドに日本語の Javadoc あり

### Technical Debt Signals
- `DefaultFileSpaceManager.java`（612 行）：権限判定・境界解決・アトミックなコピー・ツリー走査を 1 クラスに持つ。500 行を超える
- `TransferPolicy#allows` / `#hasAnyRule` の引数 `currentFunctionId` は判定に使わない（公開 API の互換のために残している。`TransferPolicy.java:58-60, 76`）
- ツリー削除の処理が `DefaultFileSpaceManager#deleteTree` と `OverheadBenchmark#deleteTree` に重複。`assertOnlyOwnResults` が `WebPropagationTest` と `BatchPropagationTest` に重複
- `DefaultFileSpaceManager#resolveTarget`（441 行）で `dst.getParent()` を null 確認なしに `Files.createDirectories` へ渡す（`newOutputStream` の 174-176 行では確認している）
- 既知の限界（`docs/design-notes.md` 3 章・8.2・10.2）：TOCTOU、ディレクトリ付け替えの競合、一時名・一時領域の残骸の掃除なし
- TODO / FIXME / HACK、`@SuppressWarnings` はない

## Handoff Summary
- **Intent-relevant finding**: main でファイル API を呼ぶのは 5 クラスだけである：`DefaultFileSpaceManager`（`Files` の 12 種のメソッド、`DirectoryStream`、`SimpleFileVisitor`）、`PathGuard`（`Files.exists`、`Files.isSymbolicLink`、`Path#toRealPath`）、`FileSpaces`（`Files.isDirectory`、`Files.createDirectories`、`Path#toRealPath`）、`AtomicMover`（`DEFAULT` のラムダで `Files.move`。`AtomicMover.java:20`）、`LinkCreator`（`DEFAULT` のメソッド参照 `Files::createLink`。`LinkCreator.java:18`）。`java.io.File`、`FileInputStream`/`FileOutputStream`、`RandomAccessFile`、`FileChannel`、`Path#toFile` は main・test のどこにもない。テストは本体と同じパッケージ `cherry.filespace` にあり、14 ファイルが `Files` を直接使う。null 注釈（`@Nullable` など）と `package-info.java` は存在しない。`build.gradle.kts` は `plugins { java }` だけで、`-Xlint:all -Werror` を全 `JavaCompile` に掛けている。
- **Risks / follow-up**:
  - ArchUnit の規則は、テストが本体と同じパッケージで `Files` を直接使うため、パッケージ名だけではテストと本体を区別できない。テストのクラスを取り込まない設定（`ImportOption.DoNotIncludeTests`）か、許可するクラスを明示する設計が要る。
  - `AtomicMover.DEFAULT` と `LinkCreator.DEFAULT` は、interface の定数のラムダ・メソッド参照で `Files` を呼ぶ。ArchUnit ではラムダの合成メソッドとメソッド参照のアクセスとして見えるため、許可リストにこの 2 つの interface を含める必要がある。
  - 「本体の実装の中だけ許可」の範囲（`config.BaseDirectory` が `Path` 型を持つこと、`Path#toRealPath`・`Path#getFileSystem` を禁止対象に含めるか）は要件で決める必要がある。
  - main の依存は JDK のみ（NFR4。`build.gradle.kts:18-19` のコメント）。JSpecify の注釈を `implementation`/`api` で足すと NFR4 と衝突しうるため、`compileOnly` などの扱いを決める必要がある。
  - `-Werror` は Error Prone の警告もビルド失敗にする。NullAway を導入すると、`ownFunctionId()` が null を返す、`FileSpaces.tempRoot` が null を持つ、`Map#get`・`Path#getParent`・`Path#getFileName` の戻り値を確認なしに使う、などの箇所が指摘候補になる（`code-quality-assessment.md` に一覧）。
