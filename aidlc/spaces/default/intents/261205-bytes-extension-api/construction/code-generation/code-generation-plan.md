# コード作成の計画：SpacePath の拡張子メソッドと、FileSpaceManager の全部読む・全部書くメソッド

## Summary

- Builds: `SpacePath#extension()` / `#baseName()`、`FileSpaceManager#readAllBytes` / `#write`（一時名からのアトミックな確定）、それぞれのテストと文書
- Touches: `SpacePath.java`、`FileSpaceManager.java`、`DefaultFileSpaceManager.java`、`SpacePathTest.java`、新規 `BytesOperationsTest.java`、`README.md`、`docs/design-notes.md`
- Tests: 新しいテスト 16 件（拡張子 2 件、全部読む 7 件、全部書く 7 件）。既存の 203 件をすべて合格のまま保つ

## 前提

- 入力：`requirements.md`（FR1〜FR5、NFR1〜NFR5）。この計画（poc）には機能設計の段階がないので、各ステップは FR に直接対応づける。ユーザーストーリーもない。
- Testing Contract：test-after、テスト戦略は Minimal。層ごとに実装してから、その層のテストを書いて動かす。
- 守る検査（NFR4）：NullAway（指摘 0 件）、Error Prone、`-Xlint:all -Werror`、Spotless のライセンスヘッダ（新しいファイルは `./gradlew spotlessApply` で付ける）、ArchUnit。新しいコードはすべて `cherry.filespace` パッケージに置く。
- コミット：チームのルールに従い、各ステップの終わりにコミットする（日本語のメッセージ。`aidlc/` と `.idea/` も含める）。
- 既存のファイルのうち変更するもの：
  - `README.md`、`docs/design-notes.md`：要件 FR5.2、FR5.3 が変更を求めるため。
  - `SpacePath.java`、`FileSpaceManager.java`、`DefaultFileSpaceManager.java`、`SpacePathTest.java`：作業の対象そのもの。

## 計画で決めること（要件定義のレビューで残った点）

要件定義の承認では、レビューの指摘 R-01〜R-04 が未反映のまま残りました。そのため、次のとおりこの計画で決めます。計画の承認で確定します。

1. **アトミックな置き換えができない場合（R-01）**：`overwrite=true` で付け替えが `AtomicMoveNotSupportedException`（ほかの `IOException` も同じ）で失敗したら、`SpaceIoException` にする。既存の内容は変えず、一時名は消す。アトミックでない置き換えには切り替えない。理由は、「書きかけを見せない」という FR4.3 の約束を守るため。
2. **一時名の残骸（R-02）**：プロセスが異常終了すると、一時名が残ることがある。残ると、そのディレクトリのコピーと移動が拒否される。回復するには、そのディレクトリを `delete` する。このことを、既知の限界として design-notes に書く（Step 7）。
3. **検査の順序と同時書き込み（R-03）**：
   - `write` は、`data` の null 検査（`NullPointerException`）を権限の検査より先に行う。
   - 同じ名前に同時に書いた場合は、最後に確定したものが残り、途中の内容は見えない。このことを Javadoc と design-notes に書く。
4. **上限の差し替え（R-04）**：テストのために上限を小さくする手段は、`DefaultFileSpaceManager` のパッケージ内のメソッドだけにする。公開 API にはしない。

## ステップ

### Step 1: 既存のテストの仕組みを確かめる（NFR1）

- [x] `./gradlew test --offline` を実行し、既存の 203 件が合格することを確かめる。
- [x] この作業のテストのコマンド（`unit-test-instructions.md`）が動く前提を確かめる。コミットはしない（変更がないため）。

### Step 2: `SpacePath` に `extension()` と `baseName()` を足す（FR1、FR2）

- [x] `SpacePath` に、`fileName()` から計算する default メソッドとして、次の 2 つを足す。`SpacePath` は sealed なので、利用側への影響はない。
  - `String extension()`：最後のドットの位置を求める。ドットがない、先頭にある、または末尾にある場合は空文字を返す。それ以外は、ドットより後ろを返す（大文字と小文字はそのまま）。
  - `String baseName()`：拡張子が空なら `fileName()` を返す。そうでなければ、最後のドットより前を返す。
