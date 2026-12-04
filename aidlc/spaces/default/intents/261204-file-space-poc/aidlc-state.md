# AI-DLC State Tracking

## Project Information
- **Project**: # 領域ベース・ファイル操作基盤 概念検証（PoC）仕様書 ## 1. 背景・目的 Webアプリケーションおよびバッチアプリケーションの双方から利用できる、**ディレクトリトラバーサル耐性を持ったファイル操作基盤**をJava（Java 21+ / 25 想定）で概念検証（PoC）する。 ### 達成したい要件 * **領域外アクセスの構造的排除**: アプリ層に生の実パス（`java.nio.file.Path`）を直接扱わせず、領域（`Space`）と正規化済み相対パスを組み合わせた `SpacePath` を通じて操作する。すべての操作で領域ルート配下への収まりを検証する。 * **Web / Batch 共通化**: HTTPリクエストやバッチフレームワークに依存しないコアAPIとし、現在の機能IDは `ScopedValue` から解決する。 * **一時領域と機能ID領域の分離**: * 要求・処理単位で払い出せる**一時領域（`TempSpace`）**（複数作成可、`close()` 時に一括削除）。 * 機能IDに紐づき、同一機能IDの処理間で共用できる**機能ID領域（`FunctionSpace`）**。 * **複数 `baseDir` と転送ポリシー**: アプリ単独用 `baseDir`（必須）に加え、SFTPルート等の転送方式ごとに分かれた複数 `baseDir` を扱え、領域間の `copy` / `move` を許可設定で制御する。 --- ## 2. ドメインモデル・型設計 ### 2.1 領域（`Space`） 操作対象となる論理的な領域を表す。 * **`TempSpace`**: * リクエストやバッチ処理ごとに払い出される一時領域。 * 1回の処理内で複数回作成可能（例：`createTempSpace()` を複数回呼び出し）。 * 当該 `FileSpaceManager` インスタンスの `close()` 時に配下ごと削除される。 * **`FunctionSpace`**: * 機能ID（`functionId`）に紐づく領域。 * 現在の `ScopedValue` の機能IDと一致する「自機能ID領域」と、それ以外の「他機能ID領域」がある。 * `close()` では削除しない。 ### 2.2 領域内パス（`SpacePath`） `Space` と、その領域内における正規化済み相対パスの組を表す値オブジェクト。 * 保持情報：`space()`（所属する `Space`）、`relativePath()`（領域ルートを `""` とする正規化済み相対パス）。 * 主なメソッド： * `Space#rootPath()` / `Space#path(String relativePath)`：領域ルートを基準に `SpacePath` を生成。 * `SpacePath#resolve(String childRelativePath)`：子相対パスを結合して新しい `SpacePath` を返す。 * `SpacePath#parent()` / `SpacePath#fileName()`：親パス・末尾要素名を取得。 ### 2.3 一覧要素（`SpaceEntry`） `listFiles` の返却要素。転送対象ファイルの特定や、配置後のサイズ確認に用いる。 * 保持情報：`path()`（`SpacePath`）、`type()`（`FILE` / `DIRECTORY`）、`size()`（バイト数。ディレクトリは `0` 等）。 --- ## 3. Java コアインターフェース定義 ```java package com.example.filespace; import java.io.InputStream; import java.io.OutputStream; import java.util.List; import java.util.Optional; public final class ExecutionContext { public static final ScopedValue<String> FUNCTION_ID = ScopedValue.newInstance(); private ExecutionContext() {} } public sealed interface Space permits TempSpace, FunctionSpace { String id(); SpacePath rootPath(); SpacePath path(String relativePath); } public record TempSpace(String id) implements Space { @Override public SpacePath rootPath() { return SpacePath.root(this); } @Override public SpacePath path(String relativePath) { return SpacePath.of(this, relativePath); } } public record FunctionSpace(String functionId) implements Space { @Override public String id() { return functionId; } @Override public SpacePath rootPath() { return SpacePath.root(this); } @Override public SpacePath path(String relativePath) { return SpacePath.of(this, relativePath); } } public interface SpacePath { Space space(); String relativePath(); String fileName(); Optional<SpacePath> parent(); SpacePath resolve(String childRelativePath); static SpacePath root(Space space) { return of(space, ""); } static SpacePath of(Space space, String relativePath) { return SpacePathSupport.create(space, relativePath); } } public record SpaceEntry( SpacePath path, EntryType type, long size ) { public enum EntryType { FILE, DIRECTORY } } public interface FileSpaceManager extends AutoCloseable { /** * 自分専用の一時領域を新たに払い出す（複数回呼び出し可）。 */ TempSpace createTempSpace(); /** * 現在の実行コンテキスト（ScopedValue）に紐づく自分の機能ID領域を取得する。 */ FunctionSpace currentSpace(); /** * 指定した機能IDの領域ハンドルを取得する。 */ FunctionSpace space(String functionId); /** * ディレクトリ配下の一覧を取得する。 */ List<SpaceEntry> listFiles(SpacePath directory); /** * 領域内ファイルの読み込み（自機能ID領域 / 自一時領域のみ）。 */ InputStream newInputStream(SpacePath file); /** * 領域内ファイルの書き込み・作成（自機能ID領域 / 自一時領域のみ）。 */ OutputStream newOutputStream(SpacePath file, boolean overwrite); /** * ディレクトリ作成（自機能ID領域 / 自一時領域のみ）。 */ void createDirectories(SpacePath directory); /** * ファイルまたはディレクトリの削除（自機能ID領域 / 自一時領域のみ）。 */ void delete(SpacePath target); /** * 領域間コピー（自機能ID / 自@temp の暗黙許可 + 設定された許可ルールに基づく）。 */ void copy(SpacePath source, SpacePath target); /** * 領域間移動（自機能ID / 自@temp の暗黙許可 + 設定された許可ルールに基づく）。 */ void move(SpacePath source, SpacePath target); /** * このインスタンスで払い出した一時領域をすべて削除する。 */ @Override void close(); } ``` --- ## 4. 複数 `baseDir` とルーティング設定 ### 4.1 `baseDir` の構成 * **アプリ単独用 `baseDir`（MUST）**：一時領域や、外部連携を伴わない機能ID領域の基底ディレクトリ。 * **連携用 `baseDir`（任意・複数可）**：SFTPルートなど、ファイル転送方式・相手先ごとに分かれたディレクトリ。 ### 4.2 領域IDの割り当て（ルーティング） 設定により、領域IDごとに「どの `baseDir` の」「どのサブパス」を領域ルートとするかを定義する。 * **サブパス指定**：通常のサブディレクトリ（例：`functions/FUNC_INGEST`、`outbox`）を領域ルートとする。 * **`baseDir` 直下ID**：サブパスを空文字（`""`）等とすることで、**`baseDir` 自体を領域ルートとするID**を割り当て可能とする。 ```yaml file-spaces: base-dirs: app: /var/app/data sftp-partner-a: /var/sftp/partner-a sftp-partner-b: /var/ext/partner-b spaces: # 一時領域（払い出し生成・close()で削除） - id: "@temp" base-dir: app sub-path: "temp" ephemeral: true # アプリ単独の機能ID領域 - id: "FUNC_INGEST" base-dir: app sub-path: "functions/FUNC_INGEST" # SFTP連携（baseDir直下を割り当て） - id: "FUNC_SFTP_A_ROOT" base-dir: sftp-partner-a sub-path: "" # SFTP連携（サブディレクトリ指定） - id: "FUNC_SFTP_B_OUT" base-dir: sftp-partner-b sub-path: "outbox" # 領域間の copy / move 許可ルール（他機能IDとの連携定義） transfers: - from: "FUNC_INGEST" to: "FUNC_SFTP_A_ROOT" actions: [copy, move] - from: "FUNC_SFTP_A_ROOT" to: "FUNC_INGEST" actions: [copy, move] - from: "FUNC_INGEST" to: "FUNC_SFTP_B_OUT" actions: [copy] ``` --- ## 5. アクセス制御と許可ルール自動展開 ### 5.1 操作ごとの許可マトリクス | 操作 | 自機能ID領域 | 自処理の `TempSpace` | 他機能ID領域 | 他処理の `TempSpace` / 許可なし領域 | | :--- | :---: | :---: | :---: | :---: | | **`listFiles(SpacePath)`** | 可 | 可 | **条件付き可**（※1） | 不可 | | **直接CRUD**（読込・書込・ディレクトリ作成・削除） | 可 | 可 | **不可** | **不可** | | **`copy(src, dst)` / `move(src, dst)`** | 対象として可 | 対象として可 | **条件付き可**（※2） | 不可 | * **（※1）他機能ID領域の `listFiles`**： * 自機能ID領域または自処理の `TempSpace` との間で、`copy` または `move` の許可ルールが存在する他機能ID領域に限り許可する（取得対象の特定、配置後のサイズ確認のため）。 * **（※2）領域間 `copy` / `move` の条件**： * 現在の `ScopedValue` の機能ID（自機能ID領域）または自処理の `TempSpace` のいずれかが送信元または送信先に含まれていること（無関係な第3領域同士の操作は拒否）。 * `(sourceSpaceId, targetSpaceId, action)` が許可ルール集合に含まれていること。 ### 5.2 設定ロード時の自動ルール展開 判定ロジックの二重化を避けるため、設定読み込み時に以下の標準許可ルールを自動生成して単一の許可テーブルへマージする（明示設定がある場合はそちらを優先）。 1. `@temp` ↔ `@temp` の `copy` / `move`（自処理内で作成した複数の一時領域同士） 2. `@temp` ↔ 各機能ID領域 の `copy` / `move`（実行時は現在の `ScopedValue` と一致する自機能ID領域のみ有効） --- ## 6. トラバーサル・境界ガード仕様 すべてのファイル操作およびパス解決において、以下を徹底する。 1. **相対パスの正規化と `..` 拒否**： * `..` によって領域ルートを超えるパスは例外で拒否する。 * 領域内に収まる `.` / `..` や先頭スラッシュ（`/`）の扱い（正規化して許容するか一律拒否するか）は `SpacePathSupport` で一貫して制御する。 2. **実パスによる境界検証**： * 各領域ルートの実パス（`toRealPath()`）を基準とし、解決後の対象パスが必ず `rootRealPath` 配下（`startsWith`）であることを検証する。 * 新規作成ファイルなど未存在パスについては、**存在する最寄りの親ディレクトリまで `toRealPath()` で解決したうえで残余パスを結合して境界チェック**を行う。 3. **シンボリックリンク対策**： * シンボリックリンクを辿って領域外（親ディレクトリ、別 `baseDir`、OSシステム領域）へ抜ける操作を遮断する。 * `baseDir` 直下IDを割り当てた領域であっても、領域ルートディレクトリ自体（`baseDir` そのもの）の削除は禁止する。 --- ## 7. 概念検証（PoC）スコープと確認観点 ### 7.1 PoC で実装・検証する範囲 * `Space` / `SpacePath` / `SpaceEntry` / `FileSpaceManager` の基本実装 * `ScopedValue` を用いた Web（仮想スレッド含む）およびバッチ処理での機能ID伝播と複数 `TempSpace` の `close()` 一括削除 * 複数 `baseDir`（直下ID含む）と許可ルール自動展開による `copy` / `move` / `listFiles` の動作確認 * トラバーサル攻撃パターン（`../`、URLデコード後の `..`、先頭 `/`、領域外を指すシンボリックリンク、他機能ID領域への直接書き込み/削除、無関係な第3領域間転送）の遮断テスト ### 7.2 PoC を通じて確定させる設計判断 * **例外体系**：パス不正・権限違反・I/Oエラーをどの非チェック例外（例：`SpaceAccessDeniedException`, `InvalidSpacePathException`, `SpaceIoException`）に分類するか。 * **`..` と先頭 `/` のポリシー**：`a/../b` のような領域内 `..` を正規化して通すか、`..` を含んだ時点で即エラーとするか。 * **別ファイルシステム間の `move`**：異なるマウントポイントの `baseDir` 間で `move` する際の「コピー＋元削除」フォールバックと失敗時クリーンアップ方針。
- **Project Description Source**: project-description.json
- **Project Type**: Greenfield
- **Project Type Source**: workspace scan
- **Scope**: poc
- **Start Date**: 2026-12-04T17:21:53Z
- **Question Id**: 5e2dad18
- **State Version**: 8
- **Active Agent**: aidlc-product-agent
- **Worktree Path**:
- **Bolt Refs**:
- **Practices Affirmed Timestamp**:

