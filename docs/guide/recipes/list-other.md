# 他の機能の領域を一覧する

[ユーザーガイド](../README.md) ＞ レシピ ＞ 他の機能の領域を一覧する

他の機能ID領域の中身は、読み書きできません。ただし、いまの機能IDとその領域の間に許可ルールがあれば、一覧だけはできます。コピー・移動する前に「何があるか」を見るためのものです。

## 一覧できる条件

いまの機能IDと相手の機能IDの間に、**向きを問わず** copy または move のルールが 1 つでもあれば、相手の領域を一覧できます。

この設定（[考え方とファイルシステムの構成](../concepts.md#構成の例)）では、次のようになります。

| いまの機能ID | `FUNC_SFTP_A` の一覧 | 理由 |
|---|---|---|
| `FUNC_INGEST` | できる | `FUNC_SFTP_A → FUNC_INGEST` のルールがある |
| `FUNC_REPORT` | できる | `FUNC_REPORT → FUNC_SFTP_A` のルールがある |
| 束縛していない | できない | 他の機能ID領域は、機能IDを束縛していないと一覧できない |

`FUNC_INGEST` から `FUNC_REPORT` の領域は、2 つの間にルールがないので一覧できません。

## コード

```java
ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_REPORT").run(() -> {
    try (FileSpaceManager manager = spaces.openManager()) {
        FunctionSpace partner = manager.space("FUNC_SFTP_A");
        List<SpaceEntry> sent = manager.listFiles(partner.path("outgoing"));
        boolean alreadySent = sent.stream()
                .anyMatch(e -> e.path().fileName().equals("sales-2026-12.csv"));
        if (!alreadySent) {
            manager.copy(manager.currentSpace().path("out/2026-12/sales.csv"),
                    partner.path("outgoing/sales-2026-12.csv"));
        }
    }
});
```

- 一覧で得た `SpaceEntry#path()` は、そのままコピー・移動の送り元や送り先に使えます。
- 一覧はできても、相手の領域のファイルを読む・書く・消すことはできません（`SpaceAccessDeniedException`：「自領域ではないため操作できません」）。中身を見たいときは、ルールで自分の領域へコピーしてから読みます。
- 一覧と、その後のコピーの間に、相手の側でファイルが増えたり消えたりすることはあります。コピー先に同じ名前があれば `SpaceIoException` になるので、それで重複を防げます。

## 一覧できない領域

- 共用領域は、使ってよい機能IDなら自分の領域と同じように一覧できます。使ってよくない機能IDからは、許可ルールがあっても一覧できません。
- ほかの機能IDの実行領域は、その機能IDの領域と同じ条件（向きを問わずルールがあれば）で一覧できます。同じ機能IDの別の実行の実行領域は、実行識別名を束縛した処理からは一覧できません（[同じ機能のバッチを並行に動かす](run-space.md)）。
- 一時領域は、作ったマネージャからだけ一覧できます。

## 失敗したとき

| 例外 | よくある原因 |
|---|---|
| `SpaceAccessDeniedException`（一覧する権限がありません） | いまの機能IDと相手の間にルールがない、または機能IDを束縛していない |
| `SpaceIoException`（ディレクトリが存在しません） | 一覧しようとしたディレクトリがない |
| `SpaceIoException`（ディレクトリではありません） | ファイルを指して一覧しようとした |
