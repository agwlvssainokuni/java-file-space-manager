# コード作成の計画：Spring Boot への組み込みの事例

## Summary

- Builds: `examples/spring-boot-sample/` の Spring Boot 4.2.0（MVC）の事例アプリ。設定と Bean、機能ID を束縛する Filter、4 つのエンドポイント、例外の変換、テスト、文書
- Touches: 新規 `examples/spring-boot-sample/**`（ビルドの設定、Wrapper、`cherry.filespace.example` の 7 クラス、`application.yml`、テスト、README）、ルートの `README.md`（リンクを 1 行）
- Tests: 新しいテスト 約 20 件（MockMvc の結合テスト、起動時の検査、例外の変換、ArchUnit のルール）。本体の既存のテストはすべて合格のまま保つ

## 前提

- 入力：
  - `requirements.md`（FR1〜FR7、NFR1〜NFR4）
  - `components.md`（7 クラス）
  - `decisions.md`（ADR-001〜007）
  - コード知識ベースの所見
- この計画には機能設計の段階もユニットもないので、各ステップは FR と構成要素に直接対応づける。
- Testing Contract：test-after、テスト戦略は Minimal。
- 版（固定。NFR3）：
  - Spring Boot 4.2.0（Gradle プラグイン `org.springframework.boot`）
  - Java 25（ツールチェーン）
  - 本体と同じ版の Error Prone 2.53.0、NullAway 0.14.4、プラグイン `net.ltgt.errorprone` 5.2.0、Spotless 8.12.0、JaCoCo 0.8.16
  - Spring Boot 4.2.0 のスターターはローカルのキャッシュにないものがあるので、Maven Central から取得する。
  - Java 25 で動かない場合や、検査が通らない場合は、作業を止めて本人に相談する（FR1.3、NFR1）。
- コミット：チームのルールに従い、各ステップの終わりにコミットする（日本語のメッセージ。`aidlc/` と `.idea/` も含める）。
- 既存のファイルのうち変更するもの：ルートの `README.md`（FR7.2 のリンク 1 行）。Wrapper は、ルートの `gradlew`・`gradlew.bat`・`gradle/wrapper/` を事例のディレクトリに写す（元のファイルは変えない）。

## 計画で決めること（設計のレビューで残った点）

設計の承認では、レビューの指摘 R-01〜R-06 が残りました。設計の段階で示した案のとおり、この計画で次のように決めます。計画を承認すると確定します。

1. **一時領域からの移動先（R-01）**：移動先は `manager.currentSpace()` から取る。一時領域と、現在の機能ID の領域との間は、基盤の規則により転送ルールが要らない。`application.yml` に転送ルールは書かない。
2. **ArchUnit の除外（R-02）**：独自の `ImportOption` で除外するのは、`BaseDirectoryInitializer` とその内部クラス（名前が `BaseDirectoryInitializer` または `BaseDirectoryInitializer$` で終わるクラス）とする。`BaseDirectoryInitializer` は、ネストした型やラムダを持たない小さな Spring の Bean にする。
3. **既定値（R-03）**：`SampleProperties` の既定値には、基盤が必須とする基底ディレクトリ `app` を含める。機能ID ごとの領域と一時領域のサブパスは、互いに重ならないようにする。基盤の `IllegalArgumentException` が起動の失敗として読めることを、テストで確かめる。
4. **Filter の 404（R-04）**：Filter で設定にない接頭辞を見つけたら、`HandlerExceptionResolver` に例外を渡し、`ApiExceptionHandler` が `ProblemDetail` を作る。こうすると、本文の作り方を 1 か所で共有できる。機能ID が束縛されないまま処理が進むのは、Filter の外の経路（エラーの処理）だけであることを、ADR-005 の注として README に書く。
5. **複数階層のパス（R-05）**：パスは `{*path}` で受け、先頭の `/` を取ってから `SpacePath` に渡す。一覧は `GET /{p}/files`（`dir` はクエリで、省略時は領域のルート）、読み書きは `/{p}/files/{*path}` とする。
6. **一時領域の検査（R-06）**：一時領域が定義されていることを、起動時に検査する（`FileSpacesConfiguration`）。

