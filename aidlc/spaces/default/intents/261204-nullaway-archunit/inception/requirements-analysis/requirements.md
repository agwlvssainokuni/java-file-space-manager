# 要件定義：JSpecify・NullAway の導入と、ファイル操作を基盤に限る ArchUnit ルール

## 出典

- 本人の依頼：「jspecify+nullaway追加。ArchUnit追加、本機能以外でのファイル操作NGのルールを作る。」（`aidlc/spaces/default/intents/261204-nullaway-archunit/project-description.json`）
- 既存コードの解析結果（コード知識ベース、`aidlc/spaces/default/codekb/java-file-space-manager/`）：
  - 業務概要（business-overview）
  - アーキテクチャ（architecture）
  - コード構成（code-structure）
  - コード品質（code-quality-assessment）の「このワークフローに関わる所見」A〜C
- 本ステージの確認事項：`requirements-analysis-questions.md`（以下 Q1〜Q5）
- これまでの要件：
  - PoC：`aidlc/spaces/default/intents/261204-file-space-poc/inception/requirements-analysis/requirements.md`
  - 前回の変更：`aidlc/spaces/default/intents/261204-temp-atomic-pkg/inception/requirements-analysis/requirements.md`
  - ここに書かない振る舞いは変えない（refactor：外から見た振る舞いは変えない）。

## 1. 意図の分析

- **null 安全**：今は、null の扱いが 4 つの方法（`Objects.requireNonNull`、明示の確認、基盤の例外、`Optional`）に分かれている。注釈はない（code-quality-assessment B）。JSpecify の注釈で null の契約を型に書き、NullAway でコンパイル時に確かめられるようにする（本人の依頼）。
- **ファイル操作の集約**：この基盤の目的は、「アプリに生のパスを扱わせず、領域を通してだけファイルを操作させる」ことである（business-overview）。利用するアプリが基盤を迂回して直接ファイルを操作すると、トラバーサル対策が意味を失う。それを ArchUnit のルールで機械的に検出できるようにする（本人の依頼、Q1）。

## 2. 機能要件

### FR1 JSpecify による null 注釈（本人の依頼、Q3）

- **FR1.1** JSpecify（`org.jspecify:jspecify`）を、本体の `api` 依存として加える（Q3）。
- **FR1.2** 本体の 2 つのパッケージ（`cherry.filespace`、`cherry.filespace.config`）に `package-info.java` を置き、`@NullMarked` を付ける。注釈のない型は非 null の扱いになる。
- **FR1.3** 値として `null` を取りうる箇所に `@Nullable` を付ける。少なくとも次の箇所である（code-quality-assessment B）。
  - `DefaultFileSpaceManager#ownFunctionId` の戻り値
  - `FileSpaces` のフィールド `tempRoot` とその初期化
  - `TransferPolicy#allows` / `#hasAnyRule` の引数 `currentFunctionId`
  - `SimpleFileVisitor#postVisitDirectory` を上書きしたメソッドの引数 `exc`
  - そのほか、NullAway が null の可能性を指摘した箇所のうち、実際に null を取りうるもの
- **FR1.4** 引数の null を実行時に拒否している既存の検査（`Objects.requireNonNull`、`IllegalArgumentException`、`InvalidSpacePathException` など）は残す。NullAway を使わない利用者に対する防御のためであり、例外の種類と動作は変えない（refactor）。

### FR2 NullAway によるコンパイル時の検査（本人の依頼、Q4）

- **FR2.1** Error Prone と NullAway をビルドに組み込み、本体（main）のコンパイルで NullAway を有効にする（Q4）。テスト（test、testFixtures）のコンパイルでは NullAway を無効にする。
- **FR2.2** NullAway は JSpecify の `@NullMarked` を対象範囲として使い、指摘の重大度は ERROR とする。
- **FR2.3** 本体は、NullAway の指摘 0 件でコンパイルできる。抑止（`@SuppressWarnings("NullAway")` や `castToNonNull` の類）は、null にならないことをコードで説明できる箇所に限り、理由をコメントに書く。
  - **受け入れ条件**：`./gradlew compileJava` が成功する。そのうえで、`@NullMarked` のパッケージ内のメソッドに、非 null の戻り値として `null` を返すコードを一時的に置くと、`compileJava` が NullAway のエラーで失敗する（導入の効き目の確認。確認後に元に戻す）。

### FR3 Error Prone の標準チェック（Q5）

- **FR3.1** Error Prone の、NullAway 以外の標準チェックも有効のままにする。既存のコードで出た指摘は、この作業で直す（Q5）。
- **FR3.2** 直すのが妥当でない指摘は、チェックを個別に無効にする。無効にしたチェックの名前と理由は、`build.gradle.kts` のコメントと設計メモに記録する。

### FR4 ファイル操作を基盤に限る ArchUnit ルール（本人の依頼、Q1、Q2）

