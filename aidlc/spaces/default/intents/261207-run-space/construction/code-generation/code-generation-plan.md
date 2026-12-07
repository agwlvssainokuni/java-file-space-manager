# コード生成の計画：実行識別名と実行領域

## Summary

- Builds: 実行識別名の束縛と実行領域（RunSpace）を基盤に足し、権限・転送・設定・初期化を広げ、Spring Boot の事例に送る・受け取る API を足す
- Touches: src/main/java/cherry/filespace/（ExecutionContext・Space・RunSpace・FileSpaces・FileSpaceManager・DefaultFileSpaceManager）、src/main/java/cherry/filespace/config/（RunSpaceDefinition・FileSpacesConfig）、src/test/java/、examples/spring-boot-sample/、docs/、README.md
- Tests: 新しいテストクラス 6 つ（設定・初期化・ハンドルと直接操作・転送・並行の分離・事例の API）で約 45 件。既存の 320 件はそのまま通す

## 前提

- 計画の範囲は、要件 `inception/requirements-analysis/requirements.md`（FR1〜FR9・NFR1〜NFR6）と、機能設計 `construction/functional-design/`（entities.md・rules.md・functional-spec.md の BR1.1〜BR11.1・WF1〜WF9）。この作業は Units を分けないので、全体を 1 回で作る。
- 機能設計の承認のときに直すよう求められた 4 件を、次の手順で反映する。
  - R-01（BR7.4 の位置）：判定の位置は functional-spec.md の WF6 のとおり、①' の後・② の前（①''）に置く（Step 6）。仕様書にもこの位置で書く（Step 11）。
  - R-02（判定用 ID）：実行領域の判定用 ID は `RunSpace.functionId()` から取り、`id()`（`F/R`）を使わない（Step 6）。自領域の `RunSpace(F, R)` と `FunctionSpace(F)` の間が許可ルールなしで許可されることを、必須のテストにする（Step 7）。
  - R-03（許可ルールに実行領域の ID を書けない）：既存の「未定義の領域ID」の拒否で足りることを、回帰テストで確かめる（Step 3）。仕様書の 4.2 に明記する（Step 11）。
  - R-04（NFR の引き継ぎ）：NFR2（並行の分離）と NFR3（FR6.4 の拒否）を、この計画のテスト（Step 7）に引き継ぐ。追跡表（Step 12）に NFR2・NFR3 の行を置く。
- テストの進め方は test-after（Testing Contract）。層ごとに作ってから、その層のテストを書いて走らせる。計画の各ステップの終わりにコミットする（チームの決まり）。

## Steps

### Step 1: 構成の確認とテストの実行方法

- [x] 依存を足さない（本体は JDK と JSpecify だけのまま。NFR4）ことを確かめ、変更前の全体のテストを走らせて基準を記録する（`./gradlew build`：ライブラリ 320 件、事例 `examples/spring-boot-sample/gradlew -p examples/spring-boot-sample build`）。
- [x] unit-test-instructions.md のコマンドで、既存のテストクラスを 1 つ指定して走ることを確かめる。

### Step 2: 設定の層 — 実装（FR2・BR2.1〜BR3.6）

- [x] `config/RunSpaceDefinition`（record：`functionId`・`runName`・`baseDirectory`・`subPath`）を足す。null・空文字（BR2.1）、実行識別名の `/`（BR2.2）、サブパスの null と規則違反（原因に `InvalidSpacePathException`。BR2.3）を `IllegalArgumentException` で拒否する。
- [x] `config/FileSpacesConfig` に 5 つ目の一覧 `runSpaces` を足し、正準コンストラクタを 5 引数にする。今の 3 引数・4 引数のコンストラクタは空の一覧を渡す（BR3.6）。
- [x] `FileSpacesConfig` の検証に足す：一覧の null と null の要素（BR3.5）、機能ID が定義済みの機能ID か（BR3.1）、組の重複（BR3.2）、基底ディレクトリ名（BR3.3）、すべての領域とのサブパスの重なり（空のサブパスを含む。既存の `Placement`・`checkNoOverlap` に実行領域を加える。BR3.4）。アクセサは変更できない一覧を返す（BR3.5）。

### Step 3: 設定の層 — テスト

