# API ドキュメント

公開 API の正本は `docs/specification.md` 第 3 章。ここでは今回の意図に関わる面を中心に、コードから読んだ契約を短くまとめる。

## Java ライブラリ API（`cherry.filespace`）

### 入口

| 型 | メンバー | 契約 |
|---|---|---|
| `FileSpaces` | `static initialize(FileSpacesConfig)` | 基底ディレクトリの存在を確かめ、領域ルート（共用領域を含む）を作って実パスで検査する。誤りは `IllegalArgumentException`、I/O 失敗は `SpaceIoException` |
| | `openManager()` | 処理単位の `FileSpaceManager` を作る |
| | `config()`、`policy()` | 設定と許可テーブル |
| | `functionRoot`・`tempRoot`・`sharedRoot`・`isSharedMember`（パッケージ内） | 領域ルートの実パスと共用領域のメンバー |
| `ExecutionContext` | `static final ScopedValue<String> FUNCTION_ID` | 現在の機能ID。実行コンテキストの値はこれ 1 つだけ |

### `FileSpaceManager`（`AutoCloseable`、スレッドセーフでない）

| メソッド | 対象 | 主な例外 |
|---|---|---|
| `TempSpace createTempSpace()` | `@temp` の下に UUID 名で払い出す（機能ID を問わない） | `SpaceAccessDeniedException`（`@temp` 未定義・閉じた後）、`SpaceIoException` |
| `FunctionSpace currentSpace()` | 束縛された機能ID の領域 | `SpaceAccessDeniedException`（束縛なし・設定にない） |
| `FunctionSpace space(String functionId)` | ハンドルだけ（権限を与えない） | 設定にない ID で `SpaceAccessDeniedException` |
| `SharedSpace sharedSpace(String id)` | ハンドルだけ | 設定にない ID（機能ID・`@temp` を含む）で `SpaceAccessDeniedException` |
| `List<SpaceEntry> listFiles(SpacePath)` | 自領域、またはルールのある他の機能ID領域 | 権限なし・領域外で `SpaceAccessDeniedException`、ない・ディレクトリでないで `SpaceIoException` |
| `InputStream newInputStream(SpacePath)`、`byte[] readAllBytes(SpacePath)` | 自領域のみ。通常のファイルのみ | 同上。`readAllBytes` は上限 `Integer.MAX_VALUE - 8` |
| `OutputStream newOutputStream(SpacePath, boolean)`、`void write(SpacePath, byte[], boolean)` | 自領域のみ。`write` は一時名経由でアトミックに確定 | 同上。`write` の `data` が null なら先に `NullPointerException` |
| `void createDirectories(SpacePath)`、`void delete(SpacePath)` | 自領域のみ。ルートは削除不可、リンクはリンク自体を削除 | 同上 |
| `void copy(SpacePath, SpacePath)`、`void move(SpacePath, SpacePath)` | 判定は architecture.md の「領域間の copy / move の判定」 | `SpaceAccessDeniedException`、`InvalidSpacePathException`（自分の配下へ）、`SpaceIoException` |
| `void close()` | 払い出した一時領域を削除。2 回目以降は何もしない | 削除失敗で `SpaceIoException` |

### 領域とパス