## ステップ

### Step 1: 本体の状態を確かめる（NFR2）

- [x] ルートで `./gradlew clean build --offline` を実行し、成功することと、テストの件数を記録する（今は 229 件）。コミットはしない。

### Step 2: 事例のビルドの骨組みを作る（FR1、NFR1、NFR3、ADR-007）

- [x] `examples/spring-boot-sample/` に Wrapper（`gradlew`、`gradlew.bat`、`gradle/wrapper/`）をルートから写す。
- [x] `settings.gradle.kts` を作る。`rootProject.name = "spring-boot-sample"` と `includeBuild("../..")` を書く。
- [x] `build.gradle.kts` を作る。中身は次のとおり。
  - プラグイン：`java`、`org.springframework.boot` 4.2.0、`net.ltgt.errorprone` 5.2.0、`com.diffplug.spotless` 8.12.0、`jacoco`
  - 依存：Spring Boot の BOM、MVC のスターター、`cherry.filespace:java-file-space-manager`、テストのスターター、`testFixtures("cherry.filespace:java-file-space-manager")`
  - 検査：Error Prone、NullAway（`@NullMarked`、ERROR）、`-Xlint:all -Werror`、Spotless（本体と同じヘッダの文面）、JaCoCo（下限なし）
- [x] `SampleApplication`（起動）と、`package-info.java`（`@NullMarked`）を作る。
- [x] `examples/spring-boot-sample` で `./gradlew build` が成功することを確かめる。Java 25 や検査で通らなければ、止めて本人に相談する。
- [x] コミットする。

### Step 3: 設定と Bean を作る（FR2、計画で決めること 2・3・6、ADR-003・004）

- [x] `SampleProperties`：既定値付きの `@ConfigurationProperties` の record。持つ値は次のとおり。null を作らない。
  - 基底ディレクトリ（既定は `build/sample-data` の下の `app`）
  - 領域
  - 一時領域
  - 接頭辞と機能ID の対応
  - 許す拡張子
- [x] `BaseDirectoryInitializer`：基底ディレクトリを、なければ作る小さな Bean。作れなければ、理由が分かるメッセージで起動を失敗させる。
- [x] `FileSpacesConfiguration`：次のことを行う。
  - `SampleProperties` から `FileSpacesConfig` を組み立てる。
  - 次の 2 点を検査し、満たさなければ理由が分かるメッセージで起動を失敗させる。
    - 対応先の機能ID が領域にあること（FR2.5）
    - 一時領域があること
  - ディレクトリを用意してから、`FileSpaces#initialize` で Bean を作る。
- [x] `application.yml` を書く。例は 2 つの接頭辞（例：`ingest`、`report`）で、許す拡張子は `csv`・`txt`。
- [x] コンパイルが通ることを確かめる。
- [x] コミットする。

### Step 4: Filter と例外の変換を作る（FR3、FR5、計画で決めること 4、ADR-001・005）

- [x] `FunctionIdFilter`（`OncePerRequestFilter`）を作る。
  - URL の先頭の 1 要素を接頭辞として、機能ID を決める。
  - 決まったら、`ScopedValue.where(ExecutionContext.FUNCTION_ID, id)` の中で `chain.doFilter` を呼ぶ。チェック例外は包んでから取り出し直す。
  - 決まらなければ、`HandlerExceptionResolver` に例外を渡す（404）。
  - 「実際のアプリではここで認証情報から決める」とコメントに書く（FR3.4）。
- [x] `ApiExceptionHandler`（`@RestControllerAdvice`）を作る。要件 FR5.1 の表のとおりの状態コードの `ProblemDetail` を返す。本文には、実際のパスや原因のメッセージを入れない（FR5.2）。機能ID が束縛されていない場合の `SpaceAccessDeniedException` は 500 にする（ADR-005）。
- [x] コンパイルが通ることを確かめる。
- [x] コミットする。

### Step 5: エンドポイントを作る（FR4、計画で決めること 1・5、ADR-002）

