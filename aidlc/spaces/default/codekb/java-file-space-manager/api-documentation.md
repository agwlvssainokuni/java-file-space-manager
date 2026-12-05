# API Documentation — java-file-space-manager

HTTP・gRPC・CLI の公開エンドポイントはない。公開面は Java ライブラリ API（`cherry.filespace`、`cherry.filespace.config`）、testFixtures の ArchUnit ルール、Gradle のタスクである。両パッケージは `@NullMarked` で、注釈のない引数・戻り値は null を取らない。例外の使い分けは `docs/design-notes.md` 1.1 を参照。

## 1. 入口：`FileSpaces`（public final、不変、スレッド間で共有可）

| メソッド | 説明 | 例外 |
|---------|------|------|
| `static FileSpaces initialize(FileSpacesConfig config)` | 基底ディレクトリと領域ルートを実パスで解決し、なければ領域ルートを作る | `IllegalArgumentException`（基底ディレクトリがない、領域ルートが基底外・重なる）、`SpaceIoException`、`NullPointerException` |
| `FileSpaceManager openManager()` | 処理単位ごとのマネージャを作る | — |
| `FileSpacesConfig config()` / `TransferPolicy policy()` | 設定・許可テーブルを返す | — |

パッケージプライベート：`openManager(AtomicMover)`、`openManager(AtomicMover, LinkCreator)`（テスト用）、`functionRoot(String)`、`tempRoot()`。

## 2. 操作：`FileSpaceManager`（public interface、`AutoCloseable`、スレッドセーフではない）

| メソッド | 許可される対象 | 主な例外 |
|---------|---------------|---------|
| `TempSpace createTempSpace()` | — | `SpaceAccessDeniedException`（`@temp` 未定義、閉じた後）、`SpaceIoException` |
| `FunctionSpace currentSpace()` | — | `SpaceAccessDeniedException`（未束縛、設定にない機能ID） |
| `FunctionSpace space(String functionId)` | ハンドルの取得だけ | `SpaceAccessDeniedException` |
| `List<SpaceEntry> listFiles(SpacePath directory)` | 自領域、現在の機能IDとの間にルールがある他の機能ID領域 | `SpaceAccessDeniedException`、`SpaceIoException` |
| `InputStream newInputStream(SpacePath file)` | 自領域。通常のファイルのみ | `SpaceAccessDeniedException`（権限、領域外、通常のファイルでない）、`SpaceIoException`（存在しない、開けない） |
| `OutputStream newOutputStream(SpacePath file, boolean overwrite)` | 自領域。親がなければ作る。既存の対象が通常のファイルでなければ拒否 | `SpaceAccessDeniedException`、`SpaceIoException`（`overwrite=false` で既にある、開けない） |
| `void createDirectories(SpacePath directory)` | 自領域 | 同上 |
| `void delete(SpacePath target)` | 自領域。リンクはリンク自体だけ。領域ルートは不可 | 同上 |
| `void copy(SpacePath source, SpacePath target)` | 自領域の暗黙許可＋許可ルール。一時名経由。送信先は存在してはならない | `SpaceAccessDeniedException`、`InvalidSpacePathException`（自分の配下へ）、`SpaceIoException` |
| `void move(SpacePath source, SpacePath target)` | `copy` と同じ判定。領域ルートは不可 | `copy` と同じ。別 FS ではコピー → 削除 |
| `void close()` | 払い出した一時領域をすべて削除。2 回目以降は何もしない | `SpaceIoException` |

`overwrite=true` の `newOutputStream` は、既存のファイルをその場で切り詰めて書く（`CREATE`、`TRUNCATE_EXISTING`、`WRITE`、`NOFOLLOW_LINKS`）。アトミックではない。

転送の判定順序（`DefaultFileSpaceManager#checkTransfer`）：①他インスタンスの一時領域なら拒否 → ②どちらも自領域でなければ拒否 → ③自分の一時領域どうしは許可 → ④一時領域が絡み機能ID未束縛なら拒否 → ⑤一時領域を現在の機能IDに置き換えて同じ ID なら許可 → ⑥`TransferPolicy#allows` で判定。

## 3. 値オブジェクトとその他の公開型

