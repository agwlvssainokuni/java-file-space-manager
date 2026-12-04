# AI-DLC Audit Log

## Workflow Start
**Timestamp**: 2026-12-04T17:21:53Z
**Event**: WORKFLOW_STARTED
**Scope**: poc
**Request**: /aidlc # 領域ベース・ファイル操作基盤 概念検証（PoC）仕様書\n\n## 1. 背景・目的\n\nWebアプリケーションおよびバッチアプリケーションの双方から利用できる、**ディレクトリトラバーサル耐性を持ったファイル操作基盤**をJava（Java 21+ / 25 想定）で概念検証（PoC）する。\n\n### 達成したい要件\n\n* **領域外アクセスの構造的排除**: アプリ層に生の実パス（`java.nio.file.Path`）を直接扱わせず、領域（`Space`）と正規化済み相対パスを組み合わせた `SpacePath` を通じて操作する。すべての操作で領域ルート配下への収まりを検証する。\n* **Web / Batch 共通化**: HTTPリクエストやバッチフレームワークに依存しないコアAPIとし、現在の機能IDは `ScopedValue` から解決する。\n* **一時領域と機能ID領域の分離**:\n  * 要求・処理単位で払い出せる**一時領域（`TempSpace`）**（複数作成可、`close()` 時に一括削除）。\n  * 機能IDに紐づき、同一機能IDの処理間で共用できる**機能ID領域（`FunctionSpace`）**。\n* **複数 `baseDir` と転送ポリシー**: アプリ単独用 `baseDir`（必須）に加え、SFTPルート等の転送方式ごとに分かれた複数 `baseDir` を扱え、領域間の `copy` / `move` を許可設定で制御する。\n\n---\n\n## 2. ドメインモデル・型設計\n\n### 2.1 領域（`Space`）\n\n操作対象となる論理的な領域を表す。\n\n* **`TempSpace`**:\n  * リクエストやバッチ処理ごとに払い出される一時領域。\n  * 1回の処理内で複数回作成可能（例：`createTempSpace()` を複数回呼び出し）。\n  * 当該 `FileSpaceManager` インスタンスの `close()` 時に配下ごと削除される。\n* **`FunctionSpace`**:\n  * 機能ID（`functionId`）に紐づく領域。\n  * 現在の `ScopedValue` の機能IDと一致する「自機能ID領域」と、それ以外の「他機能ID領域」がある。\n  * `close()` では削除しない。\n\n### 2.2 領域内パス（`SpacePath`）\n\n`Space` と、その領域内における正規化済み相対パスの組を表す値オブジェクト。\n\n* 保持情報：`space()`（所属する `Space`）、`relativePath()`（領域ルートを `""` とする正規化済み相対パス）。\n* 主なメソッド：\n  * `Space#rootPath()` / `Space#path(String relativePath)`：領域ルートを基準に `SpacePath` を生成。\n  * `SpacePath#resolve(String childRelativePath)`：子相対パスを結合して新しい `SpacePath` を返す。\n  * `SpacePath#parent()` / `SpacePath#fileName()`：親パス・末尾要素名を取得。\n\n### 2.3 一覧要素（`SpaceEntry`）\n\n`listFiles` の返却要素。転送対象ファイルの特定や、配置後のサイズ確認に用いる。\n\n* 保持情報：`path()`（`SpacePath`）、`type()`（`FILE` / `DIRECTORY`）、`size()`（バイト数。ディレクトリは `0` 等）。\n\n---\n\n## 3. Java コアインターフェース定義\n\n```java\npackage com.example.filespace;\n\nimport java.io.InputStream;\nimport java.io.OutputStream;\nimport java.util.List;\nimport java.util.Optional;\n\npublic final class ExecutionContext {\n    public static final ScopedValue<String> FUNCTION_ID = ScopedValue.newInstance();\n    private ExecutionContext() {}\n}\n\npublic sealed interface Space permits TempSpace, FunctionSpace {\n    String id();\n    SpacePath rootPath();\n    SpacePath path(String relativePath);\n}\n\npublic record TempSpace(String id) implements Space {\n    @Override\n    public SpacePath rootPath() {\n        return SpacePath.root(this);\n    }\n\n    @Override\n    public SpacePath path(String relativePath) {\n        return SpacePath.of(this, relativePath);\n    }\n}\n\npublic record FunctionSpace(String functionId) implements Space {\n    @Override\n    public String id() {\n        return functionId;\n    }\n\n    @Override\n    public SpacePath rootPath() {\n        return SpacePath.root(this);\n    }\n\n    @Override\n    public SpacePath path(String relativePath) {\n        return SpacePath.of(this, relativePath);\n    }\n}\n\npublic interface SpacePath {\n    Space space();\n    String relativePath();\n    String fileName();\n    Optional<SpacePath> parent();\n    SpacePath resolve(String childRelativePath);\n\n    static SpacePath root(Space space) {\n        return of(space, "");\n    }\n\n    static SpacePath of(Space space, String relativePath) {\n        return SpacePathSupport.create(space, relativePath);\n    }\n}\n\npublic record SpaceEntry(\n        SpacePath path,\n        EntryType type,\n        long size\n) {\n    public enum EntryType {\n        FILE,\n        DIRECTORY\n    }\n}\n\npublic interface FileSpaceManager extends AutoCloseable {\n\n    /**\n     * 自分専用の一時領域を新たに払い出す（複数回呼び出し可）。\n     */\n    TempSpace createTempSpace();\n\n    /**\n     * 現在の実行コンテキスト（ScopedValue）に紐づく自分の機能ID領域を取得する。\n     */\n    FunctionSpace currentSpace();\n\n    /**\n     * 指定した機能IDの領域ハンドルを取得する。\n     */\n    FunctionSpace space(String functionId);\n\n    /**\n     * ディレクトリ配下の一覧を取得する。\n     */\n    List<SpaceEntry> listFiles(SpacePath directory);\n\n    /**\n     * 領域内ファイルの読み込み（自機能ID領域 / 自一時領域のみ）。\n     */\n    InputStream newInputStream(SpacePath file);\n\n    /**\n     * 領域内ファイルの書き込み・作成（自機能ID領域 / 自一時領域のみ）。\n     */\n    OutputStream newOutputStream(SpacePath file, boolean overwrite);\n\n    /**\n     * ディレクトリ作成（自機能ID領域 / 自一時領域のみ）。\n     */\n    void createDirectories(SpacePath directory);\n\n    /**\n     * ファイルまたはディレクトリの削除（自機能ID領域 / 自一時領域のみ）。\n     */\n    void delete(SpacePath target);\n\n    /**\n     * 領域間コピー（自機能ID / 自@temp の暗黙許可 + 設定された許可ルールに基づく）。\n     */\n    void copy(SpacePath source, SpacePath target);\n\n    /**\n     * 領域間移動（自機能ID / 自@temp の暗黙許可 + 設定された許可ルールに基づく）。\n     */\n    void move(SpacePath source, SpacePath target);\n\n    /**\n     * このインスタンスで払い出した一時領域をすべて削除する。\n     */\n    @Override\n    void close();\n}\n```\n\n---\n\n## 4. 複数 `baseDir` とルーティング設定\n\n### 4.1 `baseDir` の構成\n\n* **アプリ単独用 `baseDir`（MUST）**：一時領域や、外部連携を伴わない機能ID領域の基底ディレクトリ。\n* **連携用 `baseDir`（任意・複数可）**：SFTPルートなど、ファイル転送方式・相手先ごとに分かれたディレクトリ。\n\n### 4.2 領域IDの割り当て（ルーティング）\n\n設定により、領域IDごとに「どの `baseDir` の」「どのサブパス」を領域ルートとするかを定義する。\n\n* **サブパス指定**：通常のサブディレクトリ（例：`functions/FUNC_INGEST`、`outbox`）を領域ルートとする。\n* **`baseDir` 直下ID**：サブパスを空文字（`""`）等とすることで、**`baseDir` 自体を領域ルートとするID**を割り当て可能とする。\n\n```yaml\nfile-spaces:\n  base-dirs:\n    app: /var/app/data\n    sftp-partner-a: /var/sftp/partner-a\n    sftp-partner-b: /var/ext/partner-b\n\n  spaces:\n    # 一時領域（払い出し生成・close()で削除）\n    - id: "@temp"\n      base-dir: app\n      sub-path: "temp"\n      ephemeral: true\n\n    # アプリ単独の機能ID領域\n    - id: "FUNC_INGEST"\n      base-dir: app\n      sub-path: "functions/FUNC_INGEST"\n\n    # SFTP連携（baseDir直下を割り当て）\n    - id: "FUNC_SFTP_A_ROOT"\n      base-dir: sftp-partner-a\n      sub-path: ""\n\n    # SFTP連携（サブディレクトリ指定）\n    - id: "FUNC_SFTP_B_OUT"\n      base-dir: sftp-partner-b\n      sub-path: "outbox"\n\n  # 領域間の copy / move 許可ルール（他機能IDとの連携定義）\n  transfers:\n    - from: "FUNC_INGEST"\n      to: "FUNC_SFTP_A_ROOT"\n      actions: [copy, move]\n    - from: "FUNC_SFTP_A_ROOT"\n      to: "FUNC_INGEST"\n      actions: [copy, move]\n    - from: "FUNC_INGEST"\n      to: "FUNC_SFTP_B_OUT"\n      actions: [copy]\n```\n\n---\n\n## 5. アクセス制御と許可ルール自動展開\n\n### 5.1 操作ごとの許可マトリクス\n\n| 操作 | 自機能ID領域 | 自処理の `TempSpace` | 他機能ID領域 | 他処理の `TempSpace` / 許可なし領域 |\n| :--- | :---: | :---: | :---: | :---: |\n| **`listFiles(SpacePath)`** | 可 | 可 | **条件付き可**（※1） | 不可 |\n| **直接CRUD**（読込・書込・ディレクトリ作成・削除） | 可 | 可 | **不可** | **不可** |\n| **`copy(src, dst)` / `move(src, dst)`** | 対象として可 | 対象として可 | **条件付き可**（※2） | 不可 |\n\n* **（※1）他機能ID領域の `listFiles`**：\n  * 自機能ID領域または自処理の `TempSpace` との間で、`copy` または `move` の許可ルールが存在する他機能ID領域に限り許可する（取得対象の特定、配置後のサイズ確認のため）。\n* **（※2）領域間 `copy` / `move` の条件**：\n  * 現在の `ScopedValue` の機能ID（自機能ID領域）または自処理の `TempSpace` のいずれかが送信元または送信先に含まれていること（無関係な第3領域同士の操作は拒否）。\n  * `(sourceSpaceId, targetSpaceId, action)` が許可ルール集合に含まれていること。\n\n### 5.2 設定ロード時の自動ルール展開\n\n判定ロジックの二重化を避けるため、設定読み込み時に以下の標準許可ルールを自動生成して単一の許可テーブルへマージする（明示設定がある場合はそちらを優先）。\n\n1. `@temp` ↔ `@temp` の `copy` / `move`（自処理内で作成した複数の一時領域同士）\n2. `@temp` ↔ 各機能ID領域 の `copy` / `move`（実行時は現在の `ScopedValue` と一致する自機能ID領域のみ有効）\n\n---\n\n## 6. トラバーサル・境界ガード仕様\n\nすべてのファイル操作およびパス解決において、以下を徹底する。\n\n1. **相対パスの正規化と `..` 拒否**：\n   * `..` によって領域ルートを超えるパスは例外で拒否する。\n   * 領域内に収まる `.` / `..` や先頭スラッシュ（`/`）の扱い（正規化して許容するか一律拒否するか）は `SpacePathSupport` で一貫して制御する。\n2. **実パスによる境界検証**：\n   * 各領域ルートの実パス（`toRealPath()`）を基準とし、解決後の対象パスが必ず `rootRealPath` 配下（`startsWith`）であることを検証する。\n   * 新規作成ファイルなど未存在パスについては、**存在する最寄りの親ディレクトリまで `toRealPath()` で解決したうえで残余パスを結合して境界チェック**を行う。\n3. **シンボリックリンク対策**：\n   * シンボリックリンクを辿って領域外（親ディレクトリ、別 `baseDir`、OSシステム領域）へ抜ける操作を遮断する。\n   * `baseDir` 直下IDを割り当てた領域であっても、領域ルートディレクトリ自体（`baseDir` そのもの）の削除は禁止する。\n\n---\n\n## 7. 概念検証（PoC）スコープと確認観点\n\n### 7.1 PoC で実装・検証する範囲\n\n* `Space` / `SpacePath` / `SpaceEntry` / `FileSpaceManager` の基本実装\n* `ScopedValue` を用いた Web（仮想スレッド含む）およびバッチ処理での機能ID伝播と複数 `TempSpace` の `close()` 一括削除\n* 複数 `baseDir`（直下ID含む）と許可ルール自動展開による `copy` / `move` / `listFiles` の動作確認\n* トラバーサル攻撃パターン（`../`、URLデコード後の `..`、先頭 `/`、領域外を指すシンボリックリンク、他機能ID領域への直接書き込み/削除、無関係な第3領域間転送）の遮断テスト\n\n### 7.2 PoC を通じて確定させる設計判断\n\n* **例外体系**：パス不正・権限違反・I/Oエラーをどの非チェック例外（例：`SpaceAccessDeniedException`, `InvalidSpacePathException`, `SpaceIoException`）に分類するか。\n* **`..` と先頭 `/` のポリシー**：`a/../b` のような領域内 `..` を正規化して通すか、`..` を含んだ時点で即エラーとするか。\n* **別ファイルシステム間の `move`**：異なるマウントポイントの `baseDir` 間で `move` する際の「コピー＋元削除」フォールバックと失敗時クリーンアップ方針。
**Source Baseline**: sha256:3c20dcc487c4a9a97d6a3e4a4a04e5a3726050e9f131eacba4cc81312613f736

