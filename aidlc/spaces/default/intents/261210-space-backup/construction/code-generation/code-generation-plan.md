# コード生成の計画：領域の退避

## Summary

- Builds: FileSpaceManager に退避の操作 backup(Space) を足し、時計の差し替え口を足し、Spring Boot の事例に 3 つの退避の API と接頭辞 batch を足す
- Touches: src/main/java/cherry/filespace/（FileSpaceManager・DefaultFileSpaceManager・FileSpaces）、src/test/java/cherry/filespace/、examples/spring-boot-sample/（FileController・application.yml・テスト）、docs/、README.md
- Tests: 新しいテストクラス 4 つ（構造・権限・失敗と時計・事例の API）で約 45 件。既存のライブラリ 387 件・事例 49 件はそのまま通す

## 前提

- 計画の範囲は、要件 `inception/requirements-analysis/requirements.md`（FR1〜FR9・NFR1〜NFR6）と、機能設計 `construction/functional-design/`（entities.md・rules.md・functional-spec.md の BR1.1〜BR8.6・WF1〜WF8）。この作業は Units を分けないので、全体を 1 回で作る。ユーザーストーリーはないので、各ステップは要件（FR・NFR）と業務規則（BR）に対応づける。
- 機能設計の承認のときに直すよう求められた 3 件は、機能設計に反映済みで、この計画はそれに従う。
  - R-01：事例の途中の失敗の状態コードは、原因の型で決まる（Step 5・Step 6）。
  - R-02：作業中の一時名の判定は、既存の `SpacePathSupport.isReservedName`（大文字小文字を区別しない）を使う（Step 2・Step 3）。
  - R-03：コピーの後に元を消せなかったとき、退避先と元の両方に残ることを運用のガイドに書く（Step 8）。
- テストの進め方は test-after（Testing Contract）。層ごとに作ってから、その層のテストを書いて走らせる。計画の各ステップの終わりにコミットする（チームの決まり）。
- 設定の型（`FileSpacesConfig` と各定義）は変えない。本体の依存は足さない（NFR4）。
- データモデル（設定の項目や保存するデータ）は足さない。事例の設定の値（`application.yml` の接頭辞 `batch`）は、機能設計の SamplePrefixBatch（BR8.3、質問 Q2）が求めるもの。

## Steps

### Step 1: 構成の確認とテストの実行方法

- [x] 変更前の全体のテストを走らせて基準を記録する（`./gradlew build`：ライブラリ 387 件。事例 `examples/spring-boot-sample/gradlew -p examples/spring-boot-sample build`：49 件）。
- [x] unit-test-instructions.md の基盤の確認のコマンド（`CopyMoveTest` を 1 つ指定）で、テストが走ることを確かめる。

### Step 2: 退避の操作 — 実装（FR1〜FR7・BR1.1〜BR7.1）

- [x] `FileSpaceManager` に `SpacePath backup(Space space)` を足し、Javadoc に、対象の領域、退避先と名前の形、移し方（ディレクトリは残す、それ以外は移す、リンクはたどらない）、除外するもの、権限、例外（`SpaceAccessDeniedException`・`SpaceIoException` とそれぞれの場合）、途中の失敗で戻さないこと、排他を取らないことを書く（BR1.1）。
- [x] `DefaultFileSpaceManager` に時計（`java.time.Clock`）を持たせ、`backup` を実装する。
  - 判定（WF1）：`ensureOpen`（BR4.5）→ null の検査（BR1.1）→ 一時領域の拒否（BR4.4）→ 自領域の判定と拒否の文（既存の `isOwn`・`deniedShared`・`deniedRun` を使う。BR4.1・BR4.2）→ `rootOf`（BR4.3）。ここまでファイルシステムに触れない。
  - 準備（WF2）：ルート直下の `backup` をリンクをたどらずに調べ、ディレクトリでなければ `SpaceIoException`（原因 `NotDirectoryException`。BR6.2）。なければ作る（BR1.4）。時計から時刻を 1 回だけ取り、`yyyy-MM-dd_HHmmssSSS` にする（BR1.2・BR5.1）。退避先を `Files.createDirectory` で作り、既にあれば `SpaceIoException`（原因 `FileAlreadyExistsException`。BR6.1）。
  - 移す（WF3）：`Files.walkFileTree` でリンクをたどらずに歩く。ルートの直下の `backup` と予約名（`SpacePathSupport.isReservedName`）は飛ばす（BR3.1・BR3.2）。ディレクトリは退避先に作ってから入る（既定の属性。BR2.2）。それ以外は `AtomicMover` で移し（BR2.1・BR2.3〜BR2.5）、`AtomicMoveNotSupportedException` のときだけ、規則で表せない名前と特殊ファイルは失敗、通常のファイルは既存の `copyAtomically` でコピーしてから元を消す、シンボリックリンクは同じリンク先のリンクを作ってから元を消す（BR2.6）。
  - 途中の失敗（WF4）：止めて、「退避の途中で失敗しました。移した分は元に戻していません。退避先: <SpacePath>」の `SpaceIoException` を、原因の `IOException` 付きで投げる（BR6.3）。文に実パスを書かない（BR6.5）。
  - 完了（WF5）：`space.path("backup/" + 名前)` を返す。空の領域でも同じ（BR1.3・BR6.4）。
  - `backup` に関わる特別扱いを、既存の操作には入れない（BR7.1）。
