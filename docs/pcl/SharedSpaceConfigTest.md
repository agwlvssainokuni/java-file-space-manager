# マトリクス型 PCL：`SharedSpaceConfigTest`（共用領域の定義と設定の検証）

対象：`src/test/java/cherry/filespace/config/SharedSpaceConfigTest.java`
仕様：`docs/specification.md` 2.2、3.2、4.1（`SharedSpaceDefinition`）、4.2（共用領域に関するもの）、10.4 の 4・7・8・9

`BaseDirectory`・`SpaceDefinition`・`TransferRule` と、共用領域に関係しない `FileSpacesConfig` の検証は `FileSpacesConfigTest.md` で扱います。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。テストの設定は次のとおりです。

- 基底ディレクトリ：`app`・`partner`
- 領域定義：`@temp`（`app` / `temp`）、機能ID `a`（`app` / `functions/a`）、`b`（`app` / `functions/b`）、`c`（`partner` / 空文字）
- 共用領域：`s1`（`app` / `shared/s1`、使ってよい機能ID は `a`・`b`）、`s2`（`app` / `shared/s2`、使ってよい機能ID は `a`）

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 | C12 | C13 | C14 | C15 | C16 | C17 | C18 | C19 | C20 | C21 | C22 | C23 | C24 | C25 | C26 | C27 | C28 | C29 | C30 | C31 | C32 | C33 | C34 | C35 | C36 | C37 | C38 | C39 | C40 | C41 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[設定全体]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ 共用領域 `s1`・`s2` と許可ルールを持つ設定（4 引数） | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.2 | └ 3 引数のコンストラクタで作る |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2 | **[構築後の操作]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ `sharedSpaces()` のリストを変える |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.2 | └ 渡した使ってよい機能ID の集合を変える |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.3 | └ `functionIds()` の集合を変える |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3 | **[SharedSpaceDefinition の ID]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ null |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.2 | └ 空文字 |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.3 | └ `/` を含む |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.3.1 | 　└ 途中（`s/1`） |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.3.2 | 　└ 先頭（`/s1`） |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.4 | └ `@` で始まる |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.4.1 | 　└ `@s1` |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.4.2 | 　└ `@temp` |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4 | **[SharedSpaceDefinition の基底ディレクトリ名]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1 | └ null |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.2 | └ 空文字 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5 | **[SharedSpaceDefinition のサブパス]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1 | └ null |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.2 | └ 空文字（受理） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.3 | └ 規則違反 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.3.1 | 　└ `../escape` |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.3.2 | 　└ `a/../b` |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.3.3 | 　└ `/abs` |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.3.4 | 　└ `a//b` |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.3.5 | 　└ `a/` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.3.6 | 　└ `./a` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.3.7 | 　└ `a\b` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.3.8 | 　└ `.filespace-tmp-x` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6 | **[SharedSpaceDefinition の使ってよい機能ID]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.1 | └ 集合が null |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.2 | └ 空の集合 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.3 | └ null の要素を含む |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7 | **[FileSpacesConfig の共用領域のリスト]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.1 | └ null |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |
| IN | IN-7.2 | └ null の要素を含む |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| IN | IN-8 | **[共用領域 ID の重なり]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-8.1 | └ 機能ID と同じ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-8.2 | └ `@temp` と同じ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-8.3 | └ 他の共用領域 ID と同じ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-9 | **[共用領域の基底ディレクトリ]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-9.1 | └ 未定義の基底ディレクトリを参照する |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-10 | **[使ってよい機能ID の中身]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-10.1 | └ 未定義の ID（`unknown`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-10.2 | └ `@temp` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-10.3 | └ 共用領域 ID（`s2`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-11 | **[サブパスの重なり（同じ基底ディレクトリ）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-11.1 | └ 共用領域どうし |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-11.1.1 | 　└ 同じ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |
| IN | IN-11.1.2 | 　└ 共用領域が別の共用領域の祖先 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |
| IN | IN-11.1.3 | 　└ 共用領域が別の共用領域の子孫 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |
| IN | IN-11.2 | └ 共用領域と機能ID領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-11.2.1 | 　└ 同じ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-11.2.2 | 　└ 共用領域が機能ID領域の祖先 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |
| IN | IN-11.2.3 | 　└ 共用領域が機能ID領域の子孫（機能ID領域のサブパスが空文字） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |
| IN | IN-11.3 | └ 共用領域と一時領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-11.3.1 | 　└ 同じ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-11.3.2 | 　└ 共用領域が一時領域の祖先 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-11.3.3 | 　└ 共用領域が一時領域の子孫 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |
| IN | IN-11.4 | └ 名前の接頭辞が同じだけの兄弟（`functions-shared` と `functions/a`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |
| IN | IN-12 | **[許可ルール]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-12.1 | └ 送信元が共用領域 ID |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |
| IN | IN-12.2 | └ 送信先が共用領域 ID |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |
| OU | OU-1 | **[成功]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ `sharedSpaces()` が、渡した定義を順に返す | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.2 | └ `sharedSpaces()` が空 |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.3 | └ 共用領域を空リストにした 4 引数の設定と等しい |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.4 | └ 元の集合を変えても、`functionIds()` は変わらない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.5 | └ 設定のリスト・集合を変えようとすると `UnsupportedOperationException` になる |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.6 | └ 例外にならず、共用領域を 1 つ持つ設定ができる |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |
| OU | OU-2 | **[拒否]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ `IllegalArgumentException` になる |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   | ◯ | ◯ | ◯ | ◯ |
| OU | OU-2.2 | └ `NullPointerException` になる |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.3 | └ 例外の文に、問題の ID を含む |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.4 | └ 例外の文に「共用領域」を含む |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `buildsConfigWithSharedSpaces`（`sharedSpaces()` の中身） — `s1`・`s2` を順に返す
- C02: `buildsConfigWithSharedSpaces`（`sharedSpaces().clear()`） — 変更できない
- C03: `threeArgConstructorHasNoSharedSpaces`（`sharedSpaces()`） — 空
- C04: `threeArgConstructorHasNoSharedSpaces`（4 引数との比較） — 共用領域を空リストにした 4 引数の設定と等しい
- C05: `definitionRejectsInvalidId`（`""`） — 拒否する
- C06: `definitionRejectsInvalidId`（`s/1`） — 拒否する
- C07: `definitionRejectsInvalidId`（`/s1`） — 拒否する
- C08: `definitionRejectsInvalidId`（`@s1`） — 拒否する
- C09: `definitionRejectsInvalidId`（`@temp`） — 拒否する
- C10: `definitionRejectsNullIdAndNullSet`（ID が null） — `NullPointerException`
- C11: `definitionRejectsNullIdAndNullSet`（集合が null） — `NullPointerException`
- C12: `definitionRejectsInvalidSubPath`（`../escape`） — 拒否する
- C13: `definitionRejectsInvalidSubPath`（`a/../b`） — 拒否する
- C14: `definitionRejectsInvalidSubPath`（`/abs`） — 拒否する
- C15: `definitionRejectsInvalidSubPath`（`a//b`） — 拒否する
- C16: `definitionRejectsInvalidSubPath`（`a/`） — 拒否する
- C17: `definitionRejectsInvalidSubPath`（`./a`） — 拒否する
- C18: `definitionRejectsInvalidSubPath`（`a\b`） — 拒否する
- C19: `definitionRejectsInvalidSubPath`（`.filespace-tmp-x`） — 拒否する
- C20: `definitionRejectsEmptyBaseDirectoryName` — 空文字の基底ディレクトリ名を拒否する
- C21: `definitionRejectsEmptySetAndNullElement`（空の集合） — 拒否する
- C22: `definitionRejectsEmptySetAndNullElement`（null の要素） — 拒否する
- C23: `definitionCopiesFunctionIds`（元の集合を空にする） — `functionIds()` は `{a, b}` のまま。一連の流れとして 1 列（集合を渡して定義を作る → 元の集合を空にする → `functionIds()`）
- C24: `definitionCopiesFunctionIds`（`functionIds().clear()`） — 変更できない
- C25: `rejectsSharedIdOverlappingOtherIds`（ID `a`） — 機能ID と同じ ID を拒否する
- C26: `rejectsSharedIdOverlappingOtherIds`（`s1` が 2 つ） — 共用領域 ID の重複を拒否する
- C27: `rejectsUndefinedBaseDirectory` — 未定義の基底ディレクトリを参照する共用領域を拒否する
- C28: `rejectsFunctionIdsThatAreNotDefinedFunctions`（`unknown`） — 拒否し、文に `unknown` を書く。同じ例外を見るので 1 列（拒否 → 文に `unknown`）
- C29: `rejectsFunctionIdsThatAreNotDefinedFunctions`（`@temp`） — 拒否し、文に `@temp` を書く。同じ例外を見るので 1 列（拒否 → 文に `@temp`）
- C30: `rejectsFunctionIdsThatAreNotDefinedFunctions`（`s2`） — 拒否し、文に `s2` を書く。同じ例外を見るので 1 列（拒否 → 文に `s2`）
- C31: `rejectsOverlappingSharedSpaces`（`shared/s1/inner`） — 別の共用領域の中を拒否する
- C32: `rejectsOverlappingSharedSpaces`（`shared`） — 別の共用領域を含むものを拒否する
- C33: `rejectsOverlappingSharedSpaces`（`shared/s1`） — 同じサブパスを拒否する
- C34: `rejectsSharedSpaceOverlappingFunctionOrTempSpace`（`app` / `functions`） — 機能ID領域を含む共用領域を拒否する
- C35: `rejectsSharedSpaceOverlappingFunctionOrTempSpace`（`app` / `temp/shared`） — 一時領域の中の共用領域を拒否する
- C36: `rejectsSharedSpaceOverlappingFunctionOrTempSpace`（`partner` / `shared`） — サブパスが空文字の機能ID領域 `c` の中の共用領域を拒否する
- C37: `rejectsSharedSpaceOverlappingFunctionOrTempSpace`（`app` / `functions-shared`） — 名前の接頭辞が同じだけなら受理する
- C38: `rejectsRuleWithSharedId`（送信元） — 拒否し、文に「共用領域」を書く。同じ例外を見るので 1 列（拒否 → 文に「共用領域」）
- C39: `rejectsRuleWithSharedId`（送信先） — 拒否し、文に「共用領域」を書く。同じ例外を見るので 1 列（拒否 → 文に「共用領域」）
- C40: `rejectsNullSharedSpaceList`（null のリスト） — 拒否する
- C41: `rejectsNullSharedSpaceList`（null の要素） — 拒否する

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [SharedSpaceDefinition の ID]・[サブパス]：仕様 4.1 と 10.4 の 8 に挙がった値は、すべて列があります。
  - [SharedSpaceDefinition の基底ディレクトリ名]：空文字（IN-4.2）だけで、null（IN-4.1）が空です。
  - [SharedSpaceDefinition のサブパス]：null（IN-5.1）と、空文字の受理（IN-5.2）が空です。
  - [共用領域 ID の重なり]：IN-8.2（`@temp` と同じ）が空です。
  - [サブパスの重なり]：共用領域どうしは 3 通りすべてに列があります。機能ID領域・一時領域とは、「同じ」（IN-11.2.1・IN-11.3.1）と、共用領域が一時領域の祖先（IN-11.3.2）が空です。
  - [拒否]：OU-2.3（文に問題の ID）は C28〜C30 だけ、OU-2.4（文に「共用領域」）は C38・C39 だけです。
- 1 つの `@Test` に入っている独立した検証は、列に分けています。15 メソッドで 41 列です。1 列にまとめた判断は対応表に書いています。パラメータ化テストは値ごとに分けています（`definitionRejectsInvalidId` が C05〜C09、`definitionRejectsInvalidSubPath` が C12〜C19、`rejectsFunctionIdsThatAreNotDefinedFunctions` が C28〜C30）。
- C05〜C22、C25〜C27、C31〜C36、C40・C41 は例外の型だけを確かめています。特に `FileSpacesConfig` の検証（C25〜C27、C31〜C36、C40・C41）は、文を見ていないので、意図した検証で拒否されたかを区別できません。
- C12〜C19 は、仕様 4.1 では原因（`InvalidSpacePathException`）を決めていないので（`SharedSpaceDefinition` の表は「`IllegalArgumentException`」だけ）、型だけで仕様どおりです。
- C02 は `sharedSpaces()` のリストだけです。`FileSpacesConfig` の他のリストの変更不可は、`FileSpacesConfigTest.listsAreUnmodifiable`（`transfers()`）と `FileSpacesConfigTest.everyListAccessorIsUnmodifiable`（`baseDirectories()`・`spaces()`・`sharedSpaces()`）で確かめています。共用領域のリストが null、または null の要素を含む場合の拒否は、`FileSpacesConfigTest.configRejectsNullListsAndNullElements` でも確かめています。
- C37 は受理されたことを、共用領域の数（1）でしか確かめていません。
- このクラスでは ◯ が付かない行：
  - IN-4.1（基底ディレクトリ名が null、仕様 4.1）・IN-5.1（サブパスが null、仕様 4.1）：【未作成】どのテストクラスにも列がありません。
  - IN-5.2（サブパスの空文字を受理する）：【未作成】受理を確かめる列は、どのテストクラスにもありません。C23・C24 は空文字のサブパスで定義を作るので構築できたことは分かりますが、アサーションの対象は `functionIds()` です。
  - IN-8.2（共用領域 ID が `@temp` と同じ）：【対象外】`@temp` は `SharedSpaceDefinition` の構築時に拒否されるので（C09）、`FileSpacesConfig` の検証まで届く組み合わせを作れません。
  - IN-11.2.1（共用領域と機能ID領域が同じサブパス）・IN-11.3.1（共用領域と一時領域が同じサブパス）・IN-11.3.2（共用領域が一時領域の祖先）：【未作成】どのテストクラスにも列がありません（仕様 10.4 の 4）。
  - OU はすべての行に ◯ があります。