- [x] 日本語の Javadoc を書く（規則と例を含む）（FR5.1）。
- [x] `./gradlew compileJava --offline` が警告なしで通ることを確かめる。
- [x] コミットする。

### Step 3: `SpacePath` のテストを書いて動かす（FR1、FR2）

- [x] `SpacePathTest` に、次の 2 件を足す。
  - 要件 FR1 の表（10 行。領域ルート以外）を使う `@ParameterizedTest` 1 件。`extension()` と `baseName()` の値に加えて、拡張子があるときに `baseName() + "." + extension()` が `fileName()` と等しいことも確かめる（FR2.2）。
  - 領域ルートで、どちらも空文字を返すことを確かめるテスト 1 件。
- [x] `./gradlew test --offline --tests 'cherry.filespace.SpacePathTest'` を動かし、合格することを確かめる。
- [x] コミットする。

### Step 4: `readAllBytes` を足す（FR3）

- [x] `FileSpaceManager` に、抽象メソッド `byte[] readAllBytes(SpacePath file)` を足す。日本語の Javadoc に、権限・上限・例外を書く（FR3.1、FR5.1）。
- [x] `DefaultFileSpaceManager` に実装する。
  - `newInputStream` と同じ検査（閉じていないか、自領域か、実パスで領域内か、通常のファイルか）を行う。検査と属性の読み込みは private メソッドにまとめ、`newInputStream` と共有してよい（外から見た振る舞いは変えない。要件 §4）。
  - 属性の大きさが上限を超えていれば、読まずに `SpaceIoException` にする。原因には、理由を書いた `IOException` を付ける（FR3.3）。
  - 読むときは、上限 + 1 バイトまでしか読まない。上限を超えたら打ち切って `SpaceIoException` にする（読む途中で伸びた場合。FR3.3）。
  - 上限は `Integer.MAX_VALUE - 8` の定数とする。テスト用に、上限を引数で受け取るパッケージ内のメソッドを用意し、公開メソッドはそれに定数を渡す（計画で決めること 4）。上限まで読む処理は、パッケージ内の static メソッドとして単独で試せるようにする。
- [x] `./gradlew compileJava --offline` が警告なしで通ることを確かめる（NullAway 0 件）。
- [x] コミットする。

### Step 5: `write` を足す（FR4）

- [ ] `FileSpaceManager` に、抽象メソッド `void write(SpacePath file, byte[] data, boolean overwrite)` を足す。日本語の Javadoc に、次のことを書く（FR4.1、FR5.1）。
  - 権限
  - アトミックな確定
  - 上書きの扱い（実体が変わり、権限などを引き継がないこと）
  - 同時書き込み（最後に確定したものが残ること）
  - 例外
- [ ] `DefaultFileSpaceManager` に実装する。
  1. `Objects.requireNonNull(data)` を最初に行う（計画で決めること 3）。
  2. `newOutputStream` と同じ検査を行う。閉じていないか、自領域か、実パスで領域内か、既存の対象が通常のファイルか（違えば `SpaceAccessDeniedException`）。
  3. 親ディレクトリを作る。
  4. 同じディレクトリに一時名（`SpacePathSupport.RESERVED_PREFIX` + UUID）を `CREATE_NEW`・`WRITE`・`NOFOLLOW` で作り、`data` を書いて閉じる（FR4.3）。
  5. 確定する（FR4.4）。
     - `overwrite=false`：コピーと同じ付け替え（`installFile`）を使う。最終名があれば `SpaceIoException`。
     - `overwrite=true`：`AtomicMover` で、一時名を最終名へ移動して置き換える。標準の実装（`Files.move` に `ATOMIC_MOVE`）は、POSIX でも Windows でも既存のファイルを置き換える。失敗したら `SpaceIoException`（計画で決めること 1）。
  6. 失敗したら一時名を消す。消すのに失敗した例外は、元の例外に付け足す（FR4.5。コピーの後始末と同じ形）。
  7. `fsync` はしない（FR4.6）。
- [ ] `./gradlew compileJava --offline` が警告なしで通ることを確かめる。
- [ ] コミットする。

### Step 6: 全部読む・全部書くのテストを書いて動かす（FR3、FR4）

