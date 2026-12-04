# API Documentation — java-file-space-manager

HTTP・gRPC・CLI の公開エンドポイントはない。公開面は Java ライブラリ API（パッケージ `cherry.filespace` と `cherry.filespace.config`）と、Gradle の独自タスク `benchmark` だけである。例外の使い分けは `docs/design-notes.md` 1.1 を参照。

## 1. 入口：`FileSpaces`（public final、不変、スレッド間で共有可）

| メソッド | 説明 | 例外 |
|---------|------|------|
| `static FileSpaces initialize(FileSpacesConfig config)` | 基底ディレクトリと領域ルートを実パスで解決し、なければ領域ルートを作る | `IllegalArgumentException`（基底ディレクトリがない・ディレクトリでない、領域ルートが基底外、領域ルートの重なり）、`SpaceIoException`、`NullPointerException`（`config` が null） |
| `FileSpaceManager openManager()` | 処理単位ごとのマネージャを作る | — |
| `FileSpacesConfig config()` | 設定を返す | — |
| `TransferPolicy policy()` | 許可テーブルを返す | — |

パッケージプライベート：`openManager(AtomicMover)`、`openManager(AtomicMover, LinkCreator)`（テスト用）、`Optional<Path> functionRoot(String)`、`Optional<Path> tempRoot()`。

## 2. 操作：`FileSpaceManager`（public interface、`AutoCloseable`、スレッドセーフではない）

| メソッド | 許可される対象 | 主な例外 |
|---------|---------------|---------|
| `TempSpace createTempSpace()` | — | `SpaceAccessDeniedException`（`@temp` 未定義、閉じた後）、`SpaceIoException` |
| `FunctionSpace currentSpace()` | — | `SpaceAccessDeniedException`（未束縛、設定にない機能ID） |
| `FunctionSpace space(String functionId)` | ハンドルの取得だけ（権限は与えない） | `SpaceAccessDeniedException`（設定にない、null） |
| `List<SpaceEntry> listFiles(SpacePath directory)` | 自領域、現在の機能IDとの間に（向きを問わず）ルールがある他の機能ID領域 | `SpaceAccessDeniedException`、`SpaceIoException`（存在しない・ディレクトリでない） |
| `InputStream newInputStream(SpacePath file)` | 自領域、通常のファイルのみ | `SpaceAccessDeniedException`（通常のファイルでない、領域外）、`SpaceIoException` |
| `OutputStream newOutputStream(SpacePath file, boolean overwrite)` | 自領域。親がなければ作る | 同上。`overwrite=false` で既存なら `SpaceIoException` |
| `void createDirectories(SpacePath directory)` | 自領域 | `SpaceAccessDeniedException`、`SpaceIoException` |
| `void delete(SpacePath target)` | 自領域。リンクはリンク自体だけ。領域ルートは不可 | `SpaceAccessDeniedException`、`SpaceIoException`（存在しない） |
| `void copy(SpacePath source, SpacePath target)` | 自領域の暗黙許可＋許可ルール。一時名経由のアトミックなコピー | `SpaceAccessDeniedException`（許可なし、リンク・予約名を含む）、`InvalidSpacePathException`（自分の配下へ）、`SpaceIoException`（宛先が既にある等） |
| `void move(SpacePath source, SpacePath target)` | `copy` と同じ判定。領域ルートは不可 | `copy` と同じ。別 FS ではコピー → 削除に切り替え |
| `void close()` | 払い出した一時領域をすべて削除。2 回目以降は何もしない | `SpaceIoException`（一部を削除できなかった。残りは試みる） |

転送の判定順序（`DefaultFileSpaceManager#checkTransfer`）：①他インスタンスの一時領域なら拒否 → ②どちらも自領域でなければ拒否 → ③自分の一時領域どうしは許可 → ④一時領域が絡み機能ID未束縛なら拒否 → ⑤一時領域を現在の機能IDに置き換えて同じ ID なら許可 → ⑥`TransferPolicy#allows` で判定。

## 3. 値オブジェクト

| 型 | 主なメンバ |
|----|-----------|
| `sealed interface Space permits TempSpace, FunctionSpace` | `id()`、`rootPath()`、`path(String)` |
| `record FunctionSpace(String functionId)` | null・空文字は不可 |
| `record TempSpace(String id)` | null・空文字は不可。自領域かどうかはマネージャが払い出し記録で判定 |
| `sealed interface SpacePath permits SpacePathSupport.DefaultSpacePath` | `space()`、`relativePath()`、`fileName()`、`Optional<SpacePath> parent()`、`resolve(String)`、`static root(Space)`、`static of(Space, String)` |
| `final class SpacePathSupport` | `static SpacePath create(Space, String)`、`static void validate(String)`（null も `InvalidSpacePathException`）。パッケージ内：`RESERVED_PREFIX = ".filespace-tmp-"`、`isReservedName(String)` |
| `record SpaceEntry(SpacePath path, EntryType type, long size)` | `EntryType { FILE, DIRECTORY }` |
| `final class ExecutionContext` | `static final ScopedValue<String> FUNCTION_ID` |
| `final class TransferPolicy` | `static from(FileSpacesConfig)`、`allows(fromId, toId, action, currentFunctionId)`、`hasAnyRule(a, b, currentFunctionId)`（`currentFunctionId` は判定に使わない） |

相対パスの規則（`SpacePathSupport.validate`）：null、`..` の要素、先頭 `/`、`.` だけの要素、空要素、バックスラッシュ、NUL、予約接頭辞 `.filespace-tmp-`（大文字小文字を区別しない）で始まる要素を拒否する。空文字は領域ルート。

## 4. 例外（すべて非チェック）

`SpaceException extends RuntimeException` の下に `InvalidSpacePathException`（パス規則違反、自分の配下への copy/move）、`SpaceAccessDeniedException`（権限違反、領域外、領域ルートの削除・移動、閉じた後、通常でないファイル、予約名）、`SpaceIoException`（I/O エラー。`IOException getCause()`）。設定の不正は `IllegalArgumentException`。

## 5. 設定：`cherry.filespace.config`

| 型 | 内容 |
|----|------|
| `record FileSpacesConfig(List<BaseDirectory>, List<SpaceDefinition>, List<TransferRule>)` | 構築時に検証（`app` 必須、名前・ID の重複不可、`@temp` は 1 つまで、未定義の参照不可、ルールに `@temp` 不可、同じ基底内の領域の重なり不可）。`APP_BASE_DIRECTORY = "app"`、`Optional<SpaceDefinition> tempSpace()` |
| `record BaseDirectory(String name, Path path)` | 名前・パスは必須 |
| `record SpaceDefinition(String id, String baseDirectory, String subPath, boolean ephemeral)` | `TEMP_ID = "@temp"`、`static temp(base, subPath)`、`static function(id, base, subPath)`。サブパスは相対パスの規則で検証 |
| `record TransferRule(String from, String to, Set<TransferAction> actions)` | 操作は空不可。`static of(from, to, TransferAction...)` |
| `enum TransferAction { COPY, MOVE }` | — |

## 6. ビルドのタスク

| タスク | 内容 |
|-------|------|
| `./gradlew build` / `test` | コンパイル（`-Xlint:all -Werror`）と JUnit 5 のテスト |
| `./gradlew benchmark` | `OverheadBenchmark` を test の実行時クラスパスで実行し、基盤経由と素の `Files` の処理時間を比べる。作業ディレクトリは `build/benchmark` |
