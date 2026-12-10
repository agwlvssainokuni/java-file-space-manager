# 開発担当のコードスキャン（java-file-space-manager）

- 実施日：2026-12-10
- 対象コミット：44ab9116e87e774095d05c746b634f0e35d5c112（作業ツリーの変更は AI-DLC の作業領域だけ）
- 読む幅：Full rescan（リポジトリ全体、スナップショットの paths は `./`）。深さ Minimal
- テスト・ビルド・プログラムは実行していない。数値はソースの読み取りによる

## Developer Code Scan Results

### Scan Coverage
- **Analyzed deeply**:
  - `src/main/java/cherry/filespace/`（全 21 ファイル。`DefaultFileSpaceManager` 946 行は全行）
  - `src/main/java/cherry/filespace/config/`（全 8 ファイル）
  - `src/testFixtures/java/cherry/filespace/archunit/FileSpaceArchRules.java`
  - `src/test/java/cherry/filespace/SpaceTestSupport.java`、`TestConfigs.java`、`RunSpaceTestConfigs.java`（構成の部分）
  - `build.gradle.kts`、`settings.gradle.kts`、`gradle/wrapper/gradle-wrapper.properties`、`.gitattributes`、`.gitignore`（プロジェクト自身の 2 行）
  - `.github/workflows/`（`ci.yml`、`build.yml`、`release.yml`）、`.github/dependabot.yml`、`.github/release-notes.md`
  - `examples/spring-boot-sample/`：`build.gradle.kts`、`settings.gradle.kts`、`src/main/java/`（全 8 ファイル）、`src/main/resources/application.yml`
  - `docs/specification.md` の 7.8〜7.10・9.1・11 章、`docs/guide/operations.md`、`docs/guide/recipes/tree-and-mount.md`、`docs/pcl-prompt.md`（冒頭）
- **Skimmed only**:
  - `src/test/java/`（上記以外のテストクラス。クラス名・行数・テスト注釈の数、`CopyMoveTest` と `RunSpaceIsolationTest` のテスト名、`SharedSpaceSymlinkTest` の冒頭）
  - `src/test/java/cherry/filespace/archunit/samples/`、`src/test/resources/nullaway-probe/`
  - `examples/spring-boot-sample/src/test/`（クラス名とテスト注釈の数）、`examples/spring-boot-sample/README.md`（冒頭）
  - `README.md`、`docs/specification.md` と `docs/design-notes.md`（見出しと版の記述）、`docs/guide/`（ほかのファイルは名前だけ）、`docs/pcl/`（ファイル名だけ）
  - `gradlew`、`gradlew.bat`、Wrapper の jar（ルートと事例）、`LICENSE`、`.idea/`（ファイル名だけ）
- **Left out**:
  - `build/`、`.gradle/`（ルート）
  - `examples/spring-boot-sample/build/`、`examples/spring-boot-sample/.gradle/`
  - `.git/`
  - AI-DLC 自身（`.claude/`、`aidlc/`、`aidlc.settings.local.json`、`.gitignore` の AI-DLC の区画）

### Packages Found
- `cherry.filespace` — ライブラリ本体 — Java — 領域・パス・権限判定・ファイル操作（公開 API）
- `cherry.filespace.config` — ライブラリ本体 — Java — 設定の record と構築時の検証
- `cherry.filespace.archunit` — testFixtures（配布物）— Java — 利用側に配る ArchUnit ルール
- `cherry.filespace.example` — 別ビルドの事例 — Java — Spring Boot MVC への組み込み例

### Build System
- **Type**: Gradle 9.9.3（Wrapper、Kotlin DSL）。ルートと事例の 2 つの独立したビルド
- **Config Files**: `build.gradle.kts`、`settings.gradle.kts`、`gradle/wrapper/gradle-wrapper.properties`、`examples/spring-boot-sample/{build,settings}.gradle.kts`、同 `gradle/wrapper/`
- **Build Dependencies**: 事例 → 本体（`includeBuild("../..")` の複合ビルド、座標 `cherry.filespace:java-file-space-manager`）。事例のテスト → 本体の testFixtures

### APIs Discovered
- Java ライブラリ API — `cherry.filespace` — `FileSpaceManager` の 16 操作、`FileSpaces` の入口、`Space` 系 4 種、`SpacePath`、`ExecutionContext` の 2 つの `ScopedValue`
- 設定 API — `cherry.filespace.config` — 7 つの型（record 6、enum 1）
- REST API（事例）— `FileController` — 9 エンドポイント（自領域 4、共用領域 3、実行領域の送る・受け取る 2）

### Frameworks & Libraries
- Java — 25（ツールチェーン）— 言語（`ScopedValue`、sealed、record、パターンマッチの `switch`）
- JSpecify — 1.0.1 — null 注釈（本体の唯一の実行時依存、`api`）
- Error Prone — 2.53.0 / NullAway — 0.14.4 — 静的検査（コンパイル時だけ）
- ArchUnit（archunit-junit5）— 1.5.1 — testFixtures のルール
- JUnit（junit-bom）— 6.1.3 — テスト
- JaCoCo — 0.8.16 — カバレッジ（下限なし）
- Spotless — 8.12.0 — ライセンスヘッダだけ
- Spring Boot — 4.2.0 — 事例だけ

