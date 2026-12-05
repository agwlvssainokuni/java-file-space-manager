# 要件定義：Spring Boot への組み込みの事例プロジェクト

## 出典

- 本人の依頼（`project-description.json`）：「本機能をSpring Bootのプロジェクトへ組み込むときの事例プロジェクトを作るのはあり？ 置き場所：同じリポジトリの examples/ (Recommended) 範囲：最小限 (Recommended)」
- 意図の記述：`ideation/intent-capture/intent-statement.md`
  - 問題：組み込み方を動くコードで示すこと
  - 成功の基準：テストの合格、README からたどれること、本体のテストの合格
  - 入れないもの：starter、WebFlux、バッチ、画面、認証、CI、公開
  - 意図のレビュー指摘 R-01〜R-03 は、本書で扱う（NFR2、§2 冒頭、FR3）。
- 既存コードの解析結果：`aidlc/spaces/default/codekb/java-file-space-manager/code-quality-assessment.md` の「このワークフローに関わる所見」
- 本ステージの確認事項：`requirements-analysis-questions.md`（Q1〜Q8）。Q1 は C、Q4 は B、Q5 は B で、ほかは推奨の A。
- 組み込み方の細部（Filter の作り、Bean の組み立て、`FileSpaceManager` の寿命の扱い）は、次の設計（Domain Design）で、代わりの案と比べて決める。

## 1. 意図の分析

- この基盤を Spring Boot（MVC）のアプリに組み込む方法を、最小限の動く事例で示す（意図の記述）。示すのは次の 3 つ。
  - 設定から Bean を作る方法
  - リクエストごとに機能ID を束縛する方法
  - 例外を HTTP に変換する方法
- 事例は、基盤の本体のビルドとは別のビルドにする。本体には手を入れない（README へのリンクの追加を除く）。

## 2. 機能要件

対象は Spring MVC（同期の処理）とする。WebFlux と非同期の処理（`StreamingResponseBody`、`DeferredResult` など）は使わない。`ScopedValue` の束縛は別のスレッドに引き継がれないためである（所見、意図のレビュー指摘 R-02）。

### FR1 事例のビルド（Q3、Q4）

- **FR1.1** `examples/spring-boot-sample/` に、自前の `settings.gradle.kts`・`build.gradle.kts` と Gradle Wrapper を置く。事例のディレクトリだけで `./gradlew build` を実行できる（Q4）。
- **FR1.2** 本体は `includeBuild("../..")` で取り込む。依存は、本体の座標（`cherry.filespace:java-file-space-manager`）で書く。ArchUnit のルールは `testImplementation(testFixtures(...))` で取り込む。README に書いた取り込み方の実例にする。
- **FR1.3** Spring Boot は 4.2.0 を使う（Q3）。Java は 25（ツールチェーン）。Java 25 で動かない場合は、作業を止めて本人に相談する。
- **受け入れ条件**：
  - `examples/spring-boot-sample` で `./gradlew build` が成功する。
  - ルートの `./gradlew clean build` も成功し、本体の既存のテストがすべて合格する。

### FR2 設定と Bean（Q6）

- **FR2.1** 事例の設定は `application.yml` に書く。中身は、基底ディレクトリ、領域の定義、一時領域、接頭辞と機能ID の対応（FR3）。
- **FR2.2** 設定から `FileSpacesConfig` を作り、`FileSpaces#initialize` で `FileSpaces` を作って Bean にする。省略された値で起動に失敗しないようにする（所見：省略したリストやサブパスが null だと、基盤の検査で例外になる）。
- **FR2.3** 基底ディレクトリは設定に書く。既定は、事例の `build/` の中。起動時に、なければ作る（Q6）。
- **FR2.4** テストでは JUnit の一時ディレクトリを基底ディレクトリにし、そのパスを設定に渡す（Q6）。
- **受け入れ条件**：基底ディレクトリがない状態から、アプリが起動できる。テストは事例のディレクトリの外（一時ディレクトリ）だけを使う。

### FR3 機能ID の決め方と束縛（Q1、Q8、意図のレビュー指摘 R-03）

- **FR3.1** URL の先頭の 1 要素を接頭辞とする。`application.yml` に書いた接頭辞と機能ID の対応から、機能ID を決める（例：`/ingest/...` → `ingest`）（Q1、Q8）。
- **FR3.2** 決めた機能ID を、リクエストの処理の間 `ScopedValue`（`ExecutionContext.FUNCTION_ID`）に束縛する。束縛する場所は Filter とする（Q8）。具体的な作りは設計で決める。
- **FR3.3** 設定にない接頭辞のリクエストは、404 にする。
- **FR3.4** 認証はしない（意図の記述）。README と事例のコメントに、「実際のアプリでは、認証した利用者や呼び出し元から機能ID を決める。差し替える場所はここ」と書く。
- **受け入れ条件**：
  - 設定にある接頭辞のリクエストは、その機能ID の領域を操作する。
  - 設定にない接頭辞は 404 になる。

### FR4 エンドポイント（Q2）

コントローラは 1 つにする（Q8）。`{p}` は接頭辞を表す。

- **FR4.1** `PUT /{p}/files/{path}`：リクエストの本文（バイト列）を、`FileSpaceManager#write` で書く。
  - `overwrite` はクエリで指定する。省略時は `false`。
  - 本文は `application/octet-stream` で受け取る。`MultipartFile#transferTo` は使わない（基盤を迂回するため。所見）。