| 型 | 主なメンバ |
|----|-----------|
| `sealed interface Space permits TempSpace, FunctionSpace` | `id()`、`rootPath()`、`path(String)` |
| `record FunctionSpace(String functionId)` / `record TempSpace(String id)` | null・空文字は不可 |
| `sealed interface SpacePath permits SpacePathSupport.DefaultSpacePath` | `space()`、`relativePath()`、`fileName()`（末尾の要素名。領域ルートは空文字）、`Optional<SpacePath> parent()`、`resolve(String)`、`static root(Space)`、`static of(Space, String)` |
| `final class SpacePathSupport` | `static SpacePath create(Space, String)`、`static void validate(String)`（null も `InvalidSpacePathException`） |
| `record SpaceEntry(SpacePath path, EntryType type, long size)` | `EntryType { FILE, DIRECTORY }` |
| `final class ExecutionContext` | `static final ScopedValue<String> FUNCTION_ID` |
| `final class TransferPolicy` | `static from(FileSpacesConfig)`、`allows(fromId, toId, action, @Nullable currentFunctionId)`、`hasAnyRule(a, b, @Nullable currentFunctionId)`（`currentFunctionId` は判定に使わない） |

相対パスの規則（`SpacePathSupport.validate`）：null、`..`、先頭 `/`、`.` だけの要素、空要素、バックスラッシュ、NUL、予約接頭辞 `.filespace-tmp-`（大文字小文字を区別しない）で始まる要素を拒否する。空文字は領域ルート。`.hidden`、`a..b`、`c...` のような、ドットを含む名前は受理する。

拡張子を取り出すメソッド（`extension` / `baseName` など）は、現在ない。

## 4. 例外（すべて非チェック）

`SpaceException extends RuntimeException` の下に `InvalidSpacePathException`、`SpaceAccessDeniedException`、`SpaceIoException`。`SpaceIoException` は原因の `IOException` を必須とし（null 不可）、`IOException getCause()` を返す。設定の不正は `IllegalArgumentException`。

## 5. 設定：`cherry.filespace.config`

| 型 | 内容 |
|----|------|
| `record FileSpacesConfig(List<BaseDirectory>, List<SpaceDefinition>, List<TransferRule>)` | 構築時に検証（`app` 必須、重複不可、`@temp` は 1 つまで、未定義の参照不可、ルールに `@temp` 不可、重なり不可）。`APP_BASE_DIRECTORY`、`tempSpace()` |
| `record BaseDirectory(String name, Path path)` | 名前・パスは必須 |
| `record SpaceDefinition(String id, String baseDirectory, String subPath, boolean ephemeral)` | `TEMP_ID = "@temp"`、`temp(...)`、`function(...)` |
| `record TransferRule(String from, String to, Set<TransferAction> actions)` | 操作は空不可。`of(from, to, TransferAction...)` |
| `enum TransferAction { COPY, MOVE }` | — |

## 6. 配布用 ArchUnit ルール（testFixtures）

`cherry.filespace.archunit.FileSpaceArchRules.NO_DIRECT_FILE_ACCESS`（`ArchRule`）：`cherry.filespace`・`cherry.filespace.config`（完全一致。サブパッケージは含まない）の外のクラスが、ファイル API の型（`Files`、`File`、`FileInputStream`、`FileOutputStream`、`FileReader`、`FileWriter`、`RandomAccessFile`、`FileChannel`、`AsynchronousFileChannel`、`FileSystems`、`FileSystemProvider`）に依存すること、`Path#toFile`・`Path#toRealPath` を呼ぶことを禁止する。対象 0 件でも失敗しない。

## 7. ビルドのタスク

| タスク | 内容 |
|-------|------|
| `./gradlew build` / `check` | コンパイル（`-Xlint:all -Werror`、Error Prone、main だけ NullAway）、テスト、`spotlessCheck` |
| `./gradlew test` | JUnit 5 のテスト。終わると `jacocoTestReport`（HTML・XML）を作る |
| `./gradlew spotlessApply` | ライセンスヘッダのないファイルにヘッダを付ける |
| `./gradlew benchmark` | `OverheadBenchmark` を test の実行時クラスパスで実行する。テストではない |
