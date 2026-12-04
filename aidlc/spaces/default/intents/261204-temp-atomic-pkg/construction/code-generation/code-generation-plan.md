# コード作成計画：一時領域の権限判定・アトミックなコピー・パッケージ名の変更

## Summary

- Builds: 自分の一時領域を自機能IDとして扱う権限判定、一時名を経由するアトミックな copy（move のフォールバックも同じ）、パッケージ名 `cherry.filespace` への変更
- Touches: `src/{main,test}/java/com/example/filespace/**` → `src/{main,test}/java/cherry/filespace/**`（移動と変更）、`build.gradle.kts`、`.idea/`（旧名があれば）、`README.md`、`docs/design-notes.md`
- Tests: 既存 155 件の期待値見直し（旧仕様の前提の部分）と、要件の受け入れ条件ごとの回帰テスト約 20 件（JUnit 5、実ディレクトリ）

## 前提と入力

- 入力は要件定義書 `aidlc/spaces/default/intents/261204-temp-atomic-pkg/inception/requirements-analysis/requirements.md`（FR1〜FR4、NFR1〜NFR3）。既存コードの構成は、コード知識ベース `aidlc/spaces/default/codekb/java-file-space-manager/` にある。
- テストの進め方は Testing Contract のとおり test-after（層ごとに実装し、その後にテストを書いて実行する）。テスト量は Minimal（要件ごとに 1 件以上）で、bugfix の下限として、変更点ごとの回帰テストを付け、既存のテストを合格のまま保つ。
- 該当する層は「ビジネスロジック」（権限判定・コピー・パス検証・設定）だけである。データモデル / DB、リポジトリ、API、フロントエンドは該当しない。
- 追加するデータモデル要素（テーブル・カラム等）はない。
- `README.md` と `docs/design-notes.md` は以前からある本人のファイルだが、要件 FR3.3・FR4 が更新を求めているため直す。

## 手順

- [x] **Step 1：パッケージ名の変更**（FR3.1, FR3.2, FR3.3）
  - `git mv` で `src/main/java/com/example/filespace` を `src/main/java/cherry/filespace` に、`src/test/java/com/example/filespace` を `src/test/java/cherry/filespace` に移す。空になった `com/example` ディレクトリは消す。
  - すべての Java ファイルの `package` 文と `import` / `import static` 文を `cherry.filespace`（`cherry.filespace.config`）に直す。
  - `build.gradle.kts` の `group` を `cherry.filespace` に、`benchmark` タスクの `mainClass` を `cherry.filespace.OverheadBenchmark` にする。
  - `.idea/` 配下で `com.example` を含むファイルがあれば直す。
  - 振る舞いは変えない。
- [x] **Step 2：既存テストの実行環境の確認**（Testing Contract）
  - `./gradlew test --tests 'cherry.filespace.*'` を実行し、パッケージ名の変更後も既存の 155 件がすべて合格することを確かめる。単体テストの手順書に記録したコマンドである。
- [x] **Step 3：一時領域を自機能IDとして扱う権限判定を実装する**（FR1.1〜FR1.8）
  - `config.FileSpacesConfig`：許可ルールの送信元・送信先に `@temp` があれば、`IllegalArgumentException` にする（FR1.7）。
  - `TransferPolicy`：自動生成ルール（`@temp` ⇔ `@temp`、`@temp` ⇔ 各機能ID領域）と「有効になる機能ID」の条件を削除する。明示ルールだけを持つ単純な表にする（FR1.6）。Javadoc も直す。
  - `DefaultFileSpaceManager#checkTransfer`：許可判定に使う領域IDを次のように決める（FR1.1〜FR1.4、FR1.8）。
    1. 自分のものでない一時領域が絡めば拒否する（現行どおり）。
    2. どちらも自領域でなければ拒否する（現行どおり）。
    3. 送信元・送信先を、それぞれ「判定用の機能ID」に置き換える。自分の一時領域は現在の機能ID（未束縛なら `null`）、機能ID領域はその ID とする。
    4. 両方が自分の一時領域なら許可する。
    5. 一時領域が絡み、かつ機能IDが未束縛なら拒否する。
    6. 置き換えた ID が同じなら許可する（同じ領域の中、一時領域 ⇔ 自機能ID領域）。
    7. それ以外は `policy.allows(置き換えた送信元, 置き換えた送信先, 操作)` で判定する。
  - `DefaultFileSpaceManager#isListableOther`：現在の機能IDと X の間に、向きを問わずルールがあるかだけで判定する。一時領域の経路は削除し、未束縛なら拒否する（FR1.5）。
  - 不要になった `policyId` を削除する。
