# マトリクス型 PCL：`SharedSpaceSymlinkTest`（共用領域の中の、領域外を指すリンク）

対象：`src/test/java/cherry/filespace/SharedSpaceSymlinkTest.java`
仕様：`docs/specification.md` 5.2、6.2、6.3、7.7、7.8

共用領域でも、機能ID領域と同じく、領域外（領域外の置き場、別の領域）を指すリンクを経由する操作を拒否することを確かめます。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。テストの設定（`SharedSpaceTestConfigs`）と前提は次のとおりです。

- 機能ID：`a`・`b`。共用領域 `s1` は、`a`・`b` に許可しています。
- 各テストの前に、領域外の置き場 `outside` に `secret.txt`、`a` の領域に `a.txt` を、基盤を通さずに置きます。
- 同じく、`s1` の中に次のリンクを置きます。`evil.txt`（`outside/secret.txt` を指す）、`evildir`（`outside` を指す）、`toA`（`a` の領域のルートを指す）。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 | C12 | C13 | C14 | C15 | C16 | C17 | C18 | C19 | C20 | C21 | C22 | C23 | C24 | C25 | C26 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[機能ID]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ `a`（`s1` を使ってよい。`toA` のリンク先の領域の持ち主） | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-1.2 | └ `b`（`s1` を使ってよい。`a` の領域は使ってよくない） |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2 | **[操作の対象・送信元]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ 共用領域 `s1` | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   | ◯ | ◯ | ◯ | ◯ |
| IN | IN-2.2 | └ 自分の機能ID領域（`a`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |
| IN | IN-3 | **[送信先（copy / move）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ 自分の機能ID領域（`a`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ |   |   | ◯ | ◯ |   |   |
| IN | IN-3.2 | └ 共用領域 `s1` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |
| IN | IN-4 | **[シンボリックリンク（`s1` の中に置いたもの）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1 | └ 領域外のファイルを指す（対象・送信元がリンク自体。`evil.txt`） | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   | ◯ |   |
| IN | IN-4.2 | └ 領域外のディレクトリを指す（`evildir`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.2.1 | 　└ 対象自体（`evildir`） |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| IN | IN-4.2.2 | 　└ 経路にあり、その先の既存のファイル（`evildir/secret.txt`） |   |   |   |   | ◯ | ◯ |   | ◯ |   |   | ◯ |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |
| IN | IN-4.2.3 | 　└ 経路にあり、その直下のまだないもの（`evildir/new.txt`、`evildir/stolen1.txt` など） |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |
| IN | IN-4.2.4 | 　└ 経路にあり、途中のディレクトリもまだないもの（`evildir/x/y`） |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.3 | └ 使ってよくない機能ID領域（`a`）のルートを指す（`toA`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.3.1 | 　└ 対象自体（`toA`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.3.2 | 　└ 経路にあり、その先の既存のファイル（`toA/a.txt`） |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.3.3 | 　└ 経路にあり、その直下のまだないもの（`toA/new.txt`） |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.4 | └ 送信元のディレクトリの配下に、領域外を指すリンクがある（`tree/sub-link`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |
| IN | IN-4.5 | └ 領域外の存在しないパスを指す（リンク先のないリンク） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.6 | └ 共用領域の中を指す |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5 | **[操作]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1 | └ 読み |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1.1 | 　└ `newInputStream` | ◯ |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1.2 | 　└ `readAllBytes` |   | ◯ |   |   |   | ◯ |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.2 | └ 書き |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.2.1 | 　└ `newOutputStream`（`overwrite` = true） |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.2.2 | 　└ `newOutputStream`（`overwrite` = false） |   |   |   |   |   |   | ◯ |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.2.3 | 　└ `write`（`overwrite` = true） |   |   |   | ◯ |   |   |   | ◯ |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.2.4 | 　└ `write`（`overwrite` = false） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.3 | └ `createDirectories` |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.4 | └ `delete` |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   | ◯ |   |   |   |   |   |   |   |   | ◯ | ◯ |
| IN | IN-5.5 | └ `listFiles` |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.6 | └ `copy` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   | ◯ |   | ◯ |   | ◯ |   |   |   |
| IN | IN-5.7 | └ `move` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   | ◯ |   | ◯ |   | ◯ |   |   |
| OU | OU-1 | **[成功]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ 例外にならず、操作が完了する |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |
| OU | OU-1.2 | └ `delete` でリンク自体が消える |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |
| OU | OU-1.3 | └ 共用領域の中を指すリンク経由で、読み書き・一覧ができる |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2 | **[拒否]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ `SpaceAccessDeniedException` になる | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |
| OU | OU-2.2 | └ 拒否の文に、設定の中身や実パスが出ない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3 | **[領域外と各領域の状態]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3.1 | └ 領域外の置き場が準備したときのまま（`secret.txt` だけで、内容も同じ） | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| OU | OU-3.2 | └ `a` の領域にあるものが `a.txt` だけのまま（新しいものができず、`a.txt` も残る） |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |
| OU | OU-3.3 | └ `a` の領域の `a.txt` の内容が変わらない |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3.4 | └ 送信元のリンクが残る |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   | ◯ | ◯ |   |   |
| OU | OU-3.5 | └ 送信元のディレクトリの、通常のファイルが残る |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `linkToOutsideFileIsDeniedForReadAndWrite`（`newInputStream`） — 領域外のファイルを指すリンクは読めない
- C02: `linkToOutsideFileIsDeniedForReadAndWrite`（`readAllBytes`） — 同じく読めない
- C03: `linkToOutsideFileIsDeniedForReadAndWrite`（`newOutputStream`、上書き） — 書けず、領域外のファイルは変わらない
- C04: `linkToOutsideFileIsDeniedForReadAndWrite`（`write`、上書き） — 同じく書けない
- C05: `linkToOutsideDirectoryIsDeniedForEveryOperation`（`newInputStream`） — 領域外のディレクトリを指すリンクを経由しては読めない
- C06: `linkToOutsideDirectoryIsDeniedForEveryOperation`（`readAllBytes`） — 同じく読めない
- C07: `linkToOutsideDirectoryIsDeniedForEveryOperation`（`newOutputStream`、新規） — リンクの先に新しいファイルを作れない
- C08: `linkToOutsideDirectoryIsDeniedForEveryOperation`（`write`、上書き） — リンクの先の既存のファイルに書けない
- C09: `linkToOutsideDirectoryIsDeniedForEveryOperation`（`listFiles`） — リンクの先を一覧できない
- C10: `linkToOutsideDirectoryIsDeniedForEveryOperation`（`createDirectories`） — リンクの先にディレクトリを作れない
- C11: `linkToOutsideDirectoryIsDeniedForEveryOperation`（`delete`） — リンクの先のファイルを消せない
- C12: `linkToAnotherSpaceIsDenied`（`readAllBytes`） — `b` は、`s1` の中のリンクを経由して `a` の領域のファイルを読めない
- C13: `linkToAnotherSpaceIsDenied`（`write`、上書き） — 同じく書けず、`a.txt` は変わらない
- C14: `linkToAnotherSpaceIsDenied`（`newOutputStream`、新規） — `a` の領域に新しいファイルを作れない
- C15: `linkToAnotherSpaceIsDenied`（`listFiles`） — `a` の領域を一覧できない
- C16: `linkToAnotherSpaceIsDenied`（`delete`） — `a` の領域のファイルを消せない
- C17: `transfersThroughLinksAreDenied`（送信元がリンク自体、copy） — 領域外のファイルを指すリンクは、copy の送信元にできない
- C18: `transfersThroughLinksAreDenied`（送信元がリンク自体、move） — move の送信元にもできず、リンクが残る
- C19: `transfersThroughLinksAreDenied`（送信元の親がリンク、copy） — リンクを経由した送信元は使えない
- C20: `transfersThroughLinksAreDenied`（送信元の親がリンク、move） — 同じく使えず、リンク先のファイルが残る
- C21: `transfersThroughLinksAreDenied`（送信先の親がリンク、copy） — リンクを経由した送信先には copy できない
- C22: `transfersThroughLinksAreDenied`（送信先の親がリンク、move） — 同じく move できず、送信元の `a.txt` が残る
- C23: `directoryContainingLinkCannotBeTransferred`（copy） — 配下にリンクがあるディレクトリは copy の送信元にできない
- C24: `directoryContainingLinkCannotBeTransferred`（move） — move の送信元にもできず、送信元は残る
- C25: `deleteOfLinkRemovesOnlyTheLink`（`evil.txt`） — ファイルを指すリンクの delete は、リンク自体だけを消す
- C26: `deleteOfLinkRemovesOnlyTheLink`（`evildir`） — ディレクトリを指すリンクの delete も、リンク自体だけを消し、リンク先は残る

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [機能ID]：IN-1.2（`b`）は、`a` の領域を指すリンク（IN-4.3）の C12〜C16 だけです。ほかの列はすべて `a` です。
  - [シンボリックリンク]：IN-4.5（リンク先のないリンク）と IN-4.6（共用領域の中を指すリンク）には列がありません。IN-4.3（`toA`）は直接操作だけで、copy / move の送信元・送信先にする組み合わせはありません。IN-4.4（配下のリンク）は copy / move の送信元だけです。
  - [操作]：IN-5.2.4（`write`、`overwrite` = false）には列がありません。IN-5.3（`createDirectories`）は `evildir` の C10 だけで、`toA` を経由する組み合わせはありません。IN-5.1.1（`newInputStream`）も、`toA` を経由する組み合わせはありません。
  - [拒否]：OU-2.2（拒否の文）が空です。仕様 5.8 は共用領域の拒否の文に決まりを置いていますが、このクラスは例外の型だけを見ています。
- 1 つの `@Test` に入っている独立した検証を、列に分けました。6 メソッドで 26 列です。
- 領域外と各領域の状態（OU-3.x）は、各テストの最後に 1 回だけ確かめます。同じテストの列には ◯ を付けていますが、どの操作で崩れたかは区別できません。OU-3.4（送信元のリンクが残る）は、送信元がリンク自体の列（C17・C18）と、配下にリンクがある列（C23・C24）にだけ付けています。
- このクラスでは ◯ が付かない行：
  - IN-4.5・IN-4.6・OU-1.3（リンク先のないリンク、共用領域の中を指すリンク）：機能ID領域では、リンク先のないリンクを `TraversalAttackTest.danglingSymlinkToOutsideIsDenied`、領域内を指すリンクを `FileOperationsTest.symbolicLinkInsideSpaceIsUsable` で確かめています。共用領域では、どのテストクラスにも列がありません。
  - OU-2.2（拒否の文）：共用領域の拒否の文は、`SharedSpaceAccessTest.denialMessageHasNoMemberListOrRealPath` と `SharedSpaceTransferTest` で確かめています。リンクによる拒否の文は、どのテストクラスにも列がありません。
  - IN-5.2.4（`write`、`overwrite` = false）
- 機能ID領域の中のリンク（領域外の置き場・別の基底ディレクトリ・領域ルートの親を指すもの）は、`TraversalAttackTest` で確かめています。
