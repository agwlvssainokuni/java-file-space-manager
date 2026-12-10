# 領域ベース・ファイル操作基盤 仕様書

この文書は、ディレクトリトラバーサル耐性を持ったファイル操作基盤（パッケージ `cherry.filespace`）の仕様である。この文書だけを読んで、同じ公開 API と同じ観察可能な振る舞いを持つライブラリを作れることを目指す。

- 使い方と設定の例は [README](../README.md)、場面ごとの使い方は [ユーザーガイド](guide/README.md) を参照。
- 設計判断の理由は、この文書には書かない。[設計メモ](design-notes.md) を参照。

---

## 1. 背景・目的

Web アプリケーションとバッチアプリケーションの双方から利用できる、**ディレクトリトラバーサル耐性を持ったファイル操作基盤**を Java 25 で提供する。

### 達成する要件

* **領域外アクセスの構造的排除**：アプリに生の実パス（`java.nio.file.Path`）を扱わせず、領域（`Space`）と検証済みの相対パスの組である `SpacePath` を通じて操作させる。すべての操作で、対象の実パスが領域ルートの実パス配下に収まることを検証する。
* **Web / Batch 共通化**：HTTP やバッチフレームワークに依存しないコア API とし、現在の機能ID は `ScopedValue`（`ExecutionContext.FUNCTION_ID`）から、現在の実行識別名は `ExecutionContext.RUN_NAME` から解決する。
* **4 種類の領域**：
  * 処理単位で払い出し、`close()` で一括削除する**一時領域（`TempSpace`）**。1 つの処理で複数作れる。
  * 機能ID に紐づき、同じ機能ID の処理どうしで共用する**機能ID領域（`FunctionSpace`）**。
  * 設定で許可した複数の機能ID が、自分の機能ID領域と同じように使える**共用領域（`SharedSpace`）**。
  * 同じ機能ID の処理を並行に動かすとき、実行（実行識別名）ごとに分けて使う**実行領域（`RunSpace`）**。
* **複数の基底ディレクトリと許可ルール**：アプリ単独用の基底ディレクトリ `app`（必須）に加え、SFTP ルートなど転送方式・相手先ごとの基底ディレクトリを任意個扱える。他の機能ID領域との `copy` / `move` は、設定に書いた許可ルールで制御する。
* **書きかけを見せない**：`copy`・`write`・別ファイルシステム間の `move` は、作業中の内容を最終名で見せない。
* **利用側の迂回の検出**：利用側アプリが基盤を迂回してファイル API を直接使っていないかを検査する ArchUnit ルールを配布する。

---

## 2. ドメインモデル

### 2.1 基底ディレクトリ（`BaseDirectory`）

実在するディレクトリに名前を付けたもの。領域の置き場の起点になる。

* 名前 `app` の基底ディレクトリは必須である（アプリ単独用）。
* 連携用の基底ディレクトリ（SFTP ルートなど）は任意個定義できる。
* 初期化時に存在し、ディレクトリでなければならない。基盤は基底ディレクトリ自体を作らない。

### 2.2 領域（`Space`）

操作対象となる論理的な領域。`sealed interface Space permits TempSpace, FunctionSpace, SharedSpace, RunSpace`。領域は基底ディレクトリとサブパスで置き場を決める。サブパスが空文字なら、基底ディレクトリそのものが領域ルートになる。

| 種類 | 型 | 領域ID | 寿命 | 使える処理 |
|---|---|---|---|---|
| 機能ID領域 | `FunctionSpace(functionId)` | 機能ID | 永続。`close()` では削除しない | 現在の機能ID がその機能ID である処理。他の機能ID の処理は、許可ルールの範囲で一覧と copy / move だけ |
| 一時領域 | `TempSpace(id)` | `@temp` 領域のルート直下に作る一意なディレクトリ名（UUID の文字列） | 払い出した `FileSpaceManager` の `close()` で配下ごと削除 | 払い出した `FileSpaceManager` のインスタンスだけ。機能ID の束縛は問わない |
| 共用領域 | `SharedSpace(sharedSpaceId)` | 設定の共用領域 ID | 永続。`close()` では削除しない | 設定で使ってよい機能ID に挙げた機能ID の処理だけ |
| 実行領域 | `RunSpace(functionId, runName)` | `<機能ID>/<実行識別名>` | 永続。`close()` では削除しない | 持ち主の機能ID の処理のうち、その実行識別名を束縛した処理と、実行識別名を束縛していない処理。他の機能ID の処理は、許可ルールの範囲で一覧と copy / move だけ |

* 領域はハンドル（ID を持つだけの値）であり、権限を与えない。操作の可否は `FileSpaceManager` が操作のたびに判定する。
* 一時領域の置き場（`@temp`）は設定で 1 つまで定義できる。定義は任意である。
* 機能ID・`@temp`・共用領域 ID は 1 つの名前空間を成し、重複できない。実行領域の ID は `/` を含むので、これらとぶつからない。
* 共用領域の中では、ファイルの持ち主を区別しない。使ってよい機能ID は、他の機能ID が置いたファイルも読み、上書きし、削除できる。
* 実行領域は、機能ID と実行識別名の組ごとに設定で宣言する。持ち主の機能ID は 1 つで、copy / move の許可判定では持ち主の機能ID の領域として扱う（5.5）。

### 2.3 領域内パス（`SpacePath`）

領域と、その領域内の検証済み相対パスの組を表す値オブジェクト。

* 保持情報：`space()`（所属する領域）、`relativePath()`（`/` 区切り。領域ルートは空文字）。
* `sealed interface` であり、実装は基盤の中の 1 つ（record）だけに限る。利用側が独自に実装することはできない。
* 同じ領域（record として等しい領域）と同じ相対パスを持つものは等しい（`equals` / `hashCode`）。`FunctionSpace("A")` と `SharedSpace("A")`、`TempSpace("A")` は別の領域であり、それらのパスも等しくない。
* `toString()` は `<領域ID>:/<相対パス>` の形を返す（例：`FUNC_INGEST:/inbox/a.csv`、領域ルートは `FUNC_INGEST:/`。実行領域では `FUNC_BATCH/run-1:/in/a.csv`）。
* 相対パスの規則は 6.1 による。

### 2.4 一覧要素（`SpaceEntry`）

`listFiles` の返却要素。

* 保持情報：`path()`（`SpacePath`）、`type()`（`EntryType.FILE` / `EntryType.DIRECTORY`）、`size()`（バイト数。ディレクトリは `0`）。

### 2.5 機能ID

* 現在の機能ID は `ExecutionContext.FUNCTION_ID`（`ScopedValue<String>`）の束縛から読む。基盤は操作のたびにこれを読む。
* 「機能ID が有効」とは、束縛されており、かつその値が設定の機能ID領域の ID であることをいう。束縛されていても設定にない値は、機能ID領域・一時領域・実行領域に関する判定では束縛なしと同じに扱う（共用領域の拒否の文には、束縛された値をそのまま書く。5.8）。

### 2.6 実行識別名

* 現在の実行識別名は `ExecutionContext.RUN_NAME`（`ScopedValue<String>`）の束縛から読む。機能ID と並べて束縛する（`ScopedValue.where(FUNCTION_ID, f).where(RUN_NAME, r)`）。束縛は任意である。
* 実行識別名は機能ID ごとの名前で、同じ機能ID の実行を区別する。単独では意味を持たない。
* 束縛した値が空文字、`/` を含む、または現在の機能ID との組が設定にない場合は、どの実行領域とも組にならない（無効な実行識別名）。このとき、実行領域はどれも自領域にならない（5.1）。
* 束縛の伝わり方は機能ID と同じである（9.2）。

### 2.7 `FileSpaces` と `FileSpaceManager`

* `FileSpaces`：設定を検証して領域ルートを初期化した結果。設定・許可テーブル・各領域ルートの実パスを持つ。アプリ起動時に 1 回作り、アプリ全体で共有する。
* `FileSpaceManager`：処理単位（1 リクエスト、1 バッチ処理）ごとに `FileSpaces#openManager()` で作るファイル操作の窓口。払い出した一時領域を記録し、`close()` で削除する。

---

## 3. 公開 API

### 3.1 パッケージ `cherry.filespace`

```java
@NullMarked
package cherry.filespace;

public final class ExecutionContext {
    public static final ScopedValue<String> FUNCTION_ID;
    public static final ScopedValue<String> RUN_NAME;
    private ExecutionContext();
}

public sealed interface Space permits TempSpace, FunctionSpace, SharedSpace, RunSpace {
    String id();
    SpacePath rootPath();
    SpacePath path(String relativePath);
}

public record TempSpace(String id) implements Space {
    public TempSpace { /* null → NullPointerException、空文字 → IllegalArgumentException */ }
    public SpacePath rootPath();
    public SpacePath path(String relativePath);
}

public record FunctionSpace(String functionId) implements Space {
    public FunctionSpace { /* null → NullPointerException、空文字 → IllegalArgumentException */ }
    public String id();                 // functionId を返す
    public SpacePath rootPath();
    public SpacePath path(String relativePath);
}

public record SharedSpace(String sharedSpaceId) implements Space {
    public SharedSpace { /* null → NullPointerException、空文字 → IllegalArgumentException */ }
    public String id();                 // sharedSpaceId を返す
    public SpacePath rootPath();
    public SpacePath path(String relativePath);
}

public record RunSpace(String functionId, String runName) implements Space {
    public RunSpace { /* null → NullPointerException、空文字・/ を含む runName → IllegalArgumentException */ }
    public String id();                 // functionId + "/" + runName を返す
    public SpacePath rootPath();
    public SpacePath path(String relativePath);
}

public sealed interface SpacePath permits SpacePathSupport.DefaultSpacePath {
    Space space();
    String relativePath();
    String fileName();
    default String extension();
    default String baseName();
    Optional<SpacePath> parent();
    SpacePath resolve(String childRelativePath);

    static SpacePath root(Space space);
    static SpacePath of(Space space, String relativePath);
}

public final class SpacePathSupport {
    private SpacePathSupport();
    public static SpacePath create(Space space, String relativePath);
    public static void validate(String relativePath);
    // 唯一の SpacePath 実装（パッケージ内でだけ見える record）
    record DefaultSpacePath(Space space, String relativePath) implements SpacePath { ... }
}

public record SpaceEntry(SpacePath path, EntryType type, long size) {
    public SpaceEntry { /* path・type が null → NullPointerException、size < 0 → IllegalArgumentException */ }

    public enum EntryType {
        FILE,
        DIRECTORY
    }
}

public final class FileSpaces {
    public static FileSpaces initialize(FileSpacesConfig config);
    public FileSpaceManager openManager();
    public FileSpacesConfig config();
    public TransferPolicy policy();
}

public interface FileSpaceManager extends AutoCloseable {
    TempSpace createTempSpace();
    FunctionSpace currentSpace();
    FunctionSpace space(String functionId);
    SharedSpace sharedSpace(String id);
    RunSpace currentRunSpace();
    RunSpace runSpace(String functionId, String runName);
    List<SpaceEntry> listFiles(SpacePath directory);
    InputStream newInputStream(SpacePath file);
    byte[] readAllBytes(SpacePath file);
    OutputStream newOutputStream(SpacePath file, boolean overwrite);
    void write(SpacePath file, byte[] data, boolean overwrite);
    void createDirectories(SpacePath directory);
    void delete(SpacePath target);
    void copy(SpacePath source, SpacePath target);
    void move(SpacePath source, SpacePath target);
    SpacePath backup(Space space);
    @Override
    void close();                       // チェック例外を宣言しない
}

public final class TransferPolicy {
    public static TransferPolicy from(FileSpacesConfig config);
    public boolean allows(String fromId, String toId, TransferAction action);
    public boolean hasAnyRule(String a, String b);
}

public class SpaceException extends RuntimeException {
    public SpaceException(String message);
    public SpaceException(String message, Throwable cause);
}

public class InvalidSpacePathException extends SpaceException {
    public InvalidSpacePathException(String message);
}

public class SpaceAccessDeniedException extends SpaceException {
    public SpaceAccessDeniedException(String message);
}

public class SpaceIoException extends SpaceException {
    public SpaceIoException(String message, IOException cause);  // cause が null → NullPointerException
    @Override
    public IOException getCause();                                // 常に null でない
}
```

`FileSpaces` に公開コンストラクタはない。`FileSpaceManager` の実装クラスは公開しない。実装は、アトミックな移動やハードリンクの作成、退避（`backup`）の時刻を取る時計をテストで差し替えるための差し替え口をパッケージ内に持ってよい（公開 API ではない）。利用側から時計やタイムゾーンを選ぶ方法はない。

### 3.2 パッケージ `cherry.filespace.config`

```java
@NullMarked
package cherry.filespace.config;

public record BaseDirectory(String name, Path path) {
    public BaseDirectory { ... }
}

public record SpaceDefinition(String id, String baseDirectory, String subPath, boolean ephemeral) {
    public static final String TEMP_ID = "@temp";
    public SpaceDefinition { ... }
    public static SpaceDefinition temp(String baseDirectory, String subPath);
    public static SpaceDefinition function(String functionId, String baseDirectory, String subPath);
}

public record SharedSpaceDefinition(String id, String baseDirectory, String subPath, Set<String> functionIds) {
    public SharedSpaceDefinition { ... }
}

public record RunSpaceDefinition(String functionId, String runName, String baseDirectory, String subPath) {
    public RunSpaceDefinition { ... }
    public String id();                 // functionId + "/" + runName を返す
}

public enum TransferAction {
    COPY,
    MOVE
}

public record TransferRule(String from, String to, Set<TransferAction> actions) {
    public TransferRule { ... }
    public static TransferRule of(String from, String to, TransferAction... actions);
}

public record FileSpacesConfig(
        List<BaseDirectory> baseDirectories,
        List<SpaceDefinition> spaces,
        List<TransferRule> transfers,
        List<SharedSpaceDefinition> sharedSpaces,
        List<RunSpaceDefinition> runSpaces) {
    public static final String APP_BASE_DIRECTORY = "app";
    public FileSpacesConfig { ... }
    public FileSpacesConfig(List<BaseDirectory> baseDirectories, List<SpaceDefinition> spaces,
            List<TransferRule> transfers, List<SharedSpaceDefinition> sharedSpaces);
    public FileSpacesConfig(List<BaseDirectory> baseDirectories, List<SpaceDefinition> spaces,
            List<TransferRule> transfers);
    public Optional<SpaceDefinition> tempSpace();
}
```

