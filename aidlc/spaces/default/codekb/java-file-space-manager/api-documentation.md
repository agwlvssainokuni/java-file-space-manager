# API Documentation — java-file-space-manager

HTTP のエンドポイントはない。公開されているのは Java のライブラリ API と ArchUnit ルールである。2 つの公開パッケージは `@NullMarked`（JSpecify）で、注釈のない引数・戻り値は null を取らない。

## `cherry.filespace.FileSpaces`（`FileSpaces.java`）

| メソッド | 行 | 内容 |
|---------|----|------|
| `static FileSpaces initialize(FileSpacesConfig)` | L73 | 基底ディレクトリの存在を確かめ、領域ルートを作る。基底ディレクトリがない・領域ルートが外に出る・重なる → `IllegalArgumentException`。作れない → `SpaceIoException` |
| `FileSpaceManager openManager()` | L122 | 処理単位ごとのマネージャを作る |
| `FileSpacesConfig config()` / `TransferPolicy policy()` | L141 / L150 | 設定と許可テーブル |

不変で、スレッド間で共有できる（L38）。

## `cherry.filespace.FileSpaceManager`（`FileSpaceManager.java`、`AutoCloseable`）

| メソッド | 行 | 主な例外 |
|---------|----|---------|
| `TempSpace createTempSpace()` | L42 | `@temp` 未設定・閉じた後 → `SpaceAccessDeniedException` |
| `FunctionSpace currentSpace()` | L50 | 機能ID未束縛・設定にない → `SpaceAccessDeniedException` |
| `FunctionSpace space(String functionId)` | L59 | 設定にない → `SpaceAccessDeniedException` |
| `List<SpaceEntry> listFiles(SpacePath)` | L75 | 権限なし → `SpaceAccessDeniedException`、ない・ディレクトリでない → `SpaceIoException` |
| `InputStream newInputStream(SpacePath)` | L85 | 自領域のみ。通常のファイルでない → `SpaceAccessDeniedException` |
| `byte[] readAllBytes(SpacePath)` | L102 | 上限 `Integer.MAX_VALUE - 8` バイト。超える・ない → `SpaceIoException` |
| `OutputStream newOutputStream(SpacePath, boolean overwrite)` | L113 | 既にある（`overwrite=false`） → `SpaceIoException` |
| `void write(SpacePath, byte[] data, boolean overwrite)` | L144 | `data` が null → `NullPointerException`（権限の検査より先）。一時名から付け替えてアトミックに確定 |
| `void createDirectories(SpacePath)` | L153 | |
| `void delete(SpacePath)` | L165 | 領域ルート → `SpaceAccessDeniedException` |
| `void copy(SpacePath source, SpacePath target)` | L184 | 許可されない → `SpaceAccessDeniedException`、自分の配下へ → `InvalidSpacePathException`、送信先が既にある → `SpaceIoException` |
| `void move(SpacePath source, SpacePath target)` | L199 | copy と同じ判定。領域ルートは不可 |
| `void close()` | L207 | 払い出した一時領域をすべて削除。2 回目以降は何もしない。削除に失敗 → `SpaceIoException`（残りも試してから） |

スレッドセーフではない（L27）。閉じた後の操作は `SpaceAccessDeniedException`（`DefaultFileSpaceManager.java` L417-421）。

## 領域とパス

- `Space`（sealed、`Space.java` L25）：`id()`、`rootPath()`、`path(String)`。
- `FunctionSpace(String functionId)`（record）：null・空は不可。ハンドルの取得は権限を与えない。
- `TempSpace(String id)`（record）：`createTempSpace()` が払い出す。同じ ID で手作りしても自領域にならない。
- `SpacePath`（sealed、`SpacePath.java` L31）：`space()`、`relativePath()`、`fileName()`、`extension()`、`baseName()`、`parent()`、`resolve(String)`、`static root(Space)`、`static of(Space, String)`。規則違反は `InvalidSpacePathException`。`toString()` は `<領域ID>:/<相対パス>`（`SpacePathSupport.java` L154-156）。
- `SpaceEntry(SpacePath path, EntryType type, long size)`（record）：`EntryType` は `FILE` / `DIRECTORY`。

## 実行コンテキスト

- `ExecutionContext.FUNCTION_ID`：`public static final ScopedValue<String>`（`ExecutionContext.java` L29）。`ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_X").run(...)` / `.call(...)` で束縛する。

## 設定（`cherry.filespace.config`）

| 型 | 構成要素 | 補助 |
|----|---------|------|
| `FileSpacesConfig` | `List<BaseDirectory> baseDirectories`、`List<SpaceDefinition> spaces`、`List<TransferRule> transfers` | `APP_BASE_DIRECTORY = "app"`、`tempSpace()` |
| `BaseDirectory` | `String name`、`Path path` | |
| `SpaceDefinition` | `String id`、`String baseDirectory`、`String subPath`、`boolean ephemeral` | `TEMP_ID = "@temp"`、`temp(...)`、`function(...)` |
| `TransferRule` | `String from`、`String to`、`Set<TransferAction> actions` | `of(from, to, TransferAction...)` |
| `TransferAction` | `COPY`、`MOVE` | |

検証の詳細は `code-quality-assessment.md` の「このワークフローに関わる所見」を参照。

## 例外

```
RuntimeException
└─ SpaceException                    （実行時の失敗の共通基底）
   ├─ InvalidSpacePathException      （パスの規則違反、自分の配下への copy / move）
   ├─ SpaceAccessDeniedException     （権限違反、領域外、領域ルートの削除・移動、閉じた後、未定義の機能ID、通常のファイルでない）
   └─ SpaceIoException               （I/O エラー。getCause() は必ず IOException）
IllegalArgumentException             （設定の誤り。起動時）
```

## ArchUnit ルール（testFixtures）

- `cherry.filespace.archunit.FileSpaceArchRules.NO_DIRECT_FILE_ACCESS`（`FileSpaceArchRules.java` L79-85）：`cherry.filespace`・`cherry.filespace.config` と完全一致しないパッケージのクラスが、`Files`、`java.io.File` 系、`FileChannel` 系、`FileSystems`、`FileSystemProvider` に依存すること、`Path#toFile`・`Path#toRealPath` を呼ぶことを禁止する。検査対象が 0 件でも失敗しない。
