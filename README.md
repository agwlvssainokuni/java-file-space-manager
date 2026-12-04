# java-file-space-manager

Web アプリとバッチアプリの両方から使える、**ディレクトリトラバーサル耐性を持ったファイル操作基盤**の概念検証（PoC）です。

アプリには生の `java.nio.file.Path` を扱わせず、「領域（`Space`）」と「領域内の相対パス」の組である `SpacePath` を通して操作させます。すべての操作で、対象の実パスが領域ルートの配下にあることを検証します。現在の機能IDは `ScopedValue` から読むので、コア API は HTTP やバッチフレームワークに依存しません。

設計判断とその理由、オーバーヘッドの計測結果は [docs/design-notes.md](docs/design-notes.md) にまとめています。

## 主な型（パッケージ `com.example.filespace`）

| 型 | 役割 |
|----|------|
| `FileSpaces` | 設定から領域ルートを初期化し、`FileSpaceManager` を払い出す入口。アプリ全体で 1 つ |
| `FileSpaceManager` | 処理単位（1 リクエスト、1 バッチ処理）ごとのファイル操作の窓口。`close()` で一時領域を消す |
| `Space` / `FunctionSpace` / `TempSpace` | 領域。機能ID領域と、処理ごとに払い出す一時領域 |
| `SpacePath` | 領域と、検証済みの相対パスの組 |
| `ExecutionContext.FUNCTION_ID` | 現在の機能ID（`ScopedValue<String>`） |
| `SpaceException` ほか | `InvalidSpacePathException`（パス不正）、`SpaceAccessDeniedException`（権限違反・領域外）、`SpaceIoException`（I/O エラー） |
| `config.*` | 設定の `record`（`FileSpacesConfig`、`BaseDirectory`、`SpaceDefinition`、`TransferRule`）と `TransferAction` |

## 設定の組み立て方

設定は Java コードで組み立てます。不正な設定は、`record` の構築時に `IllegalArgumentException` になります。

```java
import static com.example.filespace.config.TransferAction.COPY;
import static com.example.filespace.config.TransferAction.MOVE;

FileSpacesConfig config = new FileSpacesConfig(
        // 基底ディレクトリ：app は必須。連携用は任意個
        List.of(
                new BaseDirectory("app", Path.of("/var/app/data")),
                new BaseDirectory("sftp-partner-a", Path.of("/var/sftp/partner-a")),
                new BaseDirectory("sftp-partner-b", Path.of("/var/ext/partner-b"))),
        // 領域：一時領域（@temp）は 1 つまで。サブパスが空文字なら基底ディレクトリ自体が領域ルート
        List.of(
                SpaceDefinition.temp("app", "temp"),
                SpaceDefinition.function("FUNC_INGEST", "app", "functions/FUNC_INGEST"),
                SpaceDefinition.function("FUNC_SFTP_A_ROOT", "sftp-partner-a", ""),
                SpaceDefinition.function("FUNC_SFTP_B_OUT", "sftp-partner-b", "outbox")),
        // 明示の許可ルール（向きあり）
        List.of(
                TransferRule.of("FUNC_INGEST", "FUNC_SFTP_A_ROOT", COPY, MOVE),
                TransferRule.of("FUNC_SFTP_A_ROOT", "FUNC_INGEST", COPY, MOVE),
                TransferRule.of("FUNC_INGEST", "FUNC_SFTP_B_OUT", COPY)));

// 起動時に 1 回。基底ディレクトリは存在していなければならない。領域ルートはなければ作る
FileSpaces spaces = FileSpaces.initialize(config);
```

次の標準ルールは自動で加わります。同じ `(送信元, 送信先)` に明示ルールがあれば、明示ルールが優先されます。

- `@temp` ⇔ `@temp` の copy / move
- `@temp` ⇔ 各機能ID領域 の copy / move（現在の機能IDの領域に対してだけ有効）

## 使い方

### 操作の許可

| 操作 | 自分の機能ID領域 | 自分が払い出した一時領域 | 他の機能ID領域 | 他のインスタンスの一時領域 |
|------|:---:|:---:|:---:|:---:|
| `listFiles` | 可 | 可 | 自領域との間に許可ルールがあれば可 | 不可 |
| 読み書き・ディレクトリ作成・削除 | 可 | 可 | 不可 | 不可 |
| `copy` / `move` | 可 | 可 | 許可ルールがあれば可（どちらかが自領域であること） | 不可 |

### Web（リクエストごと）

リクエストの入口で機能IDを束縛し、リクエストごとに `FileSpaceManager` を開いて閉じます。仮想スレッドでも動きます。

```java
HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
server.createContext("/ingest", exchange -> {
    String result = ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_INGEST").call(() -> {
        try (FileSpaceManager manager = spaces.openManager()) {
            TempSpace work = manager.createTempSpace();
            try (OutputStream out = manager.newOutputStream(work.path("upload.dat"), false)) {
                exchange.getRequestBody().transferTo(out);
            }
            // 自分の機能ID領域へ移す（@temp ⇔ 自分の機能ID領域 は自動で許可される）
            manager.move(work.path("upload.dat"), manager.currentSpace().path("inbox/upload.dat"));
            return "ok";
        } // close() で一時領域は消える
    });
    ...
});
```

### バッチ（処理ごと）

```java
ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_INGEST").run(() -> {
    try (FileSpaceManager manager = spaces.openManager()) {
        FunctionSpace own = manager.currentSpace();
        FunctionSpace partnerA = manager.space("FUNC_SFTP_A_ROOT");
        for (SpaceEntry entry : manager.listFiles(own.path("outbox"))) {
            if (entry.type() == SpaceEntry.EntryType.FILE) {
                manager.copy(entry.path(), partnerA.path("incoming/" + entry.path().fileName()));
            }
        }
    }
});
```

### 注意

- `FileSpaceManager` はスレッドセーフではありません。1 つの処理（1 スレッド）の中で使い、必ず閉じてください。
- 機能IDの束縛は、同じスレッド内の呼び出しにだけ伝わります。別のスレッドで基盤を使う場合は、そのスレッドで束縛し直してください。
- 相対パスに `..`、先頭の `/`、`.` だけの要素、空要素（`a//b`、末尾の `/`）、バックスラッシュ、NUL 文字は使えません。URL から取り出した値は、デコードしてから渡してください。
- 領域外を指すシンボリックリンクをたどる操作は拒否されます。`delete` の対象がリンクなら、リンク自体だけを消します。

## ビルド・テスト・計測

必要なもの：Java 25（Gradle のツールチェーンで指定しています）。Gradle は Wrapper を使うので、別に入れる必要はありません。

```bash
# ビルド（コンパイル・テストを含む）
./gradlew build

# テストだけ
./gradlew test

# 特定のテストクラスだけ
./gradlew test --tests 'com.example.filespace.TraversalAttackTest'

# オーバーヘッドの計測（テストではありません。結果は docs/design-notes.md に記録しています）
./gradlew benchmark
```

- 本体（`src/main`）は JDK 以外のライブラリに依存しません。テストだけ JUnit 5 を使います。
- コンパイルは `-Xlint:all -Werror` で行います（警告があるとビルドが失敗します）。
- テストは `@TempDir` の一時ディレクトリと実際のシンボリックリンクを使います。権限で失敗を模擬するテストは、POSIX のファイルシステムで、root 以外のユーザーで実行したときだけ動きます（それ以外では自動的にスキップされます）。
- プロジェクトのバージョンは `0.0.0` です。