- [ ] 新しい `src/test/java/cherry/filespace/BytesOperationsTest.java` を作る。既存の `SpaceTestSupport` と `FileSpaces#openManager(AtomicMover, LinkCreator)` を使う。
  - **全部読む（7 件）**：
    1. 書いた内容と同じバイト列が返る（バイナリ）。
    2. 空のファイルで、長さ 0 の配列が返る。
    3. 他の機能ID領域では `SpaceAccessDeniedException`。
    4. 領域外を指すシンボリックリンクでは `SpaceAccessDeniedException`。
    5. ディレクトリでは `SpaceAccessDeniedException`。
    6. 存在しないファイルでは `SpaceIoException`。
    7. 上限を超えると `SpaceIoException`。小さな上限を渡すパッケージ内のメソッドで確かめる。あわせて、上限まで読む処理に上限より長いストリームを渡すと打ち切ることも確かめる。
  - **全部書く（7 件）**：
    1. 書いて読むと同じ内容になり、親ディレクトリが作られ、一時名が残らない。自一時領域でも同じ。
    2. 長さ 0 の配列で、空のファイルになる。
    3. `overwrite=false` で既にあると `SpaceIoException` になり、既存の内容が残る。
    4. `overwrite=true` で既存の内容が置き換わる。
    5. 他の機能ID領域では `SpaceAccessDeniedException`。既存の対象がディレクトリでも `SpaceAccessDeniedException`。
    6. `data` が null なら、権限のない領域を指していても `NullPointerException`（検査の順序）。
    7. 付け替えが失敗する（`AtomicMover` を差し替えて `AtomicMoveNotSupportedException` を投げる）と `SpaceIoException` になり、既存の内容が残り、一時名が残らない。
- [ ] 新しいファイルに `./gradlew spotlessApply --offline` でヘッダを付ける。
- [ ] `./gradlew test --offline --tests 'cherry.filespace.BytesOperationsTest'` を動かし、合格することを確かめる。
- [ ] コミットする。

### Step 7: 文書を書く（FR5.2、FR5.3）

- [ ] `README.md` に、新しいメソッドを使うと 1 行で読み書きと拡張子の取り出しができる例を加える（FR5.2）。
- [ ] `docs/design-notes.md` に、新しい章を加える（FR5.3）。書くことは次のとおり。
  - 拡張子の切り方の規則と理由
  - `readAllBytes` の上限の理由
  - `write` のアトミックな書き方と上書きの扱い（実体が変わること）
  - アトミックな置き換えができない場合の扱い
  - 同時書き込み
  - 一時名の残骸の限界（計画で決めること 1〜3）
  - 抽象メソッドとして足したことによる、独自実装への影響
- [ ] コミットする。

### Step 8: 全体を確かめる（NFR1〜NFR5）

- [ ] `./gradlew clean build --offline --warning-mode all` が警告なしで成功し、テストが 219 件（既存 203 件＋新規 16 件）合格することを確かめる。Spotless と ArchUnit も含む。
- [ ] `./gradlew dependencies --offline --configuration runtimeClasspath -q` の結果が JSpecify だけであることを確かめる（NFR3）。
- [ ] 既存の公開メソッドのシグネチャが変わっていないことを、`git diff` で確かめる（NFR2）。
- [ ] コミットする（変更がある場合）。

## FR とステップの対応

| FR / NFR | ステップ |
|---|---|
| FR1、FR2 | Step 2、Step 3 |
| FR3 | Step 4、Step 6 |
| FR4 | Step 5、Step 6 |
| FR5.1 | Step 2、Step 4、Step 5 |
| FR5.2、FR5.3 | Step 7 |
| NFR1 | Step 1、Step 8 |
| NFR2〜NFR5 | Step 8（NFR4 は各ステップのコンパイルでも） |

## Testing Contract

```json
{
  "version": 1,
  "methodology": "test-after",
  "source": "org",
  "ordering": "implement each applicable testable layer, then write and run that layer's tests.",
  "scope": "poc",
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
  "input_sha256": "sha256:b5e4d65f5800aa1399d2f9bd6bc2f805885840bf8f9faf9397d3fe5807088af1",
  "contract_sha256": "sha256:db464c3ba9d9d91b12bad902bab117a688bd6f9f9ca4d69ca7e8e7dba450b71d"
}
```