- [ ] `FileController`（`@RestController`）を作る。どのメソッドでも、`FileSpaces#openManager()` で開いて try-with-resources で閉じる。
  - `PUT /{p}/files/{*path}`：`write` を使う。`overwrite` はクエリで、既定は `false`。本文は `application/octet-stream` で受ける。
  - `GET /{p}/files/{*path}`：`readAllBytes` で読み、`application/octet-stream` で返す。
  - `GET /{p}/files`：`listFiles` を使う。`dir` はクエリで、既定は領域のルート。名前と種別を JSON で返す。
  - `POST /{p}/imports/{name}`：次の 3 つを行う。
    - 一時領域に `write` する。
    - 拡張子を確かめる。ないか、許していなければ 400 にする。
    - `currentSpace()` の `imports/{name}` へ `move` する。既にあれば 409 にする。
- [ ] ファイル API は直接使わない。`MultipartFile#transferTo` も使わない。
- [ ] コンパイルが通ることを確かめる。
- [ ] コミットする。

### Step 6: テストを書いて動かす（FR6、FR2.4、FR2.5）

- [ ] 結合テスト（`@SpringBootTest` と MockMvc）を書く。基底ディレクトリには、JUnit の一時ディレクトリを `@DynamicPropertySource` で渡す。確かめることは次のとおり。
  - 4 つのエンドポイントの正常な動き（複数階層のパスを含む）
  - 機能ID ごとの分離：`/ingest/files/x` に書いたファイルは、`/report/files/x` では 404 になる。
  - 400：エンコードした `%2e%2e` を含むパス、拡張子がない、または許していない場合の import、ファイルの一覧
  - 404：ないファイル、設定にない接頭辞、接頭辞のない URL
  - 409：`overwrite=false` で既にある場合と、import 先が既にある場合
  - 本文に基底ディレクトリのパスが含まれないこと
- [ ] 起動時の検査のテストを書く（`ApplicationContextRunner` などで、起動に失敗することを確かめる）。確かめる場合は次のとおり。
  - 対応先の機能ID が領域にない
  - 一時領域がない
  - 基盤の設定の誤り（`app` がない、など）
- [ ] 例外の変換を単独で確かめるテストを書く。403 になる場合と、束縛されていないときに 500 になる場合（FR6.1 の注）。
- [ ] ArchUnit のテストを書く。`FileSpaceArchRules.NO_DIRECT_FILE_ACCESS` を、事例の本体のクラス（テストを除く）に当てる。独自の `ImportOption` で、`BaseDirectoryInitializer` とその内部クラスを外す。外す理由はコメントに書く（FR6.2、ADR-004）。
- [ ] `examples/spring-boot-sample` で `./gradlew test` を動かし、合格することを確かめる。
- [ ] コミットする。

### Step 7: 文書を書く（FR7）

- [ ] 事例の `README.md` を書く。中身は次のとおり。
  - 動かし方
  - 設定の書き方
  - `curl` の例
  - 機能ID の決め方を差し替える場所
  - 同期の処理に限る理由
  - 本文の大きさの扱い（独自の上限は設けず、Spring の既定の上限に従う）
  - ArchUnit の例外の理由
  - 機能ID が束縛されないまま処理が進むのは、エラーの処理の経路だけであること
- [ ] ルートの `README.md` に、事例へのリンクを 1 行加える（FR7.2）。
- [ ] コミットする。

### Step 8: 全体を確かめる（NFR1〜NFR4）

- [ ] `examples/spring-boot-sample` で `./gradlew clean build --warning-mode all` を実行する。警告なしで成功すること（Spotless、Error Prone、NullAway、JaCoCo を含む）を確かめる。
- [ ] ルートで `./gradlew clean build --offline` を実行する。成功し、本体の既存のテストがすべて合格することを確かめる。本体のソースとビルドの設定が変わっていないことを `git diff` で確かめる（NFR2）。
- [ ] コミットする（変更がある場合）。

## FR と構成要素とステップの対応