---

## Phase Start
**Timestamp**: 2026-12-04T17:21:53Z
**Event**: PHASE_STARTED
**Phase**: initialization
**Stage count**: 3
**Scope**: poc

---

## Phase Skip
**Timestamp**: 2026-12-04T17:21:53Z
**Event**: PHASE_SKIPPED
**Phase**: operation
**Scope**: poc
**Reason**: scope poc excludes operation

---

## Stage Start
**Timestamp**: 2026-12-04T17:21:53Z
**Event**: STAGE_STARTED
**Stage**: workspace-scaffold
**Agent**: orchestrator

---

## Workspace Scaffolded
**Timestamp**: 2026-12-04T17:21:53Z
**Event**: WORKSPACE_SCAFFOLDED
**Request**: /aidlc # 領域ベース・ファイル操作基盤 概念検証（PoC）仕様書\n\n## 1. 背景・目的\n\nWebアプリケーションおよびバッチアプリケーションの双方から利用できる、**ディレクトリトラバーサル耐性を持ったファイル操作基盤**をJava（Java 21+ / 25 想定）で概念検証（PoC）する。\n\n### 達成したい要件\n\n* **領域外アクセスの構造的排除**: アプリ層に生の実パス（`java.nio.file.Path`）を直接扱わせず、領域（`Space`）と正規化済み相対パスを組み合わせた `SpacePath` を通じて操作する。すべての操作で領域ルート配下への収まりを検証する。\n* **Web / Batch 共通化**: HTTPリクエストやバッチフレームワークに依存しないコアAPIとし、現在の機能IDは `ScopedValue` から解決する。\n* **一時領域と機能ID領域の分離**:\n  * 要求・処理単位で払い出せる**一時領域（`TempSpace`）**（複数作成可、`close()` 時に一括削除）。\n  * 機能IDに紐づき、同一機能IDの処理間で共用できる**機能ID領域（`FunctionSpace`）**。\n* **複数 `baseDir` と転送ポリシー**: アプリ単独用 `baseDir`（必須）に加え、SFTPルート等の転送方式ごとに分かれた複数 `baseDir` を扱え、領域間の `copy` / `move` を許可設定で制御する。\n\n---\n\n## 2. ドメインモデル・型設計\n\n### 2.1 領域（`Space`）\n\n操作対象となる論理的な領域を表す。\n\n* **`TempSpace`**:\n  * リクエストやバッチ処理ごとに払い出される一時領域。\n  * 1回の処理内で複数回作成可能（例：`createTempSpace()` を複数回呼び出し）。\n  * 当該 `FileSpaceManager` インスタンスの `close()` 時に配下ごと削除される。\n* **`FunctionSpace`**:\n  * 機能ID（`functionId`）に紐づく領域。\n  * 現在の `ScopedValue` の機能IDと一致する「自機能ID領域」と、それ以外の「他機能ID領域」がある。\n  * `close()` では削除しない。\n\n### 2.2 領域内パス（`SpacePath`）\n\n`Space` と、その領域内における正規化済み相対パスの組を表す値オブジェクト。\n\n* 保持情報：`space()`（所属する `Space`）、`relativePath()`（領域ルートを `""` とする正規化済み相対パス）。\n* 主なメソッド：\n  * `Space#rootPath()` / `Space#path(String relativePath)`：領域ルートを基準に `SpacePath` を生成。\n  * `SpacePath#resolve(String childRelativePath)`：子相対パスを結合して新しい `SpacePath` を返す。\n  * `SpacePath#parent()` / `SpacePath#fileName()`：親パス・末尾要素名を取得。\n\n### 2.3 一覧要素（`SpaceEntry`）\n\n`listFiles` の返却要素。転送対象ファイルの特定や、配置後のサイズ確認に用いる。\n\n* 保持情報：`path()`（`SpacePath`）、`type()`（`FILE` / `DIRECTORY`）、`size()`（バイト数。ディレクトリは `0` 等）。\n\n---\n\n## 3. Java コアインターフェース定義\n\n```java\npackage com.example.filespace;\n\nimport java.io.InputStream;\nimport java.io.OutputStream;\nimport java.util.List;\nimport java.util.Optional;\n\npublic final class ExecutionContext {\n    public static final ScopedValue<String> FUNCTION_ID = ScopedValue.newInstance();\n    private ExecutionContext() {}\n}\n\npublic sealed interface Space permits TempSpace, FunctionSpace {\n    String id();\n    SpacePath rootPath();\n    SpacePath path(String relativePath);\n}\n\npublic record TempSpace(String id) implements Space {\n    @Override\n    public SpacePath rootPath() {\n        return SpacePath.root(this);\n    }\n\n    @Override\n    public SpacePath path(String relativePath) {\n        return SpacePath.of(this, relativePath);\n    }\n}\n\npublic record FunctionSpace(String functionId) implements Space {\n    @Override\n    public String id() {\n        return functionId;\n    }\n\n    @Override\n    public SpacePath rootPath() {\n        return SpacePath.root(this);\n    }\n\n    @Override\n    public SpacePath path(String relativePath) {\n        return SpacePath.of(this, relativePath);\n    }\n}\n\npublic interface SpacePath {\n    Space space();\n    String relativePath();\n    String fileName();\n    Optional<SpacePath> parent();\n    SpacePath resolve(String childRelativePath);\n\n    static SpacePath root(Space space) {\n        return of(space, "");\n    }\n\n    static SpacePath of(Space space, String relativePath) {\n        return SpacePathSupport.create(space, relativePath);\n    }\n}\n\npublic record SpaceEntry(\n        SpacePath path,\n        EntryType type,\n        long size\n) {\n    public enum EntryType {\n        FILE,\n        DIRECTORY\n    }\n}\n\npublic interface FileSpaceManager extends AutoCloseable {\n\n    /**\n     * 自分専用の一時領域を新たに払い出す（複数回呼び出し可）。\n     */\n    TempSpace createTempSpace();\n\n    /**\n     * 現在の実行コンテキスト（ScopedValue）に紐づく自分の機能ID領域を取得する。\n     */\n    FunctionSpace currentSpace();\n\n    /**\n     * 指定した機能IDの領域ハンドルを取得する。\n     */\n    FunctionSpace space(String functionId);\n\n    /**\n     * ディレクトリ配下の一覧を取得する。\n     */\n    List<SpaceEntry> listFiles(SpacePath directory);\n\n    /**\n     * 領域内ファイルの読み込み（自機能ID領域 / 自一時領域のみ）。\n     */\n    InputStream newInputStream(SpacePath file);\n\n    /**\n     * 領域内ファイルの書き込み・作成（自機能ID領域 / 自一時領域のみ）。\n     */\n    OutputStream newOutputStream(SpacePath file, boolean overwrite);\n\n    /**\n     * ディレクトリ作成（自機能ID領域 / 自一時領域のみ）。\n     */\n    void createDirectories(SpacePath directory);\n\n    /**\n     * ファイルまたはディレクトリの削除（自機能ID領域 / 自一時領域のみ）。\n     */\n    void delete(SpacePath target);\n\n    /**\n     * 領域間コピー（自機能ID / 自@temp の暗黙許可 + 設定された許可ルールに基づく）。\n     */\n    void copy(SpacePath source, SpacePath target);\n\n    /**\n     * 領域間移動（自機能ID / 自@temp の暗黙許可 + 設定された許可ルールに基づく）。\n     */\n    void move(SpacePath source, SpacePath target);\n\n    /**\n     * このインスタンスで払い出した一時領域をすべて削除する。\n     */\n    @Override\n    void close();\n}\n```\n\n---\n\n## 4. 複数 `baseDir` とルーティング設定\n\n### 4.1 `baseDir` の構成\n\n* **アプリ単独用 `baseDir`（MUST）**：一時領域や、外部連携を伴わない機能ID領域の基底ディレクトリ。\n* **連携用 `baseDir`（任意・複数可）**：SFTPルートなど、ファイル転送方式・相手先ごとに分かれたディレクトリ。\n\n### 4.2 領域IDの割り当て（ルーティング）\n\n設定により、領域IDごとに「どの `baseDir` の」「どのサブパス」を領域ルートとするかを定義する。\n\n* **サブパス指定**：通常のサブディレクトリ（例：`functions/FUNC_INGEST`、`outbox`）を領域ルートとする。\n* **`baseDir` 直下ID**：サブパスを空文字（`""`）等とすることで、**`baseDir` 自体を領域ルートとするID**を割り当て可能とする。\n\n```yaml\nfile-spaces:\n  base-dirs:\n    app: /var/app/data\n    sftp-partner-a: /var/sftp/partner-a\n    sftp-partner-b: /var/ext/partner-b\n\n  spaces:\n    # 一時領域（払い出し生成・close()で削除）\n    - id: "@temp"\n      base-dir: app\n      sub-path: "temp"\n      ephemeral: true\n\n    # アプリ単独の機能ID領域\n    - id: "FUNC_INGEST"\n      base-dir: app\n      sub-path: "functions/FUNC_INGEST"\n\n    # SFTP連携（baseDir直下を割り当て）\n    - id: "FUNC_SFTP_A_ROOT"\n      base-dir: sftp-partner-a\n      sub-path: ""\n\n    # SFTP連携（サブディレクトリ指定）\n    - id: "FUNC_SFTP_B_OUT"\n      base-dir: sftp-partner-b\n      sub-path: "outbox"\n\n  # 領域間の copy / move 許可ルール（他機能IDとの連携定義）\n  transfers:\n    - from: "FUNC_INGEST"\n      to: "FUNC_SFTP_A_ROOT"\n      actions: [copy, move]\n    - from: "FUNC_SFTP_A_ROOT"\n      to: "FUNC_INGEST"\n      actions: [copy, move]\n    - from: "FUNC_INGEST"\n      to: "FUNC_SFTP_B_OUT"\n      actions: [copy]\n```\n\n---\n\n## 5. アクセス制御と許可ルール自動展開\n\n### 5.1 操作ごとの許可マトリクス\n\n| 操作 | 自機能ID領域 | 自処理の `TempSpace` | 他機能ID領域 | 他処理の `TempSpace` / 許可なし領域 |\n| :--- | :---: | :---: | :---: | :---: |\n| **`listFiles(SpacePath)`** | 可 | 可 | **条件付き可**（※1） | 不可 |\n| **直接CRUD**（読込・書込・ディレクトリ作成・削除） | 可 | 可 | **不可** | **不可** |\n| **`copy(src, dst)` / `move(src, dst)`** | 対象として可 | 対象として可 | **条件付き可**（※2） | 不可 |\n\n* **（※1）他機能ID領域の `listFiles`**：\n  * 自機能ID領域または自処理の `TempSpace` との間で、`copy` または `move` の許可ルールが存在する他機能ID領域に限り許可する（取得対象の特定、配置後のサイズ確認のため）。\n* **（※2）領域間 `copy` / `move` の条件**：\n  * 現在の `ScopedValue` の機能ID（自機能ID領域）または自処理の `TempSpace` のいずれかが送信元または送信先に含まれていること（無関係な第3領域同士の操作は拒否）。\n  * `(sourceSpaceId, targetSpaceId, action)` が許可ルール集合に含まれていること。\n\n### 5.2 設定ロード時の自動ルール展開\n\n判定ロジックの二重化を避けるため、設定読み込み時に以下の標準許可ルールを自動生成して単一の許可テーブルへマージする（明示設定がある場合はそちらを優先）。\n\n1. `@temp` ↔ `@temp` の `copy` / `move`（自処理内で作成した複数の一時領域同士）\n2. `@temp` ↔ 各機能ID領域 の `copy` / `move`（実行時は現在の `ScopedValue` と一致する自機能ID領域のみ有効）\n\n---\n\n## 6. トラバーサル・境界ガード仕様\n\nすべてのファイル操作およびパス解決において、以下を徹底する。\n\n1. **相対パスの正規化と `..` 拒否**：\n   * `..` によって領域ルートを超えるパスは例外で拒否する。\n   * 領域内に収まる `.` / `..` や先頭スラッシュ（`/`）の扱い（正規化して許容するか一律拒否するか）は `SpacePathSupport` で一貫して制御する。\n2. **実パスによる境界検証**：\n   * 各領域ルートの実パス（`toRealPath()`）を基準とし、解決後の対象パスが必ず `rootRealPath` 配下（`startsWith`）であることを検証する。\n   * 新規作成ファイルなど未存在パスについては、**存在する最寄りの親ディレクトリまで `toRealPath()` で解決したうえで残余パスを結合して境界チェック**を行う。\n3. **シンボリックリンク対策**：\n   * シンボリックリンクを辿って領域外（親ディレクトリ、別 `baseDir`、OSシステム領域）へ抜ける操作を遮断する。\n   * `baseDir` 直下IDを割り当てた領域であっても、領域ルートディレクトリ自体（`baseDir` そのもの）の削除は禁止する。\n\n---\n\n## 7. 概念検証（PoC）スコープと確認観点\n\n### 7.1 PoC で実装・検証する範囲\n\n* `Space` / `SpacePath` / `SpaceEntry` / `FileSpaceManager` の基本実装\n* `ScopedValue` を用いた Web（仮想スレッド含む）およびバッチ処理での機能ID伝播と複数 `TempSpace` の `close()` 一括削除\n* 複数 `baseDir`（直下ID含む）と許可ルール自動展開による `copy` / `move` / `listFiles` の動作確認\n* トラバーサル攻撃パターン（`../`、URLデコード後の `..`、先頭 `/`、領域外を指すシンボリックリンク、他機能ID領域への直接書き込み/削除、無関係な第3領域間転送）の遮断テスト\n\n### 7.2 PoC を通じて確定させる設計判断\n\n* **例外体系**：パス不正・権限違反・I/Oエラーをどの非チェック例外（例：`SpaceAccessDeniedException`, `InvalidSpacePathException`, `SpaceIoException`）に分類するか。\n* **`..` と先頭 `/` のポリシー**：`a/../b` のような領域内 `..` を正規化して通すか、`..` を含んだ時点で即エラーとするか。\n* **別ファイルシステム間の `move`**：異なるマウントポイントの `baseDir` 間で `move` する際の「コピー＋元削除」フォールバックと失敗時クリーンアップ方針。
**Details**: 4 in-scope phase dirs + verification/ + space-level knowledge/ ensured (shell shipped by SEED)

