# Intent Capture & Framing — 確認事項

## Sources

- [desc] Initial description: "# 領域ベース・ファイル操作基盤 概念検証（PoC）仕様書\n\n## 1. 背景・目的\n\nWebアプリケーションおよびバッチアプリケーションの双方から利用できる、**ディレクトリトラバーサル耐性を持ったファイル操作基盤**をJava（Java 21+ / 25 想定）で概念検証（PoC）する。\n\n### 達成したい要件\n\n* **領域外アクセスの構造的排除**: アプリ層に生の実パス（`java.nio.file.Path`）を直接扱わせず、領域（`Space`）と正規化済み相対パスを組み合わせた `SpacePath` を通じて操作する。すべての操作で領域ルート配下への収まりを検証する。\n* **Web / Batch 共通化**: HTTPリクエストやバッチフレームワークに依存しないコアAPIとし、現在の機能IDは `ScopedValue` から解決する。\n* **一時領域と機能ID領域の分離**:\n  * 要求・処理単位で払い出せる**一時領域（`TempSpace`）**（複数作成可、`close()` 時に一括削除）。\n  * 機能IDに紐づき、同一機能IDの処理間で共用できる**機能ID領域（`FunctionSpace`）**。\n* **複数 `baseDir` と転送ポリシー**: アプリ単独用 `baseDir`（必須）に加え、SFTPルート等の転送方式ごとに分かれた複数 `baseDir` を扱え、領域間の `copy` / `move` を許可設定で制御する。\n\n---\n\n## 2. ドメインモデル・型設計\n\n### 2.1 領域（`Space`）\n\n操作対象となる論理的な領域を表す。\n\n* **`TempSpace`**:\n  * リクエストやバッチ処理ごとに払い出される一時領域。\n  * 1回の処理内で複数回作成可能（例：`createTempSpace()` を複数回呼び出し）。\n  * 当該 `FileSpaceManager` インスタンスの `close()` 時に配下ごと削除される。\n* **`FunctionSpace`**:\n  * 機能ID（`functionId`）に紐づく領域。\n  * 現在の `ScopedValue` の機能IDと一致する「自機能ID領域」と、それ以外の「他機能ID領域」がある。\n  * `close()` では削除しない。\n\n### 2.2 領域内パス（`SpacePath`）\n\n`Space` と、その領域内における正規化済み相対パスの組を表す値オブジェクト。\n\n* 保持情報：`space()`（所属する `Space`）、`relativePath()`（領域ルートを `\"\"` とする正規化済み相対パス）。\n* 主なメソッド：\n  * `Space#rootPath()` / `Space#path(String relativePath)`：領域ルートを基準に `SpacePath` を生成。\n  * `SpacePath#resolve(String childRelativePath)`：子相対パスを結合して新しい `SpacePath` を返す。\n  * `SpacePath#parent()` / `SpacePath#fileName()`：親パス・末尾要素名を取得。\n\n### 2.3 一覧要素（`SpaceEntry`）\n\n`listFiles` の返却要素。転送対象ファイルの特定や、配置後のサイズ確認に用いる。\n\n* 保持情報：`path()`（`SpacePath`）、`type()`（`FILE` / `DIRECTORY`）、`size()`（バイト数。ディレクトリは `0` 等）。\n\n---\n\n## 3. Java コアインターフェース定義\n\n```java\npackage com.example.filespace;\n\nimport java.io.InputStream;\nimport java.io.OutputStream;\nimport java.util.List;\nimport java.util.Optional;\n\npublic final class ExecutionContext {\n    public static final ScopedValue<String> FUNCTION_ID = ScopedValue.newInstance();\n    private ExecutionContext() {}\n}\n\npublic sealed interface Space permits TempSpace, FunctionSpace {\n    String id();\n    SpacePath rootPath();\n    SpacePath path(String relativePath);\n}\n\npublic record TempSpace(String id) implements Space {\n    @Override\n    public SpacePath rootPath() {\n        return SpacePath.root(this);\n    }\n\n    @Override\n    public SpacePath path(String relativePath) {\n        return SpacePath.of(this, relativePath);\n    }\n}\n\npublic record FunctionSpace(String functionId) implements Space {\n    @Override\n    public String id() {\n        return functionId;\n    }\n\n    @Override\n    public SpacePath rootPath() {\n        return SpacePath.root(this);\n    }\n\n    @Override\n    public SpacePath path(String relativePath) {\n        return SpacePath.of(this, relativePath);\n    }\n}\n\npublic interface SpacePath {\n    Space space();\n    String relativePath();\n    String fileName();\n    Optional<SpacePath> parent();\n    SpacePath resolve(String childRelativePath);\n\n    static SpacePath root(Space space) {\n        return of(space, \"\");\n    }\n\n    static SpacePath of(Space space, String relativePath) {\n        return SpacePathSupport.create(space, relativePath);\n    }\n}\n\npublic record SpaceEntry(\n        SpacePath path,\n        EntryType type,\n        long size\n) {\n    public enum EntryType {\n        FILE,\n        DIRECTORY\n    }\n}\n\npublic interface FileSpaceManager extends AutoCloseable {\n\n    /**\n     * 自分専用の一時領域を新たに払い出す（複数回呼び出し可）。\n     */\n    TempSpace createTempSpace();\n\n    /**\n     * 現在の実行コンテキスト（ScopedValue）に紐づく自分の機能ID領域を取得する。\n     */\n    FunctionSpace currentSpace();\n\n    /**\n     * 指定した機能IDの領域ハンドルを取得する。\n     */\n    FunctionSpace space(String functionId);\n\n    /**\n     * ディレクトリ配下の一覧を取得する。\n     */\n    List<SpaceEntry> listFiles(SpacePath directory);\n\n    /**\n     * 領域内ファイルの読み込み（自機能ID領域 / 自一時領域のみ）。\n     */\n    InputStream newInputStream(SpacePath file);\n\n    /**\n     * 領域内ファイルの書き込み・作成（自機能ID領域 / 自一時領域のみ）。\n     */\n    OutputStream newOutputStream(SpacePath file, boolean overwrite);\n\n    /**\n     * ディレクトリ作成（自機能ID領域 / 自一時領域のみ）。\n     */\n    void createDirectories(SpacePath directory);\n\n    /**\n     * ファイルまたはディレクトリの削除（自機能ID領域 / 自一時領域のみ）。\n     */\n    void delete(SpacePath target);\n\n    /**\n     * 領域間コピー（自機能ID / 自@temp の暗黙許可 + 設定された許可ルールに基づく）。\n     */\n    void copy(SpacePath source, SpacePath target);\n\n    /**\n     * 領域間移動（自機能ID / 自@temp の暗黙許可 + 設定された許可ルールに基づく）。\n     */\n    void move(SpacePath source, SpacePath target);\n\n    /**\n     * このインスタンスで払い出した一時領域をすべて削除する。\n     */\n    @Override\n    void close();\n}\n```\n\n---\n\n## 4. 複数 `baseDir` とルーティング設定\n\n### 4.1 `baseDir` の構成\n\n* **アプリ単独用 `baseDir`（MUST）**：一時領域や、外部連携を伴わない機能ID領域の基底ディレクトリ。\n* **連携用 `baseDir`（任意・複数可）**：SFTPルートなど、ファイル転送方式・相手先ごとに分かれたディレクトリ。\n\n### 4.2 領域IDの割り当て（ルーティング）\n\n設定により、領域IDごとに「どの `baseDir` の」「どのサブパス」を領域ルートとするかを定義する。\n\n* **サブパス指定**：通常のサブディレクトリ（例：`functions/FUNC_INGEST`、`outbox`）を領域ルートとする。\n* **`baseDir` 直下ID**：サブパスを空文字（`\"\"`）等とすることで、**`baseDir` 自体を領域ルートとするID**を割り当て可能とする。\n\n```yaml\nfile-spaces:\n  base-dirs:\n    app: /var/app/data\n    sftp-partner-a: /var/sftp/partner-a\n    sftp-partner-b: /var/ext/partner-b\n\n  spaces:\n    # 一時領域（払い出し生成・close()で削除）\n    - id: \"@temp\"\n      base-dir: app\n      sub-path: \"temp\"\n      ephemeral: true\n\n    # アプリ単独の機能ID領域\n    - id: \"FUNC_INGEST\"\n      base-dir: app\n      sub-path: \"functions/FUNC_INGEST\"\n\n    # SFTP連携（baseDir直下を割り当て）\n    - id: \"FUNC_SFTP_A_ROOT\"\n      base-dir: sftp-partner-a\n      sub-path: \"\"\n\n    # SFTP連携（サブディレクトリ指定）\n    - id: \"FUNC_SFTP_B_OUT\"\n      base-dir: sftp-partner-b\n      sub-path: \"outbox\"\n\n  # 領域間の copy / move 許可ルール（他機能IDとの連携定義）\n  transfers:\n    - from: \"FUNC_INGEST\"\n      to: \"FUNC_SFTP_A_ROOT\"\n      actions: [copy, move]\n    - from: \"FUNC_SFTP_A_ROOT\"\n      to: \"FUNC_INGEST\"\n      actions: [copy, move]\n    - from: \"FUNC_INGEST\"\n      to: \"FUNC_SFTP_B_OUT\"\n      actions: [copy]\n```\n\n---\n\n## 5. アクセス制御と許可ルール自動展開\n\n### 5.1 操作ごとの許可マトリクス\n\n| 操作 | 自機能ID領域 | 自処理の `TempSpace` | 他機能ID領域 | 他処理の `TempSpace` / 許可なし領域 |\n| :--- | :---: | :---: | :---: | :---: |\n| **`listFiles(SpacePath)`** | 可 | 可 | **条件付き可**（※1） | 不可 |\n| **直接CRUD**（読込・書込・ディレクトリ作成・削除） | 可 | 可 | **不可** | **不可** |\n| **`copy(src, dst)` / `move(src, dst)`** | 対象として可 | 対象として可 | **条件付き可**（※2） | 不可 |\n\n* **（※1）他機能ID領域の `listFiles`**：\n  * 自機能ID領域または自処理の `TempSpace` との間で、`copy` または `move` の許可ルールが存在する他機能ID領域に限り許可する（取得対象の特定、配置後のサイズ確認のため）。\n* **（※2）領域間 `copy` / `move` の条件**：\n  * 現在の `ScopedValue` の機能ID（自機能ID領域）または自処理の `TempSpace` のいずれかが送信元または送信先に含まれていること（無関係な第3領域同士の操作は拒否）。\n  * `(sourceSpaceId, targetSpaceId, action)` が許可ルール集合に含まれていること。\n\n### 5.2 設定ロード時の自動ルール展開\n\n判定ロジックの二重化を避けるため、設定読み込み時に以下の標準許可ルールを自動生成して単一の許可テーブルへマージする（明示設定がある場合はそちらを優先）。\n\n1. `@temp` ↔ `@temp` の `copy` / `move`（自処理内で作成した複数の一時領域同士）\n2. `@temp` ↔ 各機能ID領域 の `copy` / `move`（実行時は現在の `ScopedValue` と一致する自機能ID領域のみ有効）\n\n---\n\n## 6. トラバーサル・境界ガード仕様\n\nすべてのファイル操作およびパス解決において、以下を徹底する。\n\n1. **相対パスの正規化と `..` 拒否**：\n   * `..` によって領域ルートを超えるパスは例外で拒否する。\n   * 領域内に収まる `.` / `..` や先頭スラッシュ（`/`）の扱い（正規化して許容するか一律拒否するか）は `SpacePathSupport` で一貫して制御する。\n2. **実パスによる境界検証**：\n   * 各領域ルートの実パス（`toRealPath()`）を基準とし、解決後の対象パスが必ず `rootRealPath` 配下（`startsWith`）であることを検証する。\n   * 新規作成ファイルなど未存在パスについては、**存在する最寄りの親ディレクトリまで `toRealPath()` で解決したうえで残余パスを結合して境界チェック**を行う。\n3. **シンボリックリンク対策**：\n   * シンボリックリンクを辿って領域外（親ディレクトリ、別 `baseDir`、OSシステム領域）へ抜ける操作を遮断する。\n   * `baseDir` 直下IDを割り当てた領域であっても、領域ルートディレクトリ自体（`baseDir` そのもの）の削除は禁止する。\n\n---\n\n## 7. 概念検証（PoC）スコープと確認観点\n\n### 7.1 PoC で実装・検証する範囲\n\n* `Space` / `SpacePath` / `SpaceEntry` / `FileSpaceManager` の基本実装\n* `ScopedValue` を用いた Web（仮想スレッド含む）およびバッチ処理での機能ID伝播と複数 `TempSpace` の `close()` 一括削除\n* 複数 `baseDir`（直下ID含む）と許可ルール自動展開による `copy` / `move` / `listFiles` の動作確認\n* トラバーサル攻撃パターン（`../`、URLデコード後の `..`、先頭 `/`、領域外を指すシンボリックリンク、他機能ID領域への直接書き込み/削除、無関係な第3領域間転送）の遮断テスト\n\n### 7.2 PoC を通じて確定させる設計判断\n\n* **例外体系**：パス不正・権限違反・I/Oエラーをどの非チェック例外（例：`SpaceAccessDeniedException`, `InvalidSpacePathException`, `SpaceIoException`）に分類するか。\n* **`..` と先頭 `/` のポリシー**：`a/../b` のような領域内 `..` を正規化して通すか、`..` を含んだ時点で即エラーとするか。\n* **別ファイルシステム間の `move`**：異なるマウントポイントの `baseDir` 間で `move` する際の「コピー＋元削除」フォールバックと失敗時クリーンアップ方針。"
- [scope] Workflow-selected scope: `poc`.