- [x] `src/test/java/cherry/filespace/config/RunSpaceConfigTest` を足す：定義の入力検証、機能ID の未定義・一時領域・共用領域 ID、組の重複、基底ディレクトリの未定義、重なり（同じサブパス・祖先・子孫・空のサブパス・機能ID領域と・一時領域と・共用領域と・ほかの実行領域と）、一覧の null と変更不可、3 引数・4 引数のコンストラクタ。
- [x] R-03 の回帰テスト：許可ルールの送信元・送信先に実行領域の ID（`F/R`）を書くと、未定義の領域ID として拒否される。
- [x] テストを走らせ、既存の `FileSpacesConfigTest`・`SharedSpaceConfigTest` も通ることを確かめる。

### Step 4: 基盤の型と初期化 — 実装（FR1・FR3・FR4.1・FR4.2・BR1.x・BR4.x・BR5.1・BR5.2）

- [x] `ExecutionContext` に `RUN_NAME`（`ScopedValue<String>`）を足し、Javadoc に束縛の仕方と伝わり方を書く（BR1.1・BR1.2）。
- [x] `RunSpace`（record：`functionId`・`runName`）を足し、`Space` の `permits` に加える。null は `NullPointerException`、空文字と `/` を含む実行識別名は `IllegalArgumentException`（BR5.1）。`id()` は `functionId + "/" + runName`（BR5.2）。
- [x] `FileSpaces.initialize` で、共用領域の後に実行領域のルートを作り（既存なら使い）、実パスに解決し、基底外と実パスの重なりを拒否して、組 → 実パスの対応表を持つ（BR4.1・BR4.2）。設定にある組かどうかを引けるようにする。

### Step 5: 基盤の型と初期化 — テスト

- [x] `src/test/java/cherry/filespace/RunSpaceInitTest` を足す：ルートの作成と既存のルートの再利用、基底ディレクトリの外を指すリンクでの拒否、ほかの領域のルートと実パスで重なる場合の拒否、`RunSpace` の入力検証と `id()`・`SpacePath#toString`。
- [x] テストを走らせる。

### Step 6: 権限の判定とハンドル — 実装（FR4.3〜FR7・BR5.3〜BR9.2・BR11.1）

- [x] `FileSpaceManager` に `currentRunSpace()`（BR5.3）と `runSpace(String functionId, String runName)`（BR5.4）を足し、Javadoc を書く。閉じていれば先に拒否する（BR5.6）。
- [x] `DefaultFileSpaceManager`：
  - `isOwn` に `RunSpace` の判定を足す（WF4。BR6.1〜BR6.4）。
  - `rootOf` に実行領域を足し、設定にない組を拒否する（BR5.5・BR7.5）。
  - `requireDirect` と `listFiles` に、実行領域の拒否を足す（WF5。BR8.1・BR8.2）。`isListableOther` を、ほかの機能ID の実行領域に広げる。
  - `checkTransfer`：①' の後・② の前に ①''（同じ機能ID の自領域でない実行領域を拒否）を足す（R-01・BR7.4）。④（続き）で、実行領域の判定用 ID を `RunSpace.functionId()` から取る（R-02・BR7.1）。
  - `instanceof` で種類を分けている箇所（`checkTransfer`・`listFiles`・`requireDirect`・`isListableOther`）を漏れなく見直す。
  - 拒否の文には `SpacePath` の文字列表現か組の ID だけを書く（BR11.1）。`close()` とルートの保護は変えない（BR9.1・BR9.2）。

### Step 7: 権限の判定とハンドル — テスト（NFR2・NFR3）

- [x] `src/test/java/cherry/filespace/RunSpaceAccessTest` を足す：`currentRunSpace()`・`runSpace(...)` の取得と拒否、自領域の判定（F と R、F だけ、F と宣言していない R、R だけ、機能ID が無効）、自領域の実行領域でのすべての直接操作と一覧、別の実行の実行領域への直接操作と一覧の拒否、設定にない組の手作りのハンドル、ほかの機能ID の実行領域の一覧（ルールあり・なし）、閉じたインスタンス、ルートの保護、`close()` で中身が残ること、拒否の文に実パスが出ないこと。
- [x] `src/test/java/cherry/filespace/RunSpaceTransferTest` を足す：functional-spec.md の WF6 の結果表の全行。R-02 の必須の確認として、自領域の `RunSpace(F, R)` と `FunctionSpace(F)` の間は許可ルールなしで許可されること。NFR3 として、同じ F の別の実行領域が、①'' で許可テーブルより先に拒否されること（`FunctionSpace(F)` → `RunSpace(F, R2)` を含む）。
- [x] `src/test/java/cherry/filespace/RunSpaceIsolationTest` を足す（NFR2）：同じ機能ID の 2 つの実行を、プラットフォームスレッドと仮想スレッドで並行に動かし、それぞれが自分の実行領域にだけファイルを作り、相手の実行領域を読めず書けないことを確かめる。
- [x] ライブラリ全体のテストを走らせる（既存の 320 件を含む。NFR1）。

