# 要件定義：JSpecify・NullAway の導入と、ファイル操作を基盤に限る ArchUnit ルール

## 出典

- 本人の依頼：「jspecify+nullaway追加。ArchUnit追加、本機能以外でのファイル操作NGのルールを作る。」（`aidlc/spaces/default/intents/261204-nullaway-archunit/project-description.json`）
- 既存コードの解析結果（コード知識ベース、`aidlc/spaces/default/codekb/java-file-space-manager/`）：
  - 業務概要（business-overview）
  - アーキテクチャ（architecture）
  - コード構成（code-structure）
  - コード品質（code-quality-assessment）の「このワークフローに関わる所見」A〜C
- 本ステージの確認事項：`requirements-analysis-questions.md`（以下 Q1〜Q5）
- 要件定義のレビュー指摘 R-01〜R-07：本人の Request Changes で、私の案どおり反映した。
- これまでの要件：
  - PoC：`aidlc/spaces/default/intents/261204-file-space-poc/inception/requirements-analysis/requirements.md`
  - 前回の変更：`aidlc/spaces/default/intents/261204-temp-atomic-pkg/inception/requirements-analysis/requirements.md`
  - ここに書かない振る舞いは変えない（refactor：外から見た振る舞いは変えない）。

## 1. 意図の分析

- **null 安全**：今は、null の扱いが 4 つの方法（`Objects.requireNonNull`、明示の確認、基盤の例外、`Optional`）に分かれている。注釈はない（code-quality-assessment B）。JSpecify の注釈で null の契約を型に書き、NullAway でコンパイル時に確かめられるようにする（本人の依頼）。
- **ファイル操作の集約**：この基盤の目的は、「アプリに生のパスを扱わせず、領域を通してだけファイルを操作させる」ことである（business-overview）。利用するアプリが基盤を迂回して直接ファイルを操作すると、トラバーサル対策が意味を失う。それを ArchUnit のルールで機械的に検出できるようにする（本人の依頼、Q1）。

## 2. 機能要件

### FR1 JSpecify による null 注釈（本人の依頼、Q3）

- **FR1.1** JSpecify（`org.jspecify:jspecify`）を、本体の `api` 依存として加える（Q3）。`api` 依存を使うために、Gradle のプラグインを `java` から `java-library` に替える（R-02）。
- **FR1.2** 本体の 2 つのパッケージ（`cherry.filespace`、`cherry.filespace.config`）に `package-info.java` を置き、`@NullMarked` を付ける。注釈のない型は非 null の扱いになる。
- **FR1.3** 値として `null` を取りうる箇所に `@Nullable` を付ける。少なくとも次の箇所である（code-quality-assessment B）。
  - `DefaultFileSpaceManager#ownFunctionId` の戻り値
  - `FileSpaces` のフィールド `tempRoot` とその初期化
  - `TransferPolicy#allows` / `#hasAnyRule` の引数 `currentFunctionId`
  - `SimpleFileVisitor#postVisitDirectory` を上書きしたメソッドの引数 `exc`
  - そのほか、NullAway が null の可能性を指摘した箇所のうち、実際に null を取りうるもの
- **FR1.4** 引数の null を実行時に拒否している既存の検査（`Objects.requireNonNull`、`IllegalArgumentException`、`InvalidSpacePathException` など）は残す。NullAway を使わない利用者に対する防御のためであり、例外の種類と動作は変えない（refactor）。

### FR2 NullAway によるコンパイル時の検査（本人の依頼、Q4）

- **FR2.1** Error Prone と NullAway をビルドに組み込み、本体（main）のコンパイルで NullAway を有効にする（Q4）。テストと testFixtures のコンパイルでは、NullAway を無効にする（Error Prone の標準チェックは有効のまま。FR3.1）。
- **FR2.2** NullAway は JSpecify の `@NullMarked` を対象範囲として使い、指摘の重大度は ERROR とする。
- **FR2.3** 本体は、NullAway の指摘 0 件でコンパイルできる。抑止（`@SuppressWarnings("NullAway")` や `castToNonNull` の類）は、null にならないことをコードで説明できる箇所に限り、理由をコメントに書く。
  - **受け入れ条件**：`./gradlew compileJava` が成功する。
