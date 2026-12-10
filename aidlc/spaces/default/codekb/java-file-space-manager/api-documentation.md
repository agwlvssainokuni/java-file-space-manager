# API ドキュメント

公開 API の正本は `docs/specification.md` 第 3 章（契約）と第 7 章（操作の意味）。ここではコードから読んだ契約を短くまとめ、今回の意図（領域の中身の退避）に関わる点を書き添える。

## Java ライブラリ API（`cherry.filespace`）

### 入口

| 型 | メンバー | 契約 |
|---|---|---|
| `FileSpaces` | `static initialize(FileSpacesConfig)` | 基底ディレクトリの存在を確かめ、領域・共用領域・実行領域のルートを作って実パスで検査する。誤りは `IllegalArgumentException`、I/O 失敗は `SpaceIoException` |
| | `openManager()` | 処理単位の `FileSpaceManager` を作る |
| | `config()`、`policy()` | 設定と許可テーブル |
| | `functionRoot`・`tempRoot`・`sharedRoot`・`isSharedMember`・`runRoot`・`isRunDefined`（パッケージ内） | 領域ルートの実パスと、共用領域のメンバー・実行領域の組の有無 |
| | `openManager(AtomicMover)`、`openManager(AtomicMover, LinkCreator)`（パッケージ内） | テスト用の差し替え口 |
| `ExecutionContext` | `static final ScopedValue<String> FUNCTION_ID`、`RUN_NAME` | 現在の機能ID と実行識別名（任意） |

### `FileSpaceManager`（`AutoCloseable`、スレッドセーフでない、16 操作）

| メソッド | 対象 | 主な例外 |
|---|---|---|
| `TempSpace createTempSpace()` | `@temp` の下に UUID 名で払い出す | `SpaceAccessDeniedException`（`@temp` 未定義・閉じた後）、`SpaceIoException` |
| `FunctionSpace currentSpace()` | 束縛された機能ID の領域 | `SpaceAccessDeniedException`（束縛なし・設定にない） |
| `FunctionSpace space(String)`、`SharedSpace sharedSpace(String)`、`RunSpace runSpace(String, String)` | ハンドルだけ（権限を与えない）。設定にない ID・組だけを拒否 | `SpaceAccessDeniedException` |
| `RunSpace currentRunSpace()` | 束縛された機能ID と実行識別名の組の実行領域 | `SpaceAccessDeniedException`（どちらかの束縛なし・組が設定にない） |
| `List<SpaceEntry> listFiles(SpacePath)` | 直下だけ、名前の昇順。自領域、またはルールのある他の機能ID の機能ID領域・実行領域 | 権限なし・領域外で `SpaceAccessDeniedException`、ない・ディレクトリでないで `SpaceIoException` |
| `InputStream newInputStream(SpacePath)`、`byte[] readAllBytes(SpacePath)` | 自領域のみ。通常のファイルのみ | 同上。`readAllBytes` の上限は `Integer.MAX_VALUE - 8` |
| `OutputStream newOutputStream(SpacePath, boolean)`、`void write(SpacePath, byte[], boolean)` | 自領域のみ。`write` は一時名経由でアトミックに確定 | 同上。`write` の `data` が null なら先に `NullPointerException` |
| `void createDirectories(SpacePath)` | 自領域のみ。途中のディレクトリも作る | 同上 |
| `void delete(SpacePath)` | 自領域のみ。配下ごと。ルートは削除不可、リンクはリンク自体 | 同上 |
| `void copy(SpacePath, SpacePath)`、`void move(SpacePath, SpacePath)` | 判定は architecture.md の `checkTransfer`。送信先は存在してはならず、親は作る | `SpaceAccessDeniedException`、`InvalidSpacePathException`（自分の配下へ）、`SpaceIoException`（送信先が既にある等） |
| `void close()` | 払い出した一時領域を削除。2 回目以降は何もしない | 削除失敗で `SpaceIoException` |

### 退避の機能から見た既存の操作の性質

