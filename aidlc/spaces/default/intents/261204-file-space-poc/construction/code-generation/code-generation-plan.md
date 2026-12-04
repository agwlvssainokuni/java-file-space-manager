# コード作成計画：領域ベース・ファイル操作基盤 PoC

## Summary

- Builds: `SpacePath` によるトラバーサル耐性のあるファイル操作基盤（領域・許可ルール・境界検証・copy/move）と、Web / バッチでの機能ID伝播の検証
- Touches: `build.gradle.kts`、`settings.gradle.kts`、Gradle Wrapper 一式、`src/main/java/com/example/filespace/**`、`src/test/java/com/example/filespace/**`、`README.md`、`docs/design-notes.md`、`.gitignore`（ビルド出力の除外を追記）
- Tests: JUnit 5 の単体テスト約 60 件（要件ごと 1 件以上、トラバーサル攻撃パターンは個別に）、Web / バッチの結合テスト 2 件、オーバーヘッド計測用のプログラム 1 本

## 前提と入力

- 入力は要件定義書 `aidlc/spaces/default/intents/261204-file-space-poc/inception/requirements-analysis/requirements.md`（FR1〜FR10、NFR1〜NFR4）。この計画の各ステップは、対応する要件 ID を示す。設計ステージはこのプランにないため、型の分け方はこの計画で決める。
- テストの進め方は Testing Contract のとおり test-after（層ごとに実装し、その後にテストを書いて実行する）。テスト量は Minimal（要件ごとに 1 件以上、コンポーネントごとに正常系 1 件以上）。
- 本体はデータベースや画面を持たない。そのため、Testing Contract の層のうち「データモデル / DB」「リポジトリ」「フロントエンド」は該当しない。「ビジネスロジック」に当たるのは、パス検証・設定・アクセス制御・ファイル操作。「API / エンドポイント」に当たるのは、Web 検証用の HTTP サーバ。
- 要件定義のレビュー指摘 R-07（領域外を指すシンボリックリンク自体の `delete`）は、本人の承認どおり実装で決める。方針は「リンクの置き場所（親ディレクトリの実パス）で境界を検証し、領域内に置かれたリンクならリンク自体だけを削除する。リンク先はたどらない」。テストを付け、設計メモに記録する。

## 型の構成（パッケージ `com.example.filespace`）

| 型 | 種類 | 役割 | 要件 |
|----|------|------|------|
| `ExecutionContext` | final class | `FUNCTION_ID`（`ScopedValue<String>`） | FR2.1 |
| `Space` / `TempSpace` / `FunctionSpace` | sealed interface / record | 仕様書 3 の定義どおり | FR2 |
| `SpacePath` | interface | 仕様書 3 の定義どおり | FR1 |
| `SpacePathSupport` | final class | 相対パスの検証（FR1.2）と `SpacePath` 実装（record） | FR1 |
| `SpaceEntry` | record | 仕様書 3 の定義どおり | FR4.1 |
| `FileSpaceManager` | interface | 仕様書 3 の定義どおり | FR2〜FR5 |
| `SpaceException` ほか 3 種 | 非チェック例外 | 例外の分類 | FR7 |
| `config.FileSpacesConfig` | record | 設定全体（基底ディレクトリ・領域・明示ルール）。コンパクトコンストラクタで検証 | FR6 |
| `config.SpaceDefinition` | record | 領域ID・基底ディレクトリ名・サブパス・一時領域フラグ | FR6.1, FR6.3 |
| `config.TransferRule` | record | 送信元ID・送信先ID・操作の集合 | FR6.1 |
| `config.TransferAction` | enum | `COPY` / `MOVE` | FR6.1 |
| `TransferPolicy` | final class | 明示ルールと自動生成ルールをまとめた許可テーブル | FR6.5, FR3.4, FR3.5 |
| `FileSpaces` | final class | 設定から領域ルートを初期化し、`FileSpaceManager` を払い出す入口 | FR6.6, FR2.4 |
| `PathGuard` | final class（パッケージ内） | 実パスによる境界検証、シンボリックリンク検出 | FR8 |
| `DefaultFileSpaceManager` | final class（パッケージ内） | `FileSpaceManager` の実装（アクセス制御・ファイル操作・copy/move・close） | FR2〜FR5 |
| `AtomicMover` | interface（パッケージ内） | アトミック移動の差し替え口。テストで別ファイルシステムの失敗を模擬する | FR5.4 |