各 record の構築時の検証は第 4 章による。

### 3.3 値の型の契約

#### `ExecutionContext`

| 要素 | 契約 |
|---|---|
| `FUNCTION_ID` | `ScopedValue.newInstance()` で作った `ScopedValue<String>`。利用側が `ScopedValue.where(FUNCTION_ID, id).run(...)` / `.call(...)` で束縛する |
| `RUN_NAME` | `ScopedValue.newInstance()` で作った `ScopedValue<String>`。利用側が `FUNCTION_ID` と並べて `ScopedValue.where(FUNCTION_ID, id).where(RUN_NAME, name).run(...)` で束縛する。束縛は任意 |
| コンストラクタ | private。インスタンスは作らない |

#### `Space` と各 record

| メソッド | 契約 |
|---|---|
| `id()` | 領域ID を返す。`FunctionSpace` は `functionId`、`SharedSpace` は `sharedSpaceId`、`TempSpace` は `id`、`RunSpace` は `functionId + "/" + runName` |
| `rootPath()` | `SpacePath.root(this)` と同じ。相対パスが空文字の `SpacePath` |
| `path(relativePath)` | `SpacePath.of(this, relativePath)` と同じ。規則違反は `InvalidSpacePathException` |
| コンストラクタ | ID が null なら `NullPointerException`、空文字なら `IllegalArgumentException`。`RunSpace` は、`functionId`・`runName` のどちらかが null なら `NullPointerException`、空文字、または `runName` が `/` を含めば `IllegalArgumentException`。それ以外の文字列はすべて受理する（設定にあるかどうかは見ない） |

#### `SpacePath`

| メソッド | 事前条件・動作 | 例外 |
|---|---|---|
| `space()` | 所属する領域を返す | なし |
| `relativePath()` | 検証済みの相対パス。領域ルートは空文字 | なし |
| `fileName()` | 最後の `/` より後ろ。`/` がなければ相対パス全体。領域ルートは空文字 | なし |
| `extension()` | 7.11 の規則で拡張子を返す（ドットを含まない。なければ空文字） | なし |
| `baseName()` | 7.11 の規則で拡張子とその前のドットを除いた名前を返す | なし |
| `parent()` | 領域ルートなら空。そうでなければ最後の要素を除いたパス（1 要素なら領域ルート）。同じ領域 | なし |
| `resolve(child)` | `child` を 6.1 の規則で検証する。空文字なら自分自身を返す。自分が領域ルートなら `child` そのもの、そうでなければ `relativePath + "/" + child` のパスを返す | `child` が規則違反（null を含む）なら `InvalidSpacePathException` |
| `root(space)` | `of(space, "")` と同じ | `space` が null なら `NullPointerException` |
| `of(space, relativePath)` | `SpacePathSupport.create` に委ねる | 同上。`relativePath` が規則違反（null を含む）なら `InvalidSpacePathException` |

#### `SpacePathSupport`

| メソッド | 契約 |
|---|---|
| `create(space, relativePath)` | `space` が null なら `NullPointerException`。`validate(relativePath)` を通してから `SpacePath` を作る |
| `validate(relativePath)` | 6.1 の規則で検証する。空文字は受理する。違反（null を含む）は `InvalidSpacePathException` |

予約接頭辞 `.filespace-tmp-` と、その判定（大文字小文字を区別しない前方一致）は、パッケージ内の定数・メソッドとして持つ。設定のサブパスの検証も `validate` を使う。

#### `SpaceEntry`

コンストラクタは `path`・`type` が null なら `NullPointerException`、`size` が負なら `IllegalArgumentException`。

#### `TransferPolicy`

不変。スレッド間で共有できる。

| メソッド | 契約 |
|---|---|
| `from(config)` | `config` が null なら `NullPointerException`。`config.transfers()` の明示ルールだけから表を作る。同じ `(from, to)` のルールが複数あれば、操作の和集合にまとめる。自動で加えるルールはない |
| `allows(fromId, toId, action)` | `(fromId, toId)` のルールが `action` を含めば true。`action` が null なら `NullPointerException`。現在の機能ID は引数に取らない |
| `hasAnyRule(a, b)` | `(a, b)` または `(b, a)` のどちらかの向きにルールがあれば true（操作を問わない） |

### 3.4 `FileSpaces` の契約

| メソッド | 事前条件・動作・事後条件 | 例外 |
|---|---|---|
| `initialize(config)` | 第 4 章の初期化を行い、不変の `FileSpaces` を返す。存在しない領域ルートは作る | `config` が null なら `NullPointerException`。基底ディレクトリ・領域ルートの不正は `IllegalArgumentException`。ルートを作れない・実パスを解決できない場合は `SpaceIoException` |
| `openManager()` | 新しい `FileSpaceManager` を返す。払い出し済みの一時領域は空 | なし |
| `config()` | 初期化に使った設定を返す | なし |
| `policy()` | 設定から作った `TransferPolicy` を返す | なし |

### 3.5 `FileSpaceManager` の契約

**共通の前提**

* 「自領域」は 5.1 の定義による。
* 閉じた後は、`close()` を除くすべてのメソッドが `SpaceAccessDeniedException`（「閉じた FileSpaceManager は使えません」）を投げる。
* `SpacePath` を受け取るメソッドは、次の順に検査する（`write` は `data` の null 検査を最初に行う）。
  1. 閉じていれば `SpaceAccessDeniedException`
  2. `SpacePath`（とその `space()`）が null なら `NullPointerException`
  3. `relativePath()` を 6.1 の規則で検証し直し、違反なら `InvalidSpacePathException`
  4. 権限（第 5 章）。違反なら `SpaceAccessDeniedException`
  5. 領域ルートの実パスを引く。設定にない機能ID・共用領域・実行領域の組、このインスタンスが払い出していない一時領域は `SpaceAccessDeniedException`
  6. 実パスでの境界検証（第 6 章）
* 戻り値のストリームは呼び出し側が閉じる。

**メソッドごとの契約**

`TempSpace createTempSpace()`

* 動作：`@temp` 領域のルート直下に、UUID の文字列を名前とするディレクトリを 1 つ作り、その名前を ID とする `TempSpace` を返す。払い出しを記録する。何度でも呼べる。機能ID の束縛は問わない。
* 事後条件：返した一時領域は、このインスタンスにとって自領域である。
* 例外：閉じている、または `@temp` が設定されていなければ `SpaceAccessDeniedException`。ディレクトリを作れなければ `SpaceIoException`。

`FunctionSpace currentSpace()`

* 動作：現在の機能ID の `FunctionSpace` を返す。
* 例外：閉じている、機能ID が束縛されていない、または設定にない機能ID なら `SpaceAccessDeniedException`。

`FunctionSpace space(String functionId)`

* 動作：設定にある機能ID なら、その `FunctionSpace` を返す。ハンドルの取得は権限を与えない。束縛の有無と現在の機能ID は問わない。
* 例外：閉じている、`functionId` が null、または設定の機能ID領域の ID でない（`@temp`・共用領域 ID を含む）なら `SpaceAccessDeniedException`。

`SharedSpace sharedSpace(String id)`

* 動作：設定にある共用領域 ID なら、その `SharedSpace` を返す。現在の機能ID が使ってよいかは見ない（操作のときに判定する）。束縛の有無も問わない。
* 例外：閉じている、`id` が null、または設定の共用領域 ID でない（機能ID・`@temp` を含む）なら `SpaceAccessDeniedException`（「設定にない共用領域です: <id>」）。

`RunSpace currentRunSpace()`

* 動作：現在の機能ID と現在の実行識別名の組の `RunSpace` を返す。
* 例外：閉じている、機能ID が束縛されていない、設定にない機能ID、実行識別名が束縛されていない、または組が設定にない（空文字・`/` を含む実行識別名を含む）なら `SpaceAccessDeniedException`。組が設定にない場合の文は「設定にない実行領域です: <機能ID>/<実行識別名>」。

`RunSpace runSpace(String functionId, String runName)`

* 動作：設定にある組なら、その `RunSpace` を返す。ハンドルの取得は権限を与えない。束縛の有無、現在の機能ID と実行識別名は問わない（操作のときに判定する）。
* 例外：閉じている、引数のどちらかが null、または組が設定にない（空文字・`/` を含む実行識別名を含む）なら `SpaceAccessDeniedException`（「設定にない実行領域です: <functionId>/<runName>」）。

`List<SpaceEntry> listFiles(SpacePath directory)`

* 権限：自領域。加えて、5.4 の条件を満たす他の機能ID領域と、他の機能ID の実行領域。
* 動作：対象を実パスに解決し（6.2）、直下の要素を 7.1 の規則で一覧する。変更不可のリストを返す。
* 例外：権限がない、領域外に到達する、リンク先のないリンクを経由する場合は `SpaceAccessDeniedException`。ディレクトリが存在しない・ディレクトリでない・読めない場合は `SpaceIoException`（原因はそれぞれ `NoSuchFileException`、`NotDirectoryException`、元の `IOException`）。

`InputStream newInputStream(SpacePath file)`

* 権限：自領域だけ。
* 動作：対象を実パスに解決し、リンクをたどらずに属性を読み、通常のファイルであることを確かめてから、`NOFOLLOW_LINKS` で開く（7.2）。
* 例外：権限がない、領域外に到達する、通常のファイルでない（ディレクトリ・FIFO・デバイスなど）場合は `SpaceAccessDeniedException`。存在しない・開けない場合は `SpaceIoException`。

`byte[] readAllBytes(SpacePath file)`

* 権限と検査：`newInputStream` と同じ。
* 動作：内容をすべて読み、新しい配列で返す。空のファイルなら長さ 0 の配列。上限は 7.3 による。
* 例外：`newInputStream` と同じ。加えて、大きさが上限を超える場合は `SpaceIoException`。

`OutputStream newOutputStream(SpacePath file, boolean overwrite)`

* 権限：自領域だけ。
* 動作：7.4 による。親ディレクトリがなければ作る。
* 例外：権限がない、領域外に到達する、既にある対象が通常のファイルでない場合は `SpaceAccessDeniedException`。`overwrite` が false で既にファイルがある（原因 `FileAlreadyExistsException`）、または開けない場合は `SpaceIoException`。

`void write(SpacePath file, byte[] data, boolean overwrite)`

* 事前条件：`data` は null でない。この検査は権限の検査より前に行う。
* 権限：自領域だけ。
* 動作：7.5 による。アトミックに確定する。長さ 0 の配列は空のファイルを作る。
* 例外：`data` が null なら `NullPointerException`。権限がない、領域外に到達する、既にある対象が通常のファイルでない、対象が領域ルートの場合は `SpaceAccessDeniedException`。`overwrite` が false で既にファイルがある、書き込めない、確定に失敗した場合は `SpaceIoException`。

`void createDirectories(SpacePath directory)`

* 権限：自領域だけ。
* 動作：途中のディレクトリも含めて作る。既にディレクトリがあれば何もしない（領域ルートを指定しても成功する）。
* 例外：権限がない、領域外に到達する場合は `SpaceAccessDeniedException`。作れない（途中に通常のファイルがあるなど）場合は `SpaceIoException`。

`void delete(SpacePath target)`

* 権限：自領域だけ。
* 動作：7.6 による。ディレクトリは配下ごと削除する。シンボリックリンクはリンク自体だけを削除する。
* 例外：権限がない、領域ルートを指す、親が領域外に到達する場合は `SpaceAccessDeniedException`。末尾の要素が `.` / `..` の場合は `InvalidSpacePathException`。存在しない、削除できない場合は `SpaceIoException`。

`void copy(SpacePath source, SpacePath target)`

* 権限：5.5 の判定（操作 `COPY`）。
* 事前条件：送信元が存在し、シンボリックリンクでない。送信先が存在しない。送信先が送信元自身またはその配下でない。
* 動作：7.7 による。送信元はファイル、またはディレクトリ（配下ごと）。送信元に領域ルートを指定してもよい（領域の中身全体をコピーする）。送信先の親ディレクトリがなければ作る。
* 事後条件：成功すれば送信先の最終名に完成したものがある。失敗すれば、送信先の最終名にはこの呼び出しが作ったものはない。
* 例外：許可されない、送信元がリンク、送信元の配下にリンクまたは予約接頭辞の名前がある、領域外に到達する場合は `SpaceAccessDeniedException`。送信先が送信元自身またはその配下なら `InvalidSpacePathException`。送信元が存在しない、送信先が既にある（付け替えの直前に作られた場合を含む）、コピーに失敗した（配下の特殊ファイルを含む）場合は `SpaceIoException`。

`void move(SpacePath source, SpacePath target)`

* 権限：5.5 の判定（操作 `MOVE`）。
* 事前条件：`copy` と同じ。加えて、送信元は領域ルートでない。
* 動作：7.8 による。
* 例外：`copy` と同じ。加えて、送信元が領域ルートなら `SpaceAccessDeniedException`。

`SpacePath backup(Space space)`

* 権限：5.10 の判定。自領域（一時領域を除く）だけ。許可ルールは見ない。
* 動作：7.12 による。領域の中身を、領域ルートの直下の `backup/<日時>` へ同じ相対パスで移す。ディレクトリは元にも残す。
* 事後条件：成功すれば、元にはディレクトリと、退避しないもの（ルートの直下の `backup`、予約接頭辞で始まる名前）だけが残る。
* 戻り値：退避先を指す `SpacePath`（`space.path("backup/<日時>")`。`toString()` は `<領域ID>:/backup/<日時>`）。
* 例外：閉じている、一時領域、自領域でない、設定にない領域なら `SpaceAccessDeniedException`。`space` が null なら `NullPointerException`。ルートの直下の `backup` がディレクトリでない（原因 `NotDirectoryException`）、退避先が既にある（原因 `FileAlreadyExistsException`）、`backup` や退避先を作れない、移している途中で失敗した場合は `SpaceIoException`。

`void close()`

* 動作：7.10 による。2 回目以降は何もしない。
* 例外：一部の一時領域を削除できなかった場合は、残りの削除を試みたうえで `SpaceIoException`。

---

## 4. 設定と初期化

設定は Java の record で組み立てる。ファイルからの読み込みは基盤の責務ではない。リストと集合は構築時に変更不可の複製にする。不正な設定は `IllegalArgumentException` で拒否する（例外がある箇所は明記する）。

### 4.1 個々の record の検証

**`BaseDirectory(name, path)`**

| 条件 | 結果 |
|---|---|
| `name` が null または空文字 | `IllegalArgumentException` |
| `path` が null | `IllegalArgumentException` |