- **FR4.2** `GET /{p}/files/{path}`：`FileSpaceManager#readAllBytes` で読み、`application/octet-stream` で返す。
- **FR4.3** `GET /{p}/files?dir=...`：`FileSpaceManager#listFiles` の結果を JSON で返す（名前と種別）。`dir` を省略したら、領域のルートを一覧する。
- **FR4.4** `POST /{p}/imports/{name}`：一時領域の使い方の例。1 リクエストの中で完結させる（所見：一時領域は払い出したマネージャの中だけで有効）。手順は次のとおり。
  1. 本文を一時領域に書く。
  2. 拡張子（`SpacePath#extension()`）が、設定で許した拡張子かを確かめる。許していなければ 400 にする。
  3. 機能ID の領域の `imports/{name}` に移す。既にあれば 409 にする。
- **受け入れ条件**：4 つのエンドポイントが、上のとおりに動く。

### FR5 例外の HTTP への変換（Q7）

- **FR5.1** `@ControllerAdvice` で、例外を `ProblemDetail`（RFC 9457）に変える。

| 例外・状況 | 状態コード |
|---|---|
| `InvalidSpacePathException`（`..` を含むパスなど） | 400 |
| 許していない拡張子（FR4.4） | 400 |
| `SpaceAccessDeniedException` | 403 |
| `SpaceIoException` のうち、原因が「ファイルがない」 | 404 |
| `SpaceIoException` のうち、原因が「既にある」 | 409 |
| それ以外の `SpaceIoException` | 500 |
| 設定にない接頭辞（FR3.3） | 404 |

- **FR5.2** レスポンスの本文に、ファイルの実際のパスを出さない。原因の例外のメッセージには絶対パスが入るので、返さない（所見）。
- **受け入れ条件**：表のとおりの状態コードになり、本文に基底ディレクトリのパスが含まれない。

### FR6 テスト（意図の成功の基準、意図のレビュー指摘 R-01）

- **FR6.1** MockMvc の結合テストで、次を確かめる。
  - 4 つのエンドポイントの正常な動き
  - 400（`..` を含むパス）、404（ないファイル、設定にない接頭辞）、409（既にある、`overwrite=false`）
  - 許していない拡張子の 400
  - 本文にパスが出ないこと
  - 403 は、事例の URL からは起こしにくい。そのため、変換の部分を単独で確かめてもよい（方法は設計で決める）。
- **FR6.2** 基盤の ArchUnit のルール `FileSpaceArchRules.NO_DIRECT_FILE_ACCESS` を、事例の本体のクラス（テストを除く）に適用するテストを置く。ルールの中身は、基盤が配るもの（ファイル API を基盤の外で使わない）である。
- **受け入れ条件**：事例のテストがすべて合格する。

### FR7 文書

- **FR7.1** 事例の `README.md` を置く。書くことは次のとおり。
  - 動かし方
  - 設定の書き方
  - `curl` での呼び出し例
  - 機能ID の決め方を実際のアプリで差し替える場所（FR3.4）
  - 同期の処理に限る理由
- **FR7.2** ルートの `README.md` に、事例へのリンクを 1 行加える（意図の成功の基準）。

## 3. 非機能要件

- **NFR1 事例の検査**（Q5）：事例のコードにも、本体と同じ検査を掛ける。検査を緩めない。
  - Error Prone、NullAway（`@NullMarked`）、`-Xlint:all -Werror`
  - Spotless のライセンスヘッダ（本体と同じ文面）
  - JaCoCo（下限なし）
- **NFR2 本体への影響なし**（意図のレビュー指摘 R-01）：本体のソースとビルドの設定は変えない（ルートの README へのリンクを除く）。ルートの `./gradlew clean build` が成功し、既存のテストがすべて合格する。件数は固定しない。
- **NFR3 版**：Spring Boot 4.2.0、Java 25。ほかのプラグインとライブラリも、固定の版を書く。動かない場合は止めて相談する（FR1.3）。
- **NFR4 安全**：秘密の情報は使わない。レスポンスにファイルの実際のパスを出さない（FR5.2）。

## 4. 制約

- 本体の公開 API だけを使う。パッケージの中のクラスやメソッドには触れない。
- 事例の本体のコードでは、ファイル API を直接使わない（FR6.2 のルールで確かめる）。

## 5. 前提と、設計に送ること

- **起動時のディレクトリ作成と ArchUnit のルール**：FR2.3 で基底ディレクトリを作るには、ファイル API が要る。これは FR6.2 のルール（基盤の外でファイル API を使わない）に当たる。この起動時の処理だけをルールの例外として明示する方法を、設計で決める。たとえば、ArchUnit の除外の仕組みを使うか、作成する場所を分ける。
- 機能ID を束縛する Filter の作り、`FileSpaceManager` をリクエストごとにどう開いて閉じるか、Bean の組み立て方は、設計で決める。

## 6. 対象外

意図の記述のとおり、次のものは入れない。
- 自動設定ライブラリ（starter）
- WebFlux、非同期の処理
- バッチの例
- 画面
- 認証
- CI への組み込み
- 事例の公開・配布

ほかに、削除のエンドポイントも入れない（Q2）。

## 7. 未解決事項

なし。設計に送る点は §5 に書いた。
