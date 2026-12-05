# コード作成の計画：共用領域（SharedSpace）

## Summary

- Builds: 基盤に第 3 の領域の種類「共用領域」を加える。設定（`SharedSpaceDefinition`、`FileSpacesConfig` の 4 つ目の要素）、ハンドル（`SharedSpace`、`FileSpaceManager#sharedSpace`）、初期化、直接の操作と転送の判定。Spring Boot の事例に、共用領域の読み書きと一覧のエンドポイントを加える。README と design-notes を更新する
- Touches: 基盤の `Space`、`FileSpaceManager`、`DefaultFileSpaceManager`、`FileSpaces`、`config/FileSpacesConfig`、新規 `SharedSpace`、`config/SharedSpaceDefinition`。事例の `SampleProperties`、`FileSpacesConfiguration`、`FileController`、`application.yml`。文書の `README.md`、`docs/design-notes.md`、`examples/spring-boot-sample/README.md`
- Tests: 新しいテストのクラス 5 つ（基盤 4、事例 1）、合計 約 45 件。基盤と事例の既存のテストのファイルは変えず、すべて合格のまま保つ

## 前提

- 入力：
  - `requirements.md`（FR1〜FR7、NFR1〜NFR5）
  - 機能設計の `entities.md`、`rules.md`（BR1.1〜BR9.5）、`functional-spec.md`（WF1〜WF5、§1 の型で分岐する 5 か所、§7 のテストの方針）
  - コード知識ベースの所見
- この作業は Unit に分けていない。各ステップは BR と FR に直接対応づける。
- Testing Contract：test-after。テスト戦略は Standard（構成要素ごとに 5〜8 件、主な境界に結合テスト）。refactor の範囲は、既存のテストの合格を求める。
- 既存のテストのファイル（`TestConfigs` を含む）は変えない（NFR2、BR9.2）。共用領域用の設定は、新しいテストの補助クラスに作る。
- 静的な検査は抑止なしで通す（BR9.1）。通らなければコードを直す。
- コミット：チームのルールに従い、各ステップの終わりにコミットする（日本語のメッセージ。`aidlc/` と `.idea/` も含める）。
- 単位のテストの実行：ルートで `./gradlew test --offline`、事例は `examples/spring-boot-sample/gradlew -p examples/spring-boot-sample test`（`unit-test-instructions.md`）。

## 計画で決めること

1. **重なりの検査の作り**：`FileSpacesConfig` の `checkNoOverlap` は、いま `SpaceDefinition` のリストを受ける。共用領域も対象にするため、ID・基底ディレクトリ・サブパスだけを持つ private の record（例：`Placement`）のリストを受ける形に変える。公開 API は増やさない。
2. **事例の設定の形**：`SampleProperties` に `@DefaultValue Map<String, SharedSpaceProperties> sharedSpaces` を加える（キーは共用領域の ID）。`SharedSpaceProperties` は `subPath` と `functionIds`（`@DefaultValue` で空のリスト）を持つ入れ子の record とする。基底ディレクトリは、事例ではいつも `app` とする。`SampleProperties` を直接作っているコードはない（Spring の割り当てだけ）ので、要素を足しても既存のテストは変わらない。
3. **事例の 404**：`FileController` に、`sharedSpace(sharedId)` を呼んで `SpaceAccessDeniedException` を 404 の `ResponseStatusException` に変える private のメソッドを 1 つ作り、3 つのエンドポイントで使う（BR7.3）。

## ステップ

### Step 1: いまの状態を確かめる（NFR2）

- [x] ルートで `./gradlew clean build --offline` を実行し、成功することと、テストの件数を記録する。
- [x] 事例で `examples/spring-boot-sample/gradlew -p examples/spring-boot-sample clean build` を実行し、成功することとテストの件数を記録する。
- [x] 公開 API の比較の基準として、作業前のコミット（この時点の HEAD）を記録する。コミットはしない。

### Step 2: 設定を実装する（BR1.1〜BR1.9、FR1）

- [x] `config/SharedSpaceDefinition` を作る（record：`id`、`baseDirectory`、`subPath`、`functionIds`（`Set<String>`））。
  - コンパクトコンストラクタで、BR1.1（ID：null、空、`/`、`@` で始まる）、BR1.2（基底ディレクトリ名とサブパス。`SpacePathSupport.validate` と同じ規則）、BR1.3（集合：null、空、null の要素を `Set.copyOf` の前に検査）を検証する。
  - Javadoc に、使ってよい機能ID の意味と、共用領域の中では持ち主を区別しないこと（BR4.6）を書く。
