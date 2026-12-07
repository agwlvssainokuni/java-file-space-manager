# 開発者によるコードスキャン（261207-run-space）

対象：リポジトリのルート `./` 全体（full rescan）。スナップショットのコミット `f85f2a5195b3b89bbc3d8a2bd4a59d7698bc1c1f`。
ビルド・テスト・プログラムは実行していない。読み取りだけで行った。

## Developer Code Scan Results

### Scan Coverage
- **Analyzed deeply**:
  - `src/main/java/cherry/filespace/`（全 20 ファイルを行単位で読んだ）
  - `src/main/java/cherry/filespace/config/`（全 7 ファイルを行単位で読んだ）
  - `src/testFixtures/java/cherry/filespace/archunit/FileSpaceArchRules.java`
  - `src/test/java/cherry/filespace/`：`SpaceTestSupport`・`TestConfigs`・`SharedSpaceTestConfigs`・`PropagationWorkload`・`ExecutionContextTest`・`BatchPropagationTest` は本文まで。ほかのテストクラスはテストメソッドの一覧と件数まで（`AccessControlTest`・`SharedSpaceTransferTest`・`TempSpacePermissionTest`・`TransferPolicyTest`・`FileSpacesInitTest`・`SharedSpaceInitTest` はメソッド名を個別に確認）
  - `build.gradle.kts`、`settings.gradle.kts`、`gradle/wrapper/gradle-wrapper.properties`、`.gitattributes`、`.gitignore`（プロジェクト自身の部分）
  - `.github/workflows/build.yml`・`ci.yml`・`release.yml`、`.github/dependabot.yml`、`.github/release-notes.md`
  - `examples/spring-boot-sample/`：`build.gradle.kts`、`settings.gradle.kts`、`gradle/wrapper/gradle-wrapper.properties`、`src/main/java/`（全 8 ファイル）、`src/main/resources/application.yml`
  - `README.md`（1〜135 行と見出し）、`docs/specification.md`（1〜80 行、4.3〜5.8 章、9〜11 章と見出し）、`docs/design-notes.md`（1〜2 章、6〜7 章、9.7〜10 章と見出し）
- **Skimmed only**:
  - `src/test/java/cherry/filespace/` のそのほかのテストクラス（テストメソッドの一覧と件数）
  - `src/test/java/cherry/filespace/archunit/`（`FileSpaceArchRulesTest` と `samples/`）
  - `src/test/resources/nullaway-probe/`
  - `examples/spring-boot-sample/src/test/`（テストメソッドの一覧）
  - `examples/spring-boot-sample/README.md`（見出し）
  - `docs/guide/`（`README.md` 本文、ほかは見出し）
  - `docs/pcl/`（`README.md` 本文、各 PCL はファイル名）、`docs/pcl-prompt.md`（見出し）
  - `gradlew`、`gradlew.bat`、`gradle/wrapper/gradle-wrapper.jar`、`examples/spring-boot-sample/gradlew*`・`gradle/wrapper/gradle-wrapper.jar`、`LICENSE`
- **Left out**:
  - `build/`（ルート。`.gitignore` で除外されるビルド出力）
  - `.gradle/`（ルート。Gradle のキャッシュ）
  - `examples/spring-boot-sample/build/`・`examples/spring-boot-sample/.gradle/`（同上）
  - `.idea/`（IDE の設定）
  - `.git/`
  - AI-DLC 自身のインストール：`.claude/`、`aidlc/`（成果物の書き出し先を除く）、`aidlc.settings.local.json`、`.gitignore` の AI-DLC ブロック

### Packages Found
- `cherry.filespace` — ライブラリ本体 — Java 25 — 領域ベースのファイル操作の公開 API と実装（`FileSpaces`、`FileSpaceManager`、`Space` 系、`SpacePath`、`PathGuard`、`TransferPolicy`、例外）
- `cherry.filespace.config` — ライブラリ本体 — Java 25 — 設定の record（`FileSpacesConfig`、`BaseDirectory`、`SpaceDefinition`、`SharedSpaceDefinition`、`TransferRule`）と `TransferAction`
- `cherry.filespace.archunit` — testFixtures — Java 25 — 利用側に配る ArchUnit ルール `FileSpaceArchRules`
- `cherry.filespace.example` — 別ビルドの事例（Spring Boot MVC）— Java 25 — 基盤の組み込み方の例

### Build System
- **Type**: Gradle（Wrapper 9.9.3、Kotlin DSL）。ルートのライブラリと、事例の独立したビルドの 2 つ
- **Config Files**: `build.gradle.kts`、`settings.gradle.kts`、`gradle/wrapper/gradle-wrapper.properties`、`examples/spring-boot-sample/build.gradle.kts`、`examples/spring-boot-sample/settings.gradle.kts`、`examples/spring-boot-sample/gradle/wrapper/gradle-wrapper.properties`
- **Build Dependencies**: `spring-boot-sample` → `cherry.filespace:java-file-space-manager`（`includeBuild("../..")` の複合ビルドで置き換え）、および `testFixtures("cherry.filespace:java-file-space-manager")`