---

## Stage Completion
**Timestamp**: 2026-12-04T17:21:53Z
**Event**: STAGE_COMPLETED
**Stage**: workspace-scaffold
**Details**: 4 in-scope phase dirs + verification/ + space-level knowledge/ ensured

---

## Stage Start
**Timestamp**: 2026-12-04T17:21:53Z
**Event**: STAGE_STARTED
**Stage**: workspace-detection
**Agent**: orchestrator

---

## Workspace Scanned
**Timestamp**: 2026-12-04T17:21:53Z
**Event**: WORKSPACE_SCANNED
**Project Type**: Greenfield
**Languages**: Unknown
**Frameworks**: Unknown
**Build System**: Unknown
**Details**: Deterministic rule-based scan

---

## Stage Completion
**Timestamp**: 2026-12-04T17:21:53Z
**Event**: STAGE_COMPLETED
**Stage**: workspace-detection
**Details**: Classified Greenfield; languages=Unknown; frameworks=Unknown

---

## Stage Start
**Timestamp**: 2026-12-04T17:21:53Z
**Event**: STAGE_STARTED
**Stage**: state-init
**Agent**: orchestrator

---

## Workspace Initialised
**Timestamp**: 2026-12-04T17:21:53Z
**Event**: WORKSPACE_INITIALISED
**Request**: /aidlc # 領域ベース・ファイル操作基盤 概念検証（PoC）仕様書\n\n## 1. 背景・目的\n\nWebアプリケーションおよびバッチアプリケーションの双方から利用できる、**ディレクトリトラバーサル耐性を持ったファイル操作基盤**をJava（Java 21+ / 25 想定）で概念検証（PoC）する。\n\n### 達成したい要件\n\n* **領域外アクセスの構造的排除**: アプリ層に生の実パス（`java.nio.file.Path`）を直接扱わせず、領域（`Space`）と正規化済み相対パスを組み合わせた `SpacePath` を通じて操作する。すべての操作で領域ルート配下への収まりを検証する。\n* **Web / Batch 共通化**: HTTPリクエストやバッチフレームワークに依存しないコアAPIとし、現在の機能IDは `ScopedValue` から解決する。\n* **一時領域と機能ID領域の分離**:\n  * 要求・処理単位で払い出せる**一時領域（`TempSpace`）**（複数作成可、`close()` 時に一括削除）。\n  * 機能IDに紐づき、同一機能IDの処理間で共用できる**機能ID領域（`FunctionSpace`）**。\n* **複数 `baseDir` と転送ポリシー**: アプリ単独用 `baseDir`（必須）に加え、SFTPルート等の転送方式ごとに分かれた複数 `baseDir` を扱え、領域間の `copy` / `move` を許可設定で制御する。\n\n---\n\n## 2. ドメインモデル・型設計\n\n### 2.1 領域（`Space`）\n\n操作対象となる論理的な領域を表す。\n\n* **`TempSpace`**:\n  * リクエストやバッチ処理ごとに払い出される一時領域。\n  * 1回の処理内で複数回作成可能（例：`createTempSpace()` を複数回呼び出し）。\n  * 当該 `FileSpaceManager` インスタンスの `close()` 時に配下ごと削除される。\n* **`FunctionSpace`**:\n  * 機能ID（`functionId`）に紐づく領域。\n  * 現在の `ScopedValue` の機能IDと一致する「自機能ID領域」と、それ以外の「他機能ID領域」がある。\n  * `close()` では削除しない。\n\n### 2.2 領域内パス（`SpacePath`）\n\n`Space` と、その領域内における正規化済み相対パスの組を表す値オブジェクト。\n\n* 保持情報：`space()`（所属する `Space`）、`relativePath()`（領域ルートを `""` とする正規化済み相対パス）。\n* 主なメソッド：\n  * `Space#rootPath()` / `Space#path(String relativePath)`：領域ルートを基準に `SpacePath` を生成。\n  * `SpacePath#resolve(String childRelativePath)`：子相対パスを結合して新しい `SpacePath` を返す。\n  * `SpacePath#parent()` / `SpacePath#fileName()`：親パス・末尾要素名を取得。\n\n### 2.3 一覧要素（`SpaceEntry`）\n\n`listFiles` の返却要素。転送対象ファイルの特定や、配置後のサイズ確認に用いる。\n\n* 保持情報：`path()`（`SpacePath`）、`type()`（`FILE` / `DIRECTORY`）、`size()`（バイト数。ディレクトリは `0` 等）。\n\n---\n\n## 3. Java コアインターフェース定義\n\n```java\npackage com.example.filespace;\n\nimport java.io.InputStream;\nimport java.io.OutputStream;\nimport java.util.List;\nimport java.util.Optional;\n\npublic final class ExecutionContext {\n    public static final ScopedValue<String> FUNCTION_ID = ScopedValue.newInstance();\n    private ExecutionContext() {}\n}\n\npublic sealed interface Space permits TempSpace, FunctionSpace {\n    String id();\n    SpacePath rootPath();\n    SpacePath path(String relativePath);\n}\n\npublic record TempSpace(String id) implements Space {\n    @Override\n    public SpacePath rootPath() {\n        return SpacePath.root(this);\n    }\n\n    @Override\n    public SpacePath path(String relativePath) {\n        return SpacePath.of(this, relativePath);\n    }\n}\n\npublic record FunctionSpace(String functionId) implements Space {\n    @Override\n    public String id() {\n        return functionId;\n    }\n\n    @Override\n    public SpacePath rootPath() {\n        return SpacePath.root(this);\n    }\n\n    @Override\n    public SpacePath path(String relativePath) {\n        return SpacePath.of(this, relativePath);\n    }\n}\n\npublic interface SpacePath {\n    Space space();\n    String relativePath();\n    String fileName();\n    Optional<SpacePath> parent();\n    SpacePath resolve(String childRelativePath);\n\n    static SpacePath root(Space space) {\n        return of(space, "");\n    }\n\n    static SpacePath of(Space space, String relativePath) {\n        return SpacePathSupport.create(space, relativePath);\n    }\n}\n\npublic record SpaceEntry(\n        SpacePath path,\n        EntryType type,\n        long size\n) {\n    public enum EntryType {\n        FILE,\n        DIRECTORY\n    }\n}\n\npublic interface FileSpaceManager extends AutoCloseable {\n\n    /**\n     * 自分専用の一時領域を新たに払い出す（複数回呼び出し可）。\n     */\n    TempSpace createTempSpace();\n\n    /**\n     * 現在の実行コンテキスト（ScopedValue）に紐づく自分の機能ID領域を取得する。\n     */\n    FunctionSpace currentSpace();\n\n    /**\n     * 指定した機能IDの領域ハンドルを取得する。\n     */\n    FunctionSpace space(String functionId);\n\n    /**\n     * ディレクトリ配下の一覧を取得する。\n     */\n    List<SpaceEntry> listFiles(SpacePath directory);\n\n    /**\n     * 領域内ファイルの読み込み（自機能ID領域 / 自一時領域のみ）。\n     */\n    InputStream newInputStream(SpacePath file);\n\n    /**\n     * 領域内ファイルの書き込み・作成（自機能ID領域 / 自一時領域のみ）。\n     */\n    OutputStream newOutputStream(SpacePath file, boolean overwrite);\n\n    /**\n     * ディレクトリ作成（自機能ID領域 / 自一時領域のみ）。\n     */\n    void createDirectories(SpacePath directory);\n\n    /**\n     * ファイルまたはディレクトリの削除（自機能ID領域 / 自一時領域のみ）。\n     */\n    void delete(SpacePath target);\n\n    /**\n     * 領域間コピー（自機能ID / 自@temp の暗黙許可 + 設定された許可ルールに基づく）。\n     */\n    void copy(SpacePath source, SpacePath target);\n\n    /**\n     * 領域間移動（自機能ID / 自@temp の暗黙許可 + 設定された許可ルールに基づく）。\n     */\n    void move(SpacePath source, SpacePath target);\n\n    /**\n     * このインスタンスで払い出した一時領域をすべて削除する。\n     */\n    @Override\n    void close();\n}\n```\n\n---\n\n## 4. 複数 `baseDir` とルーティング設定\n\n### 4.1 `baseDir` の構成\n\n* **アプリ単独用 `baseDir`（MUST）**：一時領域や、外部連携を伴わない機能ID領域の基底ディレクトリ。\n* **連携用 `baseDir`（任意・複数可）**：SFTPルートなど、ファイル転送方式・相手先ごとに分かれたディレクトリ。\n\n### 4.2 領域IDの割り当て（ルーティング）\n\n設定により、領域IDごとに「どの `baseDir` の」「どのサブパス」を領域ルートとするかを定義する。\n\n* **サブパス指定**：通常のサブディレクトリ（例：`functions/FUNC_INGEST`、`outbox`）を領域ルートとする。\n* **`baseDir` 直下ID**：サブパスを空文字（`""`）等とすることで、**`baseDir` 自体を領域ルートとするID**を割り当て可能とする。\n\n```yaml\nfile-spaces:\n  base-dirs:\n    app: /var/app/data\n    sftp-partner-a: /var/sftp/partner-a\n    sftp-partner-b: /var/ext/partner-b\n\n  spaces:\n    # 一時領域（払い出し生成・close()で削除）\n    - id: "@temp"\n      base-dir: app\n      sub-path: "temp"\n      ephemeral: true\n\n    # アプリ単独の機能ID領域\n    - id: "FUNC_INGEST"\n      base-dir: app\n      sub-path: "functions/FUNC_INGEST"\n\n    # SFTP連携（baseDir直下を割り当て）\n    - id: "FUNC_SFTP_A_ROOT"\n      base-dir: sftp-partner-a\n      sub-path: ""\n\n    # SFTP連携（サブディレクトリ指定）\n    - id: "FUNC_SFTP_B_OUT"\n      base-dir: sftp-partner-b\n      sub-path: "outbox"\n\n  # 領域間の copy / move 許可ルール（他機能IDとの連携定義）\n  transfers:\n    - from: "FUNC_INGEST"\n      to: "FUNC_SFTP_A_ROOT"\n      actions: [copy, move]\n    - from: "FUNC_SFTP_A_ROOT"\n      to: "FUNC_INGEST"\n      actions: [copy, move]\n    - from: "FUNC_INGEST"\n      to: "FUNC_SFTP_B_OUT"\n      actions: [copy]\n```\n\n---\n\n## 5. アクセス制御と許可ルール自動展開\n\n### 5.1 操作ごとの許可マトリクス\n\n| 操作 | 自機能ID領域 | 自処理の `TempSpace` | 他機能ID領域 | 他処理の `TempSpace` / 許可なし領域 |\n| :--- | :---: | :---: | :---: | :---: |\n| **`listFiles(SpacePath)`** | 可 | 可 | **条件付き可**（※1） | 不可 |\n| **直接CRUD**（読込・書込・ディレクトリ作成・削除） | 可 | 可 | **不可** | **不可** |\n| **`copy(src, dst)` / `move(src, dst)`** | 対象として可 | 対象として可 | **条件付き可**（※2） | 不可 |\n\n* **（※1）他機能ID領域の `listFiles`**：\n  * 自機能ID領域または自処理の `TempSpace` との間で、`copy` または `move` の許可ルールが存在する他機能ID領域に限り許可する（取得対象の特定、配置後のサイズ確認のため）。\n* **（※2）領域間 `copy` / `move` の条件**：\n  * 現在の `ScopedValue` の機能ID（自機能ID領域）または自処理の `TempSpace` のいずれかが送信元または送信先に含まれていること（無関係な第3領域同士の操作は拒否）。\n  * `(sourceSpaceId, targetSpaceId, action)` が許可ルール集合に含まれていること。\n\n### 5.2 設定ロード時の自動ルール展開\n\n判定ロジックの二重化を避けるため、設定読み込み時に以下の標準許可ルールを自動生成して単一の許可テーブルへマージする（明示設定がある場合はそちらを優先）。\n\n1. `@temp` ↔ `@temp` の `copy` / `move`（自処理内で作成した複数の一時領域同士）\n2. `@temp` ↔ 各機能ID領域 の `copy` / `move`（実行時は現在の `ScopedValue` と一致する自機能ID領域のみ有効）\n\n---\n\n## 6. トラバーサル・境界ガード仕様\n\nすべてのファイル操作およびパス解決において、以下を徹底する。\n\n1. **相対パスの正規化と `..` 拒否**：\n   * `..` によって領域ルートを超えるパスは例外で拒否する。\n   * 領域内に収まる `.` / `..` や先頭スラッシュ（`/`）の扱い（正規化して許容するか一律拒否するか）は `SpacePathSupport` で一貫して制御する。\n2. **実パスによる境界検証**：\n   * 各領域ルートの実パス（`toRealPath()`）を基準とし、解決後の対象パスが必ず `rootRealPath` 配下（`startsWith`）であることを検証する。\n   * 新規作成ファイルなど未存在パスについては、**存在する最寄りの親ディレクトリまで `toRealPath()` で解決したうえで残余パスを結合して境界チェック**を行う。\n3. **シンボリックリンク対策**：\n   * シンボリックリンクを辿って領域外（親ディレクトリ、別 `baseDir`、OSシステム領域）へ抜ける操作を遮断する。\n   * `baseDir` 直下IDを割り当てた領域であっても、領域ルートディレクトリ自体（`baseDir` そのもの）の削除は禁止する。\n\n---\n\n## 7. 概念検証（PoC）スコープと確認観点\n\n### 7.1 PoC で実装・検証する範囲\n\n* `Space` / `SpacePath` / `SpaceEntry` / `FileSpaceManager` の基本実装\n* `ScopedValue` を用いた Web（仮想スレッド含む）およびバッチ処理での機能ID伝播と複数 `TempSpace` の `close()` 一括削除\n* 複数 `baseDir`（直下ID含む）と許可ルール自動展開による `copy` / `move` / `listFiles` の動作確認\n* トラバーサル攻撃パターン（`../`、URLデコード後の `..`、先頭 `/`、領域外を指すシンボリックリンク、他機能ID領域への直接書き込み/削除、無関係な第3領域間転送）の遮断テスト\n\n### 7.2 PoC を通じて確定させる設計判断\n\n* **例外体系**：パス不正・権限違反・I/Oエラーをどの非チェック例外（例：`SpaceAccessDeniedException`, `InvalidSpacePathException`, `SpaceIoException`）に分類するか。\n* **`..` と先頭 `/` のポリシー**：`a/../b` のような領域内 `..` を正規化して通すか、`..` を含んだ時点で即エラーとするか。\n* **別ファイルシステム間の `move`**：異なるマウントポイントの `baseDir` 間で `move` する際の「コピー＋元削除」フォールバックと失敗時クリーンアップ方針。
**Project Type**: Greenfield
**Project Type Source**: workspace scan
**Scope**: poc
**Languages**: Unknown
**Frameworks**: Unknown
**Build System**: Unknown
**Details**: 4 stages in scope, routing to intent-capture

