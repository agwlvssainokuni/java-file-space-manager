# 外部連携の領域へ送る・受け取る

[ユーザーガイド](../README.md) ＞ レシピ ＞ 外部連携の領域へ送る・受け取る

取引先との SFTP 連携のように、アプリの外の仕組みが読み書きする場所を、1 つの機能ID領域として定義し、転送ルールで出入りを許します。

例では、取引先 A の SFTP のルート `/var/sftp/partner-a` を、機能ID領域 `FUNC_SFTP_A` にしています。

## 設定

```java
List.of(
        new BaseDirectory("app", Path.of("/var/app/data")),
        new BaseDirectory("sftp-a", Path.of("/var/sftp/partner-a"))),   // 連携先の置き場を基底ディレクトリにする
List.of(
        ...
        SpaceDefinition.function("FUNC_SFTP_A", "sftp-a", "")),         // サブパスが空：基底ディレクトリそのものが領域
List.of(
        TransferRule.of("FUNC_SFTP_A", "FUNC_INGEST", COPY, MOVE),     // 受け取る：連携先 → 取り込み
        TransferRule.of("FUNC_REPORT", "FUNC_SFTP_A", COPY)),          // 送る：帳票 → 連携先
```

- **連携先の置き場を、別の基底ディレクトリにします。** 別のマウントでも構いません。
- **転送ルールには向きがあります。** 受け取りと送り出しで、別のルールを書きます。必要な操作（`COPY`、`MOVE`）だけを許します。
- `FUNC_SFTP_A` 自身の処理を動かすことはありません。この機能IDは「置き場の名前」として使い、ほかの機能の処理からルールで出し入れします。

## 受け取る（連携先 → 自分の領域）

`FUNC_INGEST` の処理が、取引先 A が `incoming/` に置いたファイルを、自分の領域の `inbox/` へ移します。

```java
ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_INGEST").run(() -> {
    try (FileSpaceManager manager = spaces.openManager()) {
        FunctionSpace partner = manager.space("FUNC_SFTP_A");
        FunctionSpace own = manager.currentSpace();

        for (SpaceEntry entry : manager.listFiles(partner.path("incoming"))) {
            if (entry.type() == SpaceEntry.EntryType.FILE) {
                manager.move(entry.path(), own.path("inbox").resolve(entry.path().fileName()));
            }
        }
    }
});
```

- 連携先の領域は自分の領域ではないので、直接読むことはできません（`newInputStream` などは `SpaceAccessDeniedException`）。まず自分の領域（または一時領域）へ移してから読みます。
- `listFiles` で連携先の中を見られるのは、いまの機能IDと連携先の間に、向きを問わずルールがあるからです（[他の機能の領域を一覧する](list-other.md)）。
- 連携先と自分の領域は別のマウントなので、`move` は「一時名へ写す → 付け替える → 元を消す」で行います。移し先の名前に、写しかけのものは現れません（[ディレクトリごとコピー・移動する、別のマウントへ移動する](tree-and-mount.md)）。

**取引先が書きかけのファイルに注意してください。** 取引先が SFTP で書いている途中のファイルも、`incoming/` に見えます。書き終わったことを判断する取り決め（書き終えてから名前を変えてもらう、完了の印のファイルを置いてもらう、など）を、取引先と決めておきます。

## 送る（自分の領域 → 連携先）

`FUNC_REPORT` の処理が、作った帳票を連携先の `outgoing/` へコピーします。

```java
ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_REPORT").run(() -> {
    try (FileSpaceManager manager = spaces.openManager()) {
        SpacePath report = manager.currentSpace().path("out/2026-12/sales.csv");
        manager.copy(report, manager.space("FUNC_SFTP_A").path("outgoing/sales-2026-12.csv"));
    }
});
```

- **取引先に、書きかけのファイルは見えません。** `copy` は、送り先と同じディレクトリに `.filespace-tmp-` で始まる一時名で写し終えてから、`sales-2026-12.csv` の名前に付け替えます。
- 送り先に同じ名前があると `SpaceIoException`（送信先が既に存在します）になります。名前に日付や連番を入れて、重ならないようにします。
- 一時領域で作ったものや、使ってよい共用領域のものも、同じルール（`FUNC_REPORT → FUNC_SFTP_A`）で送れます。

## ルールの判定のしかた

| いまの機能ID | 送り元 | 送り先 | 使うルール | この設定での結果 |
|---|---|---|---|---|
| `FUNC_INGEST` | `FUNC_SFTP_A` | 自分の領域・一時領域 | `FUNC_SFTP_A → FUNC_INGEST` | 許可（COPY、MOVE） |
| `FUNC_INGEST` | 自分の領域 | `FUNC_SFTP_A` | `FUNC_INGEST → FUNC_SFTP_A` | 拒否（ルールがない） |
| `FUNC_REPORT` | 自分の領域・一時領域・`master` | `FUNC_SFTP_A` | `FUNC_REPORT → FUNC_SFTP_A` | COPY だけ許可 |
| `FUNC_REPORT` | `FUNC_SFTP_A` | `FUNC_INGEST` の領域 | — | 拒否（どちらも `FUNC_REPORT` の領域ではない） |

最後の行のように、**自分の使える領域が送り元にも送り先にも含まれない転送は、ルールがあってもできません。** 他の機能どうしのやり取りを、関係のない処理が動かすことはできない、ということです。

## 失敗したとき

| 例外 | よくある原因 |
|---|---|
| `SpaceAccessDeniedException`（COPY の許可ルールがありません: A -> B） | ルールがない、ルールの向きが逆、または `COPY` / `MOVE` の一方しか許していない |
| `SpaceAccessDeniedException`（送信元・送信先のどちらも自領域ではありません） | いまの機能IDの領域が、送り元にも送り先にも含まれない |
| `SpaceAccessDeniedException`（自領域ではないため操作できません） | 連携先の領域を直接読み書きしようとした |
| `SpaceAccessDeniedException`（設定にない機能ID です） | `space(...)` に渡した機能IDが設定にない |
| `SpaceIoException`（送信先が既に存在します） | 送り先に同じ名前がある |
