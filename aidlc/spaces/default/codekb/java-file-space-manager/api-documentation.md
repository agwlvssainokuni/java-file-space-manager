# API Documentation — java-file-space-manager

公開 API は Java のライブラリ API である。HTTP の API は事例アプリ（`examples/spring-boot-sample/`）だけにある。

## `cherry.filespace.FileSpaces`（`FileSpaces.java`）

| メソッド | 内容 |
|---------|------|
| `static FileSpaces initialize(FileSpacesConfig config)` | 基底ディレクトリを実パスに解決し、領域ルートを作って実パスに解決する。基底ディレクトリがない・ディレクトリでない、領域ルートが基底ディレクトリの外に出る、領域ルートどうしが重なる場合は `IllegalArgumentException`。作れない・解決できない場合は `SpaceIoException`（L73-115） |
| `FileSpaceManager openManager()` | 処理単位ごとのマネージャを作る（L122-124） |
| `FileSpacesConfig config()` / `TransferPolicy policy()` | 設定と許可テーブル（L141-152） |
| パッケージ内：`functionRoot(String)`、`tempRoot()` | 機能ID領域のルート、一時領域のルートの実パス（L155-162） |
| パッケージ内：`openManager(AtomicMover)`、`openManager(AtomicMover, LinkCreator)` | テスト用の差し替え（L127-134） |

## `cherry.filespace.FileSpaceManager`（`FileSpaceManager.java`、`AutoCloseable`）

「自領域」＝現在の機能IDの機能ID領域と、このインスタンスが払い出した一時領域（L29-31）。

| メソッド | 許可される領域 | 主な例外 | 実装 |
|---------|--------------|---------|------|
| `TempSpace createTempSpace()` | — | `@temp` がない・閉じた後は `SpaceAccessDeniedException` | `DefaultFileSpaceManager` L77-91 |
| `FunctionSpace currentSpace()` | — | 機能IDが未束縛・設定にない場合は `SpaceAccessDeniedException` | L93-104 |
| `FunctionSpace space(String functionId)` | ハンドルの取得だけ（権限は与えない） | 設定にない機能ID（`@temp`、null を含む）は `SpaceAccessDeniedException` | L106-113 |
| `List<SpaceEntry> listFiles(SpacePath directory)` | 自領域、または現在の機能IDとの間に（向きを問わず）許可ルールがある他の機能ID領域 | 権限なし `SpaceAccessDeniedException`、ない・ディレクトリでない `SpaceIoException` | L117-157 |
| `InputStream newInputStream(SpacePath)` | 自領域 | 通常のファイルでない場合 `SpaceAccessDeniedException` | L161-170 |
| `byte[] readAllBytes(SpacePath)` | 自領域 | 上限 `Integer.MAX_VALUE - 8` を超えると `SpaceIoException` | L172-197 |
| `OutputStream newOutputStream(SpacePath, boolean overwrite)` | 自領域 | 既にある・開けない場合 `SpaceIoException` | L249-270 |
| `void write(SpacePath, byte[], boolean overwrite)` | 自領域（`data` の null の検査が先） | 領域ルートへの書き込みは `SpaceAccessDeniedException` | L272-298 |
| `void createDirectories(SpacePath)` | 自領域 | | L300-309 |
| `void delete(SpacePath)` | 自領域。領域ルートは不可 | | L311-334 |
| `void copy(SpacePath source, SpacePath target)` | どちらかが自領域で、許可判定を通ること（下を参照） | 自分の配下へは `InvalidSpacePathException`、送信先が既にある `SpaceIoException` | L338-350 |
| `void move(SpacePath source, SpacePath target)` | copy と同じ判定。領域ルートは移動できない | | L352-386 |
| `void close()` | — | 一時領域を消せなければ `SpaceIoException`（残りも試す） | L390-413 |

### 直接操作の権限（`requireDirect` L477-484）

`ensureOpen` → `revalidate` → `isOwn(path.space())` でなければ `SpaceAccessDeniedException`（「自領域ではないため操作できません」）→ `rootOf(space)` を返す。

### copy / move の許可判定（`checkTransfer` L494-540）

| 送信元 → 送信先 | 機能IDが束縛されている | 未束縛 |
|----------------|---------------------|-------|
| 自分の一時領域 → 自分の一時領域 | 許可 | 許可 |
| 自分の一時領域 ⇔ 自分の機能ID領域 | 許可（ルール不要） | 拒否（機能ID領域が自領域にならない） |
| 自分の一時領域 → 他の機能ID領域 X | `(現在の機能ID, X, 操作)` のルール | 拒否 |
| 他の機能ID領域 X → 自分の一時領域 | `(X, 現在の機能ID, 操作)` のルール | 拒否 |
| 自分の機能ID領域 ⇔ 他の機能ID領域 X | 向きに合うルール | — |
| 他の機能ID領域どうし | 拒否（どちらも自領域でない） | 拒否 |
| 他インスタンスの一時領域が絡む | 拒否（許可テーブルを見る前） | 拒否 |

## 領域とパス

