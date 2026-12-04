# 開発者コードスキャン（java-file-space-manager）

- 対象：リポジトリ全体（`./`）、フルスキャン、深さ Minimal
- コミット：`0ffda01ca280cac3b38cd066f8f97e87c2767752`
- 意図：(1) 自分の一時領域を自分の機能IDとみなして copy / move・listFiles の権限を判定する、(2) 領域間 copy をアトミックにする（宛先ディレクトリの一時名へコピー → ATOMIC_MOVE）、(3) パッケージ `com.example.filespace` を `cherry.filespace` に変更する

## Developer Code Scan Results

### Scan Coverage
- **Analyzed deeply**:
  - `src/main/java/com/example/filespace/`（17 ファイル。全行を読んだ）
  - `src/main/java/com/example/filespace/config/`（5 ファイル。全行を読んだ）
  - `src/test/java/com/example/filespace/`（17 ファイル。全行を読んだ）
  - `src/test/java/com/example/filespace/config/`（1 ファイル。全行を読んだ）
  - `build.gradle.kts`
  - `settings.gradle.kts`
  - `gradle/wrapper/gradle-wrapper.properties`
  - `README.md`
  - `docs/design-notes.md`
  - `.gitignore`（AI-DLC の区画を除く 2 行）
- **Skimmed only**:
  - `gradlew`、`gradlew.bat`（Gradle が生成する Wrapper スクリプト。手書きではない）
  - `gradle/wrapper/gradle-wrapper.jar`（バイナリ。存在のみ確認）
  - `LICENSE`（Apache License 2.0 であることのみ確認）
- **Left out**:
  - `build/`（ビルド出力。`.gitignore` でも除外）
  - `.gradle/`（Gradle のキャッシュ。`.gitignore` でも除外）
  - `.idea/`（IDE 設定）
  - `.claude/`、`aidlc/`、`aidlc.settings.local.json`、`.gitignore` の AI-DLC 区画（AI-DLC 自身のインストール）

### Packages Found
- `com.example.filespace` — ライブラリ（main） — Java 25 — 領域ベースのファイル操作基盤のコア API と実装（17 型）
- `com.example.filespace.config` — ライブラリ（main） — Java 25 — 設定の `record` 群と `TransferAction`（5 型）
- `com.example.filespace`（test） — テスト — Java 25 / JUnit 5 — 単体・結合・攻撃パターン・伝播のテスト、テスト補助、計測プログラム（17 ファイル）
- `com.example.filespace.config`（test） — テスト — Java 25 / JUnit 5 — 設定の検証テスト（1 ファイル）

### Build System
- **Type**: Gradle（Kotlin DSL）、Gradle Wrapper 9.9.0、単一モジュール
- **Config Files**: `settings.gradle.kts`（`rootProject.name = "java-file-space-manager"`）、`build.gradle.kts`、`gradle/wrapper/gradle-wrapper.properties`
- **Build Dependencies**: `java` プラグインのみ。ツールチェーン Java 25。`group = "com.example"`、`version = "0.0.0"`。`-Xlint:all -Werror`、UTF-8。独自タスク `benchmark`（`JavaExec`、`mainClass = "com.example.filespace.OverheadBenchmark"`、test のクラスパス）。パッケージ間の依存は `filespace` ⇔ `filespace.config` の相互参照（後述）

### APIs Discovered
- Java ライブラリの公開 API — `com.example.filespace` — 公開型 15（`FileSpaces`、`FileSpaceManager`（メソッド 10）、`Space`/`FunctionSpace`/`TempSpace`、`SpacePath`/`SpacePathSupport`、`SpaceEntry`、`ExecutionContext`、`TransferPolicy`、例外 4）
- Java ライブラリの公開 API — `com.example.filespace.config` — 公開型 5（`FileSpacesConfig`、`BaseDirectory`、`SpaceDefinition`、`TransferRule`、`TransferAction`）
- パッケージ内 API — `AtomicMover`（テスト用の差し替え口）、`FileSpaces#openManager(AtomicMover)`、`PathGuard`、`DefaultFileSpaceManager`
- HTTP エンドポイントはない（`WebPropagationTest` がテスト内で JDK `HttpServer` を立てるのみ）

### Frameworks & Libraries
- JDK 25 — ツールチェーン指定 — `ScopedValue`（Java 25 で正式機能）、`java.nio.file`、sealed interface、record、switch のパターンマッチ
- JUnit BOM — 5.13.4 — テストのみ（`junit-jupiter`、`junit-platform-launcher`）
- 本体（main）は JDK 以外に依存しない（`build.gradle.kts` のコメント：NFR4）

### Test Coverage
- **Test Directories**: `src/test/java/com/example/filespace/`、`src/test/java/com/example/filespace/config/`
- **Test Frameworks**: JUnit 5（Jupiter、`@ParameterizedTest`、`@TempDir`、`assumeTrue`）。テスト用アノテーション 107 個（パラメータ化テストは 1 と数える）
- **Coverage Config**: absent（JaCoCo などの設定なし）

