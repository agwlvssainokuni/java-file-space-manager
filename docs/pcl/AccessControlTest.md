# マトリクス型 PCL：`AccessControlTest`（アクセス制御）

対象：`src/test/java/cherry/filespace/AccessControlTest.java`
仕様：`docs/specification.md` 5.1〜5.6

F は現在の機能ID、X は相手の機能ID領域の機能ID です。一時領域が絡む copy / move では、一時領域の側を F に置き換えて読みます（仕様 5.5 の④）。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。テストの設定は次のとおりです。

- `FUNC_INGEST` ⇔ `FUNC_SFTP_A_ROOT`：両方向とも `COPY`・`MOVE`
- `FUNC_INGEST` → `FUNC_SFTP_B_OUT`：`COPY` だけ（逆向きのルールはない）
- `FUNC_SFTP_A_ROOT` と `FUNC_SFTP_B_OUT` の間：ルールなし

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 | C12 | C13 | C14 | C15 | C16 | C17 | C18 | C19 | C20 | C21 | C22 | C23 | C24 | C25 | C26 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[機能ID]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ 有効（設定にある機能ID に束縛） | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-1.2 | └ 無効（束縛なし） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |
| IN | IN-1.3 | └ 無効（設定にない値に束縛） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2 | **[操作の対象（直接操作・一覧）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ 自分の機能ID領域 | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.2 | └ 他の機能ID領域（設定にある） |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |
| IN | IN-2.3 | └ 自分が払い出した一時領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.4 | └ 他のインスタンスの一時領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.4.1 | 　└ 払い出されたハンドル |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   | ◯ | ◯ |   |   |
| IN | IN-2.4.2 | 　└ 同じ ID で作り直したハンドル |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |
| IN | IN-2.5 | └ 使ってよい共用領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.6 | └ 使ってよくない共用領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.7 | └ 設定にない機能ID の `FunctionSpace` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3 | **[送信元（copy / move）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ 自分の機能ID領域 |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   | ◯ |   |   |   |   |   |   |   | ◯ |   |
| IN | IN-3.2 | └ 他の機能ID領域（設定にある） |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.3 | └ 自分が払い出した一時領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   | ◯ | ◯ |   |   |   |   |   |   |   |
| IN | IN-3.4 | └ 他のインスタンスの一時領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| IN | IN-3.5 | └ 使ってよい共用領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.6 | └ 使ってよくない共用領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.7 | └ 設定にない機能ID の `FunctionSpace` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4 | **[送信先（copy / move）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1 | └ 自分の機能ID領域 |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   | ◯ |   |   |   |   |   |   |   |   |   | ◯ |
| IN | IN-4.2 | └ 他の機能ID領域（設定にある） |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   | ◯ |   |   |   |   | ◯ |   |   |   |   |   |   |   |
| IN | IN-4.3 | └ 自分が払い出した一時領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |
| IN | IN-4.4 | └ 他のインスタンスの一時領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |
| IN | IN-4.5 | └ 使ってよい共用領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.6 | └ 使ってよくない共用領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.7 | └ 設定にない機能ID の `FunctionSpace` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5 | **[操作]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1 | └ 読み（`newInputStream` / `readAllBytes`） | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |
| IN | IN-5.2 | └ 書き（`newOutputStream` / `write`） | ◯ |   | ◯ |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |
| IN | IN-5.3 | └ `createDirectories` | ◯ |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.4 | └ `delete` | ◯ |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |
| IN | IN-5.5 | └ `listFiles` |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   | ◯ |   |   |
| IN | IN-5.6 | └ `copy` |   |   |   |   |   |   |   |   | ◯ | ◯ |   | ◯ | ◯ | ◯ |   | ◯ |   | ◯ |   |   |   |   |   |   | ◯ |   |
| IN | IN-5.7 | └ `move` |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   | ◯ |   | ◯ |   |   |   |   |   |   | ◯ |
| IN | IN-6 | **[転送ルール（F：現在の機能ID、X：相手の機能ID）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.1 | └ F → X |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.1.1 | 　└ `COPY`・`MOVE` |   |   |   |   |   |   |   |   | ◯ |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.1.2 | 　└ `COPY` だけ |   |   |   |   |   | ◯ |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |
| IN | IN-6.1.3 | 　└ なし |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.2 | └ X → F |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.2.1 | 　└ `COPY`・`MOVE` |   |   |   |   |   |   |   |   | ◯ |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.2.2 | 　└ `COPY` だけ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.2.3 | 　└ なし |   |   |   |   |   | ◯ |   | ◯ |   | ◯ | ◯ | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |
| IN | IN-6.3 | └ F が絡まない X → Y のルールだけがある |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7 | **[インスタンスの状態]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.1 | └ 一時領域を払い出し済み（操作の対象ではない） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |
| OU | OU-1 | **[成功]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ 例外にならず、操作が完了する |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |
| OU | OU-1.2 | └ 書いた内容を読み出せる | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.3 | └ `delete` で対象が消える | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.4 | └ `listFiles` が相手の領域の要素を返す |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2 | **[転送の結果]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ 送信先にファイルができる |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.2 | └ 送信元のファイルが残る |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| OU | OU-2.3 | └ `move` で送信元のファイルが消える |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |
| OU | OU-3 | **[拒否]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3.1 | └ `SpaceAccessDeniedException` になる |   | ◯ | ◯ | ◯ | ◯ |   |   | ◯ |   |   | ◯ | ◯ |   | ◯ |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| OU | OU-3.2 | └ 相手の領域の既存のファイルが変わらない |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |
| OU | OU-3.3 | └ 相手の領域・送信先に、新しいファイルができない |   |   | ◯ |   |   |   |   |   |   |   |   | ◯ |   | ◯ |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |
| OU | OU-3.4 | └ 拒否の文に、設定の中身や実パスが出ない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `directOperationsOnOwnSpaceAreAllowed`（作成・書き・読み・削除の一連） — 自分の機能ID領域では、直接操作がすべてできる。一連の流れとして 1 列（`createDirectories` → `write` → 読む → `delete` → ディレクトリが消えたことを確かめる）
- C02: `directOperationsOnOtherFunctionSpaceAreDenied`（`newInputStream`） — 他の機能ID領域は読めない
- C03: `directOperationsOnOtherFunctionSpaceAreDenied`（`newOutputStream`） — 他の機能ID領域には書けず、ファイルもできない。一連の流れとして 1 列（`newOutputStream` → 拒否 → `x.txt` ができていないことを確かめる）
- C04: `directOperationsOnOtherFunctionSpaceAreDenied`（`createDirectories`） — 他の機能ID領域にはディレクトリを作れない
- C05: `directOperationsOnOtherFunctionSpaceAreDenied`（`delete`） — 他の機能ID領域のファイルは消せず、残る。一連の流れとして 1 列（`delete` → 拒否 → `secret.txt` が残ることを確かめる）
- C06: `listFilesOnOtherSpaceRequiresRule`（`FUNC_INGEST` が `FUNC_SFTP_B_OUT` を一覧） — F → X のルールがあれば一覧できる
- C07: `listFilesOnOtherSpaceRequiresRule`（`FUNC_SFTP_B_OUT` が `FUNC_INGEST` を一覧） — 逆向き（X → F）のルールでも一覧できる
- C08: `listFilesOnOtherSpaceRequiresRule`（`FUNC_SFTP_A_ROOT` が `FUNC_SFTP_B_OUT` を一覧） — ルールがなければ一覧できない
- C09: `transfersFollowRules`（`FUNC_INGEST` → `FUNC_SFTP_A_ROOT` の copy） — ルールに従って copy できる。一連の流れとして 1 列（copy → 送信先のファイルと、残った送信元を確かめる）
- C10: `transfersFollowRules`（`FUNC_INGEST` → `FUNC_SFTP_B_OUT` の copy） — `COPY` だけのルールで copy できる。一連の流れとして 1 列（copy → 送信先のファイルと、残った送信元を確かめる）
- C11: `transfersFollowRules`（`FUNC_INGEST` → `FUNC_SFTP_B_OUT` の move） — `COPY` だけのルールでは move できない。一連の流れとして 1 列（move → 拒否 → 送信元が残ることを確かめる）
- C12: `transfersFollowRules`（`FUNC_SFTP_B_OUT` → `FUNC_INGEST` の copy） — 逆向きのルールがなければ、自領域へ取り込めない。一連の流れとして 1 列（copy → 拒否 → `b.txt` ができていないことを確かめる）
- C13: `transfersFollowRules`（`FUNC_SFTP_A_ROOT` として `FUNC_INGEST` から copy） — 自領域が送信先の側でも、ルールがあれば copy できる。一連の流れとして 1 列（copy → 送信先のファイルと、残った送信元を確かめる）
- C14: `transferBetweenUnrelatedSpacesIsDenied` — ルールがあっても、送信元も送信先も自領域でなければ拒否される。一連の流れとして 1 列（copy → 拒否 → 送信先にファイルができていないことを確かめる）
- C15: `tempAndCurrentFunctionSpaceAreAutoAllowed`（一時領域への書き込み） — 自分の一時領域に書ける
- C16: `tempAndCurrentFunctionSpaceAreAutoAllowed`（一時領域 → 自分の機能ID領域の copy） — ルールなしで copy できる
- C17: `tempAndCurrentFunctionSpaceAreAutoAllowed`（自分の機能ID領域 → 一時領域の move） — ルールなしで move でき、送信元が消える。一連の流れとして 1 列（move → 送信元が消えたことを確かめる）
- C18: `tempAndCurrentFunctionSpaceAreAutoAllowed`（一時領域 → 別の一時領域の copy） — 一時領域どうしは copy できる
- C19: `tempAndCurrentFunctionSpaceAreAutoAllowed`（一時領域 → `FUNC_SFTP_B_OUT` の move） — 一時領域から他の機能ID領域へは、F のルールで判定される。一連の流れとして 1 列（move → 拒否 → 送信先にファイルができていないことを確かめる）
- C20: `listFilesOnOtherSpaceWithoutFunctionIdIsDeniedEvenWithTemp` — 機能ID が無効なら、一時領域を払い出していても他の機能ID領域は一覧できない
- C21: `otherInstancesTempSpaceIsDenied`（`newInputStream`） — 他のインスタンスの一時領域は読めない
- C22: `otherInstancesTempSpaceIsDenied`（作り直したハンドルへの `newOutputStream`） — 同じ ID のハンドルを作っても書けない
- C23: `otherInstancesTempSpaceIsDenied`（`delete`） — 他のインスタンスの一時領域のファイルは消せず、残る。一連の流れとして 1 列（`delete` → 拒否 → 持ち主のインスタンスで `f.txt` を読み、変わっていないことを確かめる）
- C24: `otherInstancesTempSpaceIsDenied`（`listFiles`） — 他のインスタンスの一時領域は一覧できない
- C25: `otherInstancesTempSpaceIsDenied`（自分の機能ID領域 → 他のインスタンスの一時領域の copy） — 送信先にできない
- C26: `otherInstancesTempSpaceIsDenied`（他のインスタンスの一時領域 → 自分の機能ID領域の move） — 送信元にできず、ファイルは残り、送信先にもできない。一連の流れとして 1 列（move → 拒否 → 送信元が残り、送信先に `stolen.txt` ができていないことを確かめる）

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [機能ID]：ほぼすべての列が IN-1.1（有効）です。IN-1.2（束縛なし）は C20 だけで、IN-1.3（設定にない値）には列がありません。
  - [操作の対象]・[送信元]・[送信先]：どれも、共用領域（x.5・x.6）と設定にない機能ID（x.7）の行が空です。このクラスは、機能ID領域と一時領域だけを扱っています。
  - [操作]：IN-5.3（`createDirectories`）は C01・C04 の 2 列だけで、どちらも機能ID領域が対象です。
  - [転送ルール]：IN-6.2.2（X → F が `COPY` だけ）は、一覧の C07 だけです。copy / move では確かめていません。
  - [拒否]：OU-3.4（拒否の文）が空です。機能ID領域・一時領域の拒否の文には仕様の決まりがないためです（下記）。
- 1 つの `@Test` に入っている独立した検証を、列に分けました。8 メソッドで 26 列です。1 列にまとめた判断は対応表に書いています。
- C15〜C18 は、成功したことを例外が出ないことでしか確かめていません（OU-1.1）。C17 の送信先にファイルができたこと、C16・C18 の送信先の中身は、アサーションがありません。
- C03・C04 では、拒否の後に相手の領域が変わっていないことを確かめているのは C03（`x.txt` ができない）だけです。C04 では、ディレクトリ `d` ができていないことを確かめていません。
- このクラスでは ◯ が付かない行：
  - IN-1.3（機能ID が設定にない値）：【他クラス】`ExecutionContextTest.currentSpaceWithUndefinedFunctionIdIsDenied`、`SharedSpaceAccessTest.unknownFunctionIdIsDeniedEverything`、`SharedSpaceTransferTest.unknownFunctionIdIsDenied` で確かめています（範囲：`currentSpace()`、共用領域への直接操作、共用領域からの転送）。
  - IN-1.3（機能ID が設定にない値）：【未作成】機能ID領域・一時領域への直接操作と、一時領域 ⇔ 機能ID領域 の転送は、どのテストクラスにも列がありません。
  - IN-2.5・IN-2.6（直接操作・一覧の対象が共用領域）：【他クラス】`SharedSpaceAccessTest.membersShareFilesAndCanOverwriteAndDeleteEachOthers`・`memberCanUseStreamsDirectoriesAndList`（使ってよい）、`SharedSpaceAccessTest.nonMemberIsDeniedEverything`・`permissionIsPerSharedSpace`（使ってよくない）で確かめています（範囲：7 つの直接操作と `listFiles` のすべて）。
  - IN-3.5・IN-3.6・IN-4.5・IN-4.6（送信元・送信先が共用領域）：【他クラス】`SharedSpaceTransferTest.sharedAndOwnFunctionNeedNoRule`・`sharedAndOwnTempNeedNoRule`・`betweenPermittedSharedSpacesNeedsNoRule`（使ってよい）、`SharedSpaceTransferTest.nonPermittedSharedSpaceIsDeniedAsSourceOrTarget`（使ってよくない）で確かめています（範囲：copy / move の送信元と送信先の両方）。
  - IN-2.7・IN-3.7（設定にない機能ID の `FunctionSpace` を、直接操作・一覧の対象や送信元にする）：【未作成】どのテストクラスにも列がありません。
  - IN-4.7（設定にない機能ID の `FunctionSpace` を送信先にする）：【他クラス】`SharedSpaceTransferTest.undefinedFunctionSpaceIsDenied` で確かめています（範囲：送信元が共用領域の copy。例外の型だけ）。
  - IN-4.7（設定にない機能ID の `FunctionSpace` を送信先にする）：【未作成】送信元が機能ID領域・一時領域の組み合わせは、どのテストクラスにも列がありません。
  - OU-3.4（拒否の文に、設定の中身や実パスが出ない）：【対象外】機能ID領域・一時領域の拒否です。仕様に拒否の文の決まりがあるのは、共用領域（5.8）と閉じたインスタンス（3.5）だけで、機能ID領域・一時領域の拒否の文には決まりがありません。
  - OU-3.4（拒否の文に、設定の中身や実パスが出ない）：【他クラス】`SharedSpaceAccessTest.denialMessageHasNoMemberListOrRealPath`、`SharedSpaceTransferTest.nonPermittedSharedSpaceIsDeniedAsSourceOrTarget`・`otherManagersTempIsDenied` で確かめています（範囲：共用領域の拒否の文）。
- 仕様 5.5 の結果表のうち、このクラスに列がなく、ほかのクラスで確かめている組み合わせ：
  - 機能ID が無効で、自分の一時領域 → 自分の一時領域（許可）：`TempSpacePermissionTest.withoutFunctionIdOnlyTempToTempIsAllowed`。copy だけで、move はありません。
  - 機能ID が無効で、自分の一時領域 ⇔ 機能ID領域（④で拒否）：同じテストで、一時領域 → `FUNC_INGEST` の copy、`FUNC_INGEST` → 一時領域の copy、一時領域 → `FUNC_SFTP_A_ROOT` の move を確かめています。
  - X の領域 → 自分の一時領域（X → F のルールで判定）：`TempSpacePermissionTest.otherFunctionToTempUsesReverseRule`。copy の許可と拒否だけで、move はありません。
  - 機能ID が無効で、自分の一時領域への直接操作（許可）：`TempSpacePermissionTest.ownTempSupportsEveryDirectOperationWithoutFunctionId`（`createDirectories`・`newOutputStream`・`write`・`listFiles`・`newInputStream`・`readAllBytes`・`delete` のすべて）と、`TempSpaceLifecycleTest.tempSpaceWorksWithoutFunctionId`（`newOutputStream`・`newInputStream`）で確かめています。
  - 自分の一時領域 ⇔ 自分の機能ID領域（ルールなしで許可）のディレクトリの copy / move：`TempSpacePermissionTest.directoriesMoveBetweenTempAndOwnFunctionWithoutRule`。このクラスの C16・C17 は、ファイルだけです。
