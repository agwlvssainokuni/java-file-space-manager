# マトリクス型 PCL：`FileSpacesConfigTest`（設定の組み立てと構築時の検証）

対象：`src/test/java/cherry/filespace/config/FileSpacesConfigTest.java`
仕様：`docs/specification.md` 3.2、4.1（`BaseDirectory`・`SpaceDefinition`・`TransferRule`）、4.2（共用領域に関するものを除く）、10.4 の 1〜7

共用領域（`SharedSpaceDefinition` と、`FileSpacesConfig` の共用領域に関する検証）は `SharedSpaceConfigTest.md` で扱います。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。テストの「標準の構成」は `TestConfigs.specConfig` で、次のとおりです（パスは存在しなくてよい）。

- 基底ディレクトリ：`app`・`sftp-partner-a`・`sftp-partner-b`
- 領域定義：`@temp`（`app` / `temp`）、`FUNC_INGEST`（`app` / `functions/FUNC_INGEST`）、`FUNC_SFTP_A_ROOT`（`sftp-partner-a` / 空文字）、`FUNC_SFTP_B_OUT`（`sftp-partner-b` / `outbox`）
- 許可ルール：`FUNC_INGEST` ⇔ `FUNC_SFTP_A_ROOT`（`COPY`・`MOVE`）、`FUNC_INGEST` → `FUNC_SFTP_B_OUT`（`COPY`）

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 | C12 | C13 | C14 | C15 | C16 | C17 | C18 | C19 | C20 | C21 | C22 | C23 | C24 | C25 | C26 | C27 | C28 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[設定全体]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ 標準の構成 | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.2 | └ 構築後に、渡した許可ルールのリストを変える |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.3 | └ 構築後に、`transfers()` のリストを変える |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.4 | └ 構築後に、`baseDirectories()`・`spaces()` のリストを変える |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2 | **[BaseDirectory]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ `name` が null |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.2 | └ `name` が空文字 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.3 | └ `path` が null |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3 | **[SpaceDefinition]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ `id` が null |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.2 | └ `id` が空文字 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.3 | └ `baseDirectory` が null |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.4 | └ `baseDirectory` が空文字 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.5 | └ `subPath` が null |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.6 | └ `subPath` が規則違反 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.6.1 | 　└ `../escape` |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.6.2 | 　└ `a/../b` |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.6.3 | 　└ `/abs` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.6.4 | 　└ `a//b` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.6.5 | 　└ `a/` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.6.6 | 　└ `./a` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |
| IN | IN-3.6.7 | 　└ `a\b` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |
| IN | IN-3.6.8 | 　└ `.filespace-tmp-x` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.7 | └ `ephemeral` が true で、`id` が `@temp` でない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |
| IN | IN-3.8 | └ `ephemeral` が false で、`id` が `@temp` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |
| IN | IN-3.9 | └ `ephemeral` が false で、`id` が `/` を含む |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4 | **[TransferRule]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1 | └ `from` が null |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.2 | └ `from` が空文字 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.3 | └ `to` が null |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.4 | └ `to` が空文字 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.5 | └ `actions` が null |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.6 | └ `actions` が空 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.6.1 | 　└ コンストラクタに空の集合を渡す |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |
| IN | IN-4.6.2 | 　└ `of` に操作を 1 つも渡さない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |
| IN | IN-4.7 | └ `actions` が null の要素を含む |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.8 | └ `of` に操作を順不同で渡す（`MOVE, COPY`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| IN | IN-5 | **[FileSpacesConfig のリスト]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1 | └ リストが null |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.2 | └ リストが null の要素を含む |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6 | **[FileSpacesConfig の基底ディレクトリ]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.1 | └ 名前が重複する（`app` が 2 つ） |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.2 | └ `app` がない |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7 | **[FileSpacesConfig の領域定義]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.1 | └ 領域ID が重複する（機能ID） |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.2 | └ `@temp` の 2 つ目の定義 |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-7.3 | └ 未定義の基底ディレクトリを参照する |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-8 | **[サブパスの重なり（同じ基底ディレクトリ）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-8.1 | └ 同じ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-8.2 | └ 祖先と子孫（`functions` と `functions/F2`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |
| IN | IN-8.3 | └ 空文字と任意（機能ID領域の空文字と一時領域の `temp`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |
| IN | IN-8.4 | └ 名前の接頭辞が同じだけの兄弟（`functions/F` と `functions/F2`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |
| IN | IN-9 | **[FileSpacesConfig の許可ルール]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-9.1 | └ 送信元が `@temp` |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-9.2 | └ 送信先が `@temp` |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-9.3 | └ 送信元が未定義の領域ID |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-9.4 | └ 送信先が未定義の領域ID |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-9.5 | └ 送信元と送信先が同じ機能ID |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1 | **[成功]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ 例外にならず、設定ができる |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.2 | └ 各リストのアクセサが、渡した数の要素を返す | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |
| OU | OU-1.3 | └ `tempSpace()` が `@temp` の定義を返す |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.4 | └ ルールの `actions()` が、渡した操作の集合と等しい |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| OU | OU-1.5 | └ 元のリストを変えても、設定のリストは変わらない |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.6 | └ 設定のリストを変えようとすると `UnsupportedOperationException` になる |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2 | **[拒否]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ `IllegalArgumentException` になる |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   | ◯ | ◯ | ◯ | ◯ |   |
| OU | OU-2.2 | └ 原因が `InvalidSpacePathException` |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.3 | └ 例外の文に `app` を含む |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.4 | └ 例外の文に `@temp` を含む |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.5 | └ 「一時領域は 1 つだけ」の文で拒否する |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `buildsSpecConfig`（各リストの要素数） — 基底ディレクトリ 3・領域定義 4・ルール 3 を持つ
- C02: `buildsSpecConfig`（`tempSpace()`） — 一時領域の定義を返す
- C03: `buildsSpecConfig`（3 つ目のルールの `actions()`） — `COPY` だけの集合を持つ
- C04: `listsAreUnmodifiable`（元のリストを空にする） — 設定のルールは 3 つのまま
- C05: `listsAreUnmodifiable`（`transfers().clear()`） — 変更できない
- C06: `requiresAppBaseDirectory` — `app` がなければ拒否し、文に `app` を書く
- C07: `rejectsDuplicateTempSpace` — 一時領域の 2 つ目の定義を拒否する
- C08: `rejectsUndefinedBaseDirectory` — 未定義の基底ディレクトリを参照する領域を拒否する
- C09: `rejectsDuplicateSpaceId` — 機能ID の重複を拒否する
- C10: `rejectsDuplicateBaseDirectoryName` — 基底ディレクトリ名の重複を拒否する
- C11: `rejectsRuleWithUndefinedSpaceId` — 送信先が未定義の領域ID のルールを拒否する
- C12: `rejectsRuleWithTempAsSource` — 送信元が `@temp` のルールを拒否し、文に `@temp` を書く
- C13: `rejectsRuleWithTempAsTarget` — 送信先が `@temp` のルールを拒否し、文に `@temp` を書く
- C14: `rejectsInvalidSubPath`（`../escape`） — 規則違反のサブパスを拒否する
- C15: `rejectsInvalidSubPath`（`a/../b`） — 規則違反のサブパスを拒否する
- C16: `rejectsInvalidSubPath`（`/abs`） — 規則違反のサブパスを拒否する
- C17: `rejectsInvalidSubPath`（`a//b`） — 規則違反のサブパスを拒否する
- C18: `rejectsInvalidSubPath`（`a/`） — 規則違反のサブパスを拒否する
- C19: `rejectsInvalidSubPath`（`./a`） — 規則違反のサブパスを拒否する
- C20: `rejectsInvalidSubPath`（`a\b`） — 規則違反のサブパスを拒否する
- C21: `rejectsOverlappingSpacesInSameBaseDirectory`（`functions` と `functions/F2`） — 祖先と子孫を拒否する
- C22: `rejectsOverlappingSpacesInSameBaseDirectory`（空文字と `temp`） — 空文字のサブパスと他の領域を拒否する
- C23: `allowsSiblingSpacesWithCommonNamePrefix` — 名前の接頭辞が同じだけの兄弟は受理し、2 つの定義を持つ
- C24: `rejectsInconsistentTempDefinition`（`TEMP2` で `ephemeral` が true） — 拒否する
- C25: `rejectsInconsistentTempDefinition`（`@temp` で `ephemeral` が false） — 拒否する
- C26: `rejectsEmptyRuleActions`（コンストラクタ） — 空の操作集合を拒否する
- C27: `rejectsEmptyRuleActions`（`TransferRule.of("A", "B")`） — 操作のない `of` を拒否する
- C28: `ruleActionsAreCopied` — `of("A", "B", MOVE, COPY).actions()` が `{COPY, MOVE}` と等しい

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [BaseDirectory]：行がすべて空です。4.1 の `BaseDirectory` の検証（`name` の null・空文字、`path` の null）を確かめる列がありません。
  - [SpaceDefinition]：◯ はサブパスの規則違反（IN-3.6）と `ephemeral` の食い違い（IN-3.7・IN-3.8）だけです。`id`・`baseDirectory`・`subPath` の null と空文字（IN-3.1〜3.5）、`/` を含む機能ID（IN-3.9）は空です。
  - [TransferRule]：◯ は空の操作集合（IN-4.6）と `of` の集合化（IN-4.8）だけです。`from`・`to` の null と空文字（IN-4.1〜4.4）、`actions` の null（IN-4.5）と null の要素（IN-4.7）は空です。
  - [FileSpacesConfig のリスト]：IN-5.1・IN-5.2 が空です（共用領域のリストだけは `SharedSpaceConfigTest` で確かめています）。
  - [サブパスの重なり]：IN-8.1（同じサブパス）が空です。機能ID領域・一時領域どうしでは確かめていません（共用領域どうしは `SharedSpaceConfigTest` にあります）。
  - [FileSpacesConfig の許可ルール]：未定義の領域ID は送信先（IN-9.4）だけで、送信元（IN-9.3）が空です。送信元と送信先が同じ機能ID のルールを受理すること（IN-9.5）も空です。
  - [拒否]：OU-2.2（原因が `InvalidSpacePathException`）と OU-2.5（「一時領域は 1 つだけ」の文）が空です。
- 1 つの `@Test` に入っている独立した検証を、列に分けました。16 メソッドで 28 列です。`buildsSpecConfig` は同じ設定への 5 つの assert を、確かめる性質ごとに 3 列（C01〜C03）にまとめています。`rejectsInvalidSubPath` は値ごとに 7 列（C14〜C20）です。
- 拒否の列のうち C07〜C11、C14〜C22、C24〜C27 は、例外の型だけを確かめています。文を見ていないので、意図した検証で拒否されたのか、別の検証で拒否されたのかを区別できません（たとえば C07 は、2 つ目の `@temp` を `sftp-partner-a` / `tmp2` に置いており、他の理由で拒否される見込みはありませんが、テストはそれを確かめていません）。
- C14〜C20 は、仕様 4.1 にある「原因に `InvalidSpacePathException`」を確かめていません。また、10.4 の 3 にある `.filespace-tmp-x`（IN-3.6.8）は、このクラスの値に入っていません。`SpaceDefinition` では `AtomicCopyTest.reservedNamesAreRejectedAsPaths`（例外の型だけ）、`SharedSpaceDefinition` では `SharedSpaceConfigTest` で確かめています。
- C04・C05 は許可ルールのリストだけです。10.4 の 7「設定の各リストは変更できない」のうち、`baseDirectories()`・`spaces()`（IN-1.4）は確かめていません。
- このクラスでは ◯ が付かない行：
  - IN-1.4、IN-2.1〜2.3、IN-3.1〜3.5、IN-3.6.8、IN-3.9、IN-4.1〜4.5、IN-4.7、IN-5.1・IN-5.2、IN-8.1、IN-9.3、IN-9.5
  - OU-1.1、OU-2.2、OU-2.5
  - IN-1.4（`baseDirectories()`・`spaces()` の変更不可）と、IN-2.x・IN-3.1〜3.5・IN-4.x の null と空文字は、どのテストクラスにも列がありません。null と空文字を確かめているのは、共用領域の定義（`SharedSpaceConfigTest`）だけです。