### Code Quality Indicators
- **Linting**: 独立したリンタはない。`javac -Xlint:all -Werror`（`build.gradle.kts:42-45`）が警告をエラーにする。フォーマッタ設定なし
- **CI/CD**: なし（`.github/` などのパイプライン定義なし）
- **Documentation**: `README.md`（日本語、使い方・権限表・ビルド手順）と `docs/design-notes.md`（設計判断・計測結果・レビュー指摘の対処）。全公開型・メソッドに日本語 Javadoc。要件 ID（FR/NFR/R-xx）をコメントで参照

### Technical Debt Signals
- 一時領域から他の機能ID領域への copy / move は、許可テーブルを `@temp` の ID で引くため、自機能IDの明示ルールが使えない（`DefaultFileSpaceManager.java:383`、`389-391`）。意図 (1) の対象
- `listFiles` の他領域判定も一時領域を `@temp` として扱う（`DefaultFileSpaceManager.java:333`）。意図 (1) の対象
- copy は宛先の最終名へ直接書き込むため、コピー途中のファイルが宛先名で見える（`DefaultFileSpaceManager.java:216-225`、`428-460`）。失敗時は削除するが、途中状態は観測できる。意図 (2) の対象
- 宛先の存在確認（`:411`）と書き込みの間に TOCTOU がある（`docs/design-notes.md` 3 章で既知の限界として記載）
- move の別ファイルシステム用フォールバック（`:248-259`）も同じ `copyTree` を使い、非アトミック
- パッケージ名が `com.example`（仮の名前）。`build.gradle.kts` の `group` と `mainClass` も同じ。意図 (3) の対象
- `filespace` と `filespace.config` が相互に依存している（`config.SpaceDefinition` → `SpacePathSupport`・`InvalidSpacePathException`、`filespace` → `config.*`）
- `TOCTOU` と一時領域の残骸の掃除は PoC の範囲外として未対応（`docs/design-notes.md` 3 章・7 章）

## Handoff Summary
- **Intent-relevant finding**:
  - (1) `DefaultFileSpaceManager#checkTransfer`（`DefaultFileSpaceManager.java:362-387`）は `policyId(space)`（`:389-391`）で一時領域を常に `@temp` に置き換えて `TransferPolicy#allows` を引く。そのため、FUNC_INGEST に束縛された処理が自分の一時領域から FUNC_SFTP_A_ROOT へ copy すると、明示ルール `FUNC_INGEST -> FUNC_SFTP_A_ROOT` があっても拒否される。現行テスト `AccessControlTest.java:113-114` はこの拒否を期待しており、変更 (1) で期待が逆になる。`isListableOther`（`:324-334`）も一時領域は `@temp` との明示ルールしか見ない。
  - (2) `copy`（`:216-225`）は `resolveTarget`（`:406-420`）で宛先の不在を確かめ親を作った後、`copyTree`（`:428-460`）で宛先の最終名へ直接コピーする。アトミック化は、宛先と同じディレクトリに一時名でコピーし、`AtomicMover`（`AtomicMover.java:18`、`Files.move(..., ATOMIC_MOVE)`）または同等の呼び出しで最終名に移す形になる。
  - (3) 旧パッケージ名の出現箇所：Java 40 ファイルの `package` / `import` 文、`build.gradle.kts:5`（`group`）と `:35`（`mainClass` の文字列）、`README.md:9, 26-27, 124`、`docs/design-notes.md:94`（ソースのパス）。文字列リテラルでパッケージ名を使うのは `build.gradle.kts:35` のみ。リフレクション（`ForgedSpacePathTest.java:56-60`）はクラスリテラルなので名前変更の影響を受けない。
- **Risks / follow-up**:
  - (1) 一時領域を自機能IDとみなすと、機能IDが束縛されていない場合（`ownFunctionId()` が null）の扱いと、`@temp` を送信元・送信先とする明示ルール（`TransferPolicyTest#explicitRuleTakesPrecedenceOverGenerated`）・`@temp` ⇔ `@temp` の標準ルールとの優先順位を決める必要がある。`TransferPolicyTest`、`AccessControlTest#tempAndCurrentFunctionSpaceAreAutoAllowed`、`#listFilesOnOtherSpaceViaTempRequiresExplicitRule` の期待値に影響する。
  - (2) POSIX の `rename(2)` は既存ファイルを黙って置き換えるため、`ATOMIC_MOVE` だけでは「宛先が既にあれば失敗」（FR5 の現行仕様、`CopyMoveTest#copyAndMoveToExistingTargetFail`）を競合下で保証できない。一時名の衝突回避、失敗時の一時名の削除、コピー中に一時名が `listFiles` に見えること、move の別 FS フォールバック（`:248-259`）にも適用するかを設計で決める必要がある。一時名は宛先と同じディレクトリに置くので ATOMIC_MOVE は同一ファイルシステムで成立する前提。
  - (3) `src/main/java/com/example/filespace` と `src/test/java/com/example/filespace` のディレクトリ移動が必要。`.idea/` の設定（スキャン対象外）に旧パッケージ名が残る可能性がある。`group` を変えるかは別途決める。
  - 本体は JDK 以外に依存しない（NFR4）、`-Xlint:all -Werror` で警告ゼロが必須、という制約を維持すること。