- [x] `config/FileSpacesConfig` を 4 つの要素の record にする（`sharedSpaces` を追加）。
  - 3 引数のコンストラクタを残し、`List.of()` を渡して 4 引数に委ねる（BR1.9）。
  - 検証に、BR1.4（ID の重複。機能ID・`@temp`・他の共用領域）、BR1.5（使ってよい機能ID が一時領域でない定義の ID）、BR1.6（基底ディレクトリ）、BR1.7（重なり。計画で決めること 1）、BR1.8（ルールに共用領域の ID）を加える。順序は functional-spec.md の WF1 のとおり。
  - Javadoc の検証の一覧に、共用領域の項目を加える。
- [x] コンパイルが通ることを確かめる。
- [x] コミットする。

### Step 3: 設定のテストを書いて動かす（BR1.1〜BR1.9）

- [x] 新しいテスト `config/SharedSpaceConfigTest` を書く（約 14 件）。
  - 正しい設定で構築できる。3 引数の構築では `sharedSpaces()` が空。
  - `SharedSpaceDefinition`：ID が空・`/` を含む・`@` で始まる、サブパスの違反、集合が空、null の要素で、それぞれ `IllegalArgumentException`。集合は不変。
  - `FileSpacesConfig`：ID が機能ID・`@temp`・他の共用領域と重なる、未定義の基底ディレクトリ、使ってよい機能ID が未定義・`@temp`・共用領域の ID、同じ基底ディレクトリでの重なり（共用領域どうし、共用領域と機能ID の領域）、ルールの送り元・送り先に共用領域の ID、でそれぞれ `IllegalArgumentException`。
- [x] ルートで `./gradlew test --offline` を実行し、新しいテストと既存のテストがすべて合格することを確かめる。
- [x] コミットする。

### Step 4: 型と初期化を実装する（BR2.1、BR2.2、BR3.1）

- [x] `SharedSpace` を作る（record：`sharedSpaceId`。`id()`、`rootPath()`、`path(String)` は `FunctionSpace` と同じ作り。null と空文字を拒否）。
- [x] `Space` の permits に `SharedSpace` を加え、Javadoc に 3 つの種類を書く。
- [x] `FileSpaces.initialize` で、共用領域のルートを作り、実パスに解決し、基底ディレクトリの配下かと、すべての領域のルートとの重なりを確かめる（既存の手順と同じ）。`sharedRoots` と `sharedMembers` を不変の表として持つ。パッケージ内の取得口 `sharedRoot(String)`（`Optional<Path>`）と `isSharedMember(String, String)` を作る。
- [x] この時点で `isOwn` と `rootOf` の `switch` がコンパイルエラーになるので、Step 5 と一緒にコミットする（コンパイルの通らない状態ではコミットしない）。

### Step 5: 判定を実装する（BR3.2、BR4.1〜BR4.7、BR5.1〜BR5.5）

- [x] `FileSpaceManager` に `SharedSpace sharedSpace(String id)` を加える。Javadoc に、未定義の ID だけを拒否し、許可は操作のときに判定することを書く。
- [x] `DefaultFileSpaceManager`：
  - `sharedSpace`：`ensureOpen`、null または `sharedRoot` が空なら拒否（「設定にない共用領域です: <id>」）、`new SharedSpace(id)` を返す（BR3.2）。
  - `isOwn`：`SharedSpace` の分岐を加える（`ownFunctionId()` が null でなく、`isSharedMember` が true）（BR4.1）。
  - `rootOf`：`SharedSpace` の分岐を加える（BR4.3）。
  - 共用領域の拒否の文を作る補助メソッドを作り、`requireDirect`、`listFiles`、`checkTransfer` の手順 ①' で使う（BR4.7、WF3 の表）。
  - `isListableOther` は変えず、共用領域には一覧の例外がないことをコメントに書く（BR4.2）。
  - `checkTransfer`：手順 ① の直後に ①' を加え、`fromTemp` / `toTemp` を「現在の機能ID に置き換える領域か」に一般化する。手順 ③ は一時領域どうしに限ったまま残す。Javadoc の手順の説明を更新する（BR5.1〜BR5.4）。
- [x] コンパイルが通ることを確かめる。
- [x] コミットする（Step 4 と一緒に）。

### Step 6: 判定のテストを書いて動かす（BR3.x、BR4.x、BR5.x、BR9.4、BR9.5）