### Test Coverage
- **Test Directories**: `src/test/java/`（テストを持つクラス 29、テスト注釈 約 289）、`src/test/resources/nullaway-probe/`、`examples/spring-boot-sample/src/test/java/`（6 クラス、注釈 49）
- **Test Frameworks**: JUnit Jupiter、ArchUnit、Spring Boot Test（MockMvc）
- **Coverage Config**: present（JaCoCo の HTML/XML 報告。下限の検査なし）

### Code Quality Indicators
- **Linting**: javac `-Xlint:all -Werror`、Error Prone（全ソースセット）、NullAway（main だけ）、Spotless（ライセンスヘッダ）。設定は各 `build.gradle.kts`。整形ツールはない
- **CI/CD**: `.github/workflows/ci.yml`（main への push と PR）→ `build.yml`（ubuntu・macos・windows で本体と事例の `./gradlew build`）、`release.yml`（`v*` タグ。版の照合、4 つの jar とチェックサムの GitHub Release）、Dependabot（週次）
- **Documentation**: README、仕様書（受け入れ基準つき）、設計メモ、ユーザーガイド、テストごとの PCL。Javadoc は日本語で、非公開メソッドにも理由まで書かれている

### Technical Debt Signals
- `DefaultFileSpaceManager` が 946 行に、権限判定（`isOwn`、`isOwnRun`、`requireDirect`、`checkTransfer` ①〜⑥）とファイルツリー操作が同居（`src/main/java/cherry/filespace/DefaultFileSpaceManager.java`）
- 領域の種類の分岐が、網羅を検査する `switch`（`isOwn` 496〜507 行、`rootOf` 583〜601 行）と検査されない `instanceof`（`listFiles` 168・172 行、`requireDirect` 608・611 行、`isListableOther` 568・570 行、`checkTransfer` 653〜673・680〜690 行、`judgementId` 544 行）に分かれる
- `TransferPolicy` の Javadoc は一時領域と共用領域の置き換えだけを書き、実行領域（持ち主の機能ID で判定）に触れていない（`TransferPolicy.java` 29〜37 行）
- `TODO`・`FIXME`・`HACK`・`@SuppressWarnings` は 0 件。秘密の埋め込みはない
- 時計（`Clock`・`Instant`・`LocalDateTime` など）を使う箇所は本体・事例とも 0 件。テストの `OverheadBenchmark` が `System.nanoTime()` を使うだけ

## Handoff Summary
- **Intent-relevant finding**: 退避（`backup/yyyy-MM-dd_HHmmssSSS/` へ同じ相対パスで移す）は、今の公開 API の組み合わせでは素直に作れない。(1) `move` は領域ルートを拒否する（`DefaultFileSpaceManager.java` 409〜415 行）ので、ルートの子を 1 つずつ扱う必要がある。(2) ディレクトリを `move` すると元に残らないので、ファイル単位で移す必要がある。送信先の親ディレクトリは `resolveTarget` が作る（737〜742 行）。空のディレクトリは `createDirectories` で別に作る必要がある。(3) `listFiles` はシンボリックリンク・特殊ファイル・`.filespace-tmp-` の名前・`SpacePath` で表せない名前を一覧から外す（189〜201 行）ので、一覧に頼ると、それらは何も言わずに元に残る。(4) 退避先の `backup/` は領域の中にあるので、走査から外さないと自分自身を退避する（ディレクトリの `move` なら `resolveTarget` 731 行が `InvalidSpacePathException` にする）。(5) 権限は直接操作と同じ「自領域」（`requireDirect` 604〜617 行）で、同じ領域の中の `move` は `checkTransfer` の ⑤ で許可される。一時領域は対象外。(6) 時計は基盤に 1 つもないので、日時の取得を差し替える口（`AtomicMover`・`LinkCreator` と同じ、パッケージ内の `openManager` の多重定義 180〜187 行）が要る。
- **Risks / follow-up**: 退避は複数の `move` の連続で、途中で失敗すると一部だけ移った状態が残る（基盤にはロックもトランザクションもない。仕様 11 章）。同じミリ秒の 2 回目は送信先が既にあり `SpaceIoException`（`FileAlreadyExistsException`）になる。領域の中に別のマウントがあると、ファイルごとの `move` は「コピー → 元を削除」に切り替わる（`CROSS_FS` の模擬で試せる）。サブパスが空の機能ID領域（例：`TestConfigs` の `FUNC_SFTP_A_ROOT` は `sftp-partner-a` の基底ディレクトリ自体）では、`backup/` が連携先から見える場所に作られる。利用者が `backup` という名前を既に使っている場合の扱い、時刻のタイムゾーン、`backup/` の中の退避を `listFiles` に出すかを、要件で決める必要がある。仕様 11 章と `docs/guide/operations.md` 33〜36 行は「実行領域の中身の退避は利用側の責務」と書いており、機能を足すならこの記述が変わる。
