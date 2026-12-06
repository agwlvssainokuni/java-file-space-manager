# マトリクス型 PCL：`ForgedSpacePathTest`（検証を経ない `SpacePath`）

対象：`src/test/java/cherry/filespace/ForgedSpacePathTest.java`
仕様：`docs/specification.md` 2.3、6.3、6.6、10.8

`SpacePath` は sealed なので、利用側の独自実装はコンパイルできません。このクラスは、同じパッケージから検証を省いた生成口（`SpacePathSupport.DefaultSpacePath` のコンストラクタ）で不正な相対パスを持つ `SpacePath` を作り、`FileSpaceManager` に渡します。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。テストの前提は次のとおりです。

- 機能ID `FUNC_INGEST` を束縛し、その機能ID領域（`app/functions/FUNC_INGEST`）を使います。
- 各テストの前に、領域ルート直下に `keep.txt`（内容 `keep`）、配下に `a/inner.txt` を置きます。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 | C12 | C13 | C14 | C15 | C16 | C17 | C18 | C19 | C20 | C21 | C22 | C23 | C24 | C25 | C26 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[機能ID]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ 有効（設定にある機能ID に束縛） |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |
| IN | IN-2 | **[操作の対象（直接操作・一覧）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ 自分の機能ID領域の、検証を経ない `SpacePath` |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |
| IN | IN-2.2 | └ 使ってよい共用領域の、検証を経ない `SpacePath` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3 | **[送信元（copy / move）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ 自分の機能ID領域の、検証を経た `SpacePath` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.2 | └ 自分の機能ID領域の、検証を経ない `SpacePath` |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4 | **[送信先（copy / move）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1 | └ 自分の機能ID領域の、検証を経た `SpacePath` |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.2 | └ 自分の機能ID領域の、検証を経ない `SpacePath` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5 | **[操作]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1 | └ 読み（`newInputStream` / `readAllBytes`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.2 | └ 書き（`newOutputStream` / `write`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.2.1 | 　└ `newOutputStream`（`overwrite` = true） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |
| IN | IN-5.2.2 | 　└ `write` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.3 | └ `createDirectories` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.4 | └ `delete` |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.5 | └ `listFiles` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |
| IN | IN-5.6 | └ `copy` |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.7 | └ `move` |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.8 | └ `PathGuard.resolveEntry`（6.3 の解決に相対パスの文字列を直接渡す） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-6 | **[相対パス（検証を経ない値）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.1 | └ `..` の要素を含む |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.1.1 | 　└ 末尾が `..`（`..`、`a/..`、`a//..`、`a/b/..`） |   |   | ◯ | ◯ |   |   |   |   | ◯ |   | ◯ | ◯ |   |   | ◯ |   |   |   | ◯ | ◯ | ◯ |   | ◯ |   |   |   |
| IN | IN-6.1.2 | 　└ 先頭が `..` で、後ろに要素がある（`../FUNC_INGEST`、`../escaped.txt`） |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |
| IN | IN-6.1.3 | 　└ 途中に `..` があり、領域内に戻る（`a/../keep.txt`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |
| IN | IN-6.2 | └ 末尾が `.`（`.`、`a/.`） |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   | ◯ |   |   |   |   |
| IN | IN-6.3 | └ 先頭が `/`（`/`） |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.4 | └ 空の要素を含む（`a/`、`a//..`） |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.5 | └ そのほかの規則違反（バックスラッシュ・NUL 文字・予約接頭辞） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.6 | └ 規則に合う名前 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.6.1 | 　└ ふつうの名前（`a/inner.txt`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |
| IN | IN-6.6.2 | 　└ 要素の一部にドットを含む名前（`a..b`、`.hidden`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |
| IN | IN-7 | **[型の定義]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.1 | └ `SpacePath` インタフェース | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1 | **[成功]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ `resolveEntry` が、領域ルートの実パスに相対パスを結合した実パスを返す |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |
| OU | OU-2 | **[型の定義]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ `SpacePath` が sealed である | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.2 | └ 許可する実装が `DefaultSpacePath` の 1 つだけである |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3 | **[拒否]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3.1 | └ `InvalidSpacePathException` になる |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |
| OU | OU-4 | **[領域の状態]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-4.1 | └ 領域ルートのディレクトリが残る |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |
| OU | OU-4.2 | └ 領域ルート直下と配下の既存のファイル（`keep.txt`・`a/inner.txt`）が残る |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |
| OU | OU-4.3 | └ copy / move の送信先（`copied`・`moved`）ができない |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-4.4 | └ 領域の外（領域ルートの親）に `escaped.txt` ができない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |
| OU | OU-4.5 | └ 既存のファイルが切り詰められない（`keep.txt` の内容が変わらない） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `spacePathIsSealedWithSingleImplementation`（`isSealed`） — `SpacePath` は sealed である
- C02: `spacePathIsSealedWithSingleImplementation`（`getPermittedSubclasses`） — 許可する実装は `DefaultSpacePath` だけ
- C03: `deleteWithForgedPathIsRejectedAndRootSurvives`（`..`） — 検証を経ないパスの `delete` を拒否し、領域ルートと中身が残る
- C04: `deleteWithForgedPathIsRejectedAndRootSurvives`（`a/..`） — 検証を経ないパスの `delete` を拒否し、領域ルートと中身が残る
- C05: `deleteWithForgedPathIsRejectedAndRootSurvives`（`.`） — 検証を経ないパスの `delete` を拒否し、領域ルートと中身が残る
- C06: `deleteWithForgedPathIsRejectedAndRootSurvives`（`a/.`） — 検証を経ないパスの `delete` を拒否し、領域ルートと中身が残る
- C07: `deleteWithForgedPathIsRejectedAndRootSurvives`（`/`） — 検証を経ないパスの `delete` を拒否し、領域ルートと中身が残る
- C08: `deleteWithForgedPathIsRejectedAndRootSurvives`（`a/`） — 検証を経ないパスの `delete` を拒否し、領域ルートと中身が残る
- C09: `deleteWithForgedPathIsRejectedAndRootSurvives`（`a//..`） — 検証を経ないパスの `delete` を拒否し、領域ルートと中身が残る
- C10: `deleteWithForgedPathIsRejectedAndRootSurvives`（`../FUNC_INGEST`） — 検証を経ないパスの `delete` を拒否し、領域ルートと中身が残る
- C11: `moveWithForgedSourceIsRejectedAndRootSurvives`（`..`） — 検証を経ない送信元の move を拒否し、領域ルートと中身が残る
- C12: `moveWithForgedSourceIsRejectedAndRootSurvives`（`a/..`） — 検証を経ない送信元の move を拒否し、領域ルートと中身が残る
- C13: `moveWithForgedSourceIsRejectedAndRootSurvives`（`.`） — 検証を経ない送信元の move を拒否し、領域ルートと中身が残る
- C14: `moveWithForgedSourceIsRejectedAndRootSurvives`（`a/.`） — 検証を経ない送信元の move を拒否し、領域ルートと中身が残る
- C15: `copyWithForgedSourceOrTargetIsRejected`（送信元 `a/..`） — 検証を経ない送信元の copy を拒否する
- C16: `copyWithForgedSourceOrTargetIsRejected`（送信先 `../escaped.txt`） — 検証を経ない送信先の copy を拒否し、領域の外にコピーされない
- C17: `newOutputStreamAndListFilesWithForgedPathAreRejected`（`newOutputStream`、`../escaped.txt`） — 領域の外に書き込まれない
- C18: `newOutputStreamAndListFilesWithForgedPathAreRejected`（`newOutputStream`、`a/../keep.txt`） — 既存のファイルが切り詰められない
- C19: `newOutputStreamAndListFilesWithForgedPathAreRejected`（`listFiles`、`..`） — 検証を経ないパスの一覧を拒否する
- C20: `pathGuardResolveEntryRejectsTrailingDotSegments`（`..`） — 末尾が `.`・`..` の相対パスを拒否する
- C21: `pathGuardResolveEntryRejectsTrailingDotSegments`（`a/..`） — 末尾が `.`・`..` の相対パスを拒否する
- C22: `pathGuardResolveEntryRejectsTrailingDotSegments`（`.`） — 末尾が `.`・`..` の相対パスを拒否する
- C23: `pathGuardResolveEntryRejectsTrailingDotSegments`（`a/b/..`） — 末尾が `.`・`..` の相対パスを拒否する
- C24: `pathGuardResolveEntryAcceptsOrdinaryNames`（`a/inner.txt`） — 規則に合う名前は受理する
- C25: `pathGuardResolveEntryAcceptsOrdinaryNames`（`a..b`） — 規則に合う名前は受理する
- C26: `pathGuardResolveEntryAcceptsOrdinaryNames`（`.hidden`） — 規則に合う名前は受理する

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [操作]：`delete`（8 列）と `move`（4 列）に偏っています。読み（IN-5.1）、`write`（IN-5.2.2）、`createDirectories`（IN-5.3）は列がありません。仕様 6.6 の②は、受け取ったすべての `SpacePath` を検証し直すとしています。
  - [操作の対象]：共用領域（IN-2.2）の列がありません。10.8 の 5 は「共用領域でも同じである」としています。
  - [相対パス]：`..`・`.`・先頭の `/`・空の要素の値はあります。バックスラッシュ・NUL 文字・予約接頭辞（IN-6.5）の値は、検証を経ない `SpacePath` では確かめていません。
  - [送信元]・[送信先]：move は送信元が検証を経ない値の列だけで、送信先が検証を経ない値の move はありません。
- 1 つの `@Test` に入っている独立した検証と、パラメータ化テストの値を、列に分けました。7 メソッドで 26 列です。
- `assertSpaceRootIntact`（OU-4.1・OU-4.2）は 1 つの `@Test` の最後に 1 回だけ呼びます。C15・C16 と C17〜C19 は、同じテストから分けた列すべてに ◯ を付けています。どの操作がそれを満たしたかは区別できません。
- `a//..`（C09）は、`..` の要素と空の要素の両方を含むので、IN-6.1.1 と IN-6.4 の両方に ◯ を付けています。
- アサーションの弱い列：
  - C17：書き込みが拒否された後、領域ルートの親に `escaped.txt` がないことは確かめていますが、`../escaped.txt` は領域ルートの親を指すので、それより外は見ていません。
  - C20〜C26：`PathGuard.resolveEntry` を直接呼ぶ列で、`FileSpaceManager` を通しません。6.3 の解決の単体の確認です。
- このクラスでは ◯ が付かない行：
  - IN-2.2（共用領域の、検証を経ない `SpacePath`）：【他クラス】`SharedSpaceAccessTest.forgedPathIsRejected` で確かめています（範囲：使ってよい機能ID `a` で、`delete`（`dir/..`）・`newOutputStream`（`../escaped.txt`）・`listFiles`（`..`）・`write`（`a/../keep.txt`）が `InvalidSpacePathException` になり、中身が残り、領域の外に書かれない）。
  - IN-2.2（共用領域での読み・`createDirectories`・copy / move）：【未作成】どのテストクラスにも列がありません。
  - IN-5.2.2（`write`）：【他クラス】共用領域では `SharedSpaceAccessTest.forgedPathIsRejected` で確かめています（範囲：`a/../keep.txt`、`overwrite` = true）。
  - IN-5.2.2（機能ID領域での `write`）：【未作成】どのテストクラスにも列がありません。仕様 10.8 の 5 は、`a/../keep.txt` への `write` を受け入れ基準に挙げています。
  - IN-5.1・IN-5.3（読み・`createDirectories`）：【未作成】どのテストクラスにも列がありません。
  - IN-6.5（バックスラッシュ・NUL 文字・予約接頭辞を持つ、検証を経ない `SpacePath`）：【未作成】どのテストクラスにも列がありません。