- **FR4.1** 利用側のアプリに配る、再利用できる ArchUnit ルールを作る（Q1）。
  - Gradle の `java-test-fixtures` プラグインで `testFixtures` ソースセットを作り、そこに置く。
  - ArchUnit は `testFixtures` の依存とし、本体（main）は ArchUnit に依存しない。
- **FR4.2** ルールの中身：基盤の本体のパッケージ（`cherry.filespace` と `cherry.filespace.config`）以外のクラスは、次のファイル API を直接使ってはならない（Q2）。
  - `java.nio.file.Files`
  - `java.io.File` と `FileInputStream` / `FileOutputStream` / `FileReader` / `FileWriter` / `RandomAccessFile`
  - `java.nio.channels.FileChannel` / `AsynchronousFileChannel`
  - `java.nio.file.Path#toFile`、`Path#toRealPath`
  - `java.nio.file.FileSystems`、`java.nio.file.spi.FileSystemProvider`

  `Path` 型を引数・フィールド・戻り値に持つことと、`Path.of`、`Path#resolve` などファイルシステムに触れない操作は許可する（Q2）。
- **FR4.3** 利用側が使いやすいよう、ルールを `public static final` の `ArchRule` 定数として公開する。違反したときのメッセージには、ルールの名前、違反したクラス、使った API が分かる説明を付ける。
- **FR4.4** このリポジトリにもルールを適用する（Q1）。
  - 本体（main）のクラスを取り込み（テストのクラスは含めない）、FR4.1 のルールが違反 0 件で通ることをテストで確かめる。
  - ルールが実際に違反を検出することを、基盤のパッケージの外に置いた違反用のサンプルクラス（テスト専用）で確かめる。FR4.2 の各分類について 1 件以上確かめる。
  - **受け入れ条件**：
    - 本体を対象にしたルールのテストは合格する。
    - サンプルの各分類（`Files`、`java.io.File` 系、チャネル、`Path#toFile` / `toRealPath`、`FileSystems` / `FileSystemProvider`）を対象にしたテストでは、ルールが違反を報告する。
    - `Path.of` と `Path#resolve` だけを使うサンプルでは、違反を報告しない。

### FR5 文書（本人の依頼）

- **FR5.1** `README.md` に、次の 2 点を書く。
  - null 注釈：公開 API は `@NullMarked`。`null` を取りうる箇所は `@Nullable`。
  - 利用側のアプリでの ArchUnit ルールの使い方：`testFixtures` の取り込み方と、テストに書く例。
- **FR5.2** `docs/design-notes.md` に、次の 3 点を記録する。
  - 本体の依存の方針の変更：JSpecify だけを例外とする。
  - Error Prone で無効にしたチェックとその理由（あれば）。
  - ArchUnit のルールの考え方と、禁止範囲を Q2 のとおりにした理由。

## 3. 非機能要件

- **NFR1 ビルドとテスト**：`./gradlew clean build` が警告なし（`-Xlint:all -Werror` は残す）で成功する。既存のテスト（190 件）はすべて合格のままである。
- **NFR2 依存**：本体（main）の実行時の依存は JSpecify だけである。ArchUnit・Error Prone・NullAway は本体の実行時の依存に入らない。
  - **受け入れ条件**：`./gradlew dependencies --configuration runtimeClasspath` の結果が JSpecify だけである。
- **NFR3 環境**：Java 25 のみ、Gradle Wrapper、プロジェクトのバージョン 0.0.0（プロジェクトのルール）は変えない。追加するプラグインとライブラリは、実装の時点で安定版の固定のバージョンを指定する。Error Prone が Java 25 のツールチェーンで動くことを確かめる。

## 4. 制約

- 公開 API のメソッドのシグネチャと、外から見た振る舞い（例外の種類を含む）は変えない。注釈の追加は除く。
- バージョンは `build.gradle.kts` に直接書く（今の方式のまま。バージョンカタログは使わない）。

## 5. 前提

- Error Prone の標準チェックは、本体とテストの両方のコンパイルで有効にする。NullAway だけをテストで無効にする（Q4・Q5 の組み合わせとして解釈）。
- `testFixtures` の ArchUnit ルールは、JUnit 5 から使う前提とする（`archunit-junit5`）。利用側は `testImplementation(testFixtures(...))` で取り込む。
- ルールで許可する基盤のパッケージは、本体の 2 パッケージに限る。`testFixtures` のルールのクラス自身はファイル API を使わないので、対象から外す必要はない。

## 6. 対象外

- テスト（test、testFixtures）への NullAway の適用（Q4）。
- 基盤の中で、ファイル API を使ってよいクラスを特定の 5 クラス（`DefaultFileSpaceManager`、`PathGuard`、`FileSpaces`、`AtomicMover`、`LinkCreator`）に限るルール（Q1 で A を選ばなかったため）。
- 成果物をパッケージリポジトリ（Maven Central など）へ公開すること。
- CI の設定。

## 7. 未解決事項

なし。