## Q1. [プロダクト] PoC の成功基準

仕様書 7.1（実装・検証範囲）と 7.2（確定させる設計判断）は示されていますが、「PoC が成功した」と判断する基準を確認させてください。後続の要件定義で合否基準として使います。

A. 7.1 の検証項目がすべて自動テストで合格し、かつ 7.2 の 3 つの設計判断（例外体系・`..`/先頭 `/` ポリシー・別ファイルシステム間 move）が結論として文書化されること
B. A に加えて、境界検証によるオーバーヘッド（処理時間）も計測・記録すること
C. トラバーサル攻撃パターンの遮断テストが全件合格すること（それ以外は参考扱い）
D. Not yet defined
X. Other (please specify)

[Answer]: B

## Q2. [プロダクト] PoC を始めるきっかけ

なぜ今この基盤を検証するのかを確認させてください。意図の背景（Initiative Trigger）として記録します。

A. 既存アプリでのディレクトリトラバーサル脆弱性や、その指摘への対応
B. 新規に構築する Web + バッチシステムの共通基盤としての事前検証
C. Java 21+ / 25 の `ScopedValue`・仮想スレッドの業務適用性の評価
D. Not applicable
X. Other (please specify)

[Answer]: A

## Q3. [プロダクト] 関係者と意思決定者