- [x] 新しいテストの補助 `SharedSpaceTestConfigs` を作る。構成は functional-spec.md §7 のとおり（機能ID `a`・`b`・`c`、一時領域、共用領域 `s1`（`a`・`b`）・`s2`（`a`）、ルール `a → c`。必要に応じてルールを差し替えられる形にする）。既存の `TestConfigs` は変えない。
- [x] 新しいテスト `SharedSpaceInitTest`（約 5 件）：初期化で共用領域のディレクトリができる。実パスで他の領域と重なる（シンボリックリンク）と拒否される。`sharedSpace(id)` で取得できる。未定義の ID・機能ID・`@temp`・null は拒否される。`space(共用領域の ID)` は拒否される。
- [x] 新しいテスト `SharedSpaceAccessTest`（約 12 件。functional-spec.md WF3 の表の各行）：
  - 許可された `a` と `b` が、同じファイルを互いに読み書きでき、他方のファイルを上書き・削除できる。一覧、ディレクトリの作成、`readAllBytes` と `write`、ストリームでの読み書き。
  - 許可されていない `c`、束縛なし、束縛されているが設定にない機能ID では、一覧を含むすべての操作が拒否される。
  - 設定にない ID で手作りした `SharedSpace`、閉じたマネージャは拒否される。
  - 手作りの `new SharedSpace("s1")` でも、許可された機能なら操作できる。
  - 共用領域のルートの削除は拒否される。`close()` の後も中身が残る。
  - 偽造した `SpacePath`（`ForgedSpacePathTest` と同じ作り）が、共用領域でも拒否される。
  - 拒否のメッセージに、使ってよい機能ID の一覧と実際のパスが含まれない。
- [x] 新しいテスト `SharedSpaceTransferTest`（約 14 件。functional-spec.md WF4 の表の各行。copy と move の両方を代表で確かめる）：
  - `s1` ⇔ 自分の機能ID の領域、`s1` ⇔ 自分の一時領域、`s1` ⇔ `s2`、`s1` の中：ルールなしで許可。
  - `s1` → `c`：`a → c` のルールで許可。`c` → `s1`：ルールがなければ拒否。ルールの向きを逆にすると拒否。
  - 許可されていない共用領域が送り元・送り先：拒否（ルールがあっても）。
  - 束縛なし、設定にない機能ID、他の機能の一時領域、設定にない機能ID の `FunctionSpace`、手作りの未定義の `SharedSpace`、閉じたマネージャ：拒否。
- [x] ルートで `./gradlew test --offline` を実行し、新しいテストと既存のテストがすべて合格することを確かめる。
- [x] コミットする。

### Step 7: 事例を実装する（BR7.1〜BR7.3）

- [ ] `SampleProperties` に共用領域の一覧を加える（計画で決めること 2）。
- [ ] `FileSpacesConfiguration` で `SharedSpaceDefinition` に変換し、4 引数の `FileSpacesConfig` を作る。
- [ ] `application.yml` に共用領域 `exchange`（サブパス `shared/exchange`、`function-ids: [func-ingest]`）を加える。
- [ ] `FileController` に `PUT` / `GET /{p}/shared/{sharedId}/files/{*path}` と `GET /{p}/shared/{sharedId}/files?dir=` を加える（計画で決めること 3）。動きは既存のファイル API と同じにする。
- [ ] コンパイルが通ることを確かめる。
- [ ] コミットする。

### Step 8: 事例のテストを書いて動かす（BR7.4）

- [ ] 新しいテスト `SharedSpaceApiIntegrationTest`（`@SpringBootTest` と MockMvc。約 7 件）：
  - `/ingest/shared/exchange/files/x` に書いて読める。一覧に出る。複数階層のパス。
  - `/report/shared/exchange/...` の書き込み・読み込み・一覧が 403。
  - `/ingest/shared/unknown/...` が 404。
  - 応答の本文に基底ディレクトリのパスが含まれない。
- [ ] 事例で `examples/spring-boot-sample/gradlew -p examples/spring-boot-sample test` を実行し、新しいテストと既存のテストがすべて合格することを確かめる。
- [ ] コミットする。

### Step 9: 文書を書く（BR8.1、BR8.2、BR7.4、BR6.1）

- [ ] 基盤の `README.md` に共用領域の節を加える：概念、設定の例、`sharedSpace` の使い方、転送の判定の表、他の機能のファイルも上書き・削除できること、中身を許可ルールの範囲で外へ渡せること。
- [ ] `docs/design-notes.md` に節を加える：判定の規則（自領域の判定と転送の手順 ①'・④）、中身を外へ渡す経路、同時の書き込みの限界（ロックなし）、互換性の影響（`FileSpaceManager` の抽象メソッド、`FileSpacesConfig` の要素の追加と record の分解への影響）、事例の 404 と 403 で ID の有無が分かること。
- [ ] 事例の `README.md` に、共用領域の設定と `curl` の例、404 と 403 の分け方とその注意を加える。
- [ ] コミットする。