- `listFiles` は直下だけを返し、シンボリックリンク・特殊ファイル・予約接頭辞 `.filespace-tmp-` の名前・`SpacePath` で表せない名前（`\` を含む等）を黙って除く。再帰の一覧はない。
- `move` は領域ルートを送信元にできない（相対パスが空、または解決結果がルート）。ディレクトリを渡すと配下ごと移り、元には残らない。配下にリンクか予約名があれば何も動かさずに拒否する。
- `move` の送信先は存在してはならない（同じミリ秒の 2 回目の退避は衝突する）。親ディレクトリは作る。
- 同じ領域の中の `move` は、`checkTransfer` ⑤（判定用の ID が同じ）で許可ルールなしに許可される。実行領域で実行識別名を束縛している場合は自分の実行の実行領域だけ。
- 一時領域・機能ID領域・共用領域・実行領域で、自領域の判定以外の違いはない（`requireDirect` と `rootOf` を通れば同じ処理）。

### 領域とパス

| 型 | 形 | 契約 |
|---|---|---|
| `Space` | `sealed interface ... permits TempSpace, FunctionSpace, SharedSpace, RunSpace` | `id()`、`rootPath()`、`path(String)` |
| `FunctionSpace` | `record(String functionId)` | `id()` は機能ID。null・空は拒否 |
| `TempSpace` | `record(String id)` | 払い出した UUID |
| `SharedSpace` | `record(String sharedSpaceId)` | `id()` は共用領域 ID |
| `RunSpace` | `record(String functionId, String runName)` | `id()` は `<機能ID>/<実行識別名>`。実行識別名の空・`/` は拒否 |
| `SpacePath` | `sealed interface ... permits SpacePathSupport.DefaultSpacePath` | `space()`、`relativePath()`、`fileName()`、`extension()`、`baseName()`、`parent()`、`resolve(String)`、`static root/of`。`toString()` は `<id>:/<相対パス>` |
| `SpacePathSupport` | `final class` | `static create(Space, String)`、`static validate(String)`（`..`・先頭 `/`・`.`・空要素・`\`・NUL・予約接頭辞を拒否）。`RESERVED_PREFIX`・`isReservedName` はパッケージ内 |
| `SpaceEntry` | `record(SpacePath path, EntryType type, long size)` | `EntryType` は `FILE`/`DIRECTORY` |
| `TransferPolicy` | `final class` | `static from(FileSpacesConfig)`、`allows(fromId, toId, action)`、`hasAnyRule(a, b)` |

## 設定 API（`cherry.filespace.config`）

| 型 | 形 | 構築時の主な検証 |
|---|---|---|
| `FileSpacesConfig` | `record(List<BaseDirectory>, List<SpaceDefinition>, List<TransferRule>, List<SharedSpaceDefinition>, List<RunSpaceDefinition>)`。4 引数・3 引数の補助コンストラクタ。`APP_BASE_DIRECTORY = "app"`、`tempSpace()` | `app` 必須、名前・ID の重複、`@temp` は 1 つまで、未定義の参照、同じ基底ディレクトリでの重なり（全種類）、共用領域・実行領域の機能ID は定義済みの機能ID、許可ルールに `@temp`・共用領域 ID・実行領域 ID を書けない |
| `BaseDirectory` | `record(String name, Path path)` | 名前が空でない、パスが null でない |
| `SpaceDefinition` | `record(String id, String baseDirectory, String subPath, boolean ephemeral)`、`TEMP_ID = "@temp"`、`static temp/function` | サブパスは `SpacePathSupport.validate`、一時領域は `@temp` に限る、機能ID に `/` 不可 |
| `SharedSpaceDefinition` | `record(String id, String baseDirectory, String subPath, Set<String> functionIds)` | ID が空でない・`/` を含まない・`@` で始まらない、`functionIds` は 1 つ以上で null を含まない |
| `RunSpaceDefinition` | `record(String functionId, String runName, String baseDirectory, String subPath)`、`id()` | 機能ID・実行識別名が空でない、実行識別名に `/` 不可、サブパスの検証 |
| `TransferRule` | `record(String from, String to, Set<TransferAction> actions)`、`static of(...)` | 空・null の禁止 |
| `TransferAction` | `enum { COPY, MOVE }` | ― |

退避先の名前（`backup`）や時刻の書式を設定に持たせる項目は、今はない。

## ArchUnit ルール（testFixtures）

`FileSpaceArchRules.NO_DIRECT_FILE_ACCESS`：`cherry.filespace`・`cherry.filespace.config` 以外のクラスが `Files`・`File`・`FileChannel`・`FileSystems` などに依存すること、`Path#toFile`/`toRealPath` を呼ぶことを禁止する。利用側が退避を自前で書くと、このルールにより `FileSpaceManager` の操作の組み合わせに限られる。

## REST API（事例 `examples/spring-boot-sample`）

`{p}` は URL の接頭辞。`FunctionIdFilter` が `sample.prefixes` で機能ID に変えて束縛する（決まらなければ 404）。実行識別名は束縛しない。認証はない。

| メソッド | パス | 本文 | 成功 |
|---|---|---|---|
| PUT | `/{p}/files/{*path}?overwrite=false` | `application/octet-stream` | 204 |
| GET | `/{p}/files/{*path}` | ― | 200（octet-stream） |
| GET | `/{p}/files?dir=` | ― | 200（`[{name, type}]` の JSON） |
| POST | `/{p}/imports/{name}` | `application/octet-stream` | 201（一時領域に書き、拡張子を確かめて `imports/{name}` へ move） |
| PUT | `/{p}/shared/{sharedId}/files/{*path}?overwrite=false` | `application/octet-stream` | 204 |
| GET | `/{p}/shared/{sharedId}/files/{*path}` | ― | 200 |
| GET | `/{p}/shared/{sharedId}/files?dir=` | ― | 200 |
| POST | `/{p}/runs/{functionId}/{runName}/send/{*path}` | ― | 201（自領域から実行領域の同じ相対パスへ copy） |
| POST | `/{p}/runs/{functionId}/{runName}/receive/{*path}` | ― | 201（実行領域から自領域の同じ相対パスへ copy） |

エラーは `ApiExceptionHandler` が `ProblemDetail`（RFC 9457）にする：`InvalidSpacePathException` 400、`SpaceAccessDeniedException` 403（機能ID が束縛されていなければ 500）、`SpaceIoException` は原因で 404/409/400/500、設定にない共用領域・実行領域は 404。本文に実パスは出さない。

## 設定の結び付け（事例の `application.yml`）

`sample.base-directory`（`build/sample-data/app`）、`spaces`（`func-ingest`、`func-report`、`func-batch`）、`temp-space`、`prefixes`（`ingest`、`report`）、`allowed-extensions`、`shared-spaces`（`exchange` を `func-ingest` に許可）、`run-spaces`（`func-batch` の `run-1`・`run-2`）、`transfers`（`func-ingest → func-batch`、`func-batch → func-report` の copy）。`SampleProperties`（`@DefaultValue` で null を作らない record）→ `FileSpacesConfiguration#validate` → `#toFileSpacesConfig`（5 引数）→ `BaseDirectoryInitializer#ensureExists` → `FileSpaces.initialize`。
