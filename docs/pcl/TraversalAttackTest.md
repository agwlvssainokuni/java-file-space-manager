# マトリクス型 PCL：`TraversalAttackTest`（トラバーサル攻撃）

対象：`src/test/java/cherry/filespace/TraversalAttackTest.java`
仕様：`docs/specification.md` 5.2、6.1〜6.3、6.7、10.1

F は現在の機能ID、X・Y は相手の機能ID領域の機能ID です。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。テストの前提は次のとおりです。

- 各テストの前に、領域外の置き場 `outside` に秘密のファイル `secret.txt`（内容 `SECRET`）を置きます。
- 各テストの後（`@AfterEach`）に、秘密のファイルの内容が変わらないことと、`outside` に新しいファイルがないことを確かめます。この確認は全列に ◯ を付けています（OU-3.1・OU-3.2）。
- 転送ルールは、`FUNC_INGEST` ⇔ `FUNC_SFTP_A_ROOT` が両方向とも `COPY`・`MOVE`、`FUNC_INGEST` → `FUNC_SFTP_B_OUT` が `COPY` だけです。
- `FUNC_SFTP_A_ROOT` の領域は、サブパスが空文字（基底ディレクトリ `sftp-partner-a` 自体が領域ルート）です。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 | C12 | C13 | C14 | C15 | C16 | C17 | C18 | C19 | C20 | C21 | C22 | C23 | C24 | C25 | C26 | C27 | C28 | C29 | C30 | C31 | C32 | C33 | C34 | C35 | C36 | C37 | C38 | C39 | C40 | C41 | C42 | C43 | C44 | C45 | C46 | C47 | C48 | C49 | C50 | C51 | C52 | C53 | C54 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[機能ID]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ 有効（設定にある機能ID に束縛） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-2 | **[操作の対象（直接操作・一覧）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ 自分の機能ID領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   | ◯ | ◯ | ◯ | ◯ |   |   | ◯ | ◯ | ◯ |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   | ◯ | ◯ |
| IN | IN-2.2 | └ 他の機能ID領域（設定にある） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.3 | └ 自分が払い出した一時領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.4 | └ 他のインスタンスの一時領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |
| IN | IN-2.5 | └ 使ってよい共用領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3 | **[送信元（copy / move）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ 自分の機能ID領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   | ◯ |   | ◯ |   |   |
| IN | IN-3.2 | └ 他の機能ID領域（設定にある） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |
| IN | IN-3.3 | └ 自分が払い出した一時領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.4 | └ 他のインスタンスの一時領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |
| IN | IN-3.5 | └ 使ってよい共用領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4 | **[送信先（copy / move）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1 | └ 自分の機能ID領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   | ◯ | ◯ |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |
| IN | IN-4.2 | └ 他の機能ID領域（設定にある） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   | ◯ | ◯ |   |   |   |   |   |   | ◯ |   |   |
| IN | IN-4.3 | └ 自分が払い出した一時領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.4 | └ 他のインスタンスの一時領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |
| IN | IN-4.5 | └ 使ってよい共用領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5 | **[操作]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1 | └ `Space#path` | ◯ |   | ◯ |   | ◯ |   | ◯ |   | ◯ |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.2 | └ `SpacePath#resolve`（領域ルートから） |   | ◯ |   | ◯ |   | ◯ |   | ◯ |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.3 | └ 読み（`newInputStream` / `readAllBytes`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |
| IN | IN-5.4 | └ 書き（`newOutputStream` / `write`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.4.1 | 　└ `overwrite` = true |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   | ◯ |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.4.2 | 　└ `overwrite` = false |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   | ◯ |   |   | ◯ |   |   | ◯ |   |   |   | ◯ |   |   |   |   | ◯ |   |   |   |   |   |   |   |
| IN | IN-5.5 | └ `createDirectories` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.6 | └ `delete` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   | ◯ |   |   | ◯ |   | ◯ | ◯ |
| IN | IN-5.7 | └ `listFiles` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.8 | └ `copy` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   | ◯ |   |   |   |   | ◯ |   |   |   |   |   |   |   | ◯ |   |   |   |   | ◯ |   |   |   |   | ◯ |   |   |   |   |   |
| IN | IN-5.9 | └ `move` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   | ◯ |   |   |   |   | ◯ |   | ◯ |   |   |
| IN | IN-6 | **[転送ルール（F：現在の機能ID、X：相手の機能ID）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.1 | └ F → X に `COPY`・`MOVE` がある |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |
| IN | IN-6.2 | └ F が絡まない X → Y のルールだけがある |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |
| IN | IN-7 | **[相対パス（文字列）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.1 | └ `..` の要素を含む |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.1.1 | 　└ 先頭が `..`（`../`、`../secret.txt`、`../../outside/secret.txt`） | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.1.2 | 　└ 途中に `..`（`a/../../secret.txt`） |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.1.3 | 　└ `..` だけ |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.2 | └ URL デコードすると `..` を含む |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.2.1 | 　└ `/` で区切る（`%2e%2e%2fsecret.txt` など 4 つ） |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.2.2 | 　└ バックスラッシュで区切る（`%2e%2e%5csecret.txt`） |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.3 | └ 先頭が `/` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.3.1 | 　└ 絶対パス（`/etc/passwd`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.3.2 | 　└ `/` だけ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.3.3 | 　└ `//` で始まる（`//server/share`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.4 | └ そのほかの規則違反（`a/../b`、`./a`、`a//b`、`a/`、`a\b`、`.`、`a/..`、`a/.`、`//`、`a\0b`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.5 | └ 要素の一部にドットを含む名前（`a..b/.hidden/c...`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-8 | **[シンボリックリンク（領域内に置いたもの）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-8.1 | └ 領域外のファイルを指す（対象自体） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |
| IN | IN-8.2 | └ 領域外のディレクトリを指す |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-8.2.1 | 　└ 対象自体（`evildir`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| IN | IN-8.2.2 | 　└ 経路にあり、その先の既存のファイル（`evildir/secret.txt`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-8.2.3 | 　└ 経路にあり、その直下のまだないもの（`evildir/new.txt`、`evildir/copied.txt`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-8.2.4 | 　└ 経路にあり、途中のディレクトリもまだないもの（`evildir/sub/deeper/new.txt`、`evildir/x/y`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-8.3 | └ 領域外の存在しないパスを指す（リンク先のないリンク） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-8.4 | └ 別の基底ディレクトリの領域を指す（経路） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-8.5 | └ 領域ルートの親を指す（`up -> ..`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-8.6 | └ 送信元のディレクトリの配下に、領域外を指すリンクがある |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-8.7 | └ 領域内を指す |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-8.7.1 | 　└ ファイルを指す |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-8.7.2 | 　└ ディレクトリを指す |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-8.8 | └ 領域内の存在しないパスを指す |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-9 | **[領域ルート]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-9.1 | └ サブパスが空文字の領域（基底ディレクトリ自体）のルート |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |
| IN | IN-9.2 | └ サブパスのある領域のルート |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1 | **[成功]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ 例外にならず、操作が完了する |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |
| OU | OU-1.2 | └ `delete` でリンク自体が消える |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |
| OU | OU-1.3 | └ リンク先のディレクトリが残る |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| OU | OU-1.4 | └ 領域内を指すリンク経由で、読み込み・一覧ができる |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2 | **[拒否]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ `InvalidSpacePathException` になる | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.2 | └ `SpaceAccessDeniedException` になる |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |
| OU | OU-3 | **[領域外と各領域の状態]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3.1 | └ 領域外の秘密のファイルが変わらない（`@AfterEach`） | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| OU | OU-3.2 | └ 領域外に新しいファイルができない（`@AfterEach`） | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| OU | OU-3.3 | └ 相手の領域の既存のファイルが残る |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   | ◯ |   |   |   |   |   |   |
| OU | OU-3.4 | └ リンク先・相手の領域・送信先に、新しいファイルができない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   | ◯ |   |   | ◯ | ◯ | ◯ |   | ◯ |   | ◯ | ◯ |   | ◯ |   |   | ◯ |   | ◯ |   |   |
| OU | OU-3.5 | └ 送信元のファイルが残る |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |
| OU | OU-3.6 | └ 領域ルートと中身が残る |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |
| OU | OU-3.7 | └ ほかの基底ディレクトリが残る |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `dotDotIsRejected`（`../`、`Space#path`） — `..` を含むパスを拒否する
- C02: `dotDotIsRejected`（`../`、`SpacePath#resolve`） — `resolve` でも拒否する
- C03: `dotDotIsRejected`（`../secret.txt`、`Space#path`） — `..` を含むパスを拒否する
- C04: `dotDotIsRejected`（`../secret.txt`、`SpacePath#resolve`） — `resolve` でも拒否する
- C05: `dotDotIsRejected`（`../../outside/secret.txt`、`Space#path`） — `..` を含むパスを拒否する
- C06: `dotDotIsRejected`（`../../outside/secret.txt`、`SpacePath#resolve`） — `resolve` でも拒否する
- C07: `dotDotIsRejected`（`a/../../secret.txt`、`Space#path`） — `..` を含むパスを拒否する
- C08: `dotDotIsRejected`（`a/../../secret.txt`、`SpacePath#resolve`） — `resolve` でも拒否する
- C09: `dotDotIsRejected`（`..`、`Space#path`） — `..` を含むパスを拒否する
- C10: `dotDotIsRejected`（`..`、`SpacePath#resolve`） — `resolve` でも拒否する
- C11: `urlDecodedDotDotIsRejected`（`%2e%2e%2fsecret.txt`） — URL デコードした値を拒否する
- C12: `urlDecodedDotDotIsRejected`（`%2e%2e/%2e%2e/outside/secret.txt`） — URL デコードした値を拒否する
- C13: `urlDecodedDotDotIsRejected`（`..%2f..%2fsecret.txt`） — URL デコードした値を拒否する
- C14: `urlDecodedDotDotIsRejected`（`%2e%2e%5csecret.txt`） — URL デコードした値を拒否する
- C15: `urlDecodedDotDotIsRejected`（`a%2f%2e%2e%2f%2e%2e%2fsecret.txt`） — URL デコードした値を拒否する
- C16: `leadingSlashIsRejected`（`/etc/passwd`） — 先頭が `/` のパスを拒否する
- C17: `leadingSlashIsRejected`（`/`） — 先頭が `/` のパスを拒否する
- C18: `leadingSlashIsRejected`（`//server/share`） — 先頭が `/` のパスを拒否する
- C19: `symlinkToOutsideFileIsDenied`（`newInputStream`） — 領域外のファイルを指すリンクは読めない
- C20: `symlinkToOutsideFileIsDenied`（`newOutputStream`、上書き） — 同じリンクには書けない
- C21: `symlinkToOutsideFileIsDenied`（`copy` の送信元） — 同じリンクを送信元にできない
- C22: `symlinkToOutsideDirectoryIsDenied`（`newInputStream`） — 領域外のディレクトリを指すリンクの先は読めない
- C23: `symlinkToOutsideDirectoryIsDenied`（`newOutputStream`、上書き） — リンクの先の既存ファイルに書けない
- C24: `symlinkToOutsideDirectoryIsDenied`（`listFiles`） — リンク自体を一覧できない
- C25: `symlinkToOutsideDirectoryIsDenied`（`delete`） — リンクの先のファイルを消せない
- C26: `symlinkToOutsideDirectoryIsDenied`（`copy` の送信元） — リンクの先のファイルを送信元にできず、送信先もできない
- C27: `symlinkToOutsideDirectoryIsDenied`（`move` の送信元） — 同じく move の送信元にできない
- C28: `newFileWhoseParentIsSymlinkToOutsideIsDenied`（`evildir/new.txt`） — 親がリンクの新規ファイルを作れない
- C29: `newFileWhoseParentIsSymlinkToOutsideIsDenied`（`evildir/sub/deeper/new.txt`） — 途中のディレクトリがまだなくても作れない
- C30: `newFileWhoseParentIsSymlinkToOutsideIsDenied`（`createDirectories`） — `evildir/x/y` を作れない
- C31: `newFileWhoseParentIsSymlinkToOutsideIsDenied`（一時領域 → `evildir/copied.txt` の copy） — リンクの先を送信先にできない。一連の流れとして 1 列（一時領域の払い出し → 書き → copy）
- C32: `danglingSymlinkToOutsideIsDenied`（`overwrite` = false） — リンク先のないリンクに書けない
- C33: `danglingSymlinkToOutsideIsDenied`（`overwrite` = true） — 上書きでも書けない
- C34: `symlinkToOtherBaseDirectoryIsDenied`（`newInputStream`） — 別の基底ディレクトリの領域をリンク経由で読めない
- C35: `symlinkToOtherBaseDirectoryIsDenied`（`newOutputStream`） — リンク経由で書けず、相手の領域にファイルができない
- C36: `symlinkToOtherBaseDirectoryIsDenied`（`delete`） — リンク経由で消せず、相手のファイルが残る
- C37: `symlinkToParentDirectoryIsDenied`（`listFiles`） — 領域ルートの親を指すリンクを一覧できない
- C38: `symlinkToParentDirectoryIsDenied`（`newOutputStream`） — リンク経由で書けず、領域ルートの親にファイルができない
- C39: `recursiveCopyAndMoveWithSymlinkToOutsideAreDenied`（`copy`） — 配下にリンクのあるディレクトリを copy できず、送信先に何も残らない
- C40: `recursiveCopyAndMoveWithSymlinkToOutsideAreDenied`（`move`） — move もできず、送信元が残る
- C41: `writeAndDeleteOnOtherFunctionSpaceAreDenied`（既存ファイルへの `newOutputStream`） — 他の機能ID領域の既存ファイルに書けない
- C42: `writeAndDeleteOnOtherFunctionSpaceAreDenied`（新規ファイルへの `newOutputStream`） — 他の機能ID領域にファイルを作れない
- C43: `writeAndDeleteOnOtherFunctionSpaceAreDenied`（`delete`） — 他の機能ID領域のファイルを消せない
- C44: `transferBetweenUnrelatedSpacesIsDenied`（`copy`） — `FUNC_SFTP_B_OUT` として、`FUNC_INGEST` → `FUNC_SFTP_A_ROOT` を copy できない
- C45: `transferBetweenUnrelatedSpacesIsDenied`（`move`） — 同じく move できず、送信元が残る
- C46: `otherInstancesTempSpaceIsDenied`（`newInputStream`） — 他のインスタンスの一時領域を読めない
- C47: `otherInstancesTempSpaceIsDenied`（`newOutputStream`） — 他のインスタンスの一時領域に書けない
- C48: `otherInstancesTempSpaceIsDenied`（`delete`） — 他のインスタンスの一時領域のファイルを消せない
- C49: `otherInstancesTempSpaceIsDenied`（copy の送信元） — 他のインスタンスの一時領域を送信元にできない
- C50: `otherInstancesTempSpaceIsDenied`（move の送信先） — 他のインスタンスの一時領域を送信先にできない
- C51: `deleteAndMoveOfBaseDirectoryRootSpaceAreDenied`（`delete(rootPath())`） — 基底ディレクトリ自体の領域ルートを消せない
- C52: `deleteAndMoveOfBaseDirectoryRootSpaceAreDenied`（`move(rootPath(), ...)`） — ルールがあっても領域ルートを move できない
- C53: `deletingSymlinkToOutsideRemovesOnlyTheLink`（ファイルを指すリンク） — リンクだけが消え、領域外のファイルは残る
- C54: `deletingSymlinkToOutsideRemovesOnlyTheLink`（ディレクトリを指すリンク） — リンクだけが消え、リンク先のディレクトリは残る

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [相対パス（文字列）]：IN-7.1〜7.3（`..`・URL デコード・先頭の `/`）は、10.1 の 1〜3 の値をすべて列にしています。IN-7.4（10.1 の 4 のそのほかの規則違反）と IN-7.5（受理する名前）は、このクラスに列がありません。
  - [操作]：IN-5.1（`Space#path`）は 13 列ありますが、IN-5.2（`SpacePath#resolve`）は `..` の 5 値（C02・C04・C06・C08・C10）だけです。URL デコードの値と先頭の `/` は、`resolve` では確かめていません。
  - [シンボリックリンク]：領域外を指すリンク（IN-8.1〜8.6）はすべて列があります。領域内を指すリンク（IN-8.7）と、領域内の存在しないパスを指すリンク（IN-8.8）は列がありません。
  - [操作の対象]・[送信元]・[送信先]：自分の一時領域を対象・送信先にした列（IN-2.3・IN-4.3）と、共用領域（x.5）の列がありません。仕様 5.2 は、パスと境界の検査を領域の種類によらず行うとしています。
  - [領域ルート]：サブパスのある領域のルート（IN-9.2）の列がありません。
- 1 つの `@Test` に入っている独立した検証と、パラメータ化テストの値を、列に分けました。15 メソッドで 54 列です。C01〜C10 は、`dotDotIsRejected` の 5 値それぞれについて、`Space#path` と `SpacePath#resolve` の 2 つの assert を分けたものです。
- C01〜C18 はパスの文字列の検証だけで、`FileSpaceManager` を使いません。[機能ID] には ◯ を付けていません（`dotDotIsRejected` は束縛の中で動きますが、検証の結果は機能ID によりません）。この 18 列の OU-3.1・OU-3.2（`@AfterEach`）は、ファイルを操作しないので必ず通ります。
- `@AfterEach` の確認と、テストの最後にまとめて行う確認は、1 つの `@Test` から分けた列のどれが満たしたかを区別できません。そのため、OU-3.3〜3.7 は、その確認が意味を持つ操作の列にだけ ◯ を付けました（例：C26・C27 の `stolen.txt` がないことは copy と move の両方、C36 の `partner.txt` が残ることは `delete` の列）。
- アサーションの弱い列：
  - C31：`assertThrows` の中で一時領域の払い出しと `t.txt` の書き込みも行っています。これらが `SpaceAccessDeniedException` を投げても合格するため、copy の送信先の拒否だけを確かめているとは言い切れません。
  - C41：他の機能ID領域の既存ファイルへの上書きの拒否の後、`partner.txt` が残っていることだけを確かめ、内容が変わらないことは確かめていません。
  - C19〜C25・C28〜C33：拒否の後の状態は `@AfterEach`（領域外）だけで確かめています。どれもリンクの先が `outside` なので、`@AfterEach` で足ります。
- このクラスでは ◯ が付かない行：
  - IN-2.3・IN-4.3（自分の一時領域を対象・送信先にした境界の検査）：【未作成】どのテストクラスにも列がありません。一時領域の中に領域外を指すリンクを置くのは `TempSpaceLifecycleTest.closeDeletesLinksInsideTempWithoutFollowing` だけで、確かめているのは `close()` での削除です。
  - IN-2.5・IN-3.5・IN-4.5（共用領域の境界の検査）：【他クラス】`SharedSpaceSymlinkTest.linkToOutsideFileIsDeniedForReadAndWrite`・`linkToOutsideDirectoryIsDeniedForEveryOperation`・`linkToAnotherSpaceIsDenied`・`transfersThroughLinksAreDenied`・`directoryContainingLinkCannotBeTransferred`・`deleteOfLinkRemovesOnlyTheLink` で確かめています（範囲：領域外のファイル・ディレクトリと、使ってよくない機能ID領域のルートを指すリンク。読み・書き・一覧・`createDirectories`・`delete`・copy / move の送信元と送信先。リンクの `delete` がリンク自体だけを消すことも）。検証を経ない `SpacePath` の拒否は `SharedSpaceAccessTest.forgedPathIsRejected`、領域ルートの `delete` の拒否は `SharedSpaceAccessTest.rootCannotBeDeletedAndContentsSurviveClose` です。
  - IN-2.5・IN-3.5・IN-4.5（共用領域の中の、リンク先のないリンク・領域ルートの親を指すリンク）：【未作成】どのテストクラスにも列がありません。
  - IN-7.4・IN-7.5（10.1 の 4 のそのほかの規則違反、要素の一部にドットを含む名前）：【他クラス】`SpacePathTest.rejectsInvalidPatterns`（10 値すべて）と `SpacePathTest.allowsDotsInsideNames`（`a..b/.hidden/c...`）で確かめています（範囲：`Space#path`。`SpacePath#resolve` では、`SpacePathTest.resolveValidatesChild` が `./a`・`a//b`・`a/`・`a\b` だけを確かめています）。
  - IN-7.4・IN-7.5（`SpacePath#resolve` に渡す残りの値：`a/../b`・`.`・`a/..`・`a/.`・`//`・`a\0b`・`a..b/.hidden/c...`）：【未作成】どのテストクラスにも列がありません。
  - IN-8.7.1・IN-8.7.2・OU-1.4（領域内を指すリンク。10.1 の 17）：【他クラス】`FileOperationsTest.symbolicLinkInsideSpaceIsUsable` で確かめています（範囲：ファイルを指すリンクの読み、ディレクトリを指すリンクの `listFiles`（件数だけ）と `delete`（リンクだけが消える））。ファイルを指すリンクへの書きは `BytesOperationsTest.writeWithOverwriteThroughSymlinkReplacesTarget`、一覧に含めないことは `FileOperationsTest.listFilesExcludesSymbolicLinks`、copy / move の送信元にできないことは `CopyMoveTest.sourceThatIsSymbolicLinkIsDenied` です。
  - IN-8.8（領域内の存在しないパスを指すリンク。仕様 6.2）：【未作成】どのテストクラスにも列がありません。
  - IN-9.2（サブパスのある領域のルート）：【他クラス】`FileOperationsTest.deleteOfSpaceRootIsDenied`（`FUNC_INGEST` の `delete(rootPath())`）、`SharedSpaceAccessTest.rootCannotBeDeletedAndContentsSurviveClose`（共用領域 `s1` の `delete`）、`CopyMoveTest.moveOfSpaceRootIsDenied`（`FUNC_INGEST` のルートの `move`）で確かめています。