追加するデータモデル要素（テーブル・カラム等）はない。

## 手順

- [x] **Step 1：プロジェクト構成とビルド設定**（NFR3, NFR4）
  - `settings.gradle.kts`（プロジェクト名 `java-file-space-manager`）と `build.gradle.kts` を作る。内容は `java` プラグイン、Java 25 ツールチェーン、`version = "0.0.0"`、`group = "com.example"`、本体の依存なし、`-Xlint:all` と `-Werror`。
  - Gradle Wrapper を `gradle wrapper --gradle-version 9.9.0` で生成する（`gradlew`、`gradlew.bat`、`gradle/wrapper/*`）。
  - `.gitignore` に `.gradle/` と `build/` を追記する。既存の行は変えない。理由：ビルド出力をコミットしないため（本人のファイルへの変更）。
- [x] **Step 2：テスト実行環境の準備**（Testing Contract）
  - `build.gradle.kts` に JUnit 5（`org.junit:junit-bom:5.13.4`、`junit-jupiter`、`junit-platform-launcher`）をテスト依存として追加し、`useJUnitPlatform()` を設定する。
  - 動作確認用のテスト `SmokeTest` を 1 件置き、`./gradlew test --tests 'com.example.filespace.*'` が通ることを確かめる。後続のテストを書いたら、このテストは削除する。
