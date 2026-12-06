# 複数の機能で共用領域を使う

[ユーザーガイド](../README.md) ＞ レシピ ＞ 複数の機能で共用領域を使う

複数の機能が同じファイルを読み書きしたいとき（共通のマスタ、機能どうしの受け渡しなど）は、共用領域を使います。許可した機能IDは、共用領域を自分の領域と同じように使えます。

例では、共用領域 `master` を `FUNC_INGEST` と `FUNC_REPORT` に許可しています。`FUNC_INGEST` が取り込んだ商品マスタを置き、`FUNC_REPORT` が帳票を作るときに読みます。

## 設定

```java
new FileSpacesConfig(
        baseDirectories,
        spaces,
        transferRules,
        List.of(new SharedSpaceDefinition(
                "master",                               // 共用領域の ID
                "app", "shared/master",                 // 置き場（基底ディレクトリとサブパス）
                Set.of("FUNC_INGEST", "FUNC_REPORT")))); // 使ってよい機能ID
```

- 共用領域の ID は、機能IDや `@temp` と同じ名前空間です。重なる ID、`/` を含む ID、`@` で始まる ID は使えません。
- 使ってよい機能IDは 1 つ以上で、どれも設定に定義した機能IDでなければなりません。
- 共用領域はいくつでも定義できます。使う機能の組み合わせごとに分けると、権限を絞れます。
- 許可ルールに共用領域の ID は書けません（共用領域は「いまの機能IDの領域」として判定されるからです）。

## 書く・読む

```java
// 取り込み側：マスタを置く
ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_INGEST").run(() -> {
    try (FileSpaceManager manager = spaces.openManager()) {
        SharedSpace master = manager.sharedSpace("master");
        manager.write(master.path("products.csv"), productsCsv, true);  // 置き換える
    }
});

// 帳票側：マスタを読む
ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_REPORT").run(() -> {
    try (FileSpaceManager manager = spaces.openManager()) {
        SharedSpace master = manager.sharedSpace("master");
        byte[] products = manager.readAllBytes(master.path("products.csv"));
        ...
    }
});
```

- `sharedSpace("master")` は、設定にない ID だけを拒否します。使ってよいかどうかは、操作のときに判定されます。
- 使ってよい機能IDは、共用領域の中で、読み書き・一覧・ディレクトリの作成・削除のすべてができます。
- **共用領域の中では、ファイルの持ち主を区別しません。** `FUNC_REPORT` も `products.csv` を上書き・削除できます。読むだけにさせたい機能がある場合は、アプリの側で約束を決めるか、共用領域に入れずに許可ルールでコピーして渡します。
- `write(…, true)` の置き換えは一度の操作なので、読む側は古い内容か新しい内容のどちらかを見ます。

## 自分の領域や外とのやり取り

共用領域は「いまの機能IDの領域」として判定します。

| いまの機能ID が `FUNC_REPORT` のとき | 結果 |
|---|---|
| `master` ⇔ 自分の領域・自分の一時領域 | ルールなしでコピー・移動できる |
| `master` → `FUNC_SFTP_A` | `FUNC_REPORT → FUNC_SFTP_A` のルールで判定（この設定では COPY だけ） |
| `FUNC_SFTP_A` → `master` | `FUNC_SFTP_A → FUNC_REPORT` のルールで判定（この設定ではルールがないので拒否） |

```java
// 共用領域のマスタを、自分の領域に控えとして写す（ルールなし）
manager.copy(master.path("products.csv"), manager.currentSpace().path("snapshot/products.csv"));
```

**共用領域の中身は、使ってよい機能IDそれぞれの許可ルールの範囲で、外へ渡せます。** 上の例では、`FUNC_INGEST` が置いた `products.csv` を、`FUNC_REPORT` は自分のルールで `FUNC_SFTP_A` へ送れます。共用領域を許可するときは、許可する機能IDの許可ルールの範囲もあわせて確かめてください。

## 使ってよくない機能IDからは

設定で許可していない機能IDの処理や、機能IDを束縛していない処理からは、共用領域は一覧も含めて一切使えません。

```
共用領域 master の使用は許可されていません（機能ID: FUNC_OTHER）      ← 許可していない機能ID
機能ID が束縛されていないため、共用領域 master は使えません           ← 束縛していない
```

どちらも `SpaceAccessDeniedException` です。メッセージには、使ってよい機能IDの一覧は含まれません。

## 同時に書くとき

基盤は共用領域にロックを持ちません。複数の処理が同じファイルに同時に `write` した場合は、最後に確定したものが残ります。途中の内容が混ざることはありません。読み書きの順序に約束が必要な場合（追記を重ねる、読み取りと更新をまとめて行う など）は、アプリの側で排他してください。詳しくは [運用で気をつけること](../operations.md) を参照してください。

## Web アプリでの例

Spring Boot の事例（[examples/spring-boot-sample](../../../examples/spring-boot-sample/README.md)）に、共用領域を読み書き・一覧するエンドポイントがあります。設定にない共用領域を 404、使ってよくない機能IDの操作を 403 にしています。この分け方では、使ってよくない機能にも共用領域の ID があるかどうかは分かります。ID の有無も隠したいときは、どちらも 404 にしてください。

## 失敗したとき

| 例外 | よくある原因 |
|---|---|
| `SpaceAccessDeniedException`（設定にない共用領域です） | `sharedSpace(...)` に渡した ID が設定にない |
| `SpaceAccessDeniedException`（共用領域 … の使用は許可されていません） | いまの機能IDが、その共用領域の使ってよい機能IDに入っていない。または、`new SharedSpace(...)` で作ったハンドルの ID が設定にない |
| `IllegalArgumentException`（起動時） | 共用領域の ID が他の領域と重なる、使ってよい機能IDが未定義、置き場が他の領域と重なる、許可ルールに共用領域の ID を書いた |