### Step 8: 事例 — 実装（FR8・BR10.1〜BR10.4）

- [x] `SampleProperties` に、実行領域の定義（機能ID・実行識別名・サブパス）と許可ルール（送信元・送信先・操作）を足し、`FileSpacesConfiguration` で `FileSpacesConfig` に渡す（BR10.1）。
- [x] `application.yml` に、機能ID `func-batch`、その実行領域 2 つ、許可ルール `func-ingest → func-batch`・`func-batch → func-report`（どちらも `COPY`）を足す。
- [x] `FileController` に「送る」「受け取る」API を足す（BR10.2・BR10.3）。URL の形は既存のファイル API と共用領域の API にそろえる。`runSpace(...)` の拒否は 404、操作の拒否は既存の対応表（`ApiExceptionHandler`）で 403・404・409・400 にする（BR10.4）。

### Step 9: 事例 — テスト

- [x] `examples/spring-boot-sample/src/test/java/cherry/filespace/example/RunSpaceApiIntegrationTest` を足す：送る・受け取るの成功（201 と、送信先にファイルができ送信元が残ること）、許可ルールがない 403、設定にない実行領域 404、送信元がない 404、送信先が既にある 409、不正なパス 400。
- [x] `StartupValidationTest` に、実行領域の設定の誤り（未定義の機能ID）で起動が失敗する場合を足す。
- [x] 事例のテストをすべて走らせる。

### Step 10: ビルド全体

- [ ] `./gradlew build`（ライセンスヘッダ・Error Prone・NullAway・`-Werror` を含む。NFR4）と、事例の `build` を通す。

### Step 11: 文書（FR9）

- [ ] `docs/specification.md`：用語と領域の種類（第 2 章）、公開 API（第 3 章）、設定と初期化（第 4 章。4.2 に「許可ルールに実行領域の ID は書けない」を明記。R-03）、アクセス制御（第 5 章。自領域、許可マトリクス、5.5 の判定手順に ①''、一覧）、受け入れ基準（第 10 章）を、実行領域を含めた今の状態に書き直す。9.1 の版と依存の版を今の実体に合わせる（FR9.3）。
- [ ] `docs/design-notes.md`：実行領域の設計判断（置き換えでなく持ち主の機能ID で判定し、①'' で同じ機能ID の別の実行を先に拒否する理由）を足し、9.8 のテスト件数を今の実体に合わせる（FR9.3）。
- [ ] `README.md` と `docs/guide/`：実行領域の説明と、同じ機能ID のバッチを並行に動かすレシピを足し、トラブルシューティングの対応表に実行領域の拒否を足す。事例の README に、送る・受け取る API を足す。
- [ ] `docs/pcl/`：足したテストクラスの PCL を作り、変えたテストクラスの PCL を直す（`docs/pcl-prompt.md` と `docs/pcl/README.md` の方針。FR9.2）。

### Step 12: コードの要約と追跡表

- [ ] `code-summary.md` を書き、`traceability.json` を作って、BR1.1〜BR11.1 と NFR2・NFR3 の行を、実装とテストのファイルに対応づける（R-04）。

## Testing Contract

```json
{
  "version": 1,
  "methodology": "test-after",
  "source": "org",
  "ordering": "implement each applicable testable layer, then write and run that layer's tests.",
  "scope": "refactor",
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
  "input_sha256": "sha256:0d8b164a5bff2fb518cf2ac27a960cbd6832c6fafd6d7d614ae84333bd43b828",
  "contract_sha256": "sha256:0dee2cfbc94226c7ee8301c26c6f7af074674b22285ec8dbda397dbb28e59908"
}
```