- [x] `FileSpaces` の `openManager` に時計を渡す経路を足す。公開の `openManager()` は既定のタイムゾーンの時計（`Clock.systemDefaultZone()`）を使う。パッケージ内に、時計を渡せる多重定義を足す（既存の `AtomicMover`・`LinkCreator` の多重定義と並べる。BR5.2）。

### Step 3: 退避の操作 — テスト（NFR1〜NFR3・NFR6）

- [x] `src/test/java/cherry/filespace/BackupStructureTest` を足す（unit-test-instructions.md の表のとおり。FR1・FR2.1〜FR2.5・FR3・FR6.4・FR7）。
- [x] `src/test/java/cherry/filespace/BackupAccessTest` を足す（FR4・NFR6）。
- [x] `src/test/java/cherry/filespace/BackupFailureTest` を足す（FR1.2・FR2.2 の属性・FR2.6・FR5・FR6.1〜FR6.3・NFR6）。別のファイルシステムは `SpaceTestSupport.CROSS_FS`、途中の失敗は特定の項目で失敗する `AtomicMover`、時刻は `Clock.fixed` で模擬する。
- [x] リンク・FIFO・規則で表せない名前・POSIX の権限を使うテストは、作れない環境では `assumeTrue` で飛ばす（NFR2）。
- [x] この 3 つのテストクラスと、ライブラリ全体のテスト（既存の 387 件を含む。NFR1）を走らせる。

### Step 4: 事例 — 実装（FR8・BR8.1〜BR8.5）

- [x] `application.yml` の `sample.prefixes` に `batch: func-batch` を足し、運用の担当が Web からバッチの実行領域を退避する場面である旨をコメントに書く（BR8.3）。`func-batch` の上のコメント（Web の接頭辞を持たない）を今の状態に合わせる。
- [x] `FileController` に 3 つの API を足す。いずれも `201 Created` で、本文は `{"backup": "<退避先の相対パス>"}`（BR8.4）。
  - `POST /{p}/backup`：`manager.backup(manager.currentSpace())`（BR8.1）。
  - `POST /{p}/shared/{sharedId}/backup`：既存の `sharedSpace(...)`（設定にない共用領域は 404）で取って退避する（BR8.2）。
  - `POST /{p}/runs/{functionId}/{runName}/backup`：既存の `runSpace(...)`（設定にない組は 404）で取って退避する（BR8.3）。
- [x] 拒否と失敗は、既存の `ApiExceptionHandler` の対応をそのまま使う（新しい対応は足さない。BR8.5、R-01）。Javadoc に状態コードを書く。途中の失敗は原因の型で決まることも書く。

### Step 5: 事例 — テスト（FR8.3・BR8.6）

- [x] `examples/spring-boot-sample/src/test/java/cherry/filespace/example/BackupApiIntegrationTest` を足す：3 つの API の成功（201、本文、ファイルが `backup/<日時>/` の下へ同じ相対パスで移り、ディレクトリが元に残ること）、`/batch/runs/func-batch/run-1/backup` の成功、`/ingest/runs/func-batch/run-1/backup` の 403、使ってよくない共用領域（`/report/shared/exchange/backup`）の 403、設定にない共用領域・実行領域の 404。
- [x] 事例のテストをすべて走らせる（既存の 49 件を含む）。

### Step 6: ビルド全体

- [x] `./gradlew build`（ライセンスヘッダ・Error Prone・NullAway・`-Xlint:all -Werror` を含む。NFR4）と、事例の `build` を通す。

### Step 7: 文書（FR9.1）

- [x] `docs/specification.md`：公開 API（第 3 章）に `backup` を足し、操作の仕様（第 5 章に退避の節：対象、権限、退避先と名前、移し方、除外、別のファイルシステム、失敗と例外）を書く。受け入れ基準（第 10 章）に退避の項目を足す。
- [x] `docs/design-notes.md`：退避の設計判断（既存の `move` を使わない理由、ディレクトリを残す理由、戻さない理由、時計を公開しない理由、退避先を領域の中に置く理由）を足す。
- [x] `README.md`：機能の一覧と使い方に退避を足す。
- [x] `docs/guide/`：退避のレシピ（`docs/guide/recipes/backup.md`）を足し、ガイドの目次（`docs/guide/README.md`）とトラブルシューティング（退避の拒否と失敗）に足す。
- [x] `examples/spring-boot-sample/README.md`：退避の API と接頭辞 `batch` を足す。

### Step 8: 文書（FR9.2・FR9.3）

- [x] `docs/specification.md` 第 11 章と `docs/guide/operations.md` の「領域の中身の退避は利用側の責任」という記述を、今の状態に書き直す。運用のガイドに次を書く：退避の最中の並行書き込みはタイミング次第で排他を取らないこと、サブパスが空の領域では `backup/` が連携先から見えること、夏時間の切り替えで退避先名がぶつかることや並びが時刻順にならないこと、コピーの後に元を消せなかったときは退避先と元の両方に残ること（R-03）、古い退避の削除は既存の `listFiles`・`delete` で行うこと。
- [x] `docs/pcl/`：足したテストクラス 4 つの PCL を、`docs/pcl-prompt.md` と `docs/pcl/README.md` の方針で作り、PCL の目次に足す（FR9.3）。

### Step 9: コードの要約と追跡表

- [ ] `code-summary.md` を書き、`traceability.json` を作って、BR1.1〜BR8.6 を実装とテストのファイルに対応づける。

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