**`SpaceDefinition(id, baseDirectory, subPath, ephemeral)`**

| 条件 | 結果 |
|---|---|
| `id` が null または空文字 | `IllegalArgumentException` |
| `baseDirectory` が null または空文字 | `IllegalArgumentException` |
| `subPath` が null | `IllegalArgumentException` |
| `subPath` が 6.1 の規則に違反（空文字は受理） | `IllegalArgumentException`（原因に `InvalidSpacePathException`） |
| `ephemeral` が true で `id` が `@temp` でない | `IllegalArgumentException` |
| `ephemeral` が false で `id` が `@temp` | `IllegalArgumentException` |
| `ephemeral` が false で `id` が `/` を含む | `IllegalArgumentException` |

* `temp(baseDirectory, subPath)` は `new SpaceDefinition("@temp", baseDirectory, subPath, true)` と同じ。
* `function(functionId, baseDirectory, subPath)` は `new SpaceDefinition(functionId, baseDirectory, subPath, false)` と同じ。

**`SharedSpaceDefinition(id, baseDirectory, subPath, functionIds)`**

| 条件 | 結果 |
|---|---|
| `id` が null | `NullPointerException` |
| `id` が空文字、`/` を含む、`@` で始まる（`@temp` を含む） | `IllegalArgumentException` |
| `baseDirectory` が null または空文字 | `IllegalArgumentException` |
| `subPath` が null、または 6.1 の規則に違反（空文字は受理） | `IllegalArgumentException` |
| `functionIds` が null | `NullPointerException` |
| `functionIds` が空、または null の要素を含む | `IllegalArgumentException` |

`functionIds` は変更不可の複製にする。

**`RunSpaceDefinition(functionId, runName, baseDirectory, subPath)`**

| 条件 | 結果 |
|---|---|
| `functionId` が null または空文字 | `IllegalArgumentException` |
| `runName` が null、空文字、または `/` を含む | `IllegalArgumentException` |
| `baseDirectory` が null または空文字 | `IllegalArgumentException` |
| `subPath` が null | `IllegalArgumentException` |
| `subPath` が 6.1 の規則に違反（空文字は受理） | `IllegalArgumentException`（原因に `InvalidSpacePathException`） |

`id()` は `functionId + "/" + runName` を返す。

**`TransferRule(from, to, actions)`**

| 条件 | 結果 |
|---|---|
| `from` または `to` が null または空文字 | `IllegalArgumentException` |
| `actions` が null または空 | `IllegalArgumentException` |
| `actions` が null の要素を含む | `IllegalArgumentException` |

* `actions` は変更不可の複製にする。
* `of(from, to, actions...)` は、可変長引数から集合を作ってコンストラクタに渡す。操作を 1 つも渡さなければ `IllegalArgumentException`。

### 4.2 `FileSpacesConfig` の検証

5 引数のコンストラクタが正準である。4 引数のコンストラクタは `runSpaces` を、3 引数のコンストラクタは `sharedSpaces` と `runSpaces` を空リストにして同じ検証を行う。

| 検証 | 失敗 |
|---|---|
| 各リストが null、または null の要素を含む | `IllegalArgumentException` |
| 基底ディレクトリ名が重複する | `IllegalArgumentException` |
| 基底ディレクトリ `app`（`APP_BASE_DIRECTORY`）がない | `IllegalArgumentException` |
| 領域ID が重複する（`@temp` の 2 つ目の定義は「一時領域は 1 つだけ」の文で拒否） | `IllegalArgumentException` |
| 領域が未定義の基底ディレクトリを参照する | `IllegalArgumentException` |
| 共用領域 ID が、機能ID・`@temp`・他の共用領域 ID と重なる | `IllegalArgumentException` |
| 共用領域が未定義の基底ディレクトリを参照する | `IllegalArgumentException` |
| 共用領域の使ってよい機能ID に、定義済みの機能ID（一時領域でない領域定義の ID）でないもの（未定義の ID、`@temp`、共用領域 ID）が含まれる | `IllegalArgumentException` |
| 実行領域の機能ID が、定義済みの機能ID でない（未定義の ID、`@temp`、共用領域 ID） | `IllegalArgumentException` |
| 実行領域の機能ID と実行識別名の組が重複する | `IllegalArgumentException` |
| 実行領域が未定義の基底ディレクトリを参照する | `IllegalArgumentException` |
| 同じ基底ディレクトリの中で、ある領域（機能ID・一時・共用・実行のいずれも）のサブパスが別の領域のサブパスと同じか、その祖先になる。比較は `/` 区切りの要素単位で行い、空文字のサブパスは他のすべての祖先とみなす | `IllegalArgumentException` |
| 許可ルールの送信元または送信先が `@temp` | `IllegalArgumentException` |
| 許可ルールの送信元または送信先が共用領域 ID | `IllegalArgumentException` |
| 許可ルールの送信元または送信先が未定義の領域ID | `IllegalArgumentException` |

* 要素単位の比較なので、`functions/A` と `functions/AB` は重ならない。
* 送信元と送信先が同じ機能ID のルールは拒否しない。
* 許可ルールの送信元・送信先に、実行領域の ID（`<機能ID>/<実行識別名>`）は書けない。実行領域の ID は領域定義の ID ではないので、未定義の領域ID として拒否する。実行領域との copy / move は、持ち主の機能ID のルールで判定する（5.5）。
* 別の機能ID には、同じ実行識別名の実行領域を定義できる（組が異なるため）。
* `tempSpace()` は、`ephemeral` が true の領域定義を `Optional` で返す（なければ空）。
* record の各リストのアクセサは変更不可のリストを返す。

### 4.3 初期化（`FileSpaces.initialize`）

次の順に行う。どこかで失敗すれば例外を投げ、`FileSpaces` を返さない（それまでに作ったディレクトリは残る）。

1. 各基底ディレクトリについて、`path` がディレクトリとして存在することを確かめる（リンクはたどる）。なければ、またはディレクトリでなければ `IllegalArgumentException`。実パスに解決する（失敗は `SpaceIoException`）。
2. 領域定義（`spaces`）を順に、続けて共用領域定義（`sharedSpaces`）を順に、続けて実行領域定義（`runSpaces`）を順に、次の手順で処理する。
   1. 領域ルートを `基底ディレクトリの実パス`（サブパスが空文字）または `基底ディレクトリの実パス/サブパス` とし、途中も含めてディレクトリを作る。既にあればそのまま使う。作れなければ `SpaceIoException`。
   2. 領域ルートを実パスに解決する（失敗は `SpaceIoException`）。
   3. 実パスが基底ディレクトリの実パス配下（同じを含む）になければ `IllegalArgumentException`（サブパスの途中がシンボリックリンクで外を指す場合など）。
   4. それまでに処理したすべての領域ルートの実パスと比べ、どちらかがもう一方と同じか配下にあれば `IllegalArgumentException`。比較は基底ディレクトリをまたいで行う（基底ディレクトリどうしが重なる場合や、リンクで別の領域の中を指す場合を拒否する）。
3. 機能ID領域・一時領域の置き場・共用領域それぞれのルートの実パスと、実行領域の組ごとのルートの実パス、共用領域ごとの使ってよい機能ID の集合、`TransferPolicy.from(config)` を保持する。

---

## 5. アクセス制御

### 5.1 自領域

`FileSpaceManager` のインスタンスから見た自領域は、次の 4 つである。