- [x] **Step 4：Step 3 のテストを書いて実行する**（FR1、NFR1）
  - 旧仕様を前提にしていた既存テストの期待値を直す。対象は `AccessControlTest`（自分の一時領域から他の機能ID領域への転送の拒否など）、`TransferPolicyTest`（自動ルールの生成）、テスト用設定の `@temp` ルールなど。直した箇所は計画の完了時に要約へ記録する。
  - 新しいテストを `TempSpacePermissionTest` に置く。
    - FR1.3 の受け入れ条件（FUNC_INGEST の copy は成功、move は拒否、FUNC_SFTP_B_OUT の処理による同じ copy は拒否）
    - 逆向き（他の機能ID領域 → 自分の一時領域）は、`(X, 現在の機能ID)` のルールで判定されること
    - FR1.2（一時領域どうし、一時領域 ⇔ 自機能ID領域は、ルールなしで許可）
    - FR1.4（未束縛：一時領域どうしは成功、一時領域 ⇔ 機能ID領域は拒否）
    - FR1.5 の受け入れ条件 3 つ（一時領域を払い出した後も結果が変わらないことを含む）
    - FR1.8（他インスタンスの一時領域）
  - `FileSpacesConfigTest` に、FR1.7 の受け入れ条件を 2 件（送信元に `@temp`、送信先に `@temp`）足す。
- [x] **Step 5：アトミックなコピーを実装する**（FR2.1〜FR2.8）
  - `SpacePathSupport`：予約接頭辞の定数 `RESERVED_PREFIX = ".filespace-tmp-"` を置く。相対パスのいずれかの要素がこの接頭辞で始まれば、`InvalidSpacePathException` にする（FR2.7）。設定のサブパスにも同じ検証がかかる。
  - パッケージ内の差し替え口 `LinkCreator`（`Files.createLink` を呼ぶ標準実装を持つ）を設ける。`FileSpaces#openManager(AtomicMover)` と同じように、テスト用の `openManager(...)` で差し替えられるようにする。公開 API には出さない。
  - 付け替えの直前に割り込みを模擬する差し替え口も設ける。既存の `AtomicMover` を最終段の付け替えに使い、テストではその直前に別の主体が最終名を作る形で模擬する。
  - `DefaultFileSpaceManager` のコピー処理を次のように変える。
    1. 送信先の事前の存在確認を残す（現行の `resolveTarget`、FR2.1）。
    2. 送信元の配下に、シンボリックリンクまたは予約接頭辞の名前があれば、コピーの前に `SpaceAccessDeniedException` で拒否する（FR2.8、PoC 要件 FR5.5 と同じ扱い）。
    3. 送信先の親ディレクトリに `.filespace-tmp-<UUID>` を作り、そこへコピーする（FR2.1）。
    4. ファイルの付け替え（FR2.2）：`LinkCreator` で最終名をハードリンクとして作り、成功したら一時名を削除する。`FileAlreadyExistsException` なら一時名を削除して `SpaceIoException` を投げる。`UnsupportedOperationException` と、それ以外の `FileSystemException` のときは、ディレクトリと同じ方法に切り替える。
    5. ディレクトリの付け替え（FR2.3）：最終名が存在しないことを確かめてから、`AtomicMover`（`ATOMIC_MOVE`）で付け替える。最終名があれば一時名を削除して `SpaceIoException` を投げる。
    6. 失敗時の後始末（FR2.4）：消すのは自分が作った一時名のものだけにする。送信先の最終名には触れない。後始末の失敗は suppressed に加える。
  - `copy` と、`move` の別ファイルシステム用フォールバック（FR2.5）の両方で、このコピー処理を使う。`move` のフォールバックは、コピーが成功してから元を削除する（元の削除失敗時の扱いは現行どおり）。
  - `listFiles` は、予約接頭辞で始まる名前を一覧に含めない（FR2.6）。
