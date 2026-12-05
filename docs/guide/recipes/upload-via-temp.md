# アップロードを一時領域で受け、検査してから確定する

[ユーザーガイド](../README.md) ＞ レシピ ＞ アップロードを一時領域で受け、検査してから確定する

外から届いたデータを、いきなり本来の置き場に書くと、検査に通らなかったものや書きかけのものが残ってしまいます。そこで、まず一時領域に受け、検査を通ったものだけを自分の領域へ移します。

例として、`FUNC_INGEST` の処理が、アップロードされた CSV を受け取って `inbox/` に確定します。

## 流れ

```
アップロード ──> 一時領域（この処理だけのもの） ──検査──> 自分の領域 inbox/
                    └─ 検査に通らなければ、そのまま（マネージャを閉じると消える）
```

## コード

```java
ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_INGEST").run(() -> {
    try (FileSpaceManager manager = spaces.openManager()) {
        TempSpace work = manager.createTempSpace();
        SpacePath received = work.path("upload.dat");

        // 1. 一時領域に受ける
        try (OutputStream out = manager.newOutputStream(received, false)) {
            request.body().transferTo(out);
        }

        // 2. 検査する（ここでは名前の拡張子と中身）
        SpacePath target = manager.currentSpace().path("inbox").resolve(fileName);
        if (!Set.of("csv", "txt").contains(target.extension().toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("受け付けない拡張子です");
        }
        try (InputStream in = manager.newInputStream(received)) {
            validateCsv(in);                       // アプリ側の検査
        }

        // 3. 自分の領域へ移して確定する
        manager.move(received, target);
    } // close() で一時領域は消える（検査に通らなかったものも含めて）
});
```

## ポイント

- **一時領域 ⇔ 自分の機能ID領域は、転送ルールなしで移せます。** 一時領域は「いまの機能IDの作業場」として扱われるからです。
- **移した先の名前には、完成したものだけが現れます。** 同じファイルシステムの中なら `move` は一度の操作で名前を付け替えます。一時領域と移し先が別のマウントにある場合も、一時名に写し終えてから付け替えます（[ディレクトリごとコピー・移動する、別のマウントへ移動する](tree-and-mount.md)）。
- **一時領域はマネージャを閉じると消えます。** 検査に通らなかったものを消す処理を書く必要はありません。例外で処理を抜けた場合も、try-with-resources で閉じれば消えます。
- **アップロードされたファイル名は、そのまま信用しません。** `resolve(fileName)` は `..` や `/` を含む名前を `InvalidSpacePathException` で拒否します。拡張子は `SpacePath#extension()` で取り出せます（大文字小文字はそのままなので、比べるときにそろえます）。
- **移し先に同じ名前があると `SpaceIoException` になります。** 上書きしたいときは、先に `delete` してから移すか、内容を `readAllBytes` して `write(target, bytes, true)` で置き換えます。

## 一時領域で作ったものを、そのまま外へ送る

一時領域で作ったものは、いまの機能IDの転送ルールで、ほかの機能ID領域へも送れます。たとえば `FUNC_REPORT` の処理は、一時領域で作った帳票を、`FUNC_REPORT → FUNC_SFTP_A` のルールで連携先へコピーできます。

```java
ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_REPORT").run(() -> {
    try (FileSpaceManager manager = spaces.openManager()) {
        TempSpace work = manager.createTempSpace();
        manager.write(work.path("sales.csv"), buildReport(), false);
        manager.copy(work.path("sales.csv"), manager.space("FUNC_SFTP_A").path("outgoing/sales.csv"));
    }
});
```

送り先のルールについては [外部連携の領域へ送る・受け取る](external-transfer.md) を参照してください。

## 機能IDを束縛していない処理では

機能IDを束縛していなくても、一時領域は作れて、その中の読み書き・一時領域どうしのコピー・移動はできます。ただし、一時領域から機能ID領域へは移せません（`SpaceAccessDeniedException`：「機能ID が束縛されていないため、一時領域と機能ID領域の間では転送できません」）。

## 失敗したとき

| 例外 | よくある原因 |
|---|---|
| `SpaceAccessDeniedException`（一時領域（@temp）が設定されていません） | 設定に `SpaceDefinition.temp(...)` がない |
| `SpaceAccessDeniedException`（このインスタンスが払い出した一時領域ではありません） | 別のマネージャで作った一時領域を使った。一時領域は、作ったマネージャの中だけで使えます |
| `SpaceIoException`（送信先が既に存在します） | 移し先に同じ名前のファイルがある |
| `InvalidSpacePathException` | アップロードされたファイル名に `..` や `/` が含まれる |