この基盤を利用する人・採否を判断する人は誰ですか。関係者マップに使います。

A. 自分のみ（個人での検証。利用者も判断者も自分）
B. 社内の開発チーム（自分が判断し、チームの開発者が利用者）
C. 複数チームやアーキテクト／セキュリティ担当なども採否判断に関与する
D. Not identified
X. Other (please specify)

[Answer]: A

## Q4. [プロダクト] 結果の共有方法

PoC の結果をどのように共有・報告しますか。関係者マップのコミュニケーション要件に使います。

A. 共有は不要（自分用の検証）
B. リポジトリ内の README や設計メモで共有する
C. 定例会議やレビューの場で報告する
D. Not yet defined
X. Other (please specify)

[Answer]: B

## Q5. [開発者] この PoC でやらないこと（select all that apply）

仕様書の範囲のうち、今回の PoC では扱わないものを確認させてください。`poc` プランは選択済みなので、ここでは製品としての対象外のみを伺います。

A. Spring Boot などのフレームワークとの統合（DI・自動設定・Web フィルタ等）
B. 実際の SFTP サーバとの接続（連携用 `baseDir` はローカルディレクトリで代用する）
C. 性能・高負荷・大量同時実行の検証
D. None（仕様書に書かれた範囲はすべて実施し、除外はない）
X. Other (please specify)

