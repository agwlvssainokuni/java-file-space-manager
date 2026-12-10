# 領域の中身を退避する

[ユーザーガイド](../README.md) ＞ レシピ ＞ 領域の中身を退避する

次の処理の前に、前回の入出力を消さずに脇へ寄せておきたいとき（日次の取り込みの前、バッチの実行の前 など）は、`backup` で領域の中身を退避します。退避した中身は、同じ領域の中の `backup/<日時>/` に、同じ相対パスで並びます。

例では、[考え方とファイルシステムの構成](../concepts.md#構成の例) の設定を使います。実行領域の例は、[同じ機能のバッチを並行に動かす](run-space.md) の設定（`FUNC_BATCH` の実行領域 `run-1`・`run-2`）を使います。

## 自分の領域を退避する

```java
ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_INGEST").run(() -> {
    try (FileSpaceManager manager = spaces.openManager()) {
        SpacePath saved = manager.backup(manager.currentSpace());
        // saved は FUNC_INGEST:/backup/2026-12-10_153012345 のような SpacePath
    }
});
```

退避の前と後で、領域の中は次のようになります。

```
退避の前                              退避の後
functions/FUNC_INGEST/                functions/FUNC_INGEST/
├── inbox/                            ├── inbox/                         （ディレクトリは残る。中は空）
│   └── a.csv                         ├── work/                          （空のディレクトリも残る）
├── work/                             └── backup/
└── summary.txt                           └── 2026-12-10_153012345/
                                              ├── inbox/
                                              │   └── a.csv
                                              ├── work/
                                              └── summary.txt
```

- `<日時>` は、退避を始めた時刻をサーバーの既定のタイムゾーンで `yyyy-MM-dd_HHmmssSSS`（ミリ秒まで）の形にしたものです。
- `backup` がなければ、最初の退避のときに作ります。
- ディレクトリは元に残り、退避先にも同じ構造で作られます。連携先や後続の処理は、今までと同じ置き場（`inbox/` など）を使い続けられます。
- ファイルは、その項目そのものが移ります。名前が `.` で始まるファイルも移ります。
- シンボリックリンクは、リンクそのものが移ります。リンク先には触れません。FIFO などの特殊ファイルも、そのものが移ります。
- 中身のない領域でも、空の退避先を作って返します。

## 退避しないもの

- 領域ルートの直下の `backup` とその中身（前回までの退避）。
- 名前が `.filespace-tmp-` で始まる項目（作業中の一時名。大文字小文字を問いません）。どの階層にあっても元に残ります。

ルートより下の階層にある `backup` という名前のディレクトリ（`inbox/backup` など）は、普通のディレクトリとして退避します。

## 退避したものを使う・消す

`backup` とその中身は普通のディレクトリとファイルなので、一覧・読み取り・copy・move・削除がそのまま使えます。

```java
ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_INGEST").run(() -> {
    try (FileSpaceManager manager = spaces.openManager()) {
        FunctionSpace own = manager.currentSpace();
        // 退避の一覧（名前の昇順 = おおむね古い順）
        List<SpaceEntry> backups = manager.listFiles(own.path("backup"));
        // 退避したファイルを読む
        byte[] old = manager.readAllBytes(backups.getLast().path().resolve("inbox/a.csv"));
        // 古い退避を消す（最新の 7 件を残す例）
        for (int i = 0; i < backups.size() - 7; i++) {
            manager.delete(backups.get(i).path());
        }
    }
});
```

基盤は古い退避を自動では消しません。残す数や期間を決めて、上のようにアプリか運用の側で消してください（[運用で気をつけること](../operations.md#領域の中身を退避する)）。

## 共用領域・実行領域を退避する

退避できるのは自領域だけです。

```java
// 使ってよい共用領域
SpacePath savedShared = manager.backup(manager.sharedSpace("master"));

// 実行識別名を束縛しない FUNC_BATCH の処理は、どの実行領域も退避できる
ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_BATCH").run(() -> {
    try (FileSpaceManager manager = spaces.openManager()) {
        manager.backup(manager.runSpace("FUNC_BATCH", "run-1"));
        manager.backup(manager.runSpace("FUNC_BATCH", "run-2"));
    }
});
```

| 対象 | 退避できるか |
|---|---|
| 自分の機能IDの領域 | できる |
| 使ってよい共用領域 | できる |
| 自分の実行領域（実行識別名を束縛した処理はその実行のもの、束縛しない処理はその機能IDのすべて） | できる |
| ほかの機能IDの領域・実行領域 | できない（許可ルールがあっても） |
| 使ってよくない共用領域、同じ機能IDの別の実行の実行領域 | できない |
| 一時領域（自分で払い出したものも） | できない |

退避できないときは `SpaceAccessDeniedException` になり、何も作らず何も移しません。

## 失敗したとき

| 例外 | よくある原因 | 領域の状態 |
|---|---|---|
| `SpaceAccessDeniedException`（自領域ではないため退避できません） | ほかの機能IDの領域を退避しようとした | 変わらない |
| `SpaceAccessDeniedException`（一時領域は退避できません） | 一時領域を渡した | 変わらない |
| `SpaceAccessDeniedException`（共用領域 … の使用は許可されていません／実行領域 … は自分の実行の領域ではないため使えません） | 使ってよくない共用領域、同じ機能IDの別の実行の実行領域を渡した | 変わらない |
| `SpaceIoException`（退避先が既にあります） | 同じミリ秒に 2 回退避した、または夏時間の切り替えで同じ時刻がもう一度来た。少し待ってからやり直す | 変わらない |
| `SpaceIoException`（領域ルートの直下の backup がディレクトリではないため退避できません） | 領域の直下に `backup` という名前のファイルやシンボリックリンクがある。名前を変えるか消す | 変わらない |
| `SpaceIoException`（退避の途中で失敗しました。移した分は元に戻していません。退避先: …） | 移している途中で、ファイルを動かせなかった（権限、ほかのプロセスとの競合、別のマウントへ移せない種類の項目 など）。原因は `getCause()` | 一部が退避先に、残りが元にある |

途中で失敗したときは、基盤は移した分を元に戻しません。移した項目は退避先の、残りの項目は元の、それぞれ同じ相対パスにあります。原因を取り除いてから、退避先から copy / move で戻すか、もう一度退避してください。

## 別のマウントにある領域

領域の中の項目は、ふつうは名前の付け替えで移すので、大きなファイルでもすぐに終わります。領域の中に別のマウントがあって名前を付け替えられない項目は、次のように扱います。

- 通常のファイル：作業中の一時名でコピーしてから元を消します（書きかけのファイルが退避先に見えることはありません）。
- シンボリックリンク：同じリンク先を指すリンクを作り直してから元を消します。
- 特殊ファイル（FIFO など）と、相対パスの規則で表せない名前（バックスラッシュを含む名前など）の項目：移せないので、途中の失敗になります。

## Web アプリでの例

Spring Boot の事例（[examples/spring-boot-sample](../../../examples/spring-boot-sample/README.md)）に、自分の機能IDの領域・共用領域・実行領域を退避するエンドポイントがあります。運用の担当が Web から、次の実行の前にバッチの実行領域を退避する場面（接頭辞 `batch`）も示しています。
