# java-file-space-manager

[![CI](https://github.com/agwlvssainokuni/java-file-space-manager/actions/workflows/ci.yml/badge.svg)](https://github.com/agwlvssainokuni/java-file-space-manager/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/agwlvssainokuni/java-file-space-manager)](https://github.com/agwlvssainokuni/java-file-space-manager/releases/latest)
[![License](https://img.shields.io/github/license/agwlvssainokuni/java-file-space-manager)](LICENSE)
[![Java 25+](https://img.shields.io/badge/Java-25%2B-blue)](#ビルドテスト計測)

Web アプリとバッチアプリの両方から使える、**ディレクトリトラバーサル耐性を持ったファイル操作基盤**の概念検証（PoC）です。

アプリには生の `java.nio.file.Path` を扱わせず、「領域（`Space`）」と「領域内の相対パス」の組である `SpacePath` を通して操作させます。すべての操作で、対象の実パスが領域ルートの配下にあることを検証します。現在の機能IDは `ScopedValue` から読むので、コア API は HTTP やバッチフレームワークに依存しません。

場面ごとの使い方は [ユーザーガイド](docs/guide/README.md) に、設計判断とその理由、オーバーヘッドの計測結果は [docs/design-notes.md](docs/design-notes.md) にまとめています。

## 主な型（パッケージ `cherry.filespace`）

| 型 | 役割 |
|----|------|
| `FileSpaces` | 設定から領域ルートを初期化し、`FileSpaceManager` を払い出す入口。アプリ全体で 1 つ |
| `FileSpaceManager` | 処理単位（1 リクエスト、1 バッチ処理）ごとのファイル操作の窓口。`close()` で一時領域を消す |
| `Space` / `FunctionSpace` / `TempSpace` / `SharedSpace` / `RunSpace` | 領域。機能ID領域、処理ごとに払い出す一時領域、許可した複数の機能IDが使う共用領域、同じ機能IDの実行ごとに分ける実行領域 |
| `SpacePath` | 領域と、検証済みの相対パスの組 |
| `ExecutionContext.FUNCTION_ID` / `ExecutionContext.RUN_NAME` | 現在の機能ID と、現在の実行識別名（どちらも `ScopedValue<String>`） |
| `SpaceException` ほか | `InvalidSpacePathException`（パス不正）、`SpaceAccessDeniedException`（権限違反・領域外）、`SpaceIoException`（I/O エラー） |
| `config.*` | 設定の `record`（`FileSpacesConfig`、`BaseDirectory`、`SpaceDefinition`、`SharedSpaceDefinition`、`RunSpaceDefinition`、`TransferRule`）と `TransferAction` |

## 設定の組み立て方

設定は Java コードで組み立てます。不正な設定は、`record` の構築時に `IllegalArgumentException` になります。

```java
import static cherry.filespace.config.TransferAction.COPY;
import static cherry.filespace.config.TransferAction.MOVE;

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
        // 許可ルール（機能ID領域どうし。向きあり）。@temp は書けない
        List.of(
                TransferRule.of("FUNC_INGEST", "FUNC_SFTP_A_ROOT", COPY, MOVE),
                TransferRule.of("FUNC_SFTP_A_ROOT", "FUNC_INGEST", COPY, MOVE),
                TransferRule.of("FUNC_INGEST", "FUNC_SFTP_B_OUT", COPY)));

// 起動時に 1 回。基底ディレクトリは存在していなければならない。領域ルートはなければ作る
FileSpaces spaces = FileSpaces.initialize(config);
```

許可ルールには機能ID領域どうしの転送だけを書きます。自動で加わるルールはありません。送信元または送信先に `@temp` を書いた許可ルールは、設定の構築時に `IllegalArgumentException` になります。

一時領域は、許可判定では「現在の機能ID」の領域として扱います。一時領域は自分の機能ID領域の作業場であり、自分の機能IDの権限を引き継ぎます。

- 自分の一時領域どうし、自分の一時領域 ⇔ 自分の機能ID領域 の copy / move は、許可ルールなしで許可されます。
- 自分の一時領域 → 他の機能ID領域 X は `(現在の機能ID → X)` のルールで、X → 自分の一時領域 は `(X → 現在の機能ID)` のルールで判定します。
- 機能IDが束縛されていなければ、一時領域どうしの copy / move だけが許可されます。

上の設定の例では、`FUNC_INGEST` の処理なら、一時領域から `FUNC_SFTP_A_ROOT` へ copy / move でき、`FUNC_SFTP_B_OUT` へは copy だけできます。`FUNC_SFTP_B_OUT` の処理では、一時領域から `FUNC_SFTP_A_ROOT` へは転送できません。

## 共用領域

共用領域は、設定で許可した複数の機能IDが、自分の機能ID領域と同じように読み書きできる領域です。共用領域は ID で区別し、いくつでも定義できます。許可していない機能IDと、機能IDが束縛されていない処理は、一覧を含めて一切使えません。既定では、どの機能IDも共用領域を使えません。

### 設定の例

`FileSpacesConfig` の 4 つ目の引数に、共用領域の定義（`SharedSpaceDefinition`）を並べます。共用領域を使わない場合は、3 引数のコンストラクタで作れます。

```java
FileSpacesConfig config = new FileSpacesConfig(
        List.of(new BaseDirectory("app", Path.of("/var/app/data"))),
        List.of(
                SpaceDefinition.temp("app", "temp"),
                SpaceDefinition.function("FUNC_INGEST", "app", "functions/FUNC_INGEST"),
                SpaceDefinition.function("FUNC_REPORT", "app", "functions/FUNC_REPORT"),
                SpaceDefinition.function("FUNC_EXPORT", "app", "functions/FUNC_EXPORT")),
        List.of(TransferRule.of("FUNC_REPORT", "FUNC_EXPORT", COPY)), // 共用領域の ID は書けない
        // 共用領域：ID、基底ディレクトリ、サブパス、使ってよい機能ID
        List.of(new SharedSpaceDefinition("exchange", "app", "shared/exchange", Set.of("FUNC_INGEST", "FUNC_REPORT"))));
```

設定の構築時に、次のものは `IllegalArgumentException` になります。

- 共用領域の ID が空、`/` を含む、`@` で始まる（`@` は `@temp` のような特別な ID のために予約しています）。
- 共用領域の ID が、機能ID、`@temp`、ほかの共用領域の ID と重なる（領域の ID は 1 つの名前空間です）。
- 使ってよい機能ID が空、または定義済みの機能ID でないもの（未定義の ID、`@temp`、共用領域の ID）を含む。
- 未定義の基底ディレクトリを参照する。同じ基底ディレクトリの中で、ほかの領域（機能ID・一時・共用）とサブパスが重なる。
- 許可ルールの送信元または送信先に、共用領域の ID を書く（共用領域は、許可判定では現在の機能IDとして扱うため）。

初期化（`FileSpaces.initialize`）では、ほかの領域と同じく共用領域のディレクトリを作り、シンボリックリンクなどで実パスが基底ディレクトリの外に出るもの、ほかの領域のルートと重なるものを拒否します。

### ハンドルの取得と操作

ハンドルは `FileSpaceManager#sharedSpace(id)` で取ります。設定にない ID（機能ID・`@temp` を含む）だけが `SpaceAccessDeniedException` になり、許可されているかは操作のときに判定します（`space(functionId)` と同じ考え方です）。`new SharedSpace("exchange")` と手で作ったハンドルでも、同じく操作のときに判定します。

```java
ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_INGEST").run(() -> {
    try (FileSpaceManager manager = spaces.openManager()) {
        SharedSpace exchange = manager.sharedSpace("exchange");
        manager.write(exchange.path("daily/summary.csv"), bytes, false); // 自分の機能ID領域と同じように書ける
        for (SpaceEntry entry : manager.listFiles(exchange.path("daily"))) {
            ...
        }
        // 共用領域 ⇔ 自分の機能ID領域 は許可ルールなしで転送できる
        manager.copy(exchange.path("daily/summary.csv"), manager.currentSpace().path("archive/summary.csv"));
    }
});
```

- **共用領域の中では、ファイルの持ち主を区別しません。** 使ってよい機能ID は、ほかの機能IDが置いたファイルも読み、上書きし、削除できます。
- `close()` は共用領域を消しません。中身は機能ID領域と同じく残り続けます。
- パスの検査（`..` などの拒否、実パスでの領域外の拒否、領域ルートの削除の拒否）は、ほかの領域と同じです。
- 基盤は共用領域にロックを持ちません。`write` と copy はアトミックに確定し、同じファイルに同時に書けば最後に確定したものが残ります。排他が必要なら、アプリで行ってください。

### 転送の判定

使ってよい共用領域は、copy / move の判定では「現在の機能ID」の領域として扱います（一時領域と同じ考え方です）。現在の機能IDを X、X に許可された共用領域を S・S2、許可されていない共用領域を N、ほかの機能IDを Y とします。

| 送信元 | 送信先 | 結果 |
|------|------|------|
| S | X の機能ID領域、自分の一時領域、S2、S の中 | 許可（ルールなし） |
| X の機能ID領域、自分の一時領域、S2 | S | 許可（ルールなし） |
| S | Y の機能ID領域 | `X → Y` のルールがあれば許可 |
| Y の機能ID領域 | S | `Y → X` のルールがあれば許可 |
| N | どこでも | 拒否（ルールを見る前） |
| どこでも | N | 拒否（ルールを見る前） |
| S（機能IDが束縛されていない） | どこでも | 拒否 |

**共用領域の中身は、許可ルールの範囲で外へ渡せます。** たとえば上の設定で、`FUNC_REPORT` の処理は、共用領域 `exchange` のファイルを `FUNC_REPORT → FUNC_EXPORT` のルールで `FUNC_EXPORT` の領域へ copy できます。`FUNC_INGEST` が置いたファイルも同じです。共用領域を使ってよい機能ID には、それぞれの許可ルールの範囲で、共用領域の中身を外へ出せることを踏まえて許可してください。

## 実行領域

実行領域は、同じ機能IDのバッチを並行に動かすとき、実行ごとに入力と出力を分けて置く領域です。機能IDと**実行識別名**（同じ機能IDの実行を区別する名前）の組ごとに、設定で宣言します。機能ID と実行識別名を束縛した処理は自分の実行領域だけを使え、同じ機能IDの別の実行の実行領域は、一覧を含めて一切使えません。

### 設定の例

`FileSpacesConfig` の 5 つ目の引数に、実行領域の定義（`RunSpaceDefinition`）を並べます。実行領域を使わない場合は、4 引数・3 引数のコンストラクタで作れます。

```java
FileSpacesConfig config = new FileSpacesConfig(
        List.of(new BaseDirectory("app", Path.of("/var/app/data"))),
        List.of(
                SpaceDefinition.temp("app", "temp"),
                SpaceDefinition.function("FUNC_INGEST", "app", "functions/FUNC_INGEST"),
                SpaceDefinition.function("FUNC_BATCH", "app", "functions/FUNC_BATCH")),
        // 実行領域との転送は、持ち主の機能ID（FUNC_BATCH）のルールで判定する。実行領域の ID は書けない
        List.of(TransferRule.of("FUNC_INGEST", "FUNC_BATCH", COPY)),
        List.of(),
        // 実行領域：機能ID、実行識別名、基底ディレクトリ、サブパス
        List.of(
                new RunSpaceDefinition("FUNC_BATCH", "run-1", "app", "runs/FUNC_BATCH/run-1"),
                new RunSpaceDefinition("FUNC_BATCH", "run-2", "app", "runs/FUNC_BATCH/run-2")));
```

設定の構築時に、次のものは `IllegalArgumentException` になります。

- 機能ID・実行識別名・基底ディレクトリ名が空。実行識別名が `/` を含む。サブパスが規則に合わない。
- 機能ID が定義済みの機能ID でない（未定義の ID、`@temp`、共用領域の ID）。同じ機能ID と実行識別名の組を 2 つ定義する。
- 未定義の基底ディレクトリを参照する。同じ基底ディレクトリの中で、ほかの領域（機能ID・一時・共用・ほかの実行領域）とサブパスが重なる。
- 許可ルールの送信元または送信先に、実行領域の ID（`FUNC_BATCH/run-1`）を書く（未定義の領域ID として拒否されます）。

初期化では、ほかの領域と同じく実行領域のディレクトリを作り（既にあればそのまま使い）、実パスが基底ディレクトリの外に出るもの、ほかの領域のルートと重なるものを拒否します。

### ハンドルの取得と操作

実行ごとの処理は、機能ID と並べて実行識別名を束縛し、`currentRunSpace()` で自分の実行領域を取ります。

```java
ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_BATCH")
        .where(ExecutionContext.RUN_NAME, "run-1")
        .run(() -> {
            try (FileSpaceManager manager = spaces.openManager()) {
                RunSpace run = manager.currentRunSpace();                     // FUNC_BATCH/run-1
                byte[] input = manager.readAllBytes(run.path("in/input.csv"));
                manager.write(run.path("out/result.csv"), process(input), false);
                // 自分の実行領域 ⇔ 自分の機能ID領域 は許可ルールなしで転送できる
                manager.copy(manager.currentSpace().path("master/codes.csv"), run.path("work/codes.csv"));
            }
        });
```

- 実行識別名を束縛しない処理（入力の振り分け・準備など）は、その機能IDのすべての実行領域を使えます。ハンドルは `runSpace("FUNC_BATCH", "run-2")` で取ります。`runSpace(...)` は設定にない組だけを拒否し、使えるかどうかは操作のときに判定します。
- 実行識別名を束縛した処理では、同じ機能IDの別の実行の実行領域は、読み書き・一覧・copy / move のどれもできません。
- 束縛した実行識別名が設定にない（空文字、`/` を含む値を含む）と、その機能IDの実行領域はどれも使えません。機能ID領域は今までどおり使えます。
- `close()` は実行領域を消しません。実行の結果は、後続の処理やアプリの外が受け取れるように残ります。片付けはアプリや運用で行ってください。
- 実行識別名の束縛も、機能IDと同じく同じスレッドの中にだけ伝わります。

### 転送の判定

実行領域は、copy / move の判定では**持ち主の機能IDの領域**として扱います（置き換えはしません）。現在の機能IDを F、F の実行識別名を R・R1・R2、ほかの機能IDを X、X の実行識別名を Q とします。

| 束縛 | 送信元 | 送信先 | 結果 |
|------|------|------|------|
| F と R | `RunSpace(F, R)` | F の機能ID領域、自分の一時領域、使ってよい共用領域 | 許可（ルールなし） |
| F と R | F の機能ID領域、自分の一時領域、使ってよい共用領域 | `RunSpace(F, R)` | 許可（ルールなし） |
| F と R | `RunSpace(F, R)`、F の機能ID領域 | `RunSpace(F, R2)` | 拒否（ルールを見る前） |
| F だけ | `RunSpace(F, R1)`、F の機能ID領域 | `RunSpace(F, R2)` | 許可（ルールなし） |
| F（実行識別名の有無によらない） | F の機能ID領域、自分の実行領域 | `RunSpace(X, Q)` | `F → X` のルールがあれば許可 |
| F（実行識別名の有無によらない） | `RunSpace(X, Q)` | F の機能ID領域、自分の実行領域 | `X → F` のルールがあれば許可 |
| 機能IDが束縛されていない | 自分の一時領域 | 実行領域 | 拒否 |

他の機能ID X の実行領域は、X の機能ID領域と同じく、現在の機能IDと X の間に（向きを問わず）許可ルールがあれば一覧できます。

## 使い方

### 操作の許可

| 操作 | 自分の機能ID領域 | 自分が払い出した一時領域 | 使ってよい共用領域 | 自分の実行領域 | 他の機能ID領域・他の機能IDの実行領域 | 他のインスタンスの一時領域・使ってよくない共用領域・同じ機能IDの別の実行の実行領域 |
|------|:---:|:---:|:---:|:---:|:---:|:---:|
| `listFiles` | 可 | 可 | 可 | 可 | 現在の機能IDとの間に（向きを問わず）許可ルールがあれば可 | 不可 |
| 読み書き・ディレクトリ作成・削除 | 可 | 可 | 可 | 可 | 不可 | 不可 |
| `copy` / `move` | 可 | 可 | 可 | 可 | 現在の機能IDの許可ルールがあれば可（どちらかが自領域であること。一時領域と使ってよい共用領域は現在の機能ID、実行領域は持ち主の機能IDとして判定） | 不可 |
| `backup`（領域の退避） | 可 | 不可 | 可 | 可 | 不可（許可ルールがあっても） | 不可 |

「自分の実行領域」は、持ち主が現在の機能IDで、実行識別名を束縛していないか、束縛した実行識別名と等しい実行領域です。

`copy`（と、別ファイルシステム間の `move`）は、送信先と同じディレクトリに `.filespace-tmp-` で始まる一時名でコピーし、完成してから送信先の名前に付け替えます。コピー中に送信先の名前で書きかけのものが見えることはありません。

### Web（リクエストごと）

リクエストの入口で機能IDを束縛し、リクエストごとに `FileSpaceManager` を開いて閉じます。仮想スレッドでも動きます。
Spring Boot（MVC）に組み込む事例は [examples/spring-boot-sample](examples/spring-boot-sample/README.md) にあります。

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
            // 自分の機能ID領域へ移す（一時領域 ⇔ 自分の機能ID領域 は許可ルールなしで許可される）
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
        // 一時領域で作ったものも、FUNC_INGEST -> FUNC_SFTP_A_ROOT のルールで連携先へ送れる
        TempSpace work = manager.createTempSpace();
        writeSummary(manager, work.path("summary.csv")); // 一時領域で集計結果を作る（アプリ側の処理）
        manager.move(work.path("summary.csv"), partnerA.path("incoming/summary.csv"));
    }
});
```

### 全部読む・全部書く・拡張子の取り出し

小さなファイルなら、ストリームを開かずに 1 行で読み書きできます。権限と検査は `newInputStream` / `newOutputStream` と同じです。

```java
FunctionSpace own = manager.currentSpace();
SpacePath report = own.path("out/report.csv");

manager.write(report, bytes, false);           // 一時名に書き終えてから report.csv に確定する（既にあれば SpaceIoException）
manager.write(report, newBytes, true);         // 一時名に書き終えてから、既存の report.csv を一度の操作で置き換える
byte[] content = manager.readAllBytes(report); // 内容をすべて読む

String extension = report.extension();         // "csv"（ドットを含まない。拡張子がなければ空文字）
String baseName = report.baseName();           // "report"
```

- `readAllBytes` で読めるのは `Integer.MAX_VALUE - 8` バイトまでです。超えるファイルは読まずに `SpaceIoException` になります。大きなファイルは `newInputStream` で読んでください。
- `write` は、copy と同じく `.filespace-tmp-` で始まる一時名に書いてから付け替えるので、書きかけの内容が最終名で見えることはありません。`overwrite=true` の置き換えではファイルの実体が新しくなり、既存のファイルの権限・所有者・ほかのハードリンクは引き継ぎません。
- 拡張子は最後のドットより後ろです。`archive.tar.gz` は `gz`、`.hidden` と `a.` は拡張子なし（`baseName()` は名前そのもの）です。大文字小文字は変えません。

### 領域の退避（履歴バックアップ）

`backup(space)` は、領域の中身を、領域ルートの直下の `backup/<日時>/` へ同じ相対パスで移します。次の処理の前に、前回の入出力を退避しておく場面で使います。

```java
ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_INGEST").run(() -> {
    try (FileSpaceManager manager = spaces.openManager()) {
        SpacePath saved = manager.backup(manager.currentSpace()); // FUNC_INGEST:/backup/2026-12-10_153012345
        for (SpaceEntry entry : manager.listFiles(saved)) {       // 退避先は普通のディレクトリとして扱える
            ...
        }
    }
});
```

- `<日時>` は、退避を始めた時刻をサーバーの既定のタイムゾーンで `yyyy-MM-dd_HHmmssSSS` の形にしたものです。
- ディレクトリは元にも残ります（中は空になります）。ファイル・シンボリックリンク（リンクそのもの）・特殊ファイルは、その項目そのものが移ります。
- ルートの直下の `backup` と、`.filespace-tmp-` で始まる名前の項目は移しません。
- 退避できるのは自領域（自分の機能ID領域・使ってよい共用領域・自分の実行領域）だけです。他の機能IDの領域は、許可ルールがあっても退避できません。一時領域は退避できません。
- 途中で失敗すると、そこで止めて `SpaceIoException` を投げます。移した分は元に戻しません（例外の文に退避先が載ります）。
- 古い退避は、`listFiles` と `delete` で消してください。

### 注意

- `FileSpaceManager` はスレッドセーフではありません。1 つの処理（1 スレッド）の中で使い、必ず閉じてください。
- 機能IDと実行識別名の束縛は、同じスレッド内の呼び出しにだけ伝わります。別のスレッドで基盤を使う場合は、そのスレッドで束縛し直してください。
- 相対パスに `..`、先頭の `/`、`.` だけの要素、空要素（`a//b`、末尾の `/`）、バックスラッシュ、NUL 文字、`.filespace-tmp-` で始まる要素は使えません。URL から取り出した値は、デコードしてから渡してください。
- `.filespace-tmp-` は基盤が copy の作業中に使う予約接頭辞です。この名前のものは `listFiles` に現れず、配下にこの名前を含むディレクトリは copy / move できません。プロセスが copy の途中で異常終了すると、この名前のものが送信先のディレクトリに残ることがあります。
- 領域外を指すシンボリックリンクをたどる操作は拒否されます。`delete` の対象がリンクなら、リンク自体だけを消します。

## null 注釈（JSpecify）

公開 API（`cherry.filespace` と `cherry.filespace.config`）は、パッケージ単位で `@NullMarked`（`org.jspecify.annotations.NullMarked`）です。注釈のない引数・戻り値・フィールドは `null` を取りません。公開 API には `null` を取りうる引数・戻り値はなく、値がないことは `Optional` で表します（たとえば `FileSpacesConfig#tempSpace()`）。内部で `null` を取りうる箇所には `@Nullable`（`org.jspecify.annotations.Nullable`）を付けています。

- 本体は、NullAway（Error Prone のプラグイン）でコンパイル時に null の扱いを検査しています。
- NullAway を使わない利用者のために、引数の `null` を実行時に拒否する検査（`NullPointerException`、`IllegalArgumentException`、`InvalidSpacePathException` など）も行います。
- JSpecify は `api` 依存なので、利用側のコンパイルクラスパスにも載ります。利用側で NullAway などを使えば、この注釈がそのまま効きます。

## ファイル操作を基盤に限る ArchUnit ルール（利用側のアプリでの使い方）

利用側のアプリが基盤を迂回してファイルを直接操作していないかを、ArchUnit のルールで検査できます。ルールは `testFixtures` で配っています。

- ルール：`cherry.filespace.archunit.FileSpaceArchRules.NO_DIRECT_FILE_ACCESS`
- 内容：基盤のパッケージ（`cherry.filespace`、`cherry.filespace.config`）の外のクラスは、次のファイル API に依存してはならない。
  - `java.nio.file.Files`、`java.nio.file.FileSystems`、`java.nio.file.spi.FileSystemProvider`
  - `java.io.File`、`FileInputStream`、`FileOutputStream`、`FileReader`、`FileWriter`、`RandomAccessFile`
  - `java.nio.channels.FileChannel`、`AsynchronousFileChannel`
  - `Path#toFile`、`Path#toRealPath` の呼び出し
- `Path` 型を引数・フィールド・戻り値に持つことと、`Path.of`、`Path#resolve` などファイルシステムに触れない `Path` の操作は許可します。
- 違反したときのメッセージには、ルールの説明文、違反したクラスの名前、使った API の名前が出ます。

### 取り込み方

jar は [GitHub Releases](https://github.com/agwlvssainokuni/java-file-space-manager/releases) からも入手できます（[リリースと CI](#リリースと-ci)）。Maven リポジトリには公開していないので、依存関係として取り込むときは、ソースから複合ビルドなどで取り込みます。

Gradle の複合ビルド（`includeBuild`）で取り込む例です。

```kotlin
// settings.gradle.kts（利用側）
includeBuild("../java-file-space-manager")
```

```kotlin
// build.gradle.kts（利用側）
dependencies {
    implementation("cherry.filespace:java-file-space-manager:0.3.1")
    // ArchUnit（archunit-junit5）も一緒に入る
    testImplementation(testFixtures("cherry.filespace:java-file-space-manager:0.3.1"))
}
```

同じビルドの中のサブプロジェクトとして置く場合は、プロジェクト依存で取り込みます。

```kotlin
dependencies {
    implementation(project(":java-file-space-manager"))
    testImplementation(testFixtures(project(":java-file-space-manager")))
}
```

### テストの例

自分のクラスを取り込み、ルールを当てます。`ImportOption.DoNotIncludeTests` で自分のテストのクラスを除外してください。テストでは `Files` を使うことが多く、除外しないとテストのクラスが違反になります。

```java
import cherry.filespace.archunit.FileSpaceArchRules;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "com.example.app",
                importOptions = ImportOption.DoNotIncludeTests.class)
class FileAccessArchTest {
    @ArchTest
    static final ArchRule noDirectFileAccess = FileSpaceArchRules.NO_DIRECT_FILE_ACCESS;
}
```

- ルールは網羅を目指していません。対象外の経路（`java.util.zip.ZipFile`、`Scanner(File)` など）と、検出の限界は [docs/design-notes.md](docs/design-notes.md) の 9.5 にまとめています。
- 成果物をパッケージリポジトリ（Maven Central など）へ公開することは、別の作業です。今は上の `includeBuild` かプロジェクト依存で取り込んでください。

## ビルド・テスト・計測

必要なもの：Java 25（Gradle のツールチェーンで指定しています）。Gradle は Wrapper を使うので、別に入れる必要はありません。

```bash
# ビルド（コンパイル・テストを含む）
./gradlew build

# テストだけ
./gradlew test

# 特定のテストクラスだけ
./gradlew test --tests 'cherry.filespace.TraversalAttackTest'

# ライセンスヘッダの確認だけ（check と build にも含まれます）
./gradlew spotlessCheck

# ライセンスヘッダのないファイルにヘッダを付ける
./gradlew spotlessApply

# オーバーヘッドの計測（テストではありません。結果は docs/design-notes.md に記録しています）
./gradlew benchmark
```

- 本体（`src/main`）は JDK 以外のライブラリに依存しません。ただし、null 注釈の JSpecify だけを例外とします。ArchUnit は `testFixtures` だけで使い、テストは JUnit 6（JUnit Jupiter）を使います。
- コンパイルは `-Xlint:all -Werror` で行います（警告があるとビルドが失敗します）。Error Prone の標準チェックは、本体・`testFixtures`・テストのすべてで動きます。NullAway は本体だけで動きます。
- `NullAwayProbeTest` は、本体と同じ NullAway の設定で小さなソースをコンパイルし、NullAway が効いていることを確かめます。`./gradlew test` から動かしてください（必要なシステムプロパティと JVM 引数は `build.gradle.kts` が渡します）。
- テストは `@TempDir` の一時ディレクトリと実際のシンボリックリンクを使います。権限で失敗を模擬するテストは、POSIX のファイルシステムで、root 以外のユーザーで実行したときだけ動きます（それ以外では自動的にスキップされます）。
- **ライセンスヘッダ**：Java のソース（すべてのソースセットと `src/test/resources/nullaway-probe/` の確認用ソース）と、ルートの `*.gradle.kts` の先頭には、Apache License 2.0 のヘッダ（`Copyright <年> agwlvssainokuni`）を付けます。`./gradlew check`（`build` を含む）が Spotless の `spotlessCheck` でヘッダを確かめ、ヘッダがない、または文面が違うファイルがあると、そのファイル名を出して失敗します。新しいファイルにヘッダを付けるときは `./gradlew spotlessApply` を実行してください（年はその年になります。年は 4 桁の西暦ならどの年でも確認に通ります）。Spotless はヘッダだけを扱い、コードの整形はしません。
- **カバレッジ**：`./gradlew test`（`build` を含む）を実行すると、テストのあとに JaCoCo のカバレッジの報告が自動で作られます。対象は本体（`src/main`）のクラスだけで、下限はありません（値でビルドは失敗しません）。
  - HTML：`build/reports/jacoco/test/html/index.html`
  - XML：`build/reports/jacoco/test/jacocoTestReport.xml`
- **テストの一覧（PCL）**：テストクラスごとに、条件と確認事項をマトリクスに並べたチェックリストを [docs/pcl/](docs/pcl/README.md) に置いています。
- プロジェクトのバージョンは `build.gradle.kts` の `version` です。
- `./gradlew assemble` で、`build/libs/` に次の jar ができます（`<版>` はバージョン）。

  | ファイル | 中身 |
  |---|---|
  | `java-file-space-manager-<版>.jar` | 本体 |
  | `java-file-space-manager-<版>-sources.jar` | 本体のソース |
  | `java-file-space-manager-<版>-javadoc.jar` | 本体の Javadoc |
  | `java-file-space-manager-<版>-test-fixtures.jar` | 利用側に配る ArchUnit のルール（`FileSpaceArchRules`） |

## リリースと CI

GitHub Actions で、次のことを行います。

| ワークフロー | 動くとき | すること |
|---|---|---|
| CI（`.github/workflows/ci.yml`） | `main` への push、pull request | Ubuntu・macOS・Windows で、基盤と事例（`examples/spring-boot-sample`）をそれぞれ `./gradlew build` する |
| Release（`.github/workflows/release.yml`） | `v` で始まるタグの push | タグとバージョンを照合し、CI と同じビルド・テストを通してから、GitHub Release を作る |

- ビルド・テストの中身は `.github/workflows/build.yml` にまとめ、CI と Release の両方から呼び出します。
- テストの結果とカバレッジの報告は、OS ごとに実行結果の成果物（`reports-<OS>`）として残ります。テストが失敗したときも残ります。
- Windows では、POSIX の権限や FIFO を使うテストは自動的にスキップされます。シンボリックリンクを作れない環境では、リンクを使うテストもスキップされます。
- 改行コードは `.gitattributes` で LF にそろえています（`*.bat` は CRLF のまま）。
- ワークフローで使うアクションは、コミットの SHA で固定しています（版はコメントに書いています）。
- Dependabot（`.github/dependabot.yml`）が週に 1 回、GitHub Actions と Gradle（基盤と事例のそれぞれ）の依存の更新を確かめ、種類ごとに 1 つの pull request にまとめて知らせます。

### リリースの手順

1. `build.gradle.kts` の `version` を、出したいバージョンにする。
2. コミットを `main` に push し、CI が 3 つの OS で合格することを確かめる。
3. このリリースの変更点を書いたファイル（例：`build/release-changes.md`）を用意し、それを注釈にした `v<バージョン>` のタグ（例：`v0.0.1`）を打って push する。

```bash
git tag -a --cleanup=verbatim -F build/release-changes.md v0.0.1
git push origin v0.0.1
```

- 注釈は Markdown で書き、リリースの説明文の「このリリースの変更点」にそのまま入ります。`--cleanup=verbatim` を付けないと、`#` で始まる行（Markdown の見出し）が消えます。
- 注釈付きのタグでない、または注釈が空だと、テストの前に止まり、リリースは作られません。
- タグとバージョンが違うと（例：タグが `v0.0.2` で `version` が `0.0.1`）、テストの前に止まり、リリースは作られません。
- テストがどれか 1 つの OS で失敗しても、リリースは作られません。
- リリースには、上の 4 つの jar と、それぞれの SHA-256（`SHA256SUMS`）を添付します。リリースの説明文は、`.github/release-notes.md` のひな形（概要、このリリースの変更点、添付ファイルと実行時に必要なもの、確かめ方）から作り、最後に前のタグとの比較のリンクを自動で付けたものです。ひな形の `@TAG@` と `@VERSION@` はタグとバージョンに、`@JSPECIFY@` と `@ARCHUNIT@` は `build.gradle.kts` に書いた依存の座標に、`@CHANGES@` の行はタグの注釈に置き換わります。置き換えていない `@...@` が残ると、リリースを作らずに止まります。
