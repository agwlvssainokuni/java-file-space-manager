# マトリクス型 PCL：`RunSpaceInitTest`（実行領域の初期化とハンドルの型）

対象：`src/test/java/cherry/filespace/RunSpaceInitTest.java`
仕様：`docs/specification.md` 2.2、2.3、3.3（`Space` と各 record）、4.3、10.2 の 27、10.4 の 19

ハンドルの取得（`currentRunSpace`・`runSpace`）は `RunSpaceAccessTest.md` で扱います。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。テストの設定（`RunSpaceTestConfigs`）は次のとおりです。

- 基底ディレクトリ：`app`・`partner`
- 領域定義：`@temp`（`app` / `temp`）、機能ID `f`（`app` / `functions/f`）、`g`（`app` / `functions/g`）、`h`（`partner` / `h`）
- 共用領域：`s1`（`app` / `shared/s1`、使ってよい機能ID は `f`・`g`）
- 実行領域：`f/r1`（`app` / `runs/f/r1`）、`f/r2`（`app` / `runs/f/r2`）、`g/q1`（`partner` / `runs/g/q1`）
- 許可ルール：`f` → `g`（`COPY`・`MOVE`）、`g` → `f`（`COPY`）

リンクを使う列（C06〜C08）は、リンクを作れない環境では飛ばします（`assumeTrue`）。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 | C12 | C13 | C14 | C15 | C16 | C17 | C18 | C19 | C20 | C21 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[初期化する実行領域]** |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-1.1 | └ 基底ディレクトリ `app` に置いた実行領域 `f/r1` | ◯ |    |    | ◯ |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-1.2 | └ 基底ディレクトリ `app` に置いた実行領域 `f/r2` |    | ◯ |    |    |    |    | ◯ | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-1.3 | └ 別の基底ディレクトリ `partner` に置いた実行領域 `g/q1` |    |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2 | **[実行領域のルートの状態（初期化の前）]** |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.1 | └ 既にあり、中にファイルがある |    |    |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.2 | └ サブパスの途中（`app/runs`）がリンクで、基底ディレクトリの外を指す |    |    |    |    |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.3 | └ リンクで、機能ID領域 `g` のルートを指す |    |    |    |    |    |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.4 | └ リンクで、ほかの実行領域 `f/r1` のルートを指す |    |    |    |    |    |    |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-3 | **[取得・作成の操作]** |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-3.1 | └ `new RunSpace(functionId, runName)` |    |    |    |    |    |    |    |    | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-3.2 | └ `FileSpaces#runRoot(RunSpace)`（パッケージ内） |    |    |    | ◯ | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-4 | **[機能ID]** |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-4.1 | └ `f` |    |    |    | ◯ | ◯ |    |    |    |    | ◯ | ◯ | ◯ | ◯ | ◯ |    | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-4.2 | └ null |    |    |    |    |    |    |    |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-4.3 | └ 空文字 |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |    |    |    |
| IN | IN-5 | **[実行識別名]** |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-5.1 | └ 設定にある（`r1`） |    |    |    | ◯ |    |    |    |    | ◯ |    |    |    |    |    | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-5.2 | └ 設定にない（`undeclared`） |    |    |    |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-5.3 | └ null |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-5.4 | └ 空文字 |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |    |    |    |    |    |    |    |
| IN | IN-5.5 | └ `/` を含む |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-5.5.1 | 　└ 中ほど（`r/1`） |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |    |    |    |    |    |    |
| IN | IN-5.5.2 | 　└ 先頭（`/r1`） |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |    |    |    |    |    |
| IN | IN-5.5.3 | 　└ 末尾（`r1/`） |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |    |    |    |    |
| IN | IN-6 | **[比べる・表す]** |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-6.1 | └ `id()` |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |    |    |
| IN | IN-6.2 | └ `path("in/data.csv").toString()` |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |    |
| IN | IN-6.3 | └ `rootPath().toString()` |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |
| IN | IN-6.4 | └ `path(x)` と `rootPath().resolve(x)` を比べる |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |
| IN | IN-6.5 | └ 別の実行識別名の `RunSpace` と比べる |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |
| IN | IN-6.6 | └ 同じ機能ID の `FunctionSpace` と比べる |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |
| OU | OU-1 | **[初期化の成功]** |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-1.1 | └ 実行領域のルートのディレクトリができる | ◯ | ◯ | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-1.2 | └ 既にあった中身が残る |    |    |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-1.3 | └ 設定にある組の `runRoot` が値を返す |    |    |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-1.4 | └ 設定にない組の `runRoot` が空 |    |    |    |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-2 | **[表現]** |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-2.1 | └ `id()` が `f/r1` |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |    |    |
| OU | OU-2.2 | └ `f/r1:/in/data.csv` |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |    |
| OU | OU-2.3 | └ `f/r1:/` |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |
| OU | OU-2.4 | └ 2 通りの作り方のパスが等しい |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |
| OU | OU-3 | **[ハンドルの区別]** |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-3.1 | └ 等しくない |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ | ◯ |
| OU | OU-4 | **[拒否]** |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-4.1 | └ `IllegalArgumentException` になる |    |    |    |    |    | ◯ | ◯ | ◯ |    |    | ◯ | ◯ | ◯ | ◯ | ◯ |    |    |    |    |    |    |
| OU | OU-4.2 | └ `NullPointerException` になる |    |    |    |    |    |    |    |    | ◯ | ◯ |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-4.3 | └ 例外の文に、初期化した実行領域の ID を含む |    |    |    |    |    | ◯ | ◯ | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-4.4 | └ 例外の文に、重なる相手の実行領域の ID を含む |    |    |    |    |    |    |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `createsRunSpaceRoots`（`f/r1`） — `app/runs/f/r1` を作る
- C02: `createsRunSpaceRoots`（`f/r2`） — `app/runs/f/r2` を作る
- C03: `createsRunSpaceRoots`（`g/q1`） — 別の基底ディレクトリの `partner/runs/g/q1` を作る
- C04: `reusesExistingRunSpaceRoot`（`f/r1`） — 既にあるルートの中のファイルが残り、`runRoot` が値を返す。一連の流れとして 1 列（ファイルを置く → 初期化 → 中身 → `runRoot`）
- C05: `reusesExistingRunSpaceRoot`（`f/undeclared`） — 設定にない組の `runRoot` は空
- C06: `rejectsRunRootEscapingBaseDirectoryThroughSymlink` — `app/runs` が外を指すリンクなら拒否し、文に `f/r1` を書く。同じ例外を見るので 1 列（拒否 → 文）
- C07: `rejectsRunRootOverlappingAnotherRootThroughSymlink` — `f/r2` のルートが機能ID領域 `g` のルートを指すリンクなら拒否し、文に `f/r2` を書く。同じ例外を見るので 1 列（拒否 → 文）
- C08: `rejectsRunRootOverlappingAnotherRunRootThroughSymlink` — `f/r2` のルートが `f/r1` のルートを指すリンクなら拒否し、文に両方の ID を書く。同じ例外を見るので 1 列（拒否 → 文）
- C09: `handleRejectsNull`（機能ID が null） — `NullPointerException`
- C10: `handleRejectsNull`（実行識別名が null） — `NullPointerException`
- C11: `handleRejectsInvalidRunName`（`""`） — `IllegalArgumentException`
- C12: `handleRejectsInvalidRunName`（`r/1`） — `IllegalArgumentException`
- C13: `handleRejectsInvalidRunName`（`/r1`） — `IllegalArgumentException`
- C14: `handleRejectsInvalidRunName`（`r1/`） — `IllegalArgumentException`
- C15: `handleRejectsEmptyFunctionId` — 空の機能ID は `IllegalArgumentException`
- C16: `handleIdAndPathRepresentation`（`id()`） — `f/r1`
- C17: `handleIdAndPathRepresentation`（`path("in/data.csv")`） — `f/r1:/in/data.csv`
- C18: `handleIdAndPathRepresentation`（`rootPath()`） — `f/r1:/`
- C19: `handleIdAndPathRepresentation`（`x/y.txt`） — 2 通りの作り方のパスが等しい
- C20: `handleIdAndPathRepresentation`（`f/r2` と比べる） — 等しくない
- C21: `handleIdAndPathRepresentation`（`FunctionSpace(f)` と比べる） — 等しくない

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [実行領域のルートの状態]：リンクで別の領域のルートの「中」を指す場合はありません。C07・C08 のリンクはルートそのものを指します。
  - [取得・作成の操作]：`runRoot` はパッケージ内のメソッドで、公開 API ではありません。初期化の結果を外から見る手段として使っています。
  - [機能ID]：ハンドルの機能ID は、設定にあるかどうかを見ないので、設定にない機能ID の列はありません（仕様 3.3 のとおり、受理するだけです）。
- 1 つの `@Test` に入っている独立した検証は、列に分けています。9 メソッドで 21 列です。1 列にまとめた判断は対応表に書いています。パラメータ化テストは値ごとに分けています（C11〜C14）。
- C01〜C03 はディレクトリができることだけを確かめ、ルートが実パスで基底ディレクトリの配下にあることは確かめていません。
- C06〜C08 は、リンクを作れない環境では飛ばされ、何も確かめません。
- C06 の文の確認は、実行領域の ID（`f/r1`）を含むことだけで、文の全体は確かめていません。
- このクラスでは ◯ のない行はありません。初期化の順序（領域定義 → 共用領域定義 → 実行領域定義、仕様 4.3）そのものは、どのテストクラスでも直接は確かめていません。