### APIs Discovered
- Java ライブラリ API — `src/main/java/cherry/filespace/` — 公開型 15（入れ子の `SpaceEntry.EntryType` を除く。`FileSpaces`、`FileSpaceManager` の 14 操作など。詳細は api-documentation.md）
- Java 設定 API — `src/main/java/cherry/filespace/config/` — 公開 record 5 と enum 1
- ArchUnit ルール — `src/testFixtures/.../FileSpaceArchRules.java` — `NO_DIRECT_FILE_ACCESS` 1 つ
- REST（事例）— `examples/spring-boot-sample/.../FileController.java` — 7 エンドポイント（`/{p}/files/**` 3、`/{p}/imports/{name}` 1、`/{p}/shared/{sharedId}/files/**` 3）

### Frameworks & Libraries
- JSpecify — 1.0.1 — null 注釈（本体の唯一の実行時依存。`api`）
- Error Prone — 2.53.0（プラグイン `net.ltgt.errorprone` 5.2.0）— コンパイル時の静的検査
- NullAway — 0.14.4 — null の検査（本体の `compileJava` だけ）
- ArchUnit（archunit-junit5）— 1.5.1 — testFixtures のルール
- JUnit — BOM 6.1.3（Jupiter）— テスト
- Spotless — 8.12.0 — ライセンスヘッダの付与・確認だけ
- JaCoCo — 0.8.16 — カバレッジの報告（下限なし）
- Spring Boot — 4.2.0（`spring-boot-starter-webmvc`、BOM）— 事例だけ

### Test Coverage
- **Test Directories**: `src/test/java/cherry/filespace/`（`config/`・`archunit/` を含めて 24 のテストクラス、`@Test`/`@ParameterizedTest`/`@ArchTest` の注釈 約 234）、`src/test/java/cherry/filespace/config/`、`src/test/java/cherry/filespace/archunit/`、`src/test/resources/nullaway-probe/`、`examples/spring-boot-sample/src/test/java/`（5 クラス、注釈 41）
- **Test Frameworks**: JUnit Jupiter、ArchUnit、Spring Boot Test（事例）
- **Coverage Config**: present（JaCoCo の HTML/XML 報告。`jacocoTestCoverageVerification` の下限はなし）。`docs/design-notes.md` 9.8 の記録は行 92.1%・分岐 87.7%（2026-12-05、テスト 203 件の時点）

### Code Quality Indicators
- **Linting**: javac `-Xlint:all -Werror`（すべてのソースセット）、Error Prone の標準チェック（全ソースセット）、NullAway（本体）、Spotless はライセンスヘッダだけ（`build.gradle.kts`）。コード整形のツールはない
- **CI/CD**: `.github/workflows/ci.yml`（main への push と PR）→ `build.yml`（ubuntu・macos・windows で基盤と事例の `./gradlew build`）。`release.yml`（`v*` タグでバージョン照合 → ビルド → GitHub Release に 4 つの jar と SHA256SUMS）。Dependabot（Actions と 2 つの Gradle ビルド、週次）
- **Documentation**: README、仕様書（受け入れ基準つき）、設計メモ、ユーザーガイド、テストクラスごとの PCL。Javadoc は日本語で公開型・非公開メソッドとも厚い

### Technical Debt Signals
- `TODO`/`FIXME`/`HACK`/`@SuppressWarnings` は 0 件（`src/` と事例の `src/` を検索）
- `DefaultFileSpaceManager.java` は 841 行で、権限判定（`isOwn`・`rootOf`・`requireDirect`・`checkTransfer`・`isListableOther`）とファイルツリー操作（`copyAtomically`・`copyTree`・`deleteTree` など）が同居している。領域の種類ごとの分岐が `switch`（`isOwn` 461〜471 行、`rootOf` 500〜515 行）と `instanceof` の連なり（`listFiles` 137 行、`requireDirect` 522 行、`checkTransfer` 558〜599 行、`isListableOther` 492 行）に散っている
- 文書と実体のずれ：`docs/specification.md` 9.1 は座標の版を `0.0.0`、JSpecify `1.0.0`、`junit-bom:5.13.4` と書くが、`build.gradle.kts` は `0.1.2`、`1.0.1`、`6.1.3`。`docs/design-notes.md` 9.8 のテスト件数 203 は現状（約 234）より少ない
- `aidlc/spaces/default/memory/project.md` の「プロジェクトのバージョンは 0.0.0 とする」は、`build.gradle.kts` の `version = "0.1.2"` と食い違う（規則の陳腐化）
- 一時領域・一時名（`.filespace-tmp-`）の残骸は基盤が掃除しない（仕様 11 章の既知の限界）
- TOCTOU は扱わない（脅威モデル「領域の配下に書き込むのはこのアプリだけ」）

