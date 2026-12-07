# 同じ機能のバッチを並行に動かす

[ユーザーガイド](../README.md) ＞ レシピ ＞ 同じ機能のバッチを並行に動かす

同じ機能のバッチを、入力を分けて並行に動かしたいとき（取引先ごと、日付ごと など）は、実行領域を使います。機能IDの領域は同じ機能の処理どうしで共用するので、並行に動く実行どうしが互いのファイルを読み書きできてしまいます。実行領域は、実行ごとに置き場を分け、ほかの実行の置き場を使えなくします。

- **実行識別名**：同じ機能IDの実行を区別する名前（例：`run-1`、`partner-a`）。機能IDと並べて束縛します。
- **実行領域**：機能IDと実行識別名の組ごとの置き場。設定で、組ごとに宣言します。

例では、[考え方とファイルシステムの構成](../concepts.md#構成の例) の設定に、バッチの機能ID `FUNC_BATCH` と、その実行領域 `run-1`・`run-2` を足します。`FUNC_INGEST` が取り込んだファイルを実行ごとの入力として渡し、結果を `FUNC_REPORT` が受け取ります。

## 設定

```java
new FileSpacesConfig(
        baseDirectories,
        List.of(
                SpaceDefinition.temp("app", "temp"),
                SpaceDefinition.function("FUNC_INGEST", "app", "functions/FUNC_INGEST"),
                SpaceDefinition.function("FUNC_REPORT", "app", "functions/FUNC_REPORT"),
                SpaceDefinition.function("FUNC_BATCH", "app", "functions/FUNC_BATCH"),
                SpaceDefinition.function("FUNC_SFTP_A", "sftp-a", "")),
        List.of(
                TransferRule.of("FUNC_SFTP_A", "FUNC_INGEST", COPY, MOVE),
                TransferRule.of("FUNC_REPORT", "FUNC_SFTP_A", COPY),
                TransferRule.of("FUNC_INGEST", "FUNC_BATCH", COPY),   // 入力を渡す
                TransferRule.of("FUNC_BATCH", "FUNC_REPORT", COPY)),  // 結果を受け取る
        sharedSpaces,
        List.of(
                new RunSpaceDefinition("FUNC_BATCH", "run-1", "app", "runs/FUNC_BATCH/run-1"),
                new RunSpaceDefinition("FUNC_BATCH", "run-2", "app", "runs/FUNC_BATCH/run-2")));
```

初期化すると、次のディレクトリができます。

```
/var/app/data/
├── functions/
│   └── FUNC_BATCH/                    FUNC_BATCH の領域（実行どうしで共用する。共通のマスタなど）
└── runs/
    └── FUNC_BATCH/
        ├── run-1/                     実行 run-1 の実行領域
        └── run-2/                     実行 run-2 の実行領域
```

- 実行識別名に `/` は使えません。同じ機能IDに同じ実行識別名を 2 つ定義することはできません（別の機能IDなら同じ名前を使えます）。
- 実行領域の置き場も、ほかの領域と重なってはいけません。
- 許可ルールには機能IDだけを書きます。実行領域の ID（`FUNC_BATCH/run-1`）は書けません。実行領域とのコピー・移動は、持ち主の機能ID `FUNC_BATCH` のルールで判定されます。実行が増えても、ルールを足す必要はありません。

## 実行ごとの処理

実行ごとの処理は、機能IDと実行識別名を並べて束縛し、`currentRunSpace()` で自分の実行領域を取ります。

```java
void runBatch(String runName) {
    ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_BATCH")
            .where(ExecutionContext.RUN_NAME, runName)
            .run(() -> {
                try (FileSpaceManager manager = spaces.openManager()) {
                    RunSpace run = manager.currentRunSpace();
                    FunctionSpace common = manager.currentSpace();       // FUNC_BATCH の領域
                    byte[] codes = manager.readAllBytes(common.path("master/codes.csv"));
                    for (SpaceEntry entry : manager.listFiles(run.path("in"))) {
                        byte[] input = manager.readAllBytes(entry.path());
                        manager.write(run.path("out/" + entry.path().fileName()), convert(input, codes), false);
                    }
                }
            });
}

// 2 つの実行を並行に動かす（束縛は各スレッドの中で行う）
try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
    executor.submit(() -> runBatch("run-1"));
    executor.submit(() -> runBatch("run-2"));
}
```

- 自分の実行領域では、読み書き・一覧・ディレクトリの作成・削除のすべてができます。
- 自分の実行領域と、自分の機能IDの領域・自分の一時領域・使ってよい共用領域の間は、ルールなしでコピー・移動できます。共通のマスタは機能IDの領域に置き、実行どうしで共用できます。
- `run-1` の処理からは、`run-2` の実行領域を読む・書く・一覧する・コピーや移動の送り元や送り先にする、のどれもできません（`SpaceAccessDeniedException`）。
- 束縛は、別のスレッドへは伝わりません。`ExecutorService` に投げる処理の中で束縛してください（[運用で気をつけること](../operations.md#スレッドを分けるとき)）。

## 入力の振り分けと、ほかの機能とのやり取り

実行識別名を束縛しない `FUNC_BATCH` の処理（入力の振り分け・準備）は、`FUNC_BATCH` のすべての実行領域を使えます。ハンドルは `runSpace(機能ID, 実行識別名)` で取ります。

```java
// FUNC_BATCH の振り分け：機能IDだけを束縛する
ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_BATCH").run(() -> {
    try (FileSpaceManager manager = spaces.openManager()) {
        FunctionSpace common = manager.currentSpace();
        manager.move(common.path("incoming/a.csv"), manager.runSpace("FUNC_BATCH", "run-1").path("in/a.csv"));
        manager.move(common.path("incoming/b.csv"), manager.runSpace("FUNC_BATCH", "run-2").path("in/b.csv"));
    }
});

// FUNC_INGEST から実行ごとの入力を渡す（FUNC_INGEST → FUNC_BATCH のルール）
ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_INGEST").run(() -> {
    try (FileSpaceManager manager = spaces.openManager()) {
        RunSpace run1 = manager.runSpace("FUNC_BATCH", "run-1");
        manager.copy(manager.currentSpace().path("inbox/c.csv"), run1.path("in/c.csv"));
    }
});

// FUNC_REPORT が結果を受け取る（FUNC_BATCH → FUNC_REPORT のルール）
ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_REPORT").run(() -> {
    try (FileSpaceManager manager = spaces.openManager()) {
        RunSpace run1 = manager.runSpace("FUNC_BATCH", "run-1");
        for (SpaceEntry entry : manager.listFiles(run1.path("out"))) {   // ルールがあるので一覧できる
            manager.copy(entry.path(), manager.currentSpace().path("from-batch/" + entry.path().fileName()));
        }
    }
});
```

- `runSpace(...)` は、設定にない組だけを拒否します。使えるかどうかは、操作のときに判定されます。
- ほかの機能IDの処理は、実行領域を直接読み書きできません。許可ルールの範囲で、一覧とコピー・移動だけができます（機能IDの領域と同じです）。
- 実行領域は、アプリの外（SFTP の相手、運用者）が直接ファイルを置く・取り出す置き場にもできます。その場合は [運用で気をつけること](../operations.md#ほかのプロセスが領域に書く場合) を確かめてください。

## 実行の後の片付け

`close()` は実行領域を消しません。実行が終わっても、入力と結果は実行領域に残ります。後続の処理が受け取った後に消す、定期ジョブで古いものを消す、などの片付けをアプリか運用の側で用意してください。実行識別名を束縛しない `FUNC_BATCH` の処理なら、どの実行領域の中身も消せます。

## Web アプリでの例

Spring Boot の事例（[examples/spring-boot-sample](../../../examples/spring-boot-sample/README.md)）に、Web の機能から `func-batch` の実行領域へファイルを送るエンドポイントと、実行領域から受け取るエンドポイントがあります。設定にない実行領域を 404、許可ルールがないコピーを 403 にしています。

## 失敗したとき

| 例外 | よくある原因 |
|---|---|
| `SpaceAccessDeniedException`（実行識別名が束縛されていません） | `currentRunSpace()` を、実行識別名を束縛せずに呼んだ。別のスレッドで呼んでいないかも確かめる |
| `SpaceAccessDeniedException`（設定にない実行領域です） | `runSpace(...)` に渡した組、または束縛した機能IDと実行識別名の組が設定にない |
| `SpaceAccessDeniedException`（実行領域 … は自分の実行の領域ではないため使えません） | 同じ機能IDの別の実行の実行領域を使おうとした。または、束縛した実行識別名が設定にない |
| `SpaceAccessDeniedException`（自領域ではないため操作できません） | ほかの機能IDの実行領域を直接読み書きしようとした。許可ルールで自分の領域へコピーしてから扱う |
| `SpaceAccessDeniedException`（… の許可ルールがありません） | 持ち主の機能IDとのルールがない、向きが逆、または `COPY` / `MOVE` の一方しか許していない |
| `IllegalArgumentException`（起動時） | 実行領域の機能IDが未定義、同じ組を 2 つ定義した、置き場が他の領域と重なる、実行識別名に `/` を含む、許可ルールに実行領域の ID を書いた |
