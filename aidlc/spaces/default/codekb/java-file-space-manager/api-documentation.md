# API 一覧

HTTP / RPC のエンドポイントはない。このライブラリの API は Java の公開型とメソッドである。パッケージ名は現在 `com.example.filespace`（今回の意図 (3) で `cherry.filespace` に変わる）。

## 入口：`FileSpaces`

| メソッド | 内容 |
|------|------|
| `static FileSpaces initialize(FileSpacesConfig)` | 基底ディレクトリの存在確認、領域ルートの作成と実パス解決、重なり・基底外の拒否（`IllegalArgumentException`）、作成失敗は `SpaceIoException` |
| `FileSpaceManager openManager()` | 処理単位ごとのマネージャを作る（`AtomicMover.DEFAULT` を使う） |
| `FileSpacesConfig config()` / `TransferPolicy policy()` | 設定・許可テーブルを返す |
| `openManager(AtomicMover)`、`functionRoot(String)`、`tempRoot()` | パッケージ内（テスト・実装用） |

## 処理単位の窓口：`FileSpaceManager`（`AutoCloseable`、非スレッドセーフ）

| メソッド | 対象 | 主な例外 |
|------|------|------|
| `TempSpace createTempSpace()` | `@temp` 配下に UUID 名のディレクトリを払い出す | `@temp` 未定義・閉じた後は `SpaceAccessDeniedException` |
| `FunctionSpace currentSpace()` | 束縛中の機能IDの領域 | 未束縛・未定義は `SpaceAccessDeniedException` |
| `FunctionSpace space(String)` | 指定機能IDのハンドル（権限は与えない） | 未定義は `SpaceAccessDeniedException` |
| `List<SpaceEntry> listFiles(SpacePath)` | 直下の一覧（名前順、リンク・特殊ファイル・表せない名前は除く） | 権限なし `SpaceAccessDeniedException`、不在・非ディレクトリ `SpaceIoException` |
| `InputStream newInputStream(SpacePath)` | 自領域の通常ファイルの読み込み | 権限なし・通常ファイルでない `SpaceAccessDeniedException` |
| `OutputStream newOutputStream(SpacePath, boolean overwrite)` | 自領域への書き込み（親を作る） | 既存かつ `overwrite=false` は `SpaceIoException` |
| `void createDirectories(SpacePath)` | 自領域のディレクトリ作成 | |
| `void delete(SpacePath)` | 自領域の削除（ディレクトリは配下ごと、リンクはリンク自体） | 領域ルートは `SpaceAccessDeniedException` |
| `void copy(SpacePath source, SpacePath target)` | 領域間コピー（ディレクトリは再帰） | 許可なし・リンク `SpaceAccessDeniedException`、自分の配下へ `InvalidSpacePathException`、宛先が既存 `SpaceIoException` |
| `void move(SpacePath source, SpacePath target)` | 領域間移動（ATOMIC_MOVE、不可ならコピー → 削除） | copy と同じ＋領域ルートの移動は拒否 |
| `void close()` | 払い出した一時領域をすべて削除（2 回目以降は何もしない） | 一部失敗は最後に `SpaceIoException` |

### 操作の許可（README の表と実装の対応）

| 操作 | 自機能ID領域 | 自分の一時領域 | 他の機能ID領域 | 他インスタンスの一時領域 |
|------|:---:|:---:|:---:|:---:|
| `listFiles` | 可 | 可 | 自領域との間に有効なルールがあれば可 | 不可 |
| 読み書き・作成・削除 | 可 | 可 | 不可 | 不可 |
| `copy` / `move` | 可 | 可 | 許可ルールがあれば可（どちらかが自領域） | 不可 |

**現行の判定規則（今回の意図 (1) の対象）**：許可テーブルを引くときの領域IDは、機能ID領域は機能ID、一時領域は常に `@temp` である（`DefaultFileSpaceManager#policyId`）。`listFiles` の「自領域との間のルール」は、現在の機能IDとの間のルールと、一時領域を 1 つ以上払い出していれば `@temp` との間のルールを見る（`#isListableOther`）。そのため「自分の一時領域 → 他の機能ID領域」は、`現在の機能ID → 他領域` の明示ルールがあっても拒否される。

## 許可テーブル：`TransferPolicy`（不変）

| メソッド | 内容 |
|------|------|
| `static TransferPolicy from(FileSpacesConfig)` | 明示ルールに、`@temp` があれば標準ルール（`@temp ⇔ @temp` 無条件、`@temp ⇔ 各機能ID` はその機能IDが現在の機能IDのときだけ有効）を加える。同じ `(送信元, 送信先)` に明示ルールがあれば明示を優先 |
| `boolean allows(from, to, action, currentFunctionId)` | 向き付きで判定 |
| `boolean hasAnyRule(a, b, currentFunctionId)` | 向きを問わず有効なルールがあるか（`listFiles` 用） |

## 領域とパス

| 型 | 主なメンバー |
|------|------|
| `sealed interface Space permits TempSpace, FunctionSpace` | `id()`、`rootPath()`、`path(String)` |
| `record FunctionSpace(String functionId)` | `id()` は機能ID |
| `record TempSpace(String id)` | ID は UUID 文字列。手作りしても自領域にならない |
| `sealed interface SpacePath permits SpacePathSupport.DefaultSpacePath` | `space()`、`relativePath()`、`fileName()`、`parent()`、`resolve(String)`、`static root(Space)`、`static of(Space, String)`。`toString()` は `<領域ID>:/<相対パス>` |
| `SpacePathSupport` | `create(Space, String)`、`validate(String)`（`..`・先頭 `/`・`.`・空要素・`\`・NUL を拒否） |
| `record SpaceEntry(SpacePath path, EntryType type, long size)` | `EntryType` は `FILE` / `DIRECTORY` |
| `ExecutionContext.FUNCTION_ID` | `ScopedValue<String>` |

## 例外

`SpaceException`（非チェック、基底）の下に `InvalidSpacePathException`（パス規則違反、自分の配下への転送）、`SpaceAccessDeniedException`（権限違反・領域外・領域ルート・閉じた後・特殊ファイル）、`SpaceIoException`（I/O、`getCause()` は `IOException`）。設定の不正は `IllegalArgumentException`。

## 設定（`config` パッケージ）

| 型 | 内容 |
|------|------|
| `record FileSpacesConfig(List<BaseDirectory>, List<SpaceDefinition>, List<TransferRule>)` | `app` 必須、名前・ID の重複不可、`@temp` は 1 つまで、未定義参照不可、同じ基底内の重なり不可。`tempSpace()` |
| `record BaseDirectory(String name, Path path)` | |
| `record SpaceDefinition(String id, String baseDirectory, String subPath, boolean ephemeral)` | `TEMP_ID = "@temp"`、`temp(base, sub)`、`function(id, base, sub)` |
| `record TransferRule(String from, String to, Set<TransferAction> actions)` | `of(from, to, actions...)` |
| `enum TransferAction` | `COPY`、`MOVE` |

## パッケージ内の差し替え口

`@FunctionalInterface interface AtomicMover { void move(Path, Path) throws IOException; }`、`DEFAULT` は `Files.move(src, dst, ATOMIC_MOVE)`。テストは `AtomicMoveNotSupportedException` を投げる実装で別ファイルシステムを模擬する。