- [x] **Step 6：Step 5 のテストを書いて実行する**（FR2、NFR1）
  - 新しいテストを `AtomicCopyTest` に置く。
    - ファイルとディレクトリの copy が成功し、送信先の親に一時名のものが残らないこと（FR2.1）
    - コピー中に最終名が存在しないこと（差し替え口でコピー完了の直前を観測する）（FR2.1）
    - ハードリンクの作成で `UnsupportedOperationException` を投げさせると、直前確認の方法で成功すること。`FileAlreadyExistsException` を投げさせると失敗し、一時名のものが残らないこと（FR2.2）
    - 付け替えの直前に別の主体が最終名のファイルを作ると、`SpaceIoException` で失敗し、そのファイルの内容が変わらず、一時名のものが残らないこと（FR2.4）
    - ディレクトリの copy が途中で失敗すると（配下のファイルを読めなくする）、最終名が作られず、一時名のものも残らないこと（FR2.4）
    - 別ファイルシステムを模擬した `move` で、送信先に完成したものだけが現れ、元が消えること（FR2.5）
    - 一時名のものがあるディレクトリを `listFiles` すると、それが含まれないこと（FR2.6）
    - `a/.filespace-tmp-x` を `SpacePath` にしようとすると拒否されること（FR2.7）。`SpacePathTest` の拒否パターンにも加える。
    - 配下に `.filespace-tmp-old` を含むディレクトリの copy / move が拒否され、送信先に何も残らないこと（FR2.8）
  - 既存の `CopyMoveTest` のうち、後始末や途中の状態を前提にした期待値があれば、新しい仕様に合わせて直す。
- [x] **Step 7：文書**（FR4.1, FR4.2, FR3.3）
  - `docs/design-notes.md`：
    - 一時領域の権限の考え方と、旧仕様からの変更点を書く。`@temp` を書いた設定が拒否されるようになる、互換性のない変更であることも書く。
    - アトミックなコピーの方法を書く。ディレクトリの付け替えと、ハードリンクを使えないときに残る競合、異常終了時に一時名のものが残ることも書く。
    - 旧仕様に依存する記述（自動ルール、`@temp` の明示ルール）とパッケージ名を直す。
  - `README.md`：許可ルールの説明と使用例を FR1 に合わせて直し、パッケージ名を直す。
- [x] **Step 8：全体のビルドとテスト、旧パッケージ名の確認**（NFR1, NFR2, NFR3, FR3.3）
  - `./gradlew clean build` が警告なしで成功し、全テストが合格することを確かめる。
  - `./gradlew benchmark` が新しいパッケージ名で動くことを確かめる。
  - `git grep -n 'com\.example'` の結果が、要件 FR3.3 で許したパスの中にしかないことを確かめる。
- [x] **Step 9：コードレビュー指摘の反映（本人の Request Changes による）**（FR2.1, FR2.7, FR2.8, FR4.1, NFR1）
  - **R-01（copy のオーバーヘッド）**：
    - `copy` と `move` のフォールバックで、ツリーを 2 回歩かないようにする。予約名とシンボリックリンクの検査（`ensureTransferable`）を `copyTree` の走査に統合する。
    - 検査で拒否したときの後始末は、これまでどおり自分が作った一時名のものだけにする。
    - `move` のアトミックな移動の前の検査（配下のリンク・予約名）は、移動ではコピーの走査がないため残す。
    - 既存の FR2.8 のテスト（配下の予約名・リンクで拒否され、送信先に何も残らない）が合格のままであることを確かめる。
    - `./gradlew benchmark` で計測し直し、`docs/design-notes.md` 6.2 の表を新しい数値に更新する。計測条件と、変更前（約 1.4 倍）からの変化の理由（一時名の作成・ハードリンク・削除）も書く。
  - **R-02（一時名の残骸）**：`docs/design-notes.md` の限界の記述に、次の 2 点を追記する。コードは変えない。
    - 一時名の削除に失敗すると、宛先は完成した状態で `SpaceIoException` になる。`move` のフォールバックでは元が残る。
    - 一時名の残骸があるディレクトリ（またはその親）は、以後の `copy` / `move` が拒否される。`delete` はできる。
  - **R-03（大文字小文字）**：予約接頭辞の判定（`SpacePathSupport.isReservedName`）を、大文字小文字を区別しないようにする。`SpacePathTest` に、`.FILESPACE-TMP-x` や `.Filespace-Tmp-x` が拒否されるテストを足す。`listFiles` の除外と、copy / move の送信元の検査も同じ判定を使うことを確かめる。
  - **R-04**：変更しない（要件 FR2.2 のとおり）。
  - `./gradlew clean build` が警告なしで成功し、全テストが合格することを確かめる。

## 要件と手順の対応

| 要件 | 手順 |
|------|------|
| FR1.1〜FR1.8 | Step 3, 4 |
| FR2.1〜FR2.8 | Step 5, 6, 9 |
| FR3.1〜FR3.3 | Step 1, 7, 8 |
| FR4.1〜FR4.2 | Step 7, 9 |
| NFR1 | Step 2, 4, 6, 8 |
| NFR2 | Step 8 |
| NFR3 | Step 5, 8（新しい依存を追加しない） |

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