| 領域 | 自領域になる条件 |
|---|---|
| 機能ID領域 | その機能ID が、現在の有効な機能ID（2.5）と等しい。実行識別名の束縛は問わない |
| 一時領域 | その ID が、このインスタンスの払い出しの記録にある（判定は ID で行う） |
| 共用領域 | 現在の機能ID が有効で、その共用領域が設定にあり、現在の機能ID がその共用領域の使ってよい機能ID に含まれる |
| 実行領域 `RunSpace(G, R')` | 現在の機能ID F が有効で G = F、組 (G, R') が設定にあり、かつ実行識別名が束縛されていないか、束縛された実行識別名が R' と等しい |

* 別のインスタンスが払い出した一時領域は、同じ ID の `TempSpace` を作っても自領域にならない。
* 設定にない ID の `FunctionSpace` / `SharedSpace`、設定にない組の `RunSpace` は、どの処理にとっても自領域にならない。
* 実行識別名を束縛した処理にとって、同じ機能ID の別の実行の実行領域は自領域でない。束縛した実行識別名が無効（2.6）なら、実行領域はどれも自領域にならない。
* 実行識別名を束縛していない処理（振り分け・準備など）にとって、現在の機能ID のすべての実行領域が自領域である。
* 機能ID が無効なら、実行識別名を束縛していても、実行領域はどれも自領域にならない。

### 5.2 操作ごとの許可マトリクス

| 操作 | 自分の機能ID領域 | 自分が払い出した一時領域 | 使ってよい共用領域 | 自分の実行領域 | 他の機能ID領域・他の機能ID の実行領域 | 他のインスタンスの一時領域 | 使ってよくない共用領域 | 同じ機能ID の別の実行の実行領域 |
|:---|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|
| `listFiles` | 可 | 可 | 可 | 可 | 条件付き可（5.4） | 不可 | 不可 | 不可 |
| `newInputStream` / `readAllBytes` / `newOutputStream` / `write` / `createDirectories` / `delete` | 可 | 可 | 可 | 可 | 不可 | 不可 | 不可 | 不可 |
| `copy` / `move` の送信元・送信先 | 可 | 可 | 可 | 可 | 条件付き可（5.5） | 不可 | 不可 | 不可 |
| `backup` | 可 | 不可 | 可 | 可 | 不可 | 不可 | 不可 | 不可 |

* 「自分の実行領域」は、5.1 で自領域になる実行領域である。「同じ機能ID の別の実行の実行領域」は、持ち主が現在の機能ID でありながら自領域でない実行領域（別の実行識別名、または無効な実行識別名を束縛したとき、設定にない組のとき）である。
* 権限があっても、パスと境界の検査（第 6 章）は領域の種類によらず同じく行う。
* 直接操作で権限がない場合の例外は `SpaceAccessDeniedException` である。共用領域の拒否の文は 5.8、実行領域の拒否の文は 5.9 による。

### 5.3 ハンドルと権限

* `space(functionId)`・`sharedSpace(id)`・`runSpace(functionId, runName)` は、設定にない ID・組だけを拒否する。取得したハンドルは権限を与えない。
* 利用側が `new FunctionSpace(...)`・`new SharedSpace(...)`・`new TempSpace(...)`・`new RunSpace(...)` で作ったハンドルも使える。可否はすべて操作のときに 5.1 の定義で判定する。設定にない ID・組のハンドルは、操作のときに `SpaceAccessDeniedException` になる。

### 5.4 他の機能ID領域の `listFiles`

自領域でない領域の `listFiles` は、次の順に判定する。

1. 共用領域なら拒否する（許可ルールの有無によらない）。
2. 実行領域で、持ち主が現在の有効な機能ID と等しければ拒否する（同じ機能ID の別の実行の実行領域。許可ルールの有無によらない）。
3. `FunctionSpace` で、その機能ID が設定にあり、現在の機能ID が有効で、`policy().hasAnyRule(現在の機能ID, その機能ID)` が true なら許可する。
4. `RunSpace(G, R')` で、組が設定にあり、現在の機能ID が有効で G と異なり、`policy().hasAnyRule(現在の機能ID, G)` が true なら許可する。
5. それ以外（他のインスタンスの一時領域、ルールのない機能ID領域・実行領域、機能ID が無効な場合など）は拒否する。

一時領域を払い出しているかどうかは条件にしない。

### 5.5 copy / move の判定手順

送信元の領域を `from`、送信先の領域を `to`、操作を `action`（`COPY` / `MOVE`）とする。閉じていないこと・`SpacePath` の null と相対パスの再検証（3.5 の 1〜3）を済ませた後、次の順に判定し、最初に結論が出たところで終える。拒否はすべて `SpaceAccessDeniedException` である。

| 手順 | 条件 | 結論 |
|---|---|---|
| ① | `from` または `to` が一時領域で、自領域でない | 拒否 |
| ①' | `from` または `to` が共用領域で、自領域でない | 拒否（文は 5.8） |
| ①'' | `from` または `to` が実行領域 `RunSpace(G, R')` で、現在の機能ID F が有効で G = F、かつ自領域でない | 拒否（文は 5.9） |
| ② | `from` も `to` も自領域でない | 拒否 |
| ②（続き） | `from`・`to` の領域ルートを引く。設定にない機能ID領域・設定にない組の実行領域があれば | 拒否 |
| ③ | `from` も `to` も一時領域（ここではどちらも自分のもの） | 許可（機能ID の束縛を問わない） |
| ④ | 置き換える領域（一時領域・共用領域）が `from` または `to` にあり、現在の機能ID が無効 | 拒否 |
| ④（続き） | 置き換える領域の ID を現在の機能ID に置き換える。機能ID領域は自分の機能ID を、実行領域は持ち主の機能ID（`RunSpace#functionId()`。領域ID の `<機能ID>/<実行識別名>` ではない）をそのまま使う。これを `fromId`・`toId` とする | ― |
| ⑤ | `fromId` と `toId` が等しい | 許可 |
| ⑥ | `policy().allows(fromId, toId, action)` | true なら許可、false なら拒否 |

* ①'' を ② と ⑤ より前に置くのは、同じ機能ID の別の実行の実行領域が、⑤ で「どちらも F」として許可されることを防ぐためである。①'' は、持ち主が F でない実行領域には当てはまらない。そうした実行領域は、機能ID領域と同じく ② と ⑥ で判定する。

この手順から、次の結果になる。現在の有効な機能ID を F、F に許可された共用領域を S・S2、ほかの設定済み機能ID を X・Y とする。

| 送信元 | 送信先 | 結果 |
|---|---|---|
| 自分の一時領域 | 自分の一時領域（同じでも別でも） | 許可（機能ID が無効でも） |
| 自分の一時領域 | F の領域 | 許可（ルール不要） |
| F の領域 | 自分の一時領域 | 許可（ルール不要） |
| F の領域 | F の領域 | 許可（ルール不要） |
| 自分の一時領域 | X の領域 | `F → X` のルールが `action` を含めば許可 |
| X の領域 | 自分の一時領域 | `X → F` のルールが `action` を含めば許可 |
| F の領域 | X の領域 | `F → X` のルールが `action` を含めば許可 |
| X の領域 | F の領域 | `X → F` のルールが `action` を含めば許可 |
| X の領域 | Y の領域（X と Y が同じでも） | 拒否（②） |
| S | F の領域、自分の一時領域、S2、S | 許可（ルール不要） |
| F の領域、自分の一時領域、S2 | S | 許可（ルール不要） |
| S | X の領域 | `F → X` のルールが `action` を含めば許可 |
| X の領域 | S | `X → F` のルールが `action` を含めば許可 |
| 他のインスタンスの一時領域 | どこでも | 拒否（①） |
| どこでも | 他のインスタンスの一時領域 | 拒否（①） |
| 使ってよくない共用領域、設定にない共用領域 | どこでも | 拒否（①'） |
| どこでも | 使ってよくない共用領域、設定にない共用領域 | 拒否（①'） |
| 自領域 | 設定にない機能ID の `FunctionSpace` | 拒否（② の続き） |

実行領域が絡む場合の結果は次のとおり。R・R1・R2 は F に宣言した実行識別名、R' は X に宣言した実行識別名とする。

| 束縛 | 送信元 | 送信先 | 結果 |
|---|---|---|---|
| F と R | `RunSpace(F, R)` | F の領域、自分の一時領域、S | 許可（ルール不要） |
| F と R | F の領域、自分の一時領域、S | `RunSpace(F, R)` | 許可（ルール不要） |
| F と R | `RunSpace(F, R)` | `RunSpace(F, R2)`（R ≠ R2） | 拒否（①''） |
| F と R | F の領域 | `RunSpace(F, R2)`（R ≠ R2） | 拒否（①''） |
| F だけ | `RunSpace(F, R1)` | `RunSpace(F, R2)` | 許可（どちらも自領域。ルール不要） |
| F だけ | F の領域 | `RunSpace(F, R1)` | 許可（ルール不要） |
| F（実行識別名の有無によらない） | F の領域、自分の実行領域 | `RunSpace(X, R')` | `F → X` のルールが `action` を含めば許可 |
| F（実行識別名の有無によらない） | `RunSpace(X, R')` | F の領域、自分の実行領域 | `X → F` のルールが `action` を含めば許可 |
| F と、F に宣言していない実行識別名 | F の領域 | `RunSpace(F, R1)` | 拒否（①''） |
| 何でも | 設定にない組の実行領域 | どこでも | 拒否（①'' または ② の続き） |

機能ID が無効な場合（束縛なし、または設定にない値）の結果：

| 送信元 | 送信先 | 結果 |
|---|---|---|
| 自分の一時領域 | 自分の一時領域 | 許可 |
| 自分の一時領域 | 任意の機能ID領域・実行領域 | 拒否（④） |
| 任意の機能ID領域・実行領域 | 自分の一時領域 | 拒否（④） |
| 機能ID領域・実行領域 | 機能ID領域・実行領域 | 拒否（②） |
| 共用領域が絡む | ― | 拒否（①'） |

* ルールには向きがある。`F → X` のルールでは `X → F` は許可されない。
* `COPY` だけのルールでは `move` は許可されない。
* 手順を通過した後に、送信元・送信先のパスの検査（第 6 章、7.7、7.8）を行う。

### 5.6 機能ID が無効な場合のまとめ

* `currentSpace()`・`currentRunSpace()` は拒否される。`space(id)`・`sharedSpace(id)`・`runSpace(functionId, runName)` は設定にある ID・組ならハンドルを返す。
* 自分が払い出した一時領域は、すべての直接操作と `listFiles` ができる。一時領域どうしの copy / move もできる。
* 機能ID領域と実行領域は自領域にならない。直接操作・`listFiles`（他の機能ID領域の例外を含む）は拒否される。実行識別名を束縛していても同じである。
* 共用領域は、一覧を含めて一切使えない。
* `createTempSpace()` は機能ID を問わずできる。

### 5.7 閉じたインスタンス

`close()` の後は、`createTempSpace`・`currentSpace`・`space`・`sharedSpace`・`currentRunSpace`・`runSpace`・`listFiles`・読み書き・`createDirectories`・`delete`・`copy`・`move`・`backup` のすべてが、ほかのどの検査よりも先に `SpaceAccessDeniedException` になる（`write` は `data` の null 検査だけが先に行われる）。`close()` 自身は何もしない。

### 5.8 共用領域の拒否の文

共用領域が自領域でないために拒否する場合（直接操作・`listFiles`・copy / move の ①'）、例外の文には共用領域 ID と現在の機能ID だけを書く。使ってよい機能ID の一覧と実際のパスは書かない。

| 状況 | 文 |
|---|---|
| 機能ID が束縛されていない | `機能ID が束縛されていないため、共用領域 <ID> は使えません` |
| 束縛されているが許可されていない（設定にない機能ID を含む） | `共用領域 <ID> の使用は許可されていません（機能ID: <束縛された値>）` |

copy / move ではこの文の後ろに `: <送信元> -> <送信先>`（`SpacePath#toString` の形）を続ける。

* 設定にない ID で手作りした `SharedSpace`（`new SharedSpace("nope")`）を操作に使った場合も、自領域でないので、この表の文で拒否する（例：`共用領域 nope の使用は許可されていません（機能ID: a）`）。「設定にない共用領域です: <id>」は `sharedSpace(id)` だけの文であり、操作では使わない。

### 5.9 実行領域の拒否の文

実行領域の拒否も `SpaceAccessDeniedException` で行う。例外の文には、実行領域の ID（`<機能ID>/<実行識別名>`）と対象の `SpacePath#toString` の形だけを書く。実際のパスと、宣言済みのほかの実行識別名の一覧は書かない。

| 状況 | 文 |
|---|---|
| 同じ機能ID の別の実行の実行領域（直接操作・`listFiles`） | `実行領域 <ID> は自分の実行の領域ではないため使えません: <対象>` |
| 同じ機能ID の別の実行の実行領域（copy / move の ①''） | `実行領域 <ID> は自分の実行の領域ではないため使えません: <送信元> -> <送信先>` |
| 設定にない組（`runSpace`・`currentRunSpace`、操作で領域ルートを引くとき） | `設定にない実行領域です: <機能ID>/<実行識別名>` |
| 他の機能ID の実行領域への直接操作 | `自領域ではないため操作できません: <対象>`（機能ID領域と同じ） |

### 5.10 退避の判定

`backup(space)` は、ファイルシステムに触れる前に次の順に判定し、最初に結論が出たところで終える。どこで拒否しても、何も作らず何も移さない。

| 手順 | 条件 | 結論 |
|---|---|---|
| 1 | 閉じている | `SpaceAccessDeniedException`（5.7） |
| 2 | `space` が null | `NullPointerException` |
| 3 | 一時領域（払い出したものを含む） | `SpaceAccessDeniedException` |
| 4 | 自領域（5.1）でない | `SpaceAccessDeniedException`（文は下の表） |
| 5 | 領域ルートを引けない（設定にない機能ID・共用領域・実行領域の組） | `SpaceAccessDeniedException` |
| ― | それ以外 | 許可。7.12 の退避に進む |

* 判定は直接操作と同じで、許可ルール（`TransferRule`）は見ない。他の機能ID の機能ID領域・実行領域は、許可ルールがあっても退避できない。
* 実行識別名を束縛していない処理は、現在の機能ID のすべての実行領域を退避できる。実行識別名を束縛した処理は、その実行の実行領域だけを退避できる。
* 設定にない領域は 4 で自領域にならないので、ふつうは 4 で拒否する。5 は多重の防御である。

拒否の文は次のとおり。実際のパスは書かない。

| 状況 | 文 |
|---|---|
| 一時領域 | `一時領域は退避できません: <一時領域の ID>` |
| 自領域でない共用領域 | 5.8 の文 |
| 同じ機能ID の別の実行の実行領域（設定にない実行識別名の組を含む） | `実行領域 <ID> は自分の実行の領域ではないため使えません` |
| それ以外の自領域でない領域 | `自領域ではないため退避できません: <領域ID>` |

---

## 6. パスと境界の保護

### 6.1 相対パスの規則

相対パスは `/` 区切りの要素列である。空文字は領域ルートを表す。次のいずれかに当たると `InvalidSpacePathException` で拒否する。疑わしい表記は、領域内に収まる場合でも正規化せずに拒否する。

| 拒否するもの | 例 |
|---|---|
| null | ― |
| バックスラッシュ（`\`）を含む | `a\b` |
| NUL 文字を含む | `a\0b` |
| 先頭が `/` | `/a`、`/`、`//server/share` |
| 空の要素を含む | `a//b`、`a/`（末尾の `/`） |
| `.` だけの要素を含む | `.`、`./a`、`a/.` |
| `..` の要素を含む | `..`、`../a`、`a/../b`、`a/..` |
| 予約接頭辞 `.filespace-tmp-` で始まる要素を含む（大文字小文字を区別しない） | `.filespace-tmp-x`、`a/.FILESPACE-TMP-x`、`.filespace-tmp-` |

* 要素の一部にドットを含む名前（`a..b`、`.hidden`、`c...`）は受理する。
* 予約接頭辞に似ているが前方一致しない名前（`x.filespace-tmp-a`、`.filespace-tmpa`、`.filespace`）は受理する。
* URL エンコードされた `..`（`%2e%2e%2f` など）は基盤では解釈しない。利用側がデコードしてから渡すと、上の規則で拒否される。
* 設定のサブパスも同じ規則で検証する（4.1）。

### 6.2 実パスによる境界検証

各領域ルートは初期化時に実パスへ解決して保持する。操作のたびに、対象を次の手順で解決する。

1. 領域ルートの実パスに相対パスを結合する。
2. そのパスから親へたどり、**リンクをたどらずに**存在する最も近い祖先（対象自身を含む）を探す。リンク先のないシンボリックリンクも「存在する」とみなす。領域ルートまでたどっても見つからなければ、`SpaceIoException`（原因 `NoSuchFileException`）。
3. 見つかった祖先を、リンクをたどって実パスに解決する。リンク先が存在しない（リンク先のないシンボリックリンクを含む）ために解決できなければ `SpaceAccessDeniedException`。そのほかの I/O エラーは `SpaceIoException`。
4. 解決した実パスに、たどった残りの要素を結合する。
5. 結果が領域ルートの実パス配下（同じを含む。要素単位の前方一致）になければ `SpaceAccessDeniedException`。

この解決を「リンクをたどる解決」と呼ぶ。`listFiles`・読み込み・書き込み・`createDirectories`・copy / move の送信先に使う。

* 領域内を指すシンボリックリンクは、たどって使える（領域内のリンク経由の読み書き・一覧ができる）。
* 領域外（親ディレクトリ、別の基底ディレクトリ、別の領域、OS の領域）を指すリンクを経由する操作は、ファイルを指すものもディレクトリを指すものも拒否する。
* 新規作成の対象の親がリンクで領域外を指す場合も拒否する（途中のディレクトリがまだない場合を含む）。
* リンク先が存在しないシンボリックリンクは、領域内を指すものも含めて、書き込み・読み込みの対象や経路として拒否する。
* 書き込みのストリームと読み込みのストリームは `NOFOLLOW_LINKS` を付けて開く。

### 6.3 対象自体の解決（`delete` と copy / move の送信元）

`delete` の対象と copy / move の送信元は、末尾の要素をたどらずに解決する。

1. 相対パスが空文字なら領域ルートの実パスを返す。
2. 末尾の要素が `.` または `..` なら `InvalidSpacePathException`。
3. 親の相対パスを 6.2 の手順で解決し、末尾の要素を結合する。
4. 結果が領域ルートの実パス配下になければ `SpaceAccessDeniedException`。

* `delete` の対象がシンボリックリンクなら、リンク自体だけを削除する。リンク先は、領域外を指していても残る。
* copy / move の送信元自体がシンボリックリンクなら `SpaceAccessDeniedException`。
* 送信元がディレクトリなら、配下のシンボリックリンク（領域内を指すものも含む）があれば `SpaceAccessDeniedException`（7.7、7.8）。

### 6.4 通常のファイルでない対象

基盤が扱う対象は、通常のファイルとディレクトリだけである。

| 操作 | 振る舞い |
|---|---|
| `newInputStream` / `readAllBytes` | 解決後の実パスの属性をリンクをたどらずに読み、通常のファイルでなければ `SpaceAccessDeniedException`。開く前に判定するので、FIFO でもブロックしない。領域内のリンクが FIFO を指す場合も拒否する |
| `newOutputStream` / `write` | 対象が既にあり、通常のファイルでなければ（ディレクトリ・FIFO・デバイスなど）`SpaceAccessDeniedException` |
| `listFiles` | 通常のファイルでもディレクトリでもない要素は一覧に含めない |
| `copy`（と `move` の別ファイルシステム用のコピー） | コピーの走査で通常のファイルでないものに当たると `SpaceIoException`（原因 `FileSystemException`） |
| `delete` | 通常のファイルでないものも削除できる |

### 6.5 一覧から除く名前

`listFiles` は、直下の要素のうち次のものを一覧に含めない。

* シンボリックリンク
* 通常のファイルでもディレクトリでもないもの
* 予約接頭辞で始まる名前（大文字小文字を区別しない）
* `SpacePath` で表せない名前（6.1 の規則に違反する名前。バックスラッシュを含む名前など）

### 6.6 検証を経ない `SpacePath` への防御

次の 3 段で、検証を経ない相対パスを持つ `SpacePath` が領域ルートやその外に届かないようにする。

1. `SpacePath` は `sealed` であり、実装は基盤の中の 1 つに限る。外部からの独自実装はコンパイルできない。
2. `FileSpaceManager` は、受け取ったすべての `SpacePath`（直接操作・一覧・copy / move の送信元と送信先）の相対パスを 6.1 の規則で検証し直し、違反なら `InvalidSpacePathException` を投げる。
3. 6.3 の解決は、末尾の要素が `.` または `..` なら `InvalidSpacePathException` を投げる。

いずれの場合も、領域ルートとその中身、領域外は変わらない。

### 6.7 領域ルートの保護

* `delete` の対象が領域ルート（相対パスが空文字、または解決結果が領域ルート）なら `SpaceAccessDeniedException`。サブパスが空文字の領域（基底ディレクトリ自体が領域ルート）も同じである。
* `move` の送信元が領域ルートなら `SpaceAccessDeniedException`。許可ルールがあっても同じである。
* `newOutputStream` / `write` の対象が領域ルートなら `SpaceAccessDeniedException`（ディレクトリなので通常のファイルでない）。
* `copy` の送信先が領域ルートなら、既に存在するので `SpaceIoException`。

---

## 7. ファイル操作の意味

### 7.1 `listFiles`

* 対象をリンクをたどって解決し（6.2）、存在しなければ `SpaceIoException`（原因 `NoSuchFileException`）、ディレクトリでなければ `SpaceIoException`（原因 `NotDirectoryException`）。
* 直下の要素だけを返す（再帰しない）。各要素の属性はリンクをたどらずに読む。
* 6.5 の要素を除く。
* 通常のファイルは `EntryType.FILE` と大きさ（バイト数）、ディレクトリは `EntryType.DIRECTORY` と `0`。
* 各要素の `path()` は `directory.resolve(名前)`。
* 名前（`fileName()`）の `String` の自然順（昇順）で並べる。
* 返すリストは変更不可である。

### 7.2 `newInputStream`

* 6.2 で解決した実パスを、6.4 の検査の後に `NOFOLLOW_LINKS` で開く。
* 存在しない対象は `SpaceIoException`。

### 7.3 `readAllBytes`

* 上限は `Integer.MAX_VALUE - 8` バイトである。
* 読む前に、6.4 の検査で読んだ属性の大きさを見る。上限を超えていれば読まずに `SpaceIoException` を投げる。原因には理由を書いた `IOException` を付ける。
* 読むときは上限のバイト数まで読み、さらに 1 バイト読めた場合（大きさを見てから読み終わるまでにファイルが伸びて上限を超えた場合）は、打ち切って `SpaceIoException` を投げる。`OutOfMemoryError` にはしない。
* 上限を引数に取る公開メソッドはない。

### 7.4 `newOutputStream`

* 6.2 で解決した実パスに対して、6.4 の検査を行う。
* 対象の親ディレクトリがなければ作る（途中も含む）。
* `overwrite` が true：`CREATE`・`TRUNCATE_EXISTING`・`WRITE`・`NOFOLLOW_LINKS` で開く。既存のファイルはその場で切り詰めるので、ファイルの実体（権限・所有者・ほかのハードリンク）は変わらない。
* `overwrite` が false：`CREATE_NEW`・`WRITE`・`NOFOLLOW_LINKS` で開く。既にあれば `SpaceIoException`（原因 `FileAlreadyExistsException`）。
* 書いている途中の内容は、対象の名前でそのまま見える。

### 7.5 `write`

1. `data` が null なら `NullPointerException`（ほかのどの検査よりも先）。
2. 直接操作の共通の検査（3.5）と 6.2 の解決を行う。
3. 対象が既にあり、通常のファイルでなければ `SpaceAccessDeniedException`。対象が領域ルートなら `SpaceAccessDeniedException`。
4. 対象の親ディレクトリを作る（失敗は `SpaceIoException`）。
5. 対象（解決後の実パス）と同じディレクトリに、一時名 `.filespace-tmp-<UUID>` で `CREATE_NEW`・`WRITE`・`NOFOLLOW_LINKS` を付けて `data` をすべて書く。
6. 確定する。
   * `overwrite` が false：7.7 のファイルの付け替え（「無ければ作る」ハードリンク、使えなければ存在確認とアトミックな移動）で確定する。対象が既にあれば `SpaceIoException`（「既にファイルがあります」、原因 `FileAlreadyExistsException`）とし、既存の内容は変えない。
   * `overwrite` が true：一時名を対象へアトミックな移動（`ATOMIC_MOVE`）で移し、既存のファイルを置き換える。対象がなければ作る。アトミックに移動できない（`AtomicMoveNotSupportedException` を含むすべての `IOException`）場合は `SpaceIoException` とし、既存の内容は変えない。アトミックでない書き方には切り替えない。
7. 5〜6 で失敗した場合は、一時名のファイルを削除してから例外を投げる。削除の失敗は、投げる例外の suppressed に加える。対象の名前にあるものには触れない。

* 読む側は、対象の名前で書きかけの内容を見ない。
* `overwrite` が true の置き換えでは、対象の名前は新しいファイル（新しい inode）を指す。既存のファイルの権限・所有者・ほかのハードリンクは引き継がない。
* 対象が領域内のシンボリックリンクなら、リンク先のディレクトリに一時名を作り、リンク先のファイルを置き換える。リンク自体は残る。
* 同じ対象に同時に `write(..., true)` した場合は、最後に確定したものが残る。途中の内容は見えない。
* `fsync` はしない。

### 7.6 `createDirectories` と `delete`

**`createDirectories`**：6.2 で解決した実パスに、途中のディレクトリも含めて作る。既にディレクトリなら何もしない。

**`delete`**

1. 相対パスが空文字なら `SpaceAccessDeniedException`（領域ルート）。
2. 6.3 で対象自体を解決する。結果が領域ルートなら `SpaceAccessDeniedException`。
3. リンクをたどらずに存在を確かめ、なければ `SpaceIoException`（原因 `NoSuchFileException`）。
4. 対象がシンボリックリンク、またはディレクトリでなければ、それ自体を削除する。
5. ディレクトリなら、配下ごと削除する。配下のシンボリックリンクはたどらず、リンク自体を削除する。
6. 削除に失敗すれば `SpaceIoException`。途中まで削除した分は戻さない。

### 7.7 `copy`

**前段**

1. 5.5 の判定（`COPY`）。
2. 送信元を 6.3 で解決する。リンクをたどらずに存在を確かめ、なければ `SpaceIoException`（原因 `NoSuchFileException`）。シンボリックリンクなら `SpaceAccessDeniedException`。
3. 送信先を 6.2 で解決する。解決結果が送信元と同じか送信元の配下なら `InvalidSpacePathException`。
4. 送信先がリンクをたどらずに存在すれば `SpaceIoException`（原因 `FileAlreadyExistsException`）。
5. 送信先の親ディレクトリを作る（失敗は `SpaceIoException`）。ここで作ったディレクトリは、以後に失敗しても残る。

**コピーと付け替え**

1. 送信先と同じディレクトリに、一時名 `.filespace-tmp-<UUID>` を決める。
2. 送信元を一時名へコピーする。ディレクトリなら配下を走査して再帰的にコピーする。走査の中で次を検査する。
   * 配下（送信元自身を除く）に予約接頭辞で始まる名前（ディレクトリ・ファイル）があれば `SpaceAccessDeniedException`。
   * シンボリックリンクがあれば `SpaceAccessDeniedException`。
   * 通常のファイルでないものがあれば `FileSystemException`（`SpaceIoException` として投げる）。
   * ファイルの内容は `NOFOLLOW_LINKS` でコピーする。属性の複製は保証しない。
3. 一時名のものを最終名へ付け替える。
   * **ファイル**：最終名を一時名のハードリンクとして「無ければ作る」形で作り、その後一時名を削除する。
     * 最終名が既にある（`FileAlreadyExistsException`）なら、方法を切り替えずに失敗する。
     * ハードリンクに対応していない（`UnsupportedOperationException`）、またはファイルシステムが拒否した（そのほかの `FileSystemException`）場合だけ、ディレクトリと同じ方法に切り替える。
     * ハードリンクを作った後に一時名を削除できなければ `SpaceIoException` を投げる。このとき最終名は完成している。
   * **ディレクトリ**：最終名がリンクをたどらずに存在しないことを確かめ（あれば `FileAlreadyExistsException`）、一時名を最終名へアトミックな移動（`ATOMIC_MOVE`）で移す。移動先に別のファイルが作られていた場合、POSIX では移動は失敗し、そのファイルは残る。Windows では、そのファイルを置き換える（11 章の既知の限界）。
4. 2〜3 で `IOException` または `RuntimeException` が起きた場合は、一時名のもの（ファイル、またはディレクトリの配下全体）が存在すれば削除してから、元の例外を投げる。削除の失敗は suppressed に加える。最終名にあるもの（別の主体が作ったものを含む）には触れない。`IOException` は `SpaceIoException`（原因はその `IOException`）として、`SpaceAccessDeniedException` はそのまま呼び出し側へ届く。

**保証**

* コピー中、送信先の最終名には何も現れない。付け替えの直前に、完成したものは一時名にあり、最終名にはまだ何もない。
* 失敗した場合、送信先のディレクトリに一時名のものは残らない（後始末の削除にも失敗した場合と、`Error` の場合を除く）。

### 7.8 `move`

1. 5.5 の判定（`MOVE`）。
2. 送信元の相対パスが空文字なら `SpaceAccessDeniedException`（領域ルート）。
3. 送信元を 6.3 で解決し、`copy` と同じく存在とリンクを検査する。解決結果が領域ルートなら `SpaceAccessDeniedException`。
4. 送信先を `copy` の前段 3〜5 と同じく解決・検査し、親ディレクトリを作る。
5. 送信元の配下（送信元自身を除く）を走査し、シンボリックリンクまたは予約接頭辞で始まる名前があれば `SpaceAccessDeniedException`。この時点では何も動かしていない。
6. 送信元を送信先へアトミックな移動（`ATOMIC_MOVE`）で移す。成功すれば終わる。
7. `AtomicMoveNotSupportedException`（別ファイルシステムなど）の場合だけ、次に切り替える。
   1. 7.7 の「コピーと付け替え」で送信先にコピーする。I/O の失敗なら `SpaceIoException`（「宛先には何も作っていません」）、走査の中の検査（リンク・予約接頭辞の名前）による拒否なら `SpaceAccessDeniedException` をそのまま投げる。どちらの場合も、送信先の最終名には何も作らず、一時名のものは削除し、送信元は残る。
   2. 送信元を配下ごと削除する（リンクはたどらない）。失敗すれば `SpaceIoException`（「宛先は残しています」）。送信先は完成したまま残り、送信元は一部が残りうる。データは失わない。
8. 6 でそのほかの `IOException` が起きた場合は、切り替えずに `SpaceIoException` を投げる。送信元は残り、送信先には何もできない。

### 7.9 予約接頭辞 `.filespace-tmp-`

* `copy`・`write`・`move` の別ファイルシステム用のコピーが作業中に使う一時名の接頭辞である。一時名は `.filespace-tmp-` に UUID を続けたものである。
* 判定は大文字小文字を区別しない前方一致である（`.FILESPACE-TMP-x`、`.Filespace-Tmp-x` も予約名）。
* 相対パスのいずれかの要素が予約接頭辞で始まれば `InvalidSpacePathException`（6.1）。
* `listFiles` は予約接頭辞で始まる名前を一覧に含めない（6.5）。
* copy / move の送信元の配下に予約接頭辞で始まる名前があれば `SpaceAccessDeniedException`（7.7、7.8）。

### 7.10 `close`

1. 既に閉じていれば何もしない。
2. 閉じた状態にする（以後の操作は 5.7 のとおり拒否する）。
3. 払い出しの記録にあるすべての一時領域について、存在すれば配下ごと削除する（リンクはたどらない）。1 つの削除に失敗しても、残りの削除を続ける。
4. 払い出しの記録を空にする。
5. 失敗があれば、最初の失敗の `IOException` を原因とする `SpaceIoException`（失敗の件数を文に含む）を投げ、2 件目以降を suppressed に加える。

* 機能ID領域・共用領域・実行領域は削除しない。実行領域の中身の削除は、利用側の操作とアプリの外による。
* 削除に失敗した一時領域は `@temp` の置き場に残り、以後は追跡しない。

### 7.11 `extension` と `baseName`

* `extension()`：`fileName()` の最後のドットより後ろの文字列（ドットを含めない）。次の場合は空文字。
  * ドットがない（`README`）
  * 最後のドットが先頭にある（`.hidden`）
  * 最後のドットが末尾にある（`a.`、`c...`）
  * 領域ルート（`fileName()` が空文字）
* `baseName()`：`extension()` が空文字なら `fileName()` そのもの。そうでなければ最後のドットより前の文字列。
* 拡張子があるとき、`baseName() + "." + extension()` は `fileName()` と等しい。
* 大文字と小文字は変えない。

| `fileName()` | `extension()` | `baseName()` |
|---|---|---|
| `report.csv` | `csv` | `report` |
| `archive.tar.gz` | `gz` | `archive.tar` |
| `IMAGE.PNG` | `PNG` | `IMAGE` |
| `README` | （空） | `README` |
| `.hidden` | （空） | `.hidden` |
| `.hidden.txt` | `txt` | `.hidden` |
| `a.` | （空） | `a.` |
| `c...` | （空） | `c...` |
| `a..b` | `b` | `a.` |
| （領域ルート） | （空） | （空） |

### 7.12 `backup`

**対象と退避先**

* 対象は 5.10 の判定を通った領域（機能ID領域・共用領域・実行領域）である。
* 退避先は、領域ルートの直下の `backup/<日時>` である。`<日時>` は、退避を始めたときの時刻をサーバーの既定のタイムゾーンで `yyyy-MM-dd_HHmmssSSS` の形にしたもの（年 4 桁、月日時分秒 2 桁、ミリ秒 3 桁。0 埋め。例 `2026-12-10_153012345`）。時刻は 1 回の退避で 1 回だけ取る。
* `backup` は普通のディレクトリである。一覧・読み取り・書き込み・削除・copy・move などのほかの操作は、`backup` とその配下をほかのディレクトリと同じに扱う。

**準備**（ここで失敗した場合は、項目を 1 つも移していない）

1. 領域ルートの直下の `backup` を、リンクをたどらずに調べる。ディレクトリでないもの（ファイル・シンボリックリンク・特殊ファイル）があれば `SpaceIoException`（原因 `NotDirectoryException`）。シンボリックリンクの `backup` はたどらない。
2. `backup` がなければ、ディレクトリとして作る。作ろうとしたときに別の主体が先に作っていた場合は、1 の検査をし直し、ディレクトリならそれを使う。作れなければ `SpaceIoException`。
3. 時計から時刻を取り、`<日時>` を決める。
4. 退避先 `backup/<日時>` を「なければ作る」1 回の操作で作る（確認と作成を分けない）。既にあれば `SpaceIoException`（原因 `FileAlreadyExistsException`）。作れなければ `SpaceIoException`。

**移し方**

領域ルートの配下を、シンボリックリンクをたどらずに深さ優先で歩き、各項目を退避先の同じ相対パスへ写す。歩く順番は決めない（結果は順番によらない）。

| 項目 | 扱い |
|---|---|
| ルートの直下の `backup` | 移さず、中にも入らない |
| 名前が予約接頭辞で始まる項目（どの階層でも。大文字小文字を区別しない） | 移さず、元に残す。ディレクトリなら中にも入らない |
| ディレクトリ | 元に残し、退避先の同じ相対パスにディレクトリを作ってから中に入る。中が空のディレクトリも作る。作るディレクトリは既定の属性で作り、元の権限・更新時刻は引き継がない |
| 通常のファイル | その項目を移す |
| シンボリックリンク | リンクそのものを移す。リンク先のディレクトリの中には入らず、リンク先には触れない |
| 特殊ファイル（FIFO など） | その項目を移す。中身は開かない |
| `SpacePath` で表せない名前の項目（6.1 の規則に違反する名前。バックスラッシュを含む名前など） | その項目を移す。名前の検査はしない |

* ルートより下の階層にある `backup` という名前のディレクトリ（例 `IN/backup`）は、普通のディレクトリとして扱う。
* 名前が `.` で始まる項目も、ほかの項目と同じに扱う。
* 退避の後、元の場所には、ディレクトリ（空になったもの）と、ルートの直下の `backup`、予約接頭辞で始まる名前の項目だけが残る。
* 退避の対象が 1 つもない領域でも、空の退避先を作って返す。

**別のファイルシステム**

ディレクトリ以外の項目は、まずアトミックな移動（`ATOMIC_MOVE`）で移す。`AtomicMoveNotSupportedException` の場合だけ、次のとおり切り替える。

| 項目 | 扱い |
|---|---|
| `SpacePath` で表せない名前の項目 | 失敗（原因 `FileSystemException`） |
| 通常のファイル | 7.7 の「コピーと付け替え」で退避先へコピーし（書きかけを見せない）、その後に元を削除する |
| シンボリックリンク | 退避先に、元と同じリンク先を指すリンクを作り、その後に元のリンクを削除する。リンク先は読まない |
| 特殊ファイル | 失敗（原因 `FileSystemException`） |

**途中の失敗**

* 退避先を作った後に失敗した場合（ディレクトリを作れない、移せない、歩けない、別のファイルシステムで移せない種類だった）は、そこで止め、残りの項目には触れない。それまでに移した項目は戻さない。作った退避先とその中のディレクトリも消さない。
* 例外は `SpaceIoException` で、文は `退避の途中で失敗しました。移した分は元に戻していません。退避先: <退避先の SpacePath>`。原因には失敗した操作の `IOException` を付ける。
* 通常のファイルのコピーは済んだが元を削除できなかった場合は、その項目が退避先と元の両方に残る。

**排他**

* 基盤はロックを取らない。退避の最中に別の主体が領域に書き込んだものが、退避されるか元に残るかはタイミングによる。

---

## 8. 例外体系

```
RuntimeException
 └─ SpaceException                    基盤の実行時の失敗の共通基底
     ├─ InvalidSpacePathException     相対パスの規則違反
     ├─ SpaceAccessDeniedException    権限違反・領域外への到達・扱わない対象
     └─ SpaceIoException              I/O エラー（原因の IOException を必ず持つ）
IllegalArgumentException             設定の不正（SpaceException の系統ではない）
NullPointerException                 null の引数（一部）
```

| 例外 | 使う場面 |
|---|---|
| `InvalidSpacePathException` | 相対パスが 6.1 の規則に違反（`Space#path`、`SpacePath#of` / `#resolve`、`SpacePathSupport#validate`、受け取った `SpacePath` の再検証）。末尾の要素が `.` / `..` の検証を経ない `SpacePath`（6.6）。copy / move の送信先が送信元自身またはその配下 |
| `SpaceAccessDeniedException` | 自領域でない・許可ルールがない・使ってよくない共用領域・同じ機能ID の別の実行の実行領域（第 5 章）。リンクなどによる領域外への到達、リンク先のないリンク（6.2）。領域ルートの削除・move・書き込み（6.7）。閉じたインスタンスの操作。設定にない機能ID・共用領域・実行領域の組、払い出していない一時領域。`@temp` が設定されていないときの `createTempSpace()`。機能ID が無効なときの `currentSpace()`。機能ID が無効、実行識別名が束縛されていない、または組が設定にないときの `currentRunSpace()`。通常のファイルでない対象の読み書き（6.4）。copy / move の送信元自体やその配下のシンボリックリンク、配下の予約接頭辞の名前。一時領域・自領域でない領域の `backup`（5.10） |
| `SpaceIoException` | I/O エラー。存在しない対象、既にある送信先・書き込み先、ディレクトリでない対象の一覧、`readAllBytes` の上限の超過、copy の配下の特殊ファイル、`close()` での一時領域の削除の失敗、初期化時にルートを作れない・実パスを解決できない場合。`backup` の、ディレクトリでない `backup`・既にある退避先・途中の失敗（7.12） |
| `IllegalArgumentException` | 第 4 章の設定の不正。初期化時の基底ディレクトリの不在、領域ルートが基底ディレクトリの外、領域ルートの重なり。値の record の空文字の ID、`SpaceEntry` の負の大きさ |
| `NullPointerException` | `write` の `data`、`SpacePath` 引数そのもの、`backup` の `space`、`SpacePath.of` / `root` の `space`、領域の record の null の ID（`RunSpace` の `functionId` / `runName` を含む）、`SharedSpaceDefinition` の `id` / `functionIds`、`SpaceIoException` の `cause`、`TransferPolicy#from` / `#allows` の null |

* `SpaceIoException#getCause()` の戻り値の型は `IOException` で、null にならない。I/O の失敗でない拒否（`readAllBytes` の上限の超過など）でも、理由を書いた `IOException` を原因に付ける。
* 例外の文には `SpacePath#toString()` の形（`<領域ID>:/<相対パス>`）で対象を書く。共用領域の拒否の文は 5.8、実行領域の拒否の文は 5.9、退避の拒否の文は 5.10 による。

---

## 9. 非機能要件

### 9.1 実行環境と配布

| 項目 | 内容 |
|---|---|
| Java | Java 25（Gradle のツールチェーンで指定） |
| ビルド | Gradle Wrapper（`gradlew`）。プラグインは `java-library`、`java-test-fixtures`、`net.ltgt.errorprone`、`com.diffplug.spotless`、`jacoco` |
| 座標 | `cherry.filespace:java-file-space-manager:0.2.0`（`group = "cherry.filespace"`、`version = "0.2.0"`、`rootProject.name = "java-file-space-manager"`） |
| 実行時の依存 | JSpecify（`org.jspecify:jspecify:1.0.1`）だけ。`api` で依存する |
| `testFixtures` の依存 | ArchUnit（`com.tngtech.archunit:archunit-junit5:1.5.1`）を `testFixturesApi` で依存する |
| コンパイル時だけの依存 | Error Prone（`error_prone_core:2.53.0`）、NullAway（`nullaway:0.14.4`） |
| テスト | JUnit（`junit-bom:6.1.3`。JUnit Jupiter） |
| ソースの文字コード | UTF-8 |

### 9.2 スレッドと同時実行

* `FileSpaces`・`TransferPolicy`・設定の record は不変で、スレッド間で共有できる。
* `FileSpaceManager` はスレッドセーフでない。1 つのインスタンスは 1 スレッドから使う。
* 機能ID と実行識別名の束縛（`ScopedValue`）は、同じスレッド内の呼び出しにだけ伝わる。スコープを抜けると束縛は消える。別のスレッドへは伝わらない。
* 同じ機能ID の実行を、別々のスレッドでそれぞれの実行識別名を束縛して並行に動かすと、各実行は自分の実行領域だけを使い、相手の実行領域を使えない。
* 仮想スレッドでもプラットフォームスレッドでも同じように動く。
* 基盤はロックを取らない。

### 9.3 null の扱い

* `cherry.filespace` と `cherry.filespace.config` の `package-info.java` に `@NullMarked`（`org.jspecify.annotations.NullMarked`）を付ける。注釈のない引数・戻り値・フィールドは null を取らない。
* 公開 API に null を取りうる引数・戻り値はない。値がないことは `Optional` で表す（`FileSpacesConfig#tempSpace()`、`SpacePath#parent()`）。内部で null を取りうる箇所には `@Nullable` を付ける。
* NullAway を使わない利用者のために、引数の null は実行時にも拒否する（第 3 章・第 4 章・第 8 章の例外）。

### 9.4 ビルド時の検査

| 検査 | 内容 |
|---|---|
| javac | すべてのソースセットで `-Xlint:all -Werror`。警告はビルドの失敗になる |
| Error Prone | 標準チェックを、本体・`testFixtures`・テストのすべてで有効にする。無効にするチェックはない |
| NullAway | 本体（`compileJava`）だけで有効。`-Xep:NullAway:ERROR`、`-XepOpt:NullAway:OnlyNullMarked=true`、`-XepOpt:NullAway:JSpecifyMode=true`。`testFixtures` とテストでは `-Xep:NullAway:OFF`。NullAway が効いていることを、同じ設定で違反のあるソースと違反のないソースをコンパイルするテストで確かめる |
| Spotless | `licenseHeader` の手順だけを置き、コードの整形はしない。対象は、すべての Java のソースセット（`package-info.java` を含む）、`src/test/resources/nullaway-probe/**/*.java`、ルートの `*.gradle.kts`。ヘッダは Apache License 2.0 の付録の定型文で、著作権表示は `Copyright <年> agwlvssainokuni`。年は 4 桁の西暦ならどの年でも確認に通る。`spotlessCheck` は `check` に含まれる |
| JaCoCo | 版 `0.8.16`。`test` の後に必ず報告（HTML と XML）を作る。報告の対象は本体のクラスだけ。下限の検査は設定しない |

### 9.5 利用側に配る ArchUnit ルール

`testFixtures` に `cherry.filespace.archunit.FileSpaceArchRules` を置き、`public static final ArchRule NO_DIRECT_FILE_ACCESS` を公開する。インスタンスは作らない。

* **対象**：パッケージが `cherry.filespace`・`cherry.filespace.config` のどちらとも完全に一致しないクラス（サブパッケージは対象に入る）。
* **禁止**：次の型への依存（呼び出し、生成、フィールドの参照、引数・戻り値・フィールドの型、継承を含む）と、`java.nio.file.Path` の `toFile`・`toRealPath` の呼び出し。
  * `java.nio.file.Files`、`java.nio.file.FileSystems`、`java.nio.file.spi.FileSystemProvider`
  * `java.io.File`、`java.io.FileInputStream`、`java.io.FileOutputStream`、`java.io.FileReader`、`java.io.FileWriter`、`java.io.RandomAccessFile`
  * `java.nio.channels.FileChannel`、`java.nio.channels.AsynchronousFileChannel`
* **許可**：`Path` 型を引数・フィールド・戻り値に持つこと。`Path.of`、`Path#resolve` など、ほかの `Path` の操作。
* 説明文は「基盤（cherry.filespace）の外のクラスはファイル API を直接使ってはならない」、理由は「ファイルの操作を基盤の領域に限り、パスのトラバーサル対策を迂回させないため」。違反のメッセージには、説明文、違反したクラスの名前、使った API の名前が含まれる。
* 検査対象が 0 件でも失敗しない（`allowEmptyShould(true)`）。
* ルールのクラス自身はファイル API に依存しない（禁止する型は完全修飾名の文字列で指定する）。

### 9.6 組み込みの事例

`examples/spring-boot-sample` に、Spring Boot（MVC）のアプリに組み込む事例がある。事例は本体とは別のビルドであり、この仕様の対象ではない。

---

## 10. 受け入れ基準

作り直した実装は、次のすべてを満たさなければならない。各項目は、記載の操作を行い、記載の結果になれば合格である。特記がなければ、機能ID `FUNC_INGEST` を束縛し、送信先の例として機能ID領域 `FUNC_SFTP_A_ROOT`（`FUNC_INGEST` との間に copy / move のルールあり）を使う。

### 10.1 トラバーサル攻撃

1. 相対パス `../`、`../secret.txt`、`../../outside/secret.txt`、`a/../../secret.txt`、`..` は、`Space#path` でも `SpacePath#resolve` でも `InvalidSpacePathException` になる。
2. `%2e%2e%2fsecret.txt`、`%2e%2e/%2e%2e/outside/secret.txt`、`..%2f..%2fsecret.txt`、`%2e%2e%5csecret.txt`、`a%2f%2e%2e%2f%2e%2e%2fsecret.txt` を URL デコードした値は `InvalidSpacePathException` になる。
3. `/etc/passwd`、`/`、`//server/share` は `InvalidSpacePathException` になる。
4. `a/../b`、`./a`、`a//b`、`a/`、`a\b`、`.`、`a/..`、`a/.`、`//`、`a\0b` は `InvalidSpacePathException` になる。`a..b/.hidden/c...` は受理される。
5. 領域外のファイルを指す領域内のリンクに対する `newInputStream`・`newOutputStream`・それを送信元とする `copy` は `SpaceAccessDeniedException` になり、領域外のファイルは変わらない。
6. 領域外のディレクトリを指す領域内のリンク `evildir` について、`evildir/secret.txt` の読み書き・`delete`・copy / move の送信元、`evildir` の `listFiles` は `SpaceAccessDeniedException` になる。
7. `evildir/new.txt`、`evildir/sub/deeper/new.txt` への `newOutputStream`、`evildir/x/y` の `createDirectories`、`evildir/copied.txt` を送信先とする copy は `SpaceAccessDeniedException` になり、領域外に何も作られない。
8. 領域外の存在しないパスを指すリンクへの `newOutputStream`（`overwrite` が true でも false でも）は `SpaceAccessDeniedException` になり、領域外に何も作られない。
9. 別の基底ディレクトリの領域を指すリンク経由の読み込み・書き込み・削除は `SpaceAccessDeniedException` になり、相手の領域は変わらない。
10. 領域ルートの親を指すリンク（`up -> ..`）経由の `listFiles`・書き込みは `SpaceAccessDeniedException` になる。
11. 配下に領域外を指すリンクを含むディレクトリの copy / move は `SpaceAccessDeniedException` になり、送信先には何も残らず、送信元は残る。
12. 他の機能ID領域への `newOutputStream`（既存・新規）と `delete` は `SpaceAccessDeniedException` になり、相手の領域は変わらない。
13. 無関係な 2 つの機能ID領域の間（`FUNC_SFTP_B_OUT` として束縛し、`FUNC_INGEST` → `FUNC_SFTP_A_ROOT`）の copy / move は `SpaceAccessDeniedException` になる。
14. 他のインスタンスが払い出した一時領域への読み込み・書き込み・削除・copy の送信元・move の送信先は `SpaceAccessDeniedException` になり、その一時領域は変わらない。
15. サブパスが空文字の領域（基底ディレクトリ自体が領域ルート）の `delete(rootPath())` と、許可ルールがあっても `move(rootPath(), ...)` は `SpaceAccessDeniedException` になり、領域ルートと中身、ほかの基底ディレクトリは残る。
16. 領域内に置かれた、領域外のファイルを指すリンクと領域外のディレクトリを指すリンクを `delete` すると、リンクだけが消え、リンク先は残る。
17. 領域内を指すリンク（ファイル・ディレクトリ）経由で読み込みと `listFiles` ができ、ディレクトリを指すリンクの `delete` はリンクだけを消す。

### 10.2 操作の許可

1. 自分の機能ID領域・自分の一時領域・使ってよい共用領域では、一覧・読み込み・書き込み（ストリームと `write`）・ディレクトリ作成・削除のすべてができる。
2. 他の機能ID領域への直接操作（読み込み・書き込み・ディレクトリ作成・削除）は `SpaceAccessDeniedException` になる。
3. 他の機能ID領域の `listFiles` は、現在の機能ID との間に（どちらかの向きに）ルールがあればでき、なければ `SpaceAccessDeniedException` になる。
4. 一時領域を払い出していても、機能ID が束縛されていなければ、他の機能ID領域の `listFiles` は `SpaceAccessDeniedException` になる。
5. 使ってよい機能ID の処理どうしは、共用領域の同じファイルを読み、互いに上書き・削除できる。
6. 共用領域の権限は共用領域ごとに判定される（ある共用領域を使ってよくても、別の共用領域は使えない）。
7. `new SharedSpace(id)` で手作りしたハンドルでも、使ってよい機能ID なら操作できる。
8. 使ってよくない機能ID、束縛なし、設定にない機能ID の処理では、共用領域の一覧を含むすべての操作が `SpaceAccessDeniedException` になる（その機能ID との間に許可ルールがあっても一覧できない）。
9. 設定にない ID で手作りした `SharedSpace` は、使ってよい機能ID の処理でもすべての操作が `SpaceAccessDeniedException`（拒否の文は 5.8 の文）になり、ディレクトリは作られない。
10. 共用領域の拒否の文は、5.8 の 2 つの文のとおりであり、使ってよい機能ID の名前と実際のパスを含まない。
11. 共用領域のルートは削除できず、`close()` の後も共用領域の中身は残る。
12. `currentSpace()` は束縛した機能ID の領域を返し、束縛なし・設定にない機能ID では `SpaceAccessDeniedException` になる。
13. 機能ID を束縛していない処理では、自分の機能ID領域も自領域にならない（直接操作が拒否される）。
14. `space(id)` は設定にある機能ID のハンドルを返し、設定にない ID・共用領域 ID では `SpaceAccessDeniedException` になる。
15. `sharedSpace(id)` は、設定にある共用領域 ID なら、使ってよくない機能ID・束縛なしでもハンドルを返す。設定にない ID・機能ID・`@temp`・null では `SpaceAccessDeniedException`（「設定にない共用領域です: <id>」）になる。
16. `new SharedSpace(null)` は `NullPointerException`、`new SharedSpace("")` は `IllegalArgumentException` になる。`new SharedSpace("A")` と `new FunctionSpace("A")` は等しくない。
17. 閉じたインスタンスでは、`createTempSpace`・`sharedSpace`・`space`・`currentSpace`・`currentRunSpace`・`runSpace` と、すべての領域の操作が `SpaceAccessDeniedException` になる。
18. 機能ID と実行識別名を束縛した処理は、自分の実行領域で、一覧・読み込み・書き込み（ストリームと `write`）・ディレクトリ作成・削除のすべてができる。
19. 機能ID だけを束縛した処理は、その機能ID のすべての実行領域で、すべての直接操作と一覧ができる。
20. 実行識別名を束縛した処理では、同じ機能ID の別の実行の実行領域への一覧を含むすべての操作が `SpaceAccessDeniedException`（5.9 の文）になり、その実行領域は変わらない。
21. 設定にない実行識別名を束縛した処理では、その機能ID のどの実行領域も使えない。機能ID領域は今までどおり使える。
22. 機能ID が束縛されていない、または設定にない処理では、実行識別名を束縛していても、どの実行領域も使えない。
23. 設定にない組で手作りした `RunSpace` は、持ち主の機能ID の処理でも、すべての操作が `SpaceAccessDeniedException` になり、ディレクトリは作られない。
24. 他の機能ID の実行領域への直接の読み書きは、許可ルールがあっても `SpaceAccessDeniedException` になる。他の機能ID の実行領域の `listFiles` は、その機能ID との間に（どちらかの向きに）ルールがあればでき、なければ `SpaceAccessDeniedException` になる。
25. `currentRunSpace()` は、束縛した機能ID と実行識別名の組の実行領域を返す。束縛なし、機能ID だけ、実行識別名だけ、設定にない機能ID、設定にない組、空文字・`/` を含む実行識別名では `SpaceAccessDeniedException` になる。
26. `runSpace(functionId, runName)` は、設定にある組なら束縛によらずハンドルを返す。設定にない組・null では `SpaceAccessDeniedException`（「設定にない実行領域です: <機能ID>/<実行識別名>」）になる。
27. `new RunSpace(null, r)`・`new RunSpace(f, null)` は `NullPointerException`、空文字と `/` を含む実行識別名は `IllegalArgumentException` になる。`id()` は `<機能ID>/<実行識別名>`、`SpacePath#toString` は `<機能ID>/<実行識別名>:/<相対パス>` を返す。
28. 実行領域のルートは削除・move の送信元・書き込みができず（`SpaceAccessDeniedException`）、ルートを送信先にした copy は既に存在するので `SpaceIoException` になる。`close()` の後も実行領域の中身は残る。
29. 実行領域の拒否の文は、実際のパスを含まない。

### 10.3 転送の判定

1. 明示ルールのとおりに許可・拒否される（`FUNC_INGEST → FUNC_SFTP_B_OUT` が `COPY` だけなら `move` は拒否、逆向きは拒否）。
2. 自分の一時領域どうし、自分の一時領域 ⇔ 自分の機能ID領域 は、ルールなしで copy / move できる。
3. 自分の一時領域 → 他の機能ID領域 X は `(現在の機能ID → X)` のルールで、X → 自分の一時領域 は `(X → 現在の機能ID)` のルールで判定される。別の機能ID の処理では、同じ一時領域からの転送の可否がその機能ID のルールで変わる。
4. 機能ID が束縛されていなければ、自分の一時領域どうしの copy / move だけができ、一時領域と機能ID領域の間は `SpaceAccessDeniedException` になる。
5. 他のインスタンスの一時領域が送信元または送信先に含まれれば、ルールの有無によらず `SpaceAccessDeniedException` になる。
6. 共用領域 ⇔ 自分の機能ID領域、共用領域 ⇔ 自分の一時領域、使ってよい共用領域どうし、同じ共用領域の中は、ルールなしで copy / move できる。
7. 共用領域 → 他の機能ID領域 X は `(現在の機能ID → X)` のルールで、X → 共用領域 は `(X → 現在の機能ID)` のルールで判定される。
8. 使ってよくない共用領域が送信元・送信先のどちらにあっても `SpaceAccessDeniedException` になる。
9. 共用領域が絡む転送は、束縛なし・設定にない機能ID では `SpaceAccessDeniedException` になる。
10. 設定にない機能ID の `FunctionSpace`、設定にない ID の `SharedSpace` を送信元・送信先にした転送は `SpaceAccessDeniedException` になる。
11. 閉じたインスタンスの copy / move は `SpaceAccessDeniedException` になる。
12. `TransferPolicy` は `@temp` を含むルールを持たない（`allows("@temp", ...)`・`hasAnyRule("@temp", ...)` は false）。同じ `(送信元, 送信先)` のルールは操作の和集合にまとめられる。`hasAnyRule` は向きを問わない。
13. 機能ID と実行識別名を束縛した処理では、自分の実行領域 ⇔ 自分の機能ID領域・自分の一時領域・使ってよい共用領域 は、許可ルールが 1 つもなくても copy / move できる。
14. 実行識別名を束縛した処理では、自分の実行領域 ⇔ 同じ機能ID の別の実行の実行領域、自分の機能ID領域 ⇔ 同じ機能ID の別の実行の実行領域 は、①'' の文（5.9）で `SpaceAccessDeniedException` になる。設定にない実行識別名を束縛した場合も、自分の機能ID領域 ⇔ その機能ID の実行領域 は同じく拒否される。
15. 機能ID だけを束縛した処理では、その機能ID の実行領域どうし、実行領域 ⇔ 自分の機能ID領域 は、ルールなしで copy / move できる。
16. 他の機能ID X の実行領域との copy / move は、`F → X`・`X → F` のルールで判定される（実行識別名の束縛によらない）。拒否の文の判定用の ID は X であり、`X/<実行識別名>` ではない。
17. 機能ID が束縛されていなければ、自分の一時領域と実行領域の間は `SpaceAccessDeniedException` になる。
18. 設定にない組の実行領域を送信元・送信先にした転送は `SpaceAccessDeniedException` になる。

### 10.4 設定と初期化

1. `app` のない設定、基底ディレクトリ名の重複、`@temp` の 2 つ目の定義、領域ID の重複、未定義の基底ディレクトリの参照、未定義の領域ID を参照するルールは、構築時に `IllegalArgumentException` になる。
2. 送信元または送信先に `@temp` または共用領域 ID を書いたルールは、構築時に `IllegalArgumentException` になる。
3. サブパス `../escape`、`a/../b`、`/abs`、`a//b`、`a/`、`./a`、`a\b`、`.filespace-tmp-x` は `IllegalArgumentException` になる。
4. 同じ基底ディレクトリで重なるサブパス（同じ、祖先と子孫、空文字と任意）は `IllegalArgumentException` になる。`functions/A` と `functions/AB` は受理される。共用領域どうし、共用領域と機能ID領域・一時領域の重なりも同じである。
5. `new SpaceDefinition("TEMP2", "app", "t", true)` と `new SpaceDefinition("@temp", "app", "t", false)` は `IllegalArgumentException` になる。
6. `TransferRule` の空の操作集合と `TransferRule.of("A", "B")` は `IllegalArgumentException` になる。`TransferRule.of("A", "B", MOVE, COPY).actions()` は `{COPY, MOVE}` と等しい。
7. 設定の各リストは変更できない。3 引数のコンストラクタの `sharedSpaces()` は空である。
8. 共用領域 ID `""`、`s/1`、`/s1`、`@s1`、`@temp` は `IllegalArgumentException`、null の ID と null の集合は `NullPointerException` になる。空の集合と null の要素を含む集合は `IllegalArgumentException` になる。使ってよい機能ID の集合は複製され、元の集合を変えても影響しない。
9. 使ってよい機能ID に `unknown`、`@temp`、共用領域 ID を含む設定は `IllegalArgumentException` になる。
10. `initialize` は、存在しない領域ルートを作り、既にあるルートをそのまま使う。
11. 存在しない基底ディレクトリ、ファイルである基底ディレクトリは `IllegalArgumentException` になる。
12. サブパスの途中がリンクで基底ディレクトリの外を指す設定（共用領域を含む）は `IllegalArgumentException` になる。
13. 重なる 2 つの基底ディレクトリにそれぞれ置いた領域、リンクで別の領域のルートの中を指す共用領域のルートは、`IllegalArgumentException` になる。
14. 実行領域の定義の空の機能ID・実行識別名・基底ディレクトリ名と null、`/` を含む実行識別名、null と規則違反のサブパスは `IllegalArgumentException` になる。
15. 実行領域の機能ID に `unknown`、`@temp`、共用領域 ID を書いた設定、同じ組の 2 つ目の定義、未定義の基底ディレクトリの参照は `IllegalArgumentException` になる。別の機能ID の同じ実行識別名は受理される。
16. 実行領域と、ほかの実行領域・機能ID領域・一時領域・共用領域の重なるサブパス（同じ、祖先と子孫、空文字と任意）は `IllegalArgumentException` になる。
17. 許可ルールの送信元・送信先に実行領域の ID（`F/R`）を書いた設定は、未定義の領域ID として `IllegalArgumentException` になる。
18. 設定の `runSpaces()` は変更できず、渡したリストを後で変えても影響しない。3 引数と 4 引数のコンストラクタの `runSpaces()` は空である。
19. `initialize` は実行領域のルートを作り、既にあるルートとその中身をそのまま使う。リンクで基底ディレクトリの外を指すルール、リンクでほかの領域（ほかの実行領域を含む）のルートと重なるルートは `IllegalArgumentException` になる。

### 10.5 ファイル操作の意味

1. `listFiles` は名前の昇順で、種別と大きさ（ディレクトリは 0）を返し、シンボリックリンクを含めない。存在しないディレクトリ・ファイルを指定すると `SpaceIoException` になる。
2. `newOutputStream` は親ディレクトリを作る。`overwrite` が false で既にあれば `SpaceIoException`、true なら内容を置き換える。
3. 存在しないファイル、ディレクトリの `newInputStream` は失敗する（前者は `SpaceIoException`、後者は `SpaceAccessDeniedException`）。
4. `createDirectories` は途中のディレクトリを作る。`delete` はファイルとディレクトリ（配下ごと）を削除する。
5. `readAllBytes` はバイナリの内容をそのまま返し、空のファイルでは長さ 0 の配列を返す。他の機能ID領域・領域外を指すリンク・ディレクトリは `SpaceAccessDeniedException`、存在しないファイルは `SpaceIoException` になる。
6. 上限を超える大きさのファイルの `readAllBytes` は、読まずに `SpaceIoException`（原因 `IOException`）になる。読む途中で上限を超えた場合も `SpaceIoException` になる。
7. `write` で書いた内容を `readAllBytes` で読むと同じ内容になる。長さ 0 の配列は空のファイルになる。`overwrite` が false で既にあれば `SpaceIoException` で既存の内容は変わらない。true なら置き換わる。
8. `write(..., true)` の対象が領域内のリンクなら、リンク先のファイルが置き換わり、リンクは残る。
9. `write` の `data` が null なら、権限のない領域を指していても `NullPointerException` になる。
10. `write(..., true)` でアトミックな移動ができない場合は `SpaceIoException` になり、既存の内容は変わらず、一時名のファイルは残らない。
11. ファイルの copy は親ディレクトリを作る。ディレクトリの copy は配下ごとコピーする。
12. 既にある送信先への copy / move は `SpaceIoException` になる。存在しない送信元の copy は `SpaceIoException` になる。
13. 送信元がシンボリックリンクの copy / move は `SpaceAccessDeniedException` になる。
14. ディレクトリを自分自身の配下へ copy / move すると `InvalidSpacePathException` になる。
15. move はファイルとディレクトリを移し、送信元はなくなる。
16. 別ファイルシステム（アトミックな移動ができない）の move は、コピーしてから元を削除し、結果は通常の move と同じになる。
17. 別ファイルシステムの move のコピーの段階が失敗すると、送信先の最終名はなく、一時名のものも残らず、送信元は残る。元の削除の段階が失敗すると、送信先は完成したまま残る。
18. アトミックな移動が `AtomicMoveNotSupportedException` 以外の `IOException` で失敗すると、切り替えずに `SpaceIoException` になり、送信元は残り、送信先はない。
19. `extension()` と `baseName()` は 7.11 の表のとおりの値を返す。

### 10.6 アトミック性

1. ファイルとディレクトリの copy の後、送信先のディレクトリに予約接頭辞で始まるものは残らない。
2. 付け替えの直前には、完成したものが送信先と同じディレクトリの予約接頭辞で始まる名前にあり、最終名にはまだ何もない。ファイルはハードリンク、ディレクトリはアトミックな移動で、それぞれ 1 回だけ付け替える。
3. ハードリンクに対応していない、またはファイルシステムがハードリンクを拒否した場合も、ファイルの copy は成功し、一時名のものは残らない。
4. ハードリンクの作成が「既にある」で失敗した場合は、方法を切り替えずに `SpaceIoException`（原因 `FileAlreadyExistsException`）になり、最終名は作られず、一時名のものは残らない。
5. 付け替えの直前に別の主体が最終名のファイルを作った場合、ファイルの copy（ハードリンクを使える場合も、使えない場合も）とディレクトリの copy は `SpaceIoException` になり、別の主体のファイルは変わらず、一時名のものは残らない。
6. ディレクトリの copy が途中で失敗した場合（読めないファイルなど）、最終名は作られず、一時名のものも残らない。
7. 別ファイルシステムの move も、一時名で完成させてから最終名に付け替え、その後に元を削除する。
8. `listFiles` は予約接頭辞で始まる名前を（大文字小文字を問わず）一覧に含めない。
9. 予約接頭辞で始まる要素を含む相対パス（大文字小文字を問わず）は `InvalidSpacePathException` になる。
10. 配下に予約接頭辞で始まる名前（大文字小文字を問わず）を含むディレクトリの copy / move は `SpaceAccessDeniedException` になる。copy の走査の途中で拒否した場合、消えるのは自分が作った一時名のものだけで、送信先のディレクトリにあったほかのものは残る。
11. 深い階層にあるシンボリックリンクも、copy の走査の中で拒否され、送信先には何も残らない。

### 10.7 特殊ファイル

1. 通常のファイルは引き続き読み書きできる。
2. ディレクトリに対する `newInputStream`・`newOutputStream` は `SpaceAccessDeniedException` になる。
3. 領域内の FIFO に対する `newInputStream`・`newOutputStream` は、ブロックせずに（数秒以内に）`SpaceAccessDeniedException` になる。
4. 領域内の FIFO を指す領域内のリンクに対しても同じである。

### 10.8 検証を経ない `SpacePath`

1. `SpacePath` は sealed であり、許可する実装は 1 つだけである。
2. 検証を経ない相対パス `..`、`a/..`、`.`、`a/.`、`/`、`a/`、`a//..`、`../FUNC_INGEST` を持つ `SpacePath` の `delete` は `InvalidSpacePathException` になり、領域ルートと中身は残る。
3. 同じく `..`、`a/..`、`.`、`a/.` を送信元とする move は `InvalidSpacePathException` になり、領域ルートと中身は残る。
4. `a/..` を送信元、`../escaped.txt` を送信先とする copy は `InvalidSpacePathException` になり、領域外に何も作られない。
5. `../escaped.txt`、`a/../keep.txt` への `newOutputStream`、`..` の `listFiles`、`a/../keep.txt` への `write` は `InvalidSpacePathException` になり、既存のファイルは切り詰められない。共用領域でも同じである。
6. 6.3 の解決は、末尾が `..`、`.` の相対パス（`..`、`a/..`、`.`、`a/b/..`）を `InvalidSpacePathException` で拒否し、`a/inner.txt`、`a..b`、`.hidden` は受理する。

### 10.9 同時実行と伝播

1. 1 つのインスタンスで複数の一時領域を払い出せ、`close()` ですべて削除される。
2. `close()` を 2 回呼んでも例外にならない。
3. 機能ID を束縛しなくても、一時領域を払い出して使える。
4. `close()` で一部の一時領域の削除に失敗すると、残りを削除したうえで `SpaceIoException`（原因 `IOException`）になる。再度の `close()` は何もせず、`createTempSpace()` は `SpaceAccessDeniedException` になる。
5. `@temp` を定義しない設定では、`createTempSpace()` は `SpaceAccessDeniedException` になる。
6. `ScopedValue` のスコープを抜けた後は、機能ID は束縛されていない。
7. 2 つのプラットフォームスレッドで異なる機能ID を束縛して同じ処理を行うと、それぞれ自分の機能ID領域にだけファイルを作る。
8. 仮想スレッドで動く HTTP サーバに、2 つの機能ID にまたがる多数のリクエスト（例：30 件）を同時に送ると、各リクエストが自分の機能ID を見て、自分の機能ID領域にだけファイルを作り、払い出した一時領域（例：60 個）がすべて削除される。
9. 同じ機能ID の 2 つの実行を、プラットフォームスレッドでも仮想スレッドでも、それぞれのスレッドで機能ID と実行識別名を束縛して並行に動かすと、各実行は自分の実行領域にだけファイルを作り、相手の実行領域を読めず、書けず、一覧できず、copy の送信先にもできない。

### 10.10 ビルドとルール

1. 実行時の依存は JSpecify だけである。
2. `NO_DIRECT_FILE_ACCESS` は、9.5 の禁止する型の使用（`Files`、`File`、`FileInputStream`、`FileChannel`、`FileSystems`、`FileSystemProvider` など）、`File` 型の引数、`Path#toFile`・`Path#toRealPath` の呼び出しを違反として報告し、その詳細にクラス名と API 名が出る。`Path.of` と `Path#resolve` だけを使うクラスでは違反にならない。
3. 基盤の本体のクラスと、ルールのクラス自身に当てると、違反は 0 件である。

### 10.11 退避

時計を固定した時刻（例：`Asia/Tokyo` の 2026-12-10 15:30:12.345）に差し替えて確かめる。

1. `backup(currentSpace())` は、領域の中のファイルを `backup/2026-12-10_153012345/` の下へ同じ相対パスで移し、`FUNC_INGEST:/backup/2026-12-10_153012345` を指す `SpacePath` を返す。入れ子のディレクトリと空のディレクトリは、退避先に作られ、元にも残る。
2. 名前が `.` で始まるファイル・ディレクトリも移る。
3. シンボリックリンクはリンクそのものが移り、リンク先（ファイル・ディレクトリ）は変わらない。FIFO と、バックスラッシュを含む名前のファイルも、その項目そのものが移る。
4. ルートの直下の `backup` とその配下は移らない。`IN/backup` は普通のディレクトリとして移る。
5. 予約接頭辞で始まる名前の項目（どの階層でも、大文字小文字を問わず）は移らず、元に残る。
6. 中身のない領域でも、空の退避先を作って返す。
7. 退避先は、既存の `listFiles`・`readAllBytes`・`delete` で一覧・読み取り・削除できる。
8. サブパスが空文字の機能ID領域、使ってよい共用領域、自分の実行領域を退避できる。機能ID だけを束縛した処理は、その機能ID のすべての実行領域を退避できる。
9. 他の機能ID の機能ID領域と実行領域は、許可ルールがあっても `SpaceAccessDeniedException` になる。使ってよくない共用領域（5.8 の文）、同じ機能ID の別の実行の実行領域（5.10 の文）、設定にない機能ID・共用領域・実行領域の組、機能ID の束縛なしも `SpaceAccessDeniedException` になる。いずれも `backup` は作られず、中身は変わらず、文に実際のパスを含まない。
10. 一時領域は、払い出したものでも、払い出していないものでも `SpaceAccessDeniedException` になり、中身は変わらない。
11. 閉じたインスタンスでは、`backup(null)` も `SpaceAccessDeniedException` になる。閉じていなければ `backup(null)` は `NullPointerException` になる。
12. 時計の時刻は 0 埋めの形になり（UTC の 2027-01-02 03:04:05.006 は `2027-01-02_030405006`）、時計のタイムゾーンで表される（同じ時刻の `Asia/Tokyo` は `2027-01-02_120405006`）。
13. 同じ時刻の 2 回目の退避は `SpaceIoException`（原因 `FileAlreadyExistsException`、文に退避先）になり、何も移さない。
14. ルートの直下の `backup` がファイル、またはシンボリックリンクなら `SpaceIoException`（原因 `NotDirectoryException`）になり、何も作らず何も移さない。リンク先にも何も作られない。
15. 2 件目の項目でアトミックな移動が `IOException` で失敗すると、`SpaceIoException`（文は 7.12 の途中の失敗の文、原因はその `IOException`）になる。1 件目は退避先に残り、残りの項目は元にある。
16. アトミックな移動ができない場合、通常のファイルはコピーしてから元が削除され、退避先に予約接頭辞で始まるものは残らない。シンボリックリンクは同じリンク先のリンクとして作り直され、元のリンクは削除される。FIFO とバックスラッシュを含む名前のファイルは `SpaceIoException`（原因 `FileSystemException`）になり、元に残る。
17. 退避先に作るディレクトリは、元のディレクトリの権限と更新時刻を引き継がない。

---

## 11. 対象外と既知の限界

* **検証と操作の間の競合（TOCTOU）**：検証してから操作するまでの間に、別のプロセスがディレクトリをリンクに差し替えたり、対象を FIFO などに差し替えたりすると、検証をすり抜けうる。基盤はこの競合を扱わない。脅威モデルは「領域の配下に書き込むのはこのアプリだけ」である。
* **一時領域の残骸**：`close()` で削除に失敗した一時領域、`close()` の前にプロセスが異常終了した場合の一時領域は `@temp` の置き場に残る。基盤は追跡も掃除もしない。
* **一時名の残骸**：copy・`write`・別ファイルシステムの move の途中でプロセスが異常終了した場合、`Error` が起きた場合、一時名の削除に失敗した場合は、`.filespace-tmp-` で始まるものが残る。基盤は追跡も掃除もしない。残骸のあるディレクトリとその祖先は、copy / move の送信元として拒否される。残骸は相対パスで指定できないが、それを含むディレクトリの `delete` で配下ごと消せる（領域ルートの直下を除く）。
* **一時名の削除の失敗**：ファイルの付け替えでハードリンクを作った後に一時名を削除できないと `SpaceIoException` になるが、送信先は完成している。別ファイルシステムの move では、この場合コピーの段階の失敗として扱い、送信元も残る。
* **子スレッドへの伝播**：機能ID と実行識別名の束縛は、同じスレッド内の呼び出しにだけ伝わる。`ExecutorService` などで別のスレッドに渡した処理では、改めて束縛する必要がある。
* **実行領域の中身の片付け**：基盤は実行領域の中身を自動では消さない。実行が終わった後の中身は、利用側の処理が `backup`（7.12）で退避するか、`delete` で消す。アプリの外が片付けてもよい。
* **古い退避の削除**：基盤は `backup/` の下の古い退避を自動では消さない。残す数や期間は利用側が決め、`listFiles` と `delete` で消す。
* **退避の最中の書き込み**：`backup` は排他を取らない。退避の最中に別の主体が領域に書き込んだものが、退避されるか元に残るかはタイミングによる。
* **退避先の名前の重なりと並び**：退避先の名前はサーバーの既定のタイムゾーンの時刻で決める。夏時間の切り替えで同じ時刻がもう一度来ると、退避先の名前がぶつかって `SpaceIoException` になりうる。また、名前の並びが時刻の順にならないことがある。
* **退避の途中の失敗**：途中で失敗した場合、移した項目は戻さない。別のファイルシステムで、通常のファイルのコピーは済んだが元を削除できなかった場合は、その項目が退避先と元の両方に残る。
* **サブパスが空文字の領域の `backup`**：基底ディレクトリそのものが領域ルートの領域（SFTP のルートなど）では、退避の置き場 `backup/` が連携先からも見える。
* **`fsync`**：copy・`write`・move はディスクへの書き出しを保証しない。
* **ロック**：基盤はロックを持たない。同じファイルへの同時の書き込み、読んで変えて書く処理の排他は、利用側の責務である。`newOutputStream` で同じファイルに同時に書くと、内容が混ざりうる。
* **ディレクトリの付け替えの競合**：ディレクトリの copy の付け替え（存在確認からアトミックな移動まで）の間に別の主体が同じ名前を作ると、OS によっては上書きしうる。POSIX の `rename` は、移動先が空のディレクトリなら置き換える。Windows のアトミックな移動は、移動先がファイルでも空のディレクトリでも置き換える。move の送信先の存在確認とアトミックな移動の間にも同じ競合がある。
* **ハードリンクを使えないときの競合**：ファイルの付け替えでハードリンクを使えない場合はディレクトリと同じ方法になるので、同じ競合が残る（POSIX の `rename` は移動先のファイルを置き換える）。
* **move の配下の特殊ファイル**：アトミックな移動が成功する場合、送信元の配下の特殊ファイルはそのまま移る。別ファイルシステムの場合は、コピーの段階で `SpaceIoException` になる。
* **設定ファイルの読み込み**：基盤は YAML などの設定ファイルを読まない。設定は Java の record で組み立てる。
* **初期化の途中の失敗**：初期化が途中で失敗しても、それまでに作った領域ルートのディレクトリは残る。
* **ArchUnit ルールの範囲**：ルールは網羅を目指さない。`java.util.zip.ZipFile`、`Scanner(File)` などの経路、ローカル変数の型、リフレクション、`Path` を継承した型を通した呼び出しは検出しない。
* **組み込みの事例**：`examples/spring-boot-sample` は組み込み方の一例であり、基盤の仕様の一部ではない。