- **FR2.4** NullAway が実際に効いていることを、自動で確かめる（R-06）。
  - null 違反を含む小さなソース（`@NullMarked` のパッケージで、非 null の戻り値に `null` を返すメソッド）を、本体と同じ Error Prone / NullAway の設定でコンパイルする Gradle のタスクを作る。
  - そのコンパイルが NullAway のエラーで失敗することを確かめ、失敗しなければタスクを失敗させる。
  - このタスクは `./gradlew check` から実行する。違反用のソースは本体にもテストにも入れない。
  - **受け入れ条件**：`./gradlew check` の中でこのタスクが実行され、成功する（つまり NullAway が違反を検出した）。NullAway を無効にすると、このタスクは失敗する。

### FR3 Error Prone の標準チェック（Q5）

- **FR3.1** Error Prone の、NullAway 以外の標準チェックは、本体・テスト・testFixtures のすべてのコンパイルで有効のままにする（Q5、R-05）。`-Xlint:all -Werror` のもとでは、Error Prone の警告もビルドの失敗になる。そのため、既存のコードで出た指摘は、この作業で直すか、FR3.2 のとおり個別に無効にする。
- **FR3.2** 直すのが妥当でない指摘は、チェックを個別に無効にする。無効にしたチェックの名前と理由は、`build.gradle.kts` のコメントと設計メモに記録する。

### FR4 ファイル操作を基盤に限る ArchUnit ルール（本人の依頼、Q1、Q2）

- **FR4.1** 利用側のアプリに配る、再利用できる ArchUnit ルールを作る（Q1）。
  - Gradle の `java-test-fixtures` プラグインで `testFixtures` ソースセットを作り、そこに置く（R-02）。
  - ArchUnit（`archunit-junit5`）は `testFixtures` の `api` 依存とし、本体（main）は ArchUnit に依存しない。
- **FR4.2** ルールの中身：基盤の本体のパッケージ（`cherry.filespace` と `cherry.filespace.config`）以外のクラスは、次のファイル API に依存してはならない（Q2）。
  - `java.nio.file.Files`
  - `java.io.File` と `FileInputStream` / `FileOutputStream` / `FileReader` / `FileWriter` / `RandomAccessFile`
  - `java.nio.channels.FileChannel` / `AsynchronousFileChannel`
  - `java.nio.file.Path#toFile`、`Path#toRealPath`
  - `java.nio.file.FileSystems`、`java.nio.file.spi.FileSystemProvider`

  ここでいう「依存」は次のとおりとする（R-03）。
  - 上の型・メソッドの呼び出し、インスタンスの生成、フィールドの参照
  - 上の型（`java.io.File` を含む）を、引数・戻り値・フィールド・ローカル変数の型として持つこと

  `Path` 型を引数・フィールド・戻り値に持つことと、`Path.of`、`Path#resolve` などファイルシステムに触れない `Path` の操作は許可する（Q2）。
- **FR4.3** ルールは、`public static final` の `ArchRule` 定数 1 つとして公開する（R-04）。違反したときのメッセージには、ルールの名前（説明文）、違反したクラスの名前、使った API の名前が含まれる。
- **FR4.4** このリポジトリにもルールを適用する（Q1、R-01）。テストは次の 2 つである。
  1. **回帰の見張り**：本体（main）のクラスを取り込み（テストのクラスは含めない）、ルールが違反 0 件で通ることを確かめる。本体のクラスはすべて基盤のパッケージの中にあるため、現時点では検査の対象は 0 件である。将来、基盤の外のパッケージが本体に加わったときに、違反を検出するための見張りとして置く。このことはテストのコメントにも書く。
  2. **検出の確認（中心のテスト）**：基盤のパッケージの外に置いた、違反用のサンプルクラス（テスト専用）を取り込み、ルールが違反を報告することを確かめる。FR4.2 の各分類について 1 件以上確かめる。
  - **受け入れ条件**：
    - 1 のテストは合格する。
    - 2 のテストでは、`Files`、`java.io.File` 系（`File` 型の引数を持つだけのサンプルを含む）、チャネル、`Path#toFile` / `toRealPath`、`FileSystems` / `FileSystemProvider` の各サンプルについて、ルールが違反を報告する。
    - `Path.of` と `Path#resolve` だけを使い、`Path` 型の引数を持つサンプルでは、違反を報告しない。