| 型 | 形 | 契約 |
|---|---|---|
| `Space` | `sealed interface ... permits TempSpace, FunctionSpace, SharedSpace` | `id()`、`rootPath()`、`path(String)` |
| `FunctionSpace` | `record(String functionId)` | `id()` は機能ID。null・空は拒否 |
| `TempSpace` | `record(String id)` | 払い出した UUID |
| `SharedSpace` | `record(String sharedSpaceId)` | `id()` は共用領域 ID |
| `SpacePath` | `sealed interface ... permits SpacePathSupport.DefaultSpacePath` | `space()`、`relativePath()`、`fileName()`、`extension()`、`baseName()`、`parent()`、`resolve(String)`、`static root/of`。`toString()` は `<id>:/<相対パス>` |
| `SpacePathSupport` | `final class` | `static create(Space, String)`、`static validate(String)`（`..`・先頭 `/`・`.`・空要素・`\`・NUL・予約接頭辞を拒否） |
| `SpaceEntry` | `record(SpacePath path, EntryType type, long size)` | `EntryType` は `FILE`/`DIRECTORY` |
| `TransferPolicy` | `final class` | `static from(FileSpacesConfig)`、`allows(fromId, toId, action)`、`hasAnyRule(a, b)` |

## 設定 API（`cherry.filespace.config`）

| 型 | 形 | 構築時の主な検証 |
|---|---|---|
| `FileSpacesConfig` | `record(List<BaseDirectory>, List<SpaceDefinition>, List<TransferRule>, List<SharedSpaceDefinition>)`。3 引数の補助コンストラクタあり。`APP_BASE_DIRECTORY = "app"`、`tempSpace()` | `app` 必須、名前・ID の重複、`@temp` は 1 つまで、未定義の参照、同じ基底ディレクトリでの重なり、共用領域 ID の名前空間と使ってよい機能ID、許可ルールに `@temp`・共用領域 ID を書けない |
| `BaseDirectory` | `record(String name, Path path)` | 名前が空でない、パスが null でない |
| `SpaceDefinition` | `record(String id, String baseDirectory, String subPath, boolean ephemeral)`、`TEMP_ID = "@temp"`、`static temp/function` | サブパスは `SpacePathSupport.validate`、一時領域は `@temp` に限る、機能ID に `/` 不可 |
| `SharedSpaceDefinition` | `record(String id, String baseDirectory, String subPath, Set<String> functionIds)` | ID が空でない・`/` を含まない・`@` で始まらない、`functionIds` は 1 つ以上で null を含まない |
| `TransferRule` | `record(String from, String to, Set<TransferAction> actions)`、`static of(...)` | 空・null の禁止 |
| `TransferAction` | `enum { COPY, MOVE }` | ― |

## ArchUnit ルール（testFixtures）

`FileSpaceArchRules.NO_DIRECT_FILE_ACCESS`：`cherry.filespace`・`cherry.filespace.config` 以外のクラスが `Files`・`File`・`FileChannel`・`FileSystems` などに依存すること、`Path#toFile`/`toRealPath` を呼ぶことを禁止する。

## REST API（事例 `examples/spring-boot-sample`）

`{p}` は URL の接頭辞。`FunctionIdFilter` が `sample.prefixes` で機能ID に変えて束縛する（決まらなければ 404）。認証はない。

| メソッド | パス | 本文 | 成功 |
|---|---|---|---|
| PUT | `/{p}/files/{*path}?overwrite=false` | `application/octet-stream` | 204 |
| GET | `/{p}/files/{*path}` | ― | 200（octet-stream） |
| GET | `/{p}/files?dir=` | ― | 200（`[{name, type}]` の JSON） |
| POST | `/{p}/imports/{name}` | `application/octet-stream` | 201（一時領域に書き、拡張子を確かめて `imports/{name}` へ move） |
| PUT | `/{p}/shared/{sharedId}/files/{*path}?overwrite=false` | `application/octet-stream` | 204 |
| GET | `/{p}/shared/{sharedId}/files/{*path}` | ― | 200 |
| GET | `/{p}/shared/{sharedId}/files?dir=` | ― | 200 |

エラーは `ApiExceptionHandler` が `ProblemDetail`（RFC 9457）にする：`InvalidSpacePathException` 400、`SpaceAccessDeniedException` 403（機能ID が束縛されていなければ 500）、`SpaceIoException` は原因で 404/409/400/500、設定にない共用領域は 404。本文に実パスは出さない。

## 設定の結び付け（事例の `application.yml`）

```yaml
sample:
  base-directory: build/sample-data/app   # 基底ディレクトリ app
  spaces: { func-ingest: functions/ingest, func-report: functions/report }
  temp-space: temp
  prefixes: { ingest: func-ingest, report: func-report }
  allowed-extensions: [csv, txt]
  shared-spaces:
    exchange: { sub-path: shared/exchange, function-ids: [func-ingest] }
```

`SampleProperties`（`@ConfigurationProperties("sample")` の record、`@DefaultValue` で null を作らない）→ `FileSpacesConfiguration#validate`（`temp-space` が空でない、接頭辞の先の機能ID が `spaces` にある）→ `#toFileSpacesConfig`（基底ディレクトリは `app` の 1 つ、許可ルールは空、共用領域は `SharedSpaceDefinition` に変換して 4 引数のコンストラクタへ）→ `BaseDirectoryInitializer#ensureExists` → `FileSpaces.initialize`。