| FR / NFR | 構成要素 | ステップ |
|---|---|---|
| FR1.1〜FR1.3 | ビルドの設定 | Step 2 |
| FR2.1〜FR2.3、FR2.5 | SampleProperties、BaseDirectoryInitializer、FileSpacesConfiguration | Step 3 |
| FR2.4 | テスト | Step 6 |
| FR3.1〜FR3.4 | FunctionIdFilter | Step 4 |
| FR4.1〜FR4.4 | FileController | Step 5 |
| FR5.1、FR5.2 | ApiExceptionHandler | Step 4 |
| FR6.1、FR6.2 | テスト | Step 6 |
| FR7.1、FR7.2 | README | Step 7 |
| NFR1〜NFR4 | 全体 | Step 2、Step 8 |

## Testing Contract

```json
{
  "version": 1,
  "methodology": "test-after",
  "source": "org",
  "ordering": "implement each applicable testable layer, then write and run that layer's tests.",
  "scope": "bugfix",
  "test_strategy": "minimal",
  "project_type": "brownfield",
  "applicable_notes": [
    {
      "layer": "org",
      "text": "We treat tests as a first-class deliverable in every Bolt. The specific\nmethodology (TDD, BDD, ATDD, or classic test-after) is affirmed at\npractices-discovery and recorded in `team.md` under this heading with explicit\n`Methodology` and `Ordering` fields; Code Generation resolves those fields\nindependently from coverage, tooling, and scope notes.\n\nWhen no posture has been affirmed, our default per scope is:\n- **Methodology**: test-after\n- **Ordering**: implement each applicable testable layer, then write and run\n  that layer's tests.\n- `mvp`, `enterprise`, `feature`, `infra` add an 80% line-coverage\n  floor and CI execution before merge.\n- `bugfix`, `security-patch` add a targeted regression for the specific\n  bug/vulnerability and require the existing suite to remain green.\n- `express` uses the Minimal strategy: requirement-driven unit tests (one per\n  requirement, with a happy-path floor per component); existing tests remain\n  green.\n- `poc`, `refactor`, `workshop`, `classic` add no extra new-test floor and require the\n  existing suite to remain green.\n\nThe active `Test Strategy` still applies in every scope and determines test\nvolume/types. Scope floors are additive; they never reduce or replace the\nselected strategy.\n\nBuild and Test verifies defined coverage floors and affirmed quality targets;\nthey may not be weakened to make a step pass.\n\nAffirm a stricter posture in `team.md` if the team commits to one."
    }
  ],
  "obligations": {
    "strategy": "minimal",
    "strategy_volume": [
      "One verifiable test per requirement at the narrowest effective level.",
      "At least one happy-path unit test per component.",
      "Unit tests are the default; a bugfix/security scope floor may require an integration or E2E regression when that is the narrowest level that reproduces the defect."
    ],
    "scope_floor": [
      "Include a targeted regression for the bug or vulnerability.",
      "Keep the existing test suite green."
    ],
    "combination_rule": "Apply every selected-strategy obligation and every scope-floor obligation; neither replaces the other, and a targeted scope regression may add the narrowest necessary test type beyond the strategy default."
  },
  "plan_profile": {
    "methodology": "test-after",
    "runner_step": "Verify the existing test runner/configuration and record the exact unit-scoped command.",
    "runner_ready_before_first_test": true,
    "testable_layers": [
      "Data model / database behavior",
      "Repository / data access",
      "Business logic",
      "API / endpoint",
      "Frontend behavior"
    ],
    "steps": [
      "Project structure and production configuration skeleton.",
      "Verify the existing test runner/configuration and record the exact unit-scoped command.",
      "Data model / database behavior - implement.",
      "Data model / database behavior - write and run its tests after implementation.",
      "Repository / data access - implement.",
      "Repository / data access - write and run its tests after implementation.",
      "Business logic - implement.",
      "Business logic - write and run its tests after implementation.",
      "API / endpoint - implement.",
      "API / endpoint - write and run its tests after implementation.",
      "Frontend behavior - implement.",
      "Frontend behavior - write and run its tests after implementation.",
      "Environment/build configuration.",
      "Documentation and traceability."
    ]
  },
  "input_sha256": "sha256:1a2acef8d1bf61e7b2941866d3aff9e24b4426a1a0fca2de857e95e676753b6a",
  "contract_sha256": "sha256:8f12f074fd574e7586cf3515ac7ab8995a5e02dbd3d9a466e5849fab3dd56743"
}
```