## Handoff Summary
- **Intent-relevant finding**: 「実行領域」を足すと、領域の種類の閉じた集合と、現在の機能ID への置き換えの仕組みの両方に手が入る。
  - 実行コンテキストは `ExecutionContext.FUNCTION_ID`（`ScopedValue<String>`）1 つだけ（`ExecutionContext.java:29`）。実行識別名の `ScopedValue` を並べて足す場所になる。読む側は `DefaultFileSpaceManager#currentSpace`（97〜107 行）、`#ownFunctionId`（453〜459 行）、`#deniedShared`（477〜482 行）と、事例の `FunctionIdFilter`（束縛）・`ApiExceptionHandler#handleAccessDenied`（束縛なしなら 500）。
  - `Space` は `sealed interface Space permits TempSpace, FunctionSpace, SharedSpace`（`Space.java:30`）。`RunSpace` を足すと、網羅の `switch`（`DefaultFileSpaceManager#isOwn` 461〜471 行、`#rootOf` 500〜515 行）がコンパイルエラーになって追加を強制する。一方、`instanceof` による分岐（`checkTransfer` の ①・①'・④ 558〜599 行、`listFiles` 137 行、`requireDirect` 522 行、`isListableOther` 492 行）はコンパイラが拾わないので、手で漏れなく直す必要がある。
  - 転送の判定は「自分の一時領域・使ってよい共用領域を現在の機能ID に置き換えてから `TransferPolicy` を引く」形（`checkTransfer` ④ 582〜599 行、`TransferPolicy` の Javadoc 28〜38 行）。実行領域を「自分の機能ID の領域」として置き換える対象に加えるかどうかが、権限設計の中心になる。
  - 領域ルートは `FileSpaces` が不変の対応表（`functionRoots`・`tempRoot`・`sharedRoots`・`sharedMembers`。`FileSpaces.java:55〜61`）で持ち、`initialize` で設定の定義ごとに `createRoot`（135〜155 行）がディレクトリを作り、実パスでの基底ディレクトリ外・重なりを検査する。設定側の重なり検査は `FileSpacesConfig` の `Placement`/`checkNoOverlap`（192〜224 行）、ID の名前空間の検査は 93〜135 行、許可ルールに書けない ID（`@temp`・共用領域 ID）の検査は 140〜156 行。
  - 設定は `FileSpacesConfig` の正準コンストラクタ 4 引数（`FileSpacesConfig.java:58〜63`）と 3 引数の補助コンストラクタ（168〜171 行）。record に要素を足すと正準コンストラクタが変わり、事例の `FileSpacesConfiguration#toFileSpacesConfig`（4 引数を呼ぶ）、`TestConfigs`（3 引数）、`SharedSpaceTestConfigs`（4 引数）、README の例が影響を受ける。
  - 事例の設定の結び付けは `SampleProperties`（`@ConfigurationProperties("sample")` の record、`@DefaultValue` で null を作らない）→ `FileSpacesConfiguration#validate`・`#toFileSpacesConfig` → `FileSpaces.initialize`。共用領域は `sample.shared-spaces.<id>.{sub-path,function-ids}` → `SharedSpaceDefinition` の形で、実行領域の宣言を足すときの手本になる。
- **Risks / follow-up**:
  - `FileSpaces` は起動時に 1 回作る不変の値で、領域ルートは `initialize` の時点ですべて決まる。「実行ごとに置き場所を設定で宣言する」は、実行識別名が起動時に列挙できる前提になる。実行識別名が実行のたびに変わる値（日時や連番）なら、静的な設定と合わない。要件で確かめる必要がある。
  - `SpacePath#toString` は `space.id() + ":/" + relativePath`（`SpacePathSupport.java:155`）で、`checkTransfer` も置き換えない領域では `from.id()`/`to.id()` を許可テーブルの鍵に使う。`RunSpace#id()` の値の決め方（機能ID と実行識別名の組をどう 1 つの文字列にするか、既存の名前空間 `機能ID・@temp・共用領域 ID` と衝突しないか）を決める必要がある。`SpaceDefinition` は機能ID の `/` を、`SharedSpaceDefinition` は ID の `/` と先頭 `@` を拒否している。
  - 同じ機能ID の並行実行を分けるには、実行領域どうし・実行領域と機能ID領域が重ならないことを、設定（同じ基底ディレクトリの中の要素単位）と初期化（実パス）の両方で検査に含める必要がある。
  - `close()` は一時領域だけを消す（`DefaultFileSpaceManager#close` 409〜432 行）。実行領域の寿命（永続か、誰が消すか）は未定。
  - 仕様書・設計メモ・README・ユーザーガイド・PCL は「領域は 3 種類」を前提に書かれている（`docs/specification.md` 1・2・5 章、`docs/design-notes.md` 2 章）。利用者向け文書は「現在の状態だけを書く」方針（ユーザーの記憶）なので、書き換えの範囲が広い。
  - 文書と実体の版のずれ（仕様書 9.1）と、`project.md` のバージョン規則の陳腐化は、今回の意図とは別に残っている。