## Scope Configuration
- **Stages to Execute**: 0.1 (workspace-scaffold), 0.2 (workspace-detection), 0.3 (state-init), 1.1 (intent-capture), 2.3 (requirements-analysis), 3.5 (code-generation), 3.6 (build-and-test)
- **Stages to Skip**: 1.2 (market-research), 1.3 (feasibility), 1.4 (scope-definition), 1.5 (team-formation), 1.6 (rough-mockups), 1.7 (approval-handoff), 2.2 (practices-discovery), 2.4 (user-stories), 2.5 (refined-mockups), 2.6 (domain-design), 2.7 (units-generation), 2.8 (contract-design), 2.9 (delivery-planning), 3.1 (functional-design), 3.2 (nfr-requirements), 3.3 (nfr-design), 3.4 (infrastructure-design), 3.7 (ci-pipeline), 4.1 (deployment-pipeline), 4.2 (environment-provisioning), 4.3 (deployment-execution), 4.4 (observability-setup), 4.5 (incident-response), 4.6 (performance-validation), 4.7 (feedback-optimization), 2.1 (reverse-engineering — greenfield)
- **Depth**: Minimal
- **Test Strategy**: Minimal
- **Review Override**: 
- **Guard Policy**: off (from scope poc)
- **Sensors**: on (from scope poc)
- **Learnings**: on (from scope poc)
- **Summary Confirmation**: on (from scope poc)
- **Plan Approval**: off (from scope poc)
- **Collaborators**: off (from scope poc)

