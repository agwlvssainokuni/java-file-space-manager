# 自分の領域でファイルを読み書きする

[ユーザーガイド](../README.md) ＞ レシピ ＞ 自分の領域でファイルを読み書きする

いまの機能IDの領域で、ファイルを書く・読む・一覧する・消す、という基本の操作です。自分の機能ID領域では、許可ルールなしにすべての操作ができます。

例として、`FUNC_REPORT` の処理が、自分の領域 `/var/app/data/functions/FUNC_REPORT/` の中で帳票を作ります。

## 小さなファイルを書く・読む

内容を `byte[]` で持てる大きさなら、`write` と `readAllBytes` が簡単です。

```java
try (FileSpaceManager manager = spaces.openManager()) {
    FunctionSpace own = manager.currentSpace();
    SpacePath report = own.path("out/2026-12/sales.csv");

    manager.write(report, csvBytes, false);         // 新しく作る。既にあれば SpaceIoException
    byte[] content = manager.readAllBytes(report);  // 全部読む
}
```

- 親ディレクトリ（`out/2026-12`）がなければ、`write` が作ります。
- `write` は一時名に書き終えてから `sales.csv` という名前に付け替えます。ほかの処理が、書きかけの `sales.csv` を読むことはありません。
- 既にあるファイルを置き換えるときは、`overwrite` を `true` にします。置き換えは一度の操作で行われ、読む側は古い内容か新しい内容のどちらかを見ます。

```java
manager.write(report, newCsvBytes, true);           // 置き換える（なければ作る）
```

- `readAllBytes` で読めるのは `Integer.MAX_VALUE - 8` バイトまでです。大きなファイルは、次のストリームで読みます。

## 大きなファイルをストリームで扱う

```java
SpacePath big = own.path("work/large.dat");

try (OutputStream out = manager.newOutputStream(big, false)) {
    source.transferTo(out);
}
try (InputStream in = manager.newInputStream(big)) {
    process(in);
}
```

- `newOutputStream` は、開いた名前にそのまま書きます。書いている途中の内容が、その名前で見えます。ほかの処理に書きかけを見せたくないときは、`write` を使うか、一時領域で書いてから移します（[アップロードを一時領域で受け、検査してから確定する](upload-via-temp.md)）。
- `overwrite` が `true` なら、既にあるファイルをその場で切り詰めて書きます。
- ストリームは呼び出し側で閉じます。マネージャより先に閉じてください。

## 一覧する

```java
for (SpaceEntry entry : manager.listFiles(own.path("out"))) {
    switch (entry.type()) {
        case FILE -> System.out.println(entry.path().fileName() + " " + entry.size() + " bytes");
        case DIRECTORY -> System.out.println(entry.path().fileName() + "/");
    }
}
```

- 直下の要素だけを、名前の昇順で返します。配下を辿るときは、ディレクトリの要素の `path()` でもう一度 `listFiles` を呼びます。
- 領域のルートを一覧するときは、`own.path("")` または `own.rootPath()` を渡します。
- シンボリックリンク、特殊なファイル（FIFO など）、`SpacePath` で表せない名前は、一覧に出ません。

## ディレクトリを作る・消す

```java
manager.createDirectories(own.path("archive/2026"));  // 途中のディレクトリも作る
manager.delete(own.path("work"));                      // ディレクトリは配下ごと消える
manager.delete(own.path("out/2026-12/sales.csv"));     // ファイルを消す
```

- 領域のルートそのものは消せません。
- 消す対象がシンボリックリンクなら、リンク自体だけを消します。リンク先は残ります。

## 自分の領域の中で移す・写す

同じ領域の中のコピーと移動も、ルールなしでできます。

```java
manager.move(own.path("out/2026-12/sales.csv"), own.path("archive/2026/12/sales.csv"));
manager.copy(own.path("template/header.csv"), own.path("work/header.csv"));
```

- 移動先・コピー先は、まだ存在していてはいけません（既にあれば `SpaceIoException`）。親ディレクトリは、なければ作ります。
- `copy` も、一時名に写し終えてから付け替えるので、写しかけのものが移動先の名前で見えることはありません。

## ファイル名と拡張子を取り出す

```java
SpacePath file = own.path("out/2026-12/sales.csv");
file.fileName();     // "sales.csv"
file.extension();    // "csv"（ドットを含まない。拡張子がなければ空文字）
file.baseName();     // "sales"
file.parent();       // Optional[FUNC_REPORT:/out/2026-12]
file.resolve("..");  // InvalidSpacePathException（子として辿れるのは規則に合う相対パスだけ）
```

## 失敗したとき

| 例外 | よくある原因 |
|---|---|
| `InvalidSpacePathException` | 相対パスに `..`、先頭の `/`、空の要素などが含まれる（[相対パスの規則](../concepts.md#相対パスの規則)） |
| `SpaceAccessDeniedException` | 機能IDを束縛していない。マネージャを閉じた後に使った。シンボリックリンクが領域の外を指している。ディレクトリを `newInputStream` で開いた |
| `SpaceIoException` | ファイルがない。`overwrite=false` で既にある。読み書きに失敗した（原因は `getCause()`） |

詳しくは [うまくいかないとき](../troubleshooting.md) を参照してください。