### Step 10: 全体を確かめる（BR9.1〜BR9.3、NFR1〜NFR3）

- [ ] ルートで `./gradlew clean build --offline` を実行する。警告なしで成功し（Spotless、Error Prone、NullAway、`-Werror`、ArchUnit、JaCoCo）、テストがすべて合格することを確かめる。
- [ ] 事例で `examples/spring-boot-sample/gradlew -p examples/spring-boot-sample clean build --warning-mode all` を実行し、同じく確かめる。
- [ ] Step 1 のコミットとの差分で、既存のテストのファイルが変わっていないこと（NFR2）と、公開 API の変化が BR9.3 に挙げたものだけであること（NFR3）を確かめる。
- [ ] コミットする（変更がある場合）。

## BR と FR とステップの対応

| FR / NFR | BR | ステップ |
|---|---|---|
| FR1.1〜FR1.7 | BR1.1〜BR1.9、BR2.1 | Step 2、3、4、6 |
| FR2.1〜FR2.4 | BR3.1〜BR3.3、BR4.3 | Step 4、5、6 |
| FR3.1〜FR3.5 | BR4.1〜BR4.7 | Step 5、6 |
| FR4.1〜FR4.6 | BR5.1〜BR5.5 | Step 5、6 |
| FR5.1、FR5.2 | BR6.1 | Step 9 |
| FR6.1〜FR6.5 | BR7.1〜BR7.4 | Step 7、8、9 |
| FR7.1、FR7.2 | BR8.1、BR8.2 | Step 9 |
| NFR1〜NFR5 | BR9.1〜BR9.5 | Step 1、3、6、8、10 |

## Testing Contract

```json
{
  "version": 1,
  "methodology": "test-after",
  "source": "org",
  "ordering": "implement each applicable testable layer, then write and run that layer's tests.",
  "scope": "refactor",
  "test_strategy": "standard",
  "project_type": "brownfield",
  "applicable_notes": [
    {
      "layer": "org",
      "text": "We treat tests as a first-class deliverable in every Bolt. The specific\nmethodology (TDD, BDD, ATDD, or classic test-after) is affirmed at\npractices-discovery and recorded in `team.md` under this heading with explicit\n`Methodology` and `Ordering` fields; Code Generation resolves those fields\nindependently from coverage, tooling, and scope notes.\n\nWhen no posture has been affirmed, our default per scope is:\n- **Methodology**: test-after\n- **Ordering**: implement each applicable testable layer, then write and run\n  that layer's tests.\n- `mvp`, `enterprise`, `feature`, `infra` add an 80% line-coverage\n  floor and CI execution before merge.\n- `bugfix`, `security-patch` add a targeted regression for the specific\n  bug/vulnerability and require the existing suite to remain green.\n- `express` uses the Minimal strategy: requirement-driven unit tests (one per\n  requirement, with a happy-path floor per component); existing tests remain\n  green.\n- `poc`, `refactor`, `workshop`, `classic` add no extra new-test floor and require the\n  existing suite to remain green.\n\nThe active `Test Strategy` still applies in every scope and determines test\nvolume/types. Scope floors are additive; they never reduce or replace the\nselected strategy.\n\nBuild and Test verifies defined coverage floors and affirmed quality targets;\nthey may not be weakened to make a step pass.\n\nAffirm a stricter posture in `team.md` if the team commits to one."
    }
  ],
  "obligations": {
    "strategy": "standard",
    "strategy_volume": [
      "Five to eight tests per component.",
      "Unit tests plus integration tests for key boundaries.",
      "Add E2E, performance, or security tests when requirements demand them."
    ],
    "scope_floor": [
      "Keep the existing test suite green.",
      "This scope adds no extra new-test floor beyond the selected test strategy."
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
  "input_sha256": "sha256:660339547af66f012d8298de63f895cfcce600f8fe1ca4ab82be64618d9cf361",
  "contract_sha256": "sha256:f07680fc39b21fa9bd40e895ce92def548ebf81ccd6d3791ae7e0fafb590adba"
}
```

Testing Contract の層との対応：データの形（設定の record）は Step 2→3、業務の判定は Step 4・5→6、API（事例のエンドポイント）は Step 7→8。リポジトリと画面の層はない。テストの仕組みは既存のもの（Step 1 で確認）。