- **FR4.5** 違反メッセージの内容をテストで確かめる（R-04）。
  - **受け入れ条件**：`Files` を使うサンプルに対する違反メッセージに、ルールの説明文、サンプルのクラス名、`java.nio.file.Files` の名前が含まれる。

### FR5 文書（本人の依頼）

- **FR5.1** `README.md` に、次の 2 点を書く（R-02）。
  - null 注釈：公開 API は `@NullMarked`。`null` を取りうる箇所は `@Nullable`。
  - 利用側のアプリでの ArchUnit ルールの使い方：
    - Gradle の複合ビルド（`includeBuild`）またはプロジェクト依存で、`testImplementation(testFixtures(...))` として取り込む例。
    - ルールの定数を使うテストの例。
    - 成果物の公開（パッケージリポジトリへの配布）は別の作業であること。
- **FR5.2** `docs/design-notes.md` に、次のことを記録する。
  - 本体の依存の方針の変更：JSpecify だけを例外とする。
  - Error Prone で無効にしたチェックとその理由（あれば）。
  - ArchUnit のルールの考え方と、禁止範囲を Q2 のとおりにした理由。
  - ルールは網羅を目指さないこと。対象外にした経路の例（`java.util.zip.ZipFile`、`Scanner(File)` / `Scanner(Path)`、`Class#getResourceAsStream`、`Path#getFileSystem`、`ProcessBuilder` など）も書く（R-07）。

## 3. 非機能要件

- **NFR1 ビルドとテスト**：`./gradlew clean build` が警告なし（`-Xlint:all -Werror` は残す）で成功する。既存のテスト（190 件）はすべて合格のままである。
- **NFR2 依存**：本体（main）の実行時の依存は JSpecify だけである。ArchUnit・Error Prone・NullAway は本体の実行時の依存に入らない。
  - **受け入れ条件**：`./gradlew dependencies --configuration runtimeClasspath` の結果が JSpecify だけである。
- **NFR3 環境**：Java 25 のみ、Gradle Wrapper、プロジェクトのバージョン 0.0.0（プロジェクトのルール）は変えない。
  - 追加するプラグイン（`java-library`、`java-test-fixtures`、Error Prone の Gradle プラグイン）とライブラリは、実装の時点で安定版の固定のバージョンを指定する。
  - Error Prone と NullAway が Java 25 のツールチェーンで動くことを確かめる。動かない場合は、実装をそこで止め、本人に相談する（R-05）。回避策（Java のバージョンを下げる、NullAway を外す、など）を勝手に採らない。

## 4. 制約

- 公開 API のメソッドのシグネチャと、外から見た振る舞い（例外の種類を含む）は変えない。注釈の追加は除く。
- バージョンは `build.gradle.kts` に直接書く（今の方式のまま。バージョンカタログは使わない）。

## 5. 前提

- `testFixtures` の ArchUnit ルールは、JUnit 5 から使う前提とする（`archunit-junit5`）。
- ルールで許可する基盤のパッケージは、本体の 2 パッケージに限る。`testFixtures` のルールのクラス自身は、ファイル API を使わない。

## 6. 対象外

- テスト（test、testFixtures）への NullAway の適用（Q4）。
- 基盤の中で、ファイル API を使ってよいクラスを特定の 5 クラス（`DefaultFileSpaceManager`、`PathGuard`、`FileSpaces`、`AtomicMover`、`LinkCreator`）に限るルール（Q1 で A を選ばなかったため）。
- 成果物をパッケージリポジトリ（Maven Central など）へ公開すること。
- FR4.2 に挙げていないファイルへの経路の網羅（FR5.2 に記録する）。
- CI の設定。

## 7. 未解決事項

なし。