- [x] **Step 3：例外・領域の型・`SpacePath` を実装する**（FR1, FR2.1, FR7）
  - `SpaceException`、`InvalidSpacePathException`、`SpaceAccessDeniedException`、`SpaceIoException`（`IOException` を原因として保持）。
  - `ExecutionContext`、`Space`、`TempSpace`、`FunctionSpace`、`SpaceEntry`、`SpacePath`、`SpacePathSupport`。
  - 拒否の規則（FR1.2）：`..` を含む、先頭が `/`、`.` だけの要素がある、空要素がある（末尾 `/` を含む）、`\` または NUL を含む。
- [x] **Step 4：Step 3 のテストを書いて実行する**（FR1.1〜FR1.5）
  - `SpacePathTest`：受理（`a/b/c`、空文字＝ルート）、`resolve`、`parent`、`fileName`、`equals`。FR1 の受け入れ条件にある 7 つの拒否パターンは、パラメータ化テストで 1 件ずつ確かめる。
- [x] **Step 5：設定と許可テーブルを実装する**（FR6, FR3.4, FR3.5, FR7.5）
  - `FileSpacesConfig`、`SpaceDefinition`、`TransferRule`、`TransferAction`。いずれも `record` / enum とし、検証はコンパクトコンストラクタで行う。
    - 検証内容：`app` が必須、`@temp` は 1 つだけ、未定義の基底ディレクトリの参照、領域IDの重複、未定義IDを参照するルール、サブパスの規則。
    - 不正な設定は `IllegalArgumentException` とする。
  - `TransferPolicy`：明示ルールと自動生成ルール（`@temp`⇔`@temp`、`@temp`⇔各機能ID領域）をまとめる。同じ `(送信元, 送信先)` に明示ルールがあれば、明示ルールを優先する。
    - 判定の入力は「現在の機能ID」で、自動生成の `@temp`⇔機能ID領域 は、その領域が現在の機能IDと一致するときだけ有効にする。
- [x] **Step 6：Step 5 のテストを書いて実行する**（FR6.1〜FR6.5, FR3.5, FR7.5）
  - `FileSpacesConfigTest`：仕様書 4.2 と同じ構成が組み立てられる。`app` なし、`@temp` の重複、未定義の基底ディレクトリ、ID の重複、未定義IDのルール、`..` を含むサブパスは、それぞれ `IllegalArgumentException` になる。
  - `TransferPolicyTest`：自動ルールが生成される。明示ルールが優先される。自動の `@temp`⇔機能ID領域 は、現在の機能IDのときだけ有効になる。
- [x] **Step 7：境界検証と `FileSpaces` を実装する**（FR8, FR6.6, FR2.4）
  - `PathGuard`：領域ルートの実パスを基準に、対象を解決する。未存在のパスは、存在する最も近い親まで `toRealPath()` で解決し、残りを結合する。そのうえで `startsWith` で検証する。
    - シンボリックリンクの判定：自分自身がリンクかを `NOFOLLOW_LINKS` で調べる。
    - delete 用の解決：リンク自体を対象にし、親ディレクトリの実パスで検証する。R-07 の方針による。
  - `FileSpaces`：基底ディレクトリの存在確認（なければ `IllegalArgumentException`）、領域ルートの作成と実パスの保持、`openManager()`。
- [x] **Step 8：`DefaultFileSpaceManager` を実装する**（FR2.2〜FR2.6, FR3, FR4, FR5）
  - 自領域の判定：現在の機能IDの領域と、このインスタンスが払い出した `TempSpace` の集合。
  - `currentSpace` / `space` / `createTempSpace`（`@temp` ルート配下に UUID 名のディレクトリを作る）。
  - `listFiles`：直下のみ、名前順、シンボリックリンクは除外する。
  - `newInputStream` / `newOutputStream` / `createDirectories` / `delete`：
    - 領域ルートの削除は拒否する。
    - ディレクトリは配下ごと削除する。
    - リンクはリンク自体を削除する。
  - `copy` / `move`：
    - 判定の順序：①自領域でない一時領域が絡めば拒否、②どちらも自領域でなければ拒否、③同じ自領域の中なら許可、④許可テーブルで判定。
    - 次の場合は拒否する：宛先が既にある、自分の配下への copy / move（`InvalidSpacePathException`）、領域ルートの move、再帰中に見つかったシンボリックリンク（作りかけの宛先を削除する）。
    - move：まずアトミックな移動を試し、`AtomicMoveNotSupportedException` などの別ファイルシステムの失敗のときは「コピー → 元を削除」に切り替える。FR5.3 の後始末を行う。
  - `close`：払い出した一時領域をすべて削除する。2 回目以降は何もしない。失敗は集めて最後に `SpaceIoException` を投げる。閉じた後の操作は拒否する。
- [x] **Step 9：Step 7〜8 のテストを書いて実行する**（FR2, FR3, FR4, FR5, FR8, NFR1）
  - 一時ディレクトリ（JUnit の `@TempDir`）に、`app`、`sftp-partner-a`、`sftp-partner-b` の 3 つの基底ディレクトリを作り、仕様書 4.2 と同じ構成で試す。
  - `ExecutionContextTest`（FR2.1〜FR2.3, FR2.6）：機能IDなしで `currentSpace` を呼ぶと拒否、未定義IDの `space` は拒否、閉じた後の操作は拒否。
  - `TempSpaceLifecycleTest`（FR2.4, FR2.5）：複数の一時領域を作れて、`close` ですべて消える。機能ID領域は残る。`close` を 2 回呼んでもよい。
  - `AccessControlTest`（FR3.1〜FR3.5）：自領域への直接操作は可。他の機能ID領域への直接操作は拒否。
    - `listFiles`：許可ルールのある他領域は可、ない他領域は拒否。
    - 無関係な第3領域間の転送は拒否。
    - 他インスタンスの一時領域は、直接操作も転送も拒否。
  - `FileOperationsTest`（FR4.1〜FR4.5）：一覧の順序・種別・サイズ、リンクの除外、上書きの可否、親ディレクトリの自動作成、ディレクトリの再帰削除、領域ルートの削除拒否。
  - `CopyMoveTest`（FR5.1〜FR5.7）：ファイルとディレクトリの copy / move、宛先が既にある場合の拒否。
    - 別ファイルシステムのフォールバックは、`AtomicMover` で失敗を模擬して確かめる。成功する場合、コピーが失敗した場合（宛先の後始末）、元の削除が失敗した場合（宛先を残す）。
    - 再帰中のリンクの拒否と後始末、領域ルートの move の拒否、自分の配下への copy の拒否。
  - `TraversalAttackTest`（NFR1, FR8）：NFR1 に挙げた攻撃パターンを 1 件ずつ確かめる。
    - パス文字列：`../`、`%2e%2e%2f` をデコードしたもの、先頭 `/`。
    - シンボリックリンク：領域外を指すファイル・ディレクトリのリンクを介した読み書き。ほかに、新規ファイルの親がリンクで領域外に出る場合と、別の基底ディレクトリを指すリンク。
    - 権限：他の機能ID領域への書き込み・削除、第3領域間の転送、他インスタンスの一時領域。
    - 領域ルート：直下 ID の領域ルートの削除・move。
    - R-07 の方針：領域内に置かれた「領域外を指すリンク」を `delete` すると、リンクだけが消えてリンク先は残る。
- [x] **Step 10：Web / バッチ検証を実装する**（FR9）
  - テストソースに `WebPropagationTest` を置く。
    - JDK 標準の `com.sun.net.httpserver.HttpServer` を、`Executors.newVirtualThreadPerTaskExecutor()` で動かす。
    - リクエストのパスから機能IDを取り出して `ScopedValue.where(...).call(...)` で束縛し、基盤でファイルを書いて、自分の機能IDを返す。
    - `HttpClient` で、2 つの機能IDにまたがる 20 件以上のリクエストを同時に送る。
  - テストソースに `BatchPropagationTest` を置く。通常のスレッドで機能IDを束縛して、同じ処理を行う。
  - どちらも、1 回の処理で複数の一時領域を作り、`close` で消えることを確かめる。
- [x] **Step 11：Step 10 のテストを実行する**（FR9.1〜FR9.3）
  - 合格条件：全レスポンスが自分の機能IDを返す。他の機能ID領域にファイルが作られていない。一時領域がすべて消えている。
- [x] **Step 12：オーバーヘッド計測プログラム**（NFR2）
  - テストソースに `OverheadBenchmark`（`main` メソッド）を置く。小さなファイル（1 KiB）について、書き込み・読み込み・一覧・コピーを基盤経由と素の `Files` でそれぞれ繰り返す。ウォームアップの後に計測し、1 操作あたりの平均時間と比率を表示する。
  - `build.gradle.kts` に、これを実行する `JavaExec` タスク `benchmark` を追加する。
  - 実行し、計測条件と結果を設計メモに書く。許容値は設けない。
- [x] **Step 13：文書**（FR10）
  - `README.md`（新規作成）：概要、設定の組み立て方、Web / バッチでの使い方、ビルド・テスト・計測の手順（`./gradlew test`、`./gradlew benchmark`）。
  - `docs/design-notes.md`（新規作成）：仕様書 7.2 の 3 つの設計判断（RA-Q1〜Q3）と理由、R-07 の方針、`ScopedValue` の伝播範囲（同じスレッド内のみ）、オーバーヘッドの計測結果、PoC 成功後の判断材料。
  - 主要な公開型に Javadoc を書く。
- [x] **Step 14：全体のビルドとテスト**
  - `./gradlew build` が警告なしで成功し、全テストが合格することを確かめる。
- [x] **Step 15：コードレビュー指摘の反映（本人の Request Changes による）**（FR1.2, FR4.2, FR4.3, FR4.5, FR5.6, NFR1, FR10.2）
  - **R-01**：利用側が `SpacePath` を独自に実装して渡すと、領域ルートを削除・移動できてしまう穴を塞ぐ。
    - `SpacePath` を `sealed` にし、許可する実装を `SpacePathSupport` の中の 1 つに限る。仕様書 3 のシグネチャに `sealed ... permits` を足すだけで、メソッドは変えない。
    - 多重の防御として、`DefaultFileSpaceManager` は受け取ったすべての `SpacePath` について、`relativePath()` を `SpacePathSupport` の検証（FR1.2）にかけ直す。
    - 同じく多重の防御として、`PathGuard.resolveEntry` では末尾の要素が `.` または `..` なら `InvalidSpacePathException` で拒否する。
    - 回帰テスト：sealed のため独自実装はコンパイルできない。そこで、検証を経ずに作った不正な `SpacePath`（テスト用にパッケージ内から作る）で `delete` / `move` / `copy` / `newOutputStream` が拒否され、領域ルートが残ることを確かめる。あわせて、`SpacePath` が sealed であることをリフレクションで確かめる。
  - **R-02**：`newInputStream` は対象が通常ファイルでなければ拒否する（`NOFOLLOW_LINKS` で属性を読み、`isRegularFile()` で判定）。`newOutputStream` は、既存の対象が通常ファイルでなければ拒否する。拒否は `SpaceAccessDeniedException` とする。
    - テスト：領域内に FIFO（`mkfifo` が使える POSIX 環境のみ。使えなければ `assumeTrue` でスキップ）とディレクトリを置き、`newInputStream` / `newOutputStream` が拒否されること（ブロックしないこと）を確かめる。
  - **R-03**：コードは変えない。`docs/design-notes.md` の判断材料と限界の節に、`close()` で削除に失敗した一時領域が `@temp` 配下に残ることと、本番化するときの掃除方法（起動時に `@temp` 配下を掃除する、など）を追記する。
  - `docs/design-notes.md` に、R-01 / R-02 の対処と理由を追記する。
  - `./gradlew build` が警告なしで成功し、全テストが合格することを確かめる。
- [x] **Step 16：2 回目のコードレビュー指摘の反映（本人の Request Changes による）**（FR10.2）
  - **R-04**：`PathGuard.resolveEntry` の Javadoc で、`@param` と `@return` の間に挟まっている「多重の防御」の段落を、説明文の部分（`@param` より前）へ移す。動作は変えない。
  - **R-05**：`docs/design-notes.md` の限界の節に 1 行追記する。内容は、`newInputStream` / `newOutputStream` で通常ファイルかを確認してから開くまでの間に、同じ領域を同時に書き換える別プロセスが対象を FIFO などに差し替える競合（TOCTOU）は残ること。PoC の想定する脅威の外であることも書く。コードは変えない。
  - `./gradlew build` と `./gradlew javadoc` が警告なしで成功し、全テストが合格することを確かめる。

## 要件と手順の対応

| 要件 | 手順 |
|------|------|
| FR1.1〜FR1.5 | Step 3, 4 |
| FR2.1〜FR2.6 | Step 3, 7, 8, 9 |
| FR3.1〜FR3.5 | Step 5, 6, 8, 9 |
| FR4.1〜FR4.5 | Step 8, 9 |
| FR5.1〜FR5.7 | Step 8, 9 |
| FR6.1〜FR6.6 | Step 5, 6, 7 |
| FR7.1〜FR7.5 | Step 3, 5 |
| FR8.1〜FR8.3 | Step 7, 9 |
| FR9.1〜FR9.3 | Step 10, 11 |
| FR10.1〜FR10.2 | Step 13, 15 |
| NFR1 | Step 9, 15 |
| NFR2 | Step 12 |
| NFR3 | Step 1, 14 |
| NFR4 | Step 1 |

## Testing Contract

```json
{
  "version": 1,
  "methodology": "test-after",
  "source": "org",
  "ordering": "implement each applicable testable layer, then write and run that layer's tests.",
  "scope": "poc",
  "test_strategy": "minimal",
  "project_type": "greenfield",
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
    "runner_step": "Bootstrap the minimal test runner/configuration and record the exact unit-scoped command.",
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
      "Bootstrap the minimal test runner/configuration and record the exact unit-scoped command.",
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
  "input_sha256": "sha256:97bdefa0b0dfb6681c9f98e73e805644f4626c8f85c567117b7e777775aad8b5",
  "contract_sha256": "sha256:5b658c44eb383d5747fa81753fb83939c48af9b94d9994160fbfa50ef3dd5240"
}
```
