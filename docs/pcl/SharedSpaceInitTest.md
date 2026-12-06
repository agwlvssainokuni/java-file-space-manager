# マトリクス型 PCL：`SharedSpaceInitTest`（共用領域の初期化とハンドルの取得）

対象：`src/test/java/cherry/filespace/SharedSpaceInitTest.java`
仕様：`docs/specification.md` 2.2、2.3、3.3（`Space` と各 record）、3.4（`initialize`）、3.5（`space`・`sharedSpace`）、4.3、5.3、10.2 の 15〜17、10.4 の 10・12・13

機能ID領域・一時領域のルートの初期化は `FileSpacesInitTest.md` で扱います。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。テストの設定（`SharedSpaceTestConfigs`）は次のとおりです。

- 基底ディレクトリ：`app`・`partner`
- 領域定義：`@temp`（`app` / `temp`）、機能ID `a`（`app` / `functions/a`）、`b`（`app` / `functions/b`）、`c`（`partner` / `c`）
- 共用領域：`s1`（`app` / `shared/s1`、使ってよい機能ID は `a`・`b`）、`s2`（`partner` / `shared/s2`、使ってよい機能ID は `a`）
- 許可ルール：`a` → `c`（`COPY`・`MOVE`）

リンクを使う列（C03・C04）は、リンクを作れない環境では飛ばします（`assumeTrue`）。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 | C12 | C13 | C14 | C15 | C16 | C17 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[初期化する共用領域]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ 基底ディレクトリ `app` に置いた共用領域（`s1`） | ◯ |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.2 | └ 別の基底ディレクトリ `partner` に置いた共用領域（`s2`） |   | ◯ |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2 | **[共用領域のルートの状態（初期化の前）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ 既にある |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.2 | └ リンクで、別の領域（機能ID領域 `a`）のルートそのものを指す |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.3 | └ リンクで、別の領域のルートの中を指す |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.4 | └ サブパスの途中がリンクで、基底ディレクトリの外を指す |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3 | **[取得・作成の操作]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ `sharedSpace(id)` |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |
| IN | IN-3.2 | └ `space(functionId)` |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |
| IN | IN-3.3 | └ `new SharedSpace(id)` |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |
| IN | IN-3.4 | └ 同じ ID の `SharedSpace` と `FunctionSpace` を比べる |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |
| IN | IN-3.5 | └ `path(x)` と `rootPath().resolve(x)` を比べる |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| IN | IN-4 | **[渡す ID]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1 | └ 設定にある共用領域 ID |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   | ◯ |   |   |   |   | ◯ |
| IN | IN-4.2 | └ 設定にない ID（`unknown`） |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |
| IN | IN-4.3 | └ 機能ID（`a`） |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |
| IN | IN-4.4 | └ `@temp` |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |
| IN | IN-4.5 | └ null |   |   |   |   |   |   |   |   |   |   | ◯ |   | ◯ |   |   |   |   |
| IN | IN-4.6 | └ 空文字 |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |
| IN | IN-4.7 | └ 設定にない任意の文字列（`anything`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |
| IN | IN-5 | **[機能ID]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1 | └ 束縛なし |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.2 | └ `a` に束縛（`s1`・`s2` を使ってよい） |   |   |   |   |   | ◯ |   | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |
| IN | IN-5.3 | └ `c` に束縛（どの共用領域も使ってよくない） |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6 | **[インスタンスの状態]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.1 | └ 閉じている |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1 | **[成功]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ 共用領域のルートのディレクトリができる | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.2 | └ その ID の `SharedSpace` を返す |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.3 | └ `id()` が渡した ID を返す |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |
| OU | OU-1.4 | └ `path(x)` と `rootPath().resolve(x)` が等しい |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| OU | OU-2 | **[ハンドルの区別]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ 同じ ID の `FunctionSpace` と等しくない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |
| OU | OU-3 | **[拒否]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3.1 | └ `IllegalArgumentException` になる |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |
| OU | OU-3.2 | └ `SpaceAccessDeniedException` になる |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |
| OU | OU-3.3 | └ `NullPointerException` になる |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |
| OU | OU-3.4 | └ 例外の文に、共用領域 ID を含む |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3.5 | └ 例外の文が `設定にない共用領域です: <id>` |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |
| OU | OU-3.6 | └ 失敗までに作ったディレクトリが残る |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `createsSharedSpaceRoots`（`s1`） — `app/shared/s1` を作る
- C02: `createsSharedSpaceRoots`（`s2`） — 別の基底ディレクトリの `partner/shared/s2` を作る
- C03: `rejectsSharedRootOverlappingAnotherRootThroughSymlink` — `s1` のルートが機能ID領域 `a` のルートを指すリンクなら拒否し、文に `s1` を書く。一連の流れとして 1 列（ルートの位置にリンクを作る → 初期化の拒否 → 文に `s1`）
- C04: `rejectsSharedRootEscapingBaseDirectoryThroughSymlink` — `partner/shared` が外を指すリンクなら拒否する
- C05: `sharedSpaceReturnsHandleRegardlessOfPermission`（束縛なしで `s1`） — ハンドルを返す
- C06: `sharedSpaceReturnsHandleRegardlessOfPermission`（`a` で `s2`） — ハンドルを返す
- C07: `sharedSpaceReturnsHandleRegardlessOfPermission`（`c` で `s1`） — 使ってよくない機能ID でもハンドルを返す
- C08: `rejectsUndefinedIdsAndCrossKindLookups`（`sharedSpace("unknown")`） — 拒否し、決まった文を書く。同じ例外を見るので 1 列（拒否 → 文）
- C09: `rejectsUndefinedIdsAndCrossKindLookups`（`sharedSpace("a")`） — 機能ID は拒否し、決まった文を書く。同じ例外を見るので 1 列（拒否 → 文）
- C10: `rejectsUndefinedIdsAndCrossKindLookups`（`sharedSpace("@temp")`） — 拒否し、決まった文を書く。同じ例外を見るので 1 列（拒否 → 文）
- C11: `rejectsUndefinedIdsAndCrossKindLookups`（`sharedSpace(null)`） — 拒否する
- C12: `rejectsUndefinedIdsAndCrossKindLookups`（`space("s1")`） — 共用領域 ID を機能ID として取得すると拒否する
- C13: `handleValidatesIdAndDiffersFromFunctionSpace`（`new SharedSpace(null)`） — `NullPointerException`
- C14: `handleValidatesIdAndDiffersFromFunctionSpace`（`new SharedSpace("")`） — `IllegalArgumentException`
- C15: `handleValidatesIdAndDiffersFromFunctionSpace`（`new SharedSpace("anything")`） — 設定にない ID でも作れ、`id()` がその ID を返す
- C16: `handleValidatesIdAndDiffersFromFunctionSpace`（`a` どうしの比較） — `SharedSpace` と `FunctionSpace` は等しくない
- C17: `handleValidatesIdAndDiffersFromFunctionSpace`（`s1` の `x/y.txt`） — 2 通りの作り方のパスが等しい

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [共用領域のルートの状態]：IN-2.1（既にあるルートをそのまま使う）と IN-2.3（リンクで別の領域のルートの中を指す、10.4 の 13）が空です。C03 のリンクはルートそのものを指しており、「中」を指す場合は確かめていません。
  - [取得・作成の操作]：`space(functionId)`（IN-3.2）は、共用領域 ID を渡す C12 だけです。
  - [渡す ID]：`sharedSpace` について、仕様 10.2 の 15 に挙がった ID（設定にない ID・機能ID・`@temp`・null）は、すべて列があります。
  - [機能ID]：拒否の列（C08〜C12）はすべて `a` に束縛した状態だけです。束縛なしで設定にない ID を渡す場合は確かめていません。
  - [インスタンスの状態]：IN-6.1（閉じたインスタンスの `sharedSpace`・`space`、10.2 の 17）が空です。
  - [拒否]：OU-3.6（失敗までに作ったディレクトリが残る）が空です。
- 1 つの `@Test` に入っている独立した検証は、列に分けています。6 メソッドで 17 列です。1 列にまとめた判断は対応表に書いています。`rejectsUndefinedIdsAndCrossKindLookups` のループは値ごとに分けています（C08〜C10）。
- C11（`sharedSpace(null)`）と C12（`space("s1")`）は、例外の型だけを確かめています。仕様 3.5 では `sharedSpace(null)` も `設定にない共用領域です: <id>` の文ですが、文は確かめていません。
- C04 は例外の型だけで、文に `s2` が出ることは確かめていません（C03 は確かめています）。
- C05〜C07 は返したハンドルが等しいことだけを確かめています。「ハンドルの取得は権限を与えない」（5.3）ことは、このクラスでは確かめていません。
- C03・C04 は、リンクを作れない環境では飛ばされ、何も確かめません。
- このクラスでは ◯ が付かない行：
  - IN-2.1（共用領域のルートが既にある、仕様 10.4 の 10）：【未作成】どのテストクラスにも列がありません。既にあるルートをそのまま使うことは、機能ID領域では `FileSpacesInitTest.reusesExistingRoots` で確かめていますが、その設定に共用領域はありません。
  - IN-2.3（リンクで、別の領域のルートの中を指す、仕様 10.4 の 13）：【未作成】どのテストクラスにも列がありません。C03 のリンクはルートそのものを指します。
  - IN-6.1（閉じている）：【他クラス】`SharedSpaceAccessTest.closedManagerIsDenied`・`ExecutionContextTest.operationsAfterCloseAreDenied` で確かめています（範囲：閉じた後の、機能ID `a` に束縛した `sharedSpace("s1")` と、`FUNC_INGEST` に束縛した `space(FUNC_INGEST)` が `SpaceAccessDeniedException` になること。どちらも例外の型だけ）。
  - OU-3.6（失敗までに作ったディレクトリが残る、仕様 4.3）：【未作成】どのテストクラスにも列がありません。