| 型 | 内容 |
|----|------|
| `sealed interface Space permits TempSpace, FunctionSpace` | `id()`、`rootPath()`、`path(String)`（`Space.java` L25-49） |
| `record FunctionSpace(String functionId)` | `id()` は `functionId`。null・空文字は拒否（`FunctionSpace.java` L26-54） |
| `record TempSpace(String id)` | `createTempSpace()` が UUID で作る。同じ ID で手作りしても自領域にならない（`TempSpace.java` L30-53） |
| `sealed interface SpacePath permits SpacePathSupport.DefaultSpacePath` | `space()`、`relativePath()`、`fileName()`、`extension()`、`baseName()`、`parent()`、`resolve(String)`、`static root(Space)`、`static of(Space, String)`（`SpacePath.java` L31-136） |
| `SpacePathSupport` | `create(Space, String)`、`validate(String)`（公開）、`isReservedName`、`RESERVED_PREFIX = ".filespace-tmp-"`（パッケージ内）（`SpacePathSupport.java` L28-158） |
| `record SpaceEntry(SpacePath path, EntryType type, long size)` | `EntryType` は `FILE` / `DIRECTORY` |

`SpacePath` は空間の ID でなく `Space` の値（record の等価）で領域を指す。`DefaultSpacePath#toString` は `space.id() + ":/" + relativePath`（L154-156）。

## 実行コンテキスト

`ExecutionContext.FUNCTION_ID`：`ScopedValue<String>`（`ExecutionContext.java` L29）。基盤は操作のたびに読む。

## 設定（`cherry.filespace.config`）

| 型 | 内容 |
|----|------|
| `record FileSpacesConfig(List<BaseDirectory>, List<SpaceDefinition>, List<TransferRule>)` | `APP_BASE_DIRECTORY = "app"`。`tempSpace()` は一時領域の定義（L48-155） |
| `record BaseDirectory(String name, Path path)` | 名前は空不可、パスは null 不可（L27-44） |
| `record SpaceDefinition(String id, String baseDirectory, String subPath, boolean ephemeral)` | `TEMP_ID = "@temp"`。ファクトリ `temp(base, subPath)`、`function(functionId, base, subPath)`（L30-92） |
| `record TransferRule(String from, String to, Set<TransferAction> actions)` | 向きあり。`of(from, to, actions...)`（L32-69） |
| `enum TransferAction` | `COPY`、`MOVE` |

### 設定の検証（`FileSpacesConfig` L65-111、`SpaceDefinition` L44-68）

- 基底ディレクトリ名の重複は不可。`app` は必須。
- 領域ID の重複は不可（機能IDと `@temp` は同じ名前空間）。`@temp` は 2 つ以上定義できない。
- 未定義の基底ディレクトリを参照する領域は不可。
- 同じ基底ディレクトリの中で、領域のサブパスが要素単位で重なる（同じ、または祖先）定義は不可（L132-154）。
- 許可ルールの送信元・送信先に `@temp` は書けない。未定義の領域ID は不可。
- `ephemeral` なら ID は `@temp`、`@temp` は `ephemeral` だけ。機能IDに `/` は使えない。サブパスは `SpacePathSupport.validate` で検証する。

## 許可テーブル

`TransferPolicy`（`TransferPolicy.java` L40-103）：`from(config)` は明示ルールを `(from, to)` ごとに操作の和集合にまとめる。`allows(fromId, toId, action, currentFunctionId)`、`hasAnyRule(a, b, currentFunctionId)`。`currentFunctionId` は使わない。

## 例外

| 例外 | 用途 |
|------|------|
| `SpaceException` | 共通基底（非チェック） |
| `InvalidSpacePathException` | 相対パスの規則違反、自分の配下への copy / move |
| `SpaceAccessDeniedException` | 権限違反、領域外への到達、領域ルートの削除・move、閉じた後の操作、未定義の機能ID、通常のファイルでない対象、配下の予約名 |
| `SpaceIoException` | I/O エラー。`getCause()` は `IOException` |

## ArchUnit ルール（testFixtures）

`FileSpaceArchRules.NO_DIRECT_FILE_ACCESS`：`cherry.filespace` と `cherry.filespace.config`（完全一致）の外のクラスが、`Files`・`java.io.File` 系・`FileChannel`・`FileSystems`・`FileSystemProvider` に依存すること、`Path#toFile`・`Path#toRealPath` を呼ぶことを禁止する（`FileSpaceArchRules.java` L35-85）。

## HTTP API（事例のみ。`FileController.java`）

| メソッドとパス | 内容 |
|--------------|------|
| `PUT /{p}/files/{*path}?overwrite=false` | `application/octet-stream` の本文を `currentSpace()` の領域に `write`。204 |
| `GET /{p}/files/{*path}` | `readAllBytes`。200 |
| `GET /{p}/files?dir=` | `listFiles`。`[{name, type}]` |
| `POST /{p}/imports/{name}` | 一時領域に書き、拡張子を確かめ、`currentSpace()/imports/{name}` へ `move`。201 |

`{p}` は `FunctionIdFilter` が `sample.prefixes` で機能IDに変える。例外は `ApiExceptionHandler` が `ProblemDetail` にする（400 / 403 / 404 / 409 / 500。束縛なしの `SpaceAccessDeniedException` は 500）。
