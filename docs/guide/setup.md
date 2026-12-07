# 組み込み

[ユーザーガイド](README.md) ＞ 組み込み

基盤を使うには、次の 3 つを用意します。

1. 起動時に 1 回：設定を組み立て、`FileSpaces` を初期化する
2. 処理の入口で：機能IDを束縛する
3. 処理ごとに：`FileSpaceManager` を開き、使い終わったら閉じる

## 1. 起動時に初期化する

[考え方とファイルシステムの構成](concepts.md) の設定（`FileSpacesConfig`）を組み立て、`FileSpaces.initialize` に渡します。

```java
FileSpaces spaces = FileSpaces.initialize(config);
```

- 設定の誤り（`app` がない、領域の ID が重複している、領域が重なっているなど）は、`FileSpacesConfig` を作る時点か初期化の時点で `IllegalArgumentException` になります。起動時に気づけるように、アプリの起動処理の中で初期化してください。
- 基底ディレクトリは、あらかじめ存在している必要があります。領域のディレクトリは、なければ初期化が作ります。
- `FileSpaces` は不変で、スレッド間で共有できます。アプリ全体で 1 つを作り、どこからでも使えるようにしておきます（DI のコンテナがあればシングルトンにします）。

設定をファイル（YAML など）から読む仕組みは、基盤にはありません。読み込んだ値から `FileSpacesConfig` を組み立てる層を、アプリの側に置きます。Spring Boot での例は [examples/spring-boot-sample](../../examples/spring-boot-sample/README.md) にあります。

## 2. 処理の入口で機能IDを束縛する

基盤は、いまの機能IDを `ExecutionContext.FUNCTION_ID`（`ScopedValue<String>`）から読みます。処理の入口で束縛し、その中で基盤を呼びます。

```java
ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_INGEST").run(() -> {
    // この中の基盤の呼び出しは、FUNC_INGEST の処理として扱われる
});
```

値を返す処理なら `call` を使います。

```java
String result = ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_INGEST").call(() -> {
    ...
    return "ok";
});
```

- **どこで束縛するか**：Web ならリクエストを受ける入口（フィルタなど）、バッチならジョブやステップを起動する部分です。機能IDを、URL・認証情報・ジョブ名などから決めて束縛します。
- 束縛は、同じスレッドの中の呼び出しにだけ伝わります。処理の中で別のスレッドに仕事を渡す場合は、そのスレッドで束縛し直してください（[運用で気をつけること](operations.md)）。
- 束縛していない処理でも、一時領域は使えます。機能ID領域・共用領域・実行領域は使えません。
- 同じ機能を並行に動かし、実行ごとに実行領域を分けて使う処理は、機能IDと並べて実行識別名（`ExecutionContext.RUN_NAME`）も束縛します（[同じ機能のバッチを並行に動かす](recipes/run-space.md)）。

```java
ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_BATCH")
        .where(ExecutionContext.RUN_NAME, "run-1")
        .run(() -> {
            // この中の基盤の呼び出しは、FUNC_BATCH の実行 run-1 の処理として扱われる
        });
```

## 3. 処理ごとにマネージャを開いて閉じる

ファイルの操作は、`FileSpaces#openManager()` で開いた `FileSpaceManager` を通して行います。1 つの処理（1 リクエスト、1 回のバッチ処理）ごとに開き、try-with-resources で必ず閉じます。

```java
try (FileSpaceManager manager = spaces.openManager()) {
    FunctionSpace own = manager.currentSpace();
    manager.write(own.path("out/hello.txt"), "hello".getBytes(StandardCharsets.UTF_8), false);
}
```

- `close()` は、そのマネージャで払い出した一時領域を消します。機能ID領域・共用領域・実行領域の中身は消しません。
- `FileSpaceManager` はスレッドセーフではありません。1 つのスレッドの中で使ってください。
- 閉じたマネージャは使えません（`SpaceAccessDeniedException`）。

## まとめた形

Web（リクエストごと）：

```java
// 起動時
FileSpaces spaces = FileSpaces.initialize(config);

// リクエストごと（入口で機能IDを決める）
String functionId = resolveFunctionId(request);   // URL や認証情報から決める（アプリ側の処理）
ScopedValue.where(ExecutionContext.FUNCTION_ID, functionId).run(() -> {
    try (FileSpaceManager manager = spaces.openManager()) {
        handle(manager, request);                  // ここで基盤を使う
    }
});
```

バッチ（処理ごと）：

```java
ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_REPORT").run(() -> {
    try (FileSpaceManager manager = spaces.openManager()) {
        createReports(manager);
    }
});
```

1 つのバッチで多くのファイルを扱う場合も、マネージャは処理の単位（1 回のジョブ、1 つのステップなど）で 1 つにします。一時領域は、マネージャを閉じるまで残ります。

## 領域のハンドルを取る

マネージャから、操作する領域のハンドルを取ります。ハンドルは「どの領域か」を表すだけで、それ自体は権限を与えません。使えるかどうかは、操作のときに判定されます。

| 取り方 | 返すもの | 失敗するとき |
|---|---|---|
| `manager.currentSpace()` | いまの機能IDの領域 | 機能IDが束縛されていない、または設定にない |
| `manager.space("FUNC_SFTP_A")` | 指定した機能IDの領域 | 設定にない機能ID |
| `manager.createTempSpace()` | 新しい一時領域 | 一時領域（`@temp`）が設定にない |
| `manager.sharedSpace("master")` | 指定した共用領域 | 設定にない共用領域 |
| `manager.currentRunSpace()` | いまの機能IDと実行識別名の実行領域 | 機能IDか実行識別名が束縛されていない、または組が設定にない |
| `manager.runSpace("FUNC_BATCH", "run-1")` | 指定した機能IDと実行識別名の実行領域 | 設定にない組 |

ハンドルから、`path("相対パス")` で `SpacePath` を作ります。`SpacePath` には、ファイル名や拡張子を取り出すメソッド（`fileName()`、`extension()`、`baseName()`）と、親や子を辿るメソッド（`parent()`、`resolve(...)`）があります。

## 利用側のアプリを検査する

アプリのコードが基盤を迂回して `Files` や `java.io.File` を直接使っていないかを、ArchUnit のルールで検査できます。取り込み方はルートの [README](../../README.md) の「ファイル操作を基盤に限る ArchUnit ルール」を参照してください。

次は、場面ごとのレシピです。まずは [自分の領域でファイルを読み書きする](recipes/own-space.md) から読んでください。