---

## Stage Completion
**Timestamp**: 2026-12-04T17:21:53Z
**Event**: STAGE_COMPLETED
**Stage**: state-init
**Details**: State initialized: poc scope, 4 stages, routing to intent-capture

---

## Phase Completion
**Timestamp**: 2026-12-04T17:21:53Z
**Event**: PHASE_COMPLETED
**From phase**: initialization
**To phase**: ideation
**Stages completed**: 3

---

## Phase Verification
**Timestamp**: 2026-12-04T17:21:53Z
**Event**: PHASE_VERIFIED
**Phase boundary**: initialization → ideation

---

## Phase Start
**Timestamp**: 2026-12-04T17:21:53Z
**Event**: PHASE_STARTED
**Phase**: ideation
**Scope**: poc

---

## Stage Start
**Timestamp**: 2026-12-04T17:21:53Z
**Event**: STAGE_STARTED
**Stage**: intent-capture
**Agent**: aidlc-product-agent

---

## Human Turn
**Timestamp**: 2026-12-04T17:23:05Z
**Event**: HUMAN_TURN
**Session**: 4992d0f5-c443-42e4-93a0-13fca0247018
**Origin**: person
**Source**: typed
**Message Id**: 9f17d5b0

---

## Artifact Created
**Timestamp**: 2026-12-04T17:23:13Z
**Event**: ARTIFACT_CREATED
**Tool**: Write
**File**: <project-dir>/aidlc/spaces/default/intents/261204-file-space-poc/ideation/intent-capture/intent-capture-questions.md
**Context**: ideation > intent-capture > intent-capture-questions.md

---

## Human Turn
**Timestamp**: 2026-12-04T17:23:19Z
**Event**: HUMAN_TURN
**Session**: 4992d0f5-c443-42e4-93a0-13fca0247018
**Origin**: person
**Source**: typed
**Message Id**: 779af875
**Questions Digest**: {"file":"aidlc/spaces/default/intents/261204-file-space-poc/ideation/intent-capture/intent-capture-questions.md","entries":{"Sources":"2b2b05d968ec9a66","Q1":"be2e4ef5d98e1d36","Q2":"ef69d7a1f99233b9","Q3":"f50430a1ad684420","Q4":"eeb1272a511ae210","Q5":"ab4f607dd17bb52b"}}

---