## Workspace State
- **Project Root**: .
- **Languages**: Unknown
- **Frameworks**: Unknown
- **Build System**: Unknown

## Execution Plan Summary
- **Total Stages**: 7
- **Completed**: 4
- **In Progress**: requirements-analysis

## Runtime State
- **Revision Count**: 1

## Phase Progress
<!-- Status values: Pending, Active, Verified, Skipped -->

- **Initialization**: Verified
- **Ideation**: Verified
- **Inception**: Active
- **Construction**: Pending
- **Operation**: Skipped

## Stage Progress
<!-- Checkbox states: [ ] not started, [-] in progress, [?] awaiting approval (gate open), [R] revising (user rejected gate), [x] completed, [S] skipped via --stage/--phase jump -->

### INITIALIZATION PHASE
- [x] workspace-scaffold — EXECUTE
- [x] workspace-detection — EXECUTE
- [x] state-init — EXECUTE

### IDEATION PHASE
- [x] intent-capture — EXECUTE
- [ ] market-research — SKIP
- [ ] feasibility — SKIP
- [ ] scope-definition — SKIP
- [ ] team-formation — SKIP
- [ ] rough-mockups — SKIP
- [ ] approval-handoff — SKIP

### INCEPTION PHASE
- [ ] reverse-engineering — SKIP
- [ ] practices-discovery — SKIP
- [R] requirements-analysis — EXECUTE
- [ ] user-stories — SKIP
- [ ] refined-mockups — SKIP
- [ ] domain-design — SKIP
- [ ] units-generation — SKIP
- [ ] contract-design — SKIP
- [ ] delivery-planning — SKIP

### CONSTRUCTION PHASE
- [ ] functional-design — SKIP
- [ ] nfr-requirements — SKIP
- [ ] nfr-design — SKIP
- [ ] infrastructure-design — SKIP
- [ ] code-generation — EXECUTE
- [ ] build-and-test — EXECUTE
- [ ] ci-pipeline — SKIP

### OPERATION PHASE
- [ ] deployment-pipeline — SKIP
- [ ] environment-provisioning — SKIP
- [ ] deployment-execution — SKIP
- [ ] observability-setup — SKIP
- [ ] incident-response — SKIP
- [ ] performance-validation — SKIP
- [ ] feedback-optimization — SKIP

## Current Status
- **Lifecycle Phase**: INCEPTION
- **Current Stage**: requirements-analysis
- **Next Stage**: code-generation
- **Status**: Running
- **Last Updated**: 2026-12-04T17:42:14Z

## Session Resume Point
- **Last Completed Stage**: intent-capture
- **Next Action**: Execute Requirements Analysis
- **Pending Artifacts**: none