[Answer]: A, B

## Q6. [開発者] Web 側の検証にフレームワーク統合を含めるか

Q5 で「フレームワーク統合」は対象外に選ばれませんでした。一方、仕様書はコア API を HTTP やバッチフレームワークに依存させない方針です。Web（仮想スレッド含む）での機能ID伝播を、どの形で確認するかを決めさせてください。

A. フレームワークなしで確認する（JDK 標準の HTTP サーバ等を仮想スレッドで動かし、リクエストごとに機能IDを渡す）— 推奨：コア API の非依存性をそのまま示せ、PoC の範囲を小さく保てる
B. Spring Boot に組み込んで確認する（Web フィルタ等で機能IDを渡す）
C. A と B の両方で確認する
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- 成功基準（Q1）：仕様書 7.1 の検証項目がすべて自動テストで合格し、7.2 の 3 つの設計判断が文書化され、さらに境界検証のオーバーヘッド（処理時間）を計測・記録すること
- きっかけ（Q2）：既存アプリでのディレクトリトラバーサル脆弱性や、その指摘への対応
- 関係者（Q3）：自分のみ（利用者も採否の判断者も自分）
- 結果の共有（Q4）：リポジトリ内の README や設計メモで共有する
- 対象外（Q5）：Spring Boot などのフレームワーク統合（DI・自動設定・Web フィルタ等）と、実際の SFTP サーバとの接続（連携用 `baseDir` はローカルディレクトリで代用）。性能の計測は Q1 のオーバーヘッド計測として実施する
- Web 側の検証方法（Q6）：フレームワークなし（JDK 標準の HTTP サーバ等を仮想スレッドで動かし、リクエストごとに機能IDを渡す）

- Looks correct
- Request changes

[Answer]: Looks correct

## Requested Changes Feedback

What should change?

[Answer]: 推奨どおり、Spring Boot統合は対象外にして
