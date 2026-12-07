# マトリクス型 PCL：`RunSpaceTransferTest`（実行領域が絡む copy / move）

対象：`src/test/java/cherry/filespace/RunSpaceTransferTest.java`
仕様：`docs/specification.md` 5.5（手順 ①''、判定用の ID、実行領域が絡む結果の表）、5.9、10.3 の 13〜18

実行領域の直接操作と一覧は `RunSpaceAccessTest.md` で扱います。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。テストの設定（`RunSpaceTestConfigs`）は次のとおりです。

- 領域定義：`@temp`、機能ID `f`・`g`（`app`）、`h`（`partner`）
- 共用領域：`s1`（使ってよい機能ID は `f`・`g`）
- 実行領域：`f/r1`・`f/r2`（`app`）、`g/q1`（`partner`）
- 許可ルール：既定は `f` → `g`（`COPY`・`MOVE`）、`g` → `f`（`COPY`）。`h` にはルールがない。ルールなしの列（IN-2.2）は、同じ基底ディレクトリでルールを空にして初期化し直す

各テストの前に、各領域に `src.txt` を置きます。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 | C12 | C13 | C14 | C15 | C16 | C17 | C18 | C19 | C20 | C21 | C22 | C23 | C24 | C25 | C26 | C27 | C28 | C29 | C30 | C31 | C32 | C33 | C34 | C35 | C36 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[束縛]** |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-1.1 | └ 機能ID `f` と実行識別名 `r1` | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |    |    |    | ◯ |    |    |    |    | ◯ |    |    |    |    |    |    |    |
| IN | IN-1.2 | └ 機能ID `f` だけ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ | ◯ | ◯ |    |    | ◯ | ◯ |    |    |    |    |    | ◯ | ◯ | ◯ | ◯ |
| IN | IN-1.3 | └ 機能ID `h` だけ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    | ◯ |    |    |    |    |    |    |    |    |
| IN | IN-1.4 | └ 機能ID `f` と、設定にない実行識別名（`undeclared`） |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |    |    |    |
| IN | IN-1.5 | └ 束縛なし |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ | ◯ |    |    |    |    |
| IN | IN-2 | **[許可ルール]** |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-2.1 | └ 既定（`f` → `g`：`COPY`・`MOVE`、`g` → `f`：`COPY`） | ◯ | ◯ | ◯ | ◯ | ◯ |    |    |    |    | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-2.2 | └ ルールなし |    |    |    |    |    | ◯ | ◯ | ◯ | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-3 | **[操作]** |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-3.1 | └ `copy` | ◯ | ◯ | ◯ | ◯ |    | ◯ |    | ◯ |    | ◯ |    | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |    | ◯ | ◯ |    | ◯ |    | ◯ | ◯ |    | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |    |
| IN | IN-3.2 | └ `move` |    |    |    |    | ◯ |    | ◯ |    | ◯ |    | ◯ |    |    |    |    |    |    |    | ◯ |    |    | ◯ |    | ◯ |    |    | ◯ |    |    |    |    |    |    |    |    | ◯ |
| IN | IN-4 | **[送信元]** |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-4.1 | └ 実行領域 `f/r1` | ◯ | ◯ | ◯ |    |    | ◯ |    |    | ◯ | ◯ |    |    |    |    |    |    | ◯ |    |    | ◯ | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-4.2 | └ 実行領域 `f/r2` |    |    |    |    |    |    |    |    |    |    | ◯ |    | ◯ | ◯ |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-4.3 | └ ほかの機能ID の実行領域 `g/q1` |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ | ◯ |    |    |    |    |    |    | ◯ | ◯ | ◯ | ◯ |    |    |    |    |    |    |    |
| IN | IN-4.4 | └ 設定にない組の実行領域 |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-4.4.1 | 　└ 持ち主が `f`（`f/zz`） |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |
| IN | IN-4.4.2 | 　└ 持ち主が `g`（`g/zz`） |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |
| IN | IN-4.5 | └ 機能ID領域 `f` |    |    |    | ◯ |    |    | ◯ | ◯ |    |    |    | ◯ |    |    |    |    |    |    |    |    |    | ◯ | ◯ | ◯ |    |    |    |    |    | ◯ |    |    | ◯ |    | ◯ |    |
| IN | IN-4.6 | └ 機能ID領域 `h` |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-4.7 | └ 自分の一時領域 |    |    |    |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ | ◯ |    |    |    |    |
| IN | IN-4.8 | └ 使ってよい共用領域 `s1` |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-5 | **[送信先]** |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-5.1 | └ 実行領域 `f/r1` |    |    |    | ◯ | ◯ |    | ◯ | ◯ |    |    | ◯ |    |    |    |    |    |    | ◯ | ◯ |    |    | ◯ |    |    |    |    |    |    |    | ◯ |    | ◯ |    |    |    |    |
| IN | IN-5.2 | └ 実行領域 `f/r2` |    |    |    |    |    |    |    |    |    | ◯ |    | ◯ |    |    | ◯ |    |    |    |    |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-5.3 | └ ほかの機能ID の実行領域 `g/q1` |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ | ◯ |    |    |    |    |    | ◯ | ◯ | ◯ |    |    |    |    |    | ◯ |    |    |    |    |    |
| IN | IN-5.4 | └ 設定にない組の実行領域 |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-5.4.1 | 　└ 持ち主が `f`（`f/zz`） |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |
| IN | IN-5.4.2 | 　└ 持ち主が `g`（`g/zz`） |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |
| IN | IN-5.5 | └ 機能ID領域 `f` | ◯ |    |    |    |    | ◯ |    |    | ◯ |    |    |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |    | ◯ | ◯ |    |    |    |    |    |    | ◯ |    | ◯ |
| IN | IN-5.6 | └ 機能ID領域 `h` |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |    |    |    |    | ◯ |    |    |    |    |    |    |    |    |
| IN | IN-5.7 | └ 機能ID領域 `g` |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |    |    |    |    |
| IN | IN-5.8 | └ 自分の一時領域 |    | ◯ |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| IN | IN-5.9 | └ 使ってよい共用領域 `s1` |    |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-1 | **[許可]** |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-1.1 | └ 成功する | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |    |    |    |    |    |    |    | ◯ | ◯ |    |    | ◯ | ◯ | ◯ | ◯ |    | ◯ |    |    |    |    |    |    |    |    |    |    |
| OU | OU-1.2 | └ 送信先の内容を確かめる | ◯ | ◯ | ◯ | ◯ | ◯ |    | ◯ |    | ◯ |    |    |    |    |    |    |    | ◯ | ◯ |    |    | ◯ | ◯ | ◯ | ◯ |    | ◯ |    |    |    |    |    |    |    |    |    |    |
| OU | OU-2 | **[拒否]** |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-2.1 | └ `SpaceAccessDeniedException` になる |    |    |    |    |    |    |    |    |    | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |    |    | ◯ | ◯ |    |    |    |    | ◯ |    | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| OU | OU-2.2 | └ 文が手順 ①'' の文（`実行領域 <ID> は自分の実行の領域ではないため使えません: <送信元> -> <送信先>`） |    |    |    |    |    |    |    |    |    | ◯ | ◯ | ◯ | ◯ |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |    |    |    |
| OU | OU-2.3 | └ 文が許可ルールの文で、判定用の ID が持ち主の機能ID（`g`） |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |    |    | ◯ |    |    |    |    |    |    |    |    |    |    |    |
| OU | OU-2.4 | └ 文が `機能ID が束縛されていないため` で始まる |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |    |    |
| OU | OU-2.5 | └ 文が `設定にない実行領域です: g/zz` |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    |    | ◯ |    |    |    |
| OU | OU-2.6 | └ 送信先が作られない、または送信元が残る |    |    |    |    |    |    |    |    |    | ◯ | ◯ | ◯ | ◯ |    | ◯ | ◯ |    |    | ◯ |    |    |    |    |    | ◯ |    |    | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `boundRunToOwnFunctionTempAndSharedAllowed`（`f/r1` → 機能ID領域 `f`） — ルールなしで許可
- C02: `boundRunToOwnFunctionTempAndSharedAllowed`（`f/r1` → 自分の一時領域） — ルールなしで許可。一時領域の内容を読めることを確かめる
- C03: `boundRunToOwnFunctionTempAndSharedAllowed`（`f/r1` → `s1`） — ルールなしで許可
- C04: `ownFunctionAndTempToBoundRunAllowed`（機能ID領域 `f` → `f/r1`） — ルールなしで許可
- C05: `ownFunctionAndTempToBoundRunAllowed`（自分の一時領域 → `f/r1`、move） — ルールなしで許可
- C06: `boundRunAndOwnFunctionAllowedWithoutAnyRule`（`f/r1` → `f`、copy） — ルールが 1 つもなくても許可（判定用の ID は `RunSpace.functionId()`）
- C07: `boundRunAndOwnFunctionAllowedWithoutAnyRule`（`f` → `f/r1`、move） — 同上。C06 で写したファイルを戻す流れ
- C08: `boundRunAndOwnFunctionAllowedWithoutAnyRule`（`f` → `f/r1`、copy） — 同上
- C09: `boundRunAndOwnFunctionAllowedWithoutAnyRule`（`f/r1` → `f`、move） — 同上。C08 で写したファイルを移す流れ
- C10: `boundRunToOtherRunOfSameFunctionDenied`（`f/r1` → `f/r2`、copy） — ①'' で拒否し、決まった文
- C11: `boundRunToOtherRunOfSameFunctionDenied`（`f/r2` → `f/r1`、move） — 同上。テストの最後に、送信先がなく `f/r2` の送信元が残ることを確かめる
- C12: `ownFunctionAndOtherRunOfSameFunctionDeniedBeforePolicy`（`f` → `f/r2`） — 判定用の ID がどちらも `f` でも、①'' で先に拒否し、決まった文
- C13: `ownFunctionAndOtherRunOfSameFunctionDeniedBeforePolicy`（`f/r2` → `f`） — 同上
- C14: `ownFunctionAndOtherRunOfSameFunctionDeniedBeforePolicy`（`f/r2` → 自分の一時領域） — 拒否
- C15: `ownFunctionAndOtherRunOfSameFunctionDeniedBeforePolicy`（`s1` → `f/r2`） — 拒否
- C16: `ownFunctionAndOtherRunOfSameFunctionDeniedBeforePolicy`（`f/r2` → `g/q1`） — `f → g` のルールがあっても拒否。テストの最後に、送信先がどれも作られていないことを確かめる
- C17: `boundRunAndOtherFunctionRunJudgedByOwners`（`f/r1` → `g/q1`） — `f → g` のルールで許可
- C18: `boundRunAndOtherFunctionRunJudgedByOwners`（`g/q1` → `f/r1`） — `g → f` のルールで許可
- C19: `boundRunAndOtherFunctionRunJudgedByOwners`（`g/q1` → `f/r1`、move） — `g → f` に `MOVE` がないので拒否し、文の判定用の ID が `g -> f`。送信元が残る
- C20: `boundRunAndOtherFunctionRunJudgedByOwners`（`f/r1` → `h`） — ルールがないので拒否
- C21: `functionOnlyBindingMovesAcrossOwnRuns`（`f/r1` → `f/r2`） — `f` だけの束縛では、ルールなしで許可
- C22: `functionOnlyBindingMovesAcrossOwnRuns`（`f` → `f/r1`、move） — 同上
- C23: `ownFunctionToOtherFunctionRunUsesRule`（`f` だけで `f` → `g/q1`） — `f → g` のルールで許可
- C24: `ownFunctionToOtherFunctionRunUsesRule`（`f` と `r1` で `f` → `g/q1`、move） — 実行識別名の束縛によらず、同じルールで許可
- C25: `ownFunctionToOtherFunctionRunUsesRule`（`h` で `h` → `g/q1`） — ルールがないので拒否し、文が `COPY の許可ルールがありません: h -> g（` で始まる。送信先がない
- C26: `otherFunctionRunToOwnFunctionUsesRule`（`g/q1` → `f`、copy） — `g → f` のルールで許可
- C27: `otherFunctionRunToOwnFunctionUsesRule`（`g/q1` → `f`、move） — `MOVE` がないので拒否
- C28: `otherFunctionRunToOwnFunctionUsesRule`（`h` で `g/q1` → `h`） — ルールがないので拒否し、送信先がない
- C29: `neitherOwnDenied` — `f` と `r1` の束縛で、`g/q1` → 機能ID領域 `g` は、どちらも自領域でないので拒否し、送信先がない
- C30: `undeclaredRunNameDeniedAgainstOwnFunction` — `undeclared` を束縛すると、`f` → `f/r1` を ①'' で拒否し、決まった文。送信先がない
- C31: `noFunctionIdDeniesTempToRun`（自分の一時領域 → `g/q1`） — 拒否し、文が `機能ID が束縛されていないため` で始まる。送信先がない
- C32: `noFunctionIdDeniesTempToRun`（自分の一時領域 → `f/r1`） — 拒否し、送信先がない
- C33: `undeclaredPairDeniedAsSourceOrTarget`（`f` → `g/zz`） — 拒否し、`設定にない実行領域です: g/zz` の文。ディレクトリが作られない
- C34: `undeclaredPairDeniedAsSourceOrTarget`（`g/zz` → `f`） — 拒否
- C35: `undeclaredPairDeniedAsSourceOrTarget`（`f` → `f/zz`） — 拒否し、ディレクトリが作られない
- C36: `undeclaredPairDeniedAsSourceOrTarget`（`f/zz` → `f`、move） — 拒否し、送信先がない

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [束縛]：`h` の列（C25・C28）は、ルールのない機能ID からの判定だけです。
  - [送信元]・[送信先]：機能設計の結果の表の全行に列があります。①'' の行は、送信先（C10・C12・C15・C16）と送信元（C11・C13・C14）の両方を確かめています。
  - [許可ルール]：ルールなしの列（C06〜C09）は、自分の実行領域と自機能ID領域の間だけです。
- 1 つの `@Test` に入っている独立した検証は、列に分けています。13 メソッドで 36 列です。前の操作の結果を使う列（C07・C09）は対応表に書いています。
- アサーションの弱い列：
  - C14・C20・C27・C34 は例外の型だけで、文と、送信先が作られないことは確かめていません。
  - C15・C16 は例外の型と、テストの最後の送信先の確認だけで、文は確かめていません。
- このクラスでは ◯ のない行はありません。閉じたインスタンスでの copy は `RunSpaceAccessTest.closedManagerRejectsEverything` で確かめています。
