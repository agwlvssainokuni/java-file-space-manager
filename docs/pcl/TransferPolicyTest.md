# マトリクス型 PCL：`TransferPolicyTest`（許可テーブル）

対象：`src/test/java/cherry/filespace/TransferPolicyTest.java`
仕様：`docs/specification.md` 3.3（`TransferPolicy`）、5.5 の⑥、10.3 の 1・12

`TransferPolicy` を、`FileSpaceManager` を通さずに直接呼んで確かめるクラスです。「照会する向き」は、`allows(fromId, toId, action)` では `fromId` → `toId`、`hasAnyRule(a, b)` では `a` → `b` を指します。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。標準の構成（`TestConfigs`）の許可ルールは次のとおりです。

- `FUNC_INGEST` ⇔ `FUNC_SFTP_A_ROOT`：両方向とも `COPY`・`MOVE`
- `FUNC_INGEST` → `FUNC_SFTP_B_OUT`：`COPY` だけ（逆向きのルールはない）
- `FUNC_SFTP_A_ROOT` と `FUNC_SFTP_B_OUT` の間：ルールなし

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 | C12 | C13 | C14 | C15 | C16 | C17 | C18 | C19 | C20 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[設定]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ 標準の構成（一時領域 `@temp` あり） | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   | ◯ | ◯ | ◯ | ◯ |   |   |
| IN | IN-1.2 | └ 同じ `(送信元, 送信先)` のルールを、操作を分けて 2 つ書いた |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |
| IN | IN-1.3 | └ 一時領域 `@temp` を定義せず、ルールもない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |
| IN | IN-1.4 | └ null（`from(null)`） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2 | **[照会]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ `allows(fromId, toId, action)` | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   | ◯ | ◯ | ◯ |   |   |   |   | ◯ | ◯ |
| IN | IN-2.2 | └ `hasAnyRule(a, b)` |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   | ◯ | ◯ | ◯ | ◯ |   |   |
| IN | IN-3 | **[照会する ID]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ どちらも設定の機能ID | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |
| IN | IN-3.2 | └ 送信元（`fromId`・`a`）が `@temp` |   |   |   |   |   |   |   |   | ◯ |   | ◯ |   |   |   |   |   |   | ◯ |   | ◯ |
| IN | IN-3.3 | └ 送信先（`toId`）が `@temp` |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.4 | └ 両方が `@temp` |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   | ◯ |   |
| IN | IN-3.5 | └ 送信元と送信先が同じ機能ID |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4 | **[照会する向きのルール]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1 | └ ある（`action` を含む） | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |
| IN | IN-4.2 | └ ある（`action` を含まない） |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.3 | └ ある（`hasAnyRule`：操作を問わない） |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |
| IN | IN-4.4 | └ 逆向きだけにある |   |   |   |   | ◯ |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |
| IN | IN-4.5 | └ どちらの向きにもない |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ |
| IN | IN-5 | **[`action`]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1 | └ `COPY` | ◯ |   | ◯ |   | ◯ | ◯ | ◯ |   | ◯ |   |   | ◯ |   |   |   |   |   |   | ◯ | ◯ |
| IN | IN-5.2 | └ `MOVE` |   | ◯ |   | ◯ |   |   |   | ◯ |   | ◯ |   |   | ◯ | ◯ |   |   |   |   |   |   |
| IN | IN-5.3 | └ null |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1 | **[照会の結果]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ true | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   | ◯ | ◯ |   | ◯ | ◯ |   |   |   |   |
| OU | OU-1.2 | └ false |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   | ◯ |   |   | ◯ | ◯ | ◯ | ◯ |
| OU | OU-2 | **[例外]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ `NullPointerException` になる |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `explicitRulesAreApplied`（`FUNC_INGEST` → `FUNC_SFTP_A_ROOT`、`COPY`） — ルールにある操作は許可される
- C02: `explicitRulesAreApplied`（`FUNC_SFTP_A_ROOT` → `FUNC_INGEST`、`MOVE`） — `COPY`・`MOVE` のルールで `MOVE` が許可される
- C03: `explicitRulesAreApplied`（`FUNC_INGEST` → `FUNC_SFTP_B_OUT`、`COPY`） — `COPY` だけのルールで `COPY` は許可される
- C04: `explicitRulesAreApplied`（`FUNC_INGEST` → `FUNC_SFTP_B_OUT`、`MOVE`） — `COPY` だけのルールでは `MOVE` は許可されない
- C05: `explicitRulesAreApplied`（`FUNC_SFTP_B_OUT` → `FUNC_INGEST`、`COPY`） — ルールには向きがある
- C06: `explicitRulesAreApplied`（`FUNC_SFTP_A_ROOT` → `FUNC_SFTP_B_OUT`、`COPY`） — ルールのない組み合わせは許可されない
- C07: `noTempRulesAreGenerated`（`@temp` → `@temp`、`COPY`） — `@temp` どうしの自動ルールはない
- C08: `noTempRulesAreGenerated`（`@temp` → `@temp`、`MOVE`） — 同上（`MOVE`）
- C09: `noTempRulesAreGenerated`（`@temp` → `FUNC_INGEST`、`COPY`） — `@temp` から機能ID への自動ルールはない
- C10: `noTempRulesAreGenerated`（`FUNC_INGEST` → `@temp`、`MOVE`） — 機能ID から `@temp` への自動ルールはない
- C11: `noTempRulesAreGenerated`（`hasAnyRule(@temp, FUNC_INGEST)`） — `@temp` が絡むルールはどちらの向きにもない
- C12: `duplicateRulesAreMerged`（`FUNC_INGEST` → `FUNC_SFTP_B_OUT`、`COPY`） — まとめた表で `COPY` が許可される
- C13: `duplicateRulesAreMerged`（`FUNC_INGEST` → `FUNC_SFTP_B_OUT`、`MOVE`） — 別のルールに書いた `MOVE` も許可される（和集合）
- C14: `duplicateRulesAreMerged`（`FUNC_SFTP_B_OUT` → `FUNC_INGEST`、`MOVE`） — まとめても逆向きは許可されない
- C15: `hasAnyRuleIgnoresDirection`（`FUNC_SFTP_B_OUT`, `FUNC_INGEST`） — 逆向きのルールだけでも true
- C16: `hasAnyRuleIgnoresDirection`（`FUNC_INGEST`, `FUNC_SFTP_B_OUT`） — 照会する向きのルールがあれば true
- C17: `hasAnyRuleIgnoresDirection`（`FUNC_SFTP_A_ROOT`, `FUNC_SFTP_B_OUT`） — どちらの向きにもなければ false
- C18: `hasAnyRuleIgnoresDirection`（`@temp`, `FUNC_SFTP_A_ROOT`） — `@temp` が絡めば false
- C19: `noTempRulesWithoutTempSpace`（`@temp` → `@temp`、`COPY`） — `@temp` を定義しない構成でも、`@temp` のルールはない
- C20: `noTempRulesWithoutTempSpace`（`@temp` → `FUNC_INGEST`、`COPY`） — 同上（`@temp` → 機能ID）

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [設定]：IN-1.4（`from(null)`）には列がありません。仕様 3.3 の「`config` が null なら `NullPointerException`」は確かめていません。
  - [照会する ID]：IN-3.5（送信元と送信先が同じ機能ID）には列がありません。仕様 3.3 の「自動で加えるルールはない」のうち、F → F の自動ルールがない（`allows(F, F, ...)` が false）ことは確かめていません。F → F の許可は `FileSpaceManager` の手順⑤で決まります。IN-3.3（`toId` が `@temp`）は `allows` の C10 だけで、`hasAnyRule` の 2 つ目の引数が `@temp` の組み合わせはありません（`hasAnyRule` は向きを問わないので、1 つ目と同じ結論になるはずです）。
  - [照会する向きのルール]：IN-4.2（ルールはあるが `action` を含まない）は C04 だけです。
  - [`action`]：IN-5.3（null）には列がありません。仕様 3.3 の「`action` が null なら `NullPointerException`」は確かめていません。
  - [例外]：OU-2.1 が空です。
- 1 つの `@Test` に入っている独立した assert を、列に分けました。5 メソッドで 20 列です。C01 と C03 は、ルールの中身（`COPY`・`MOVE` か `COPY` だけか）は違いますが、表の上では同じ組み合わせになります。
- アサーションの弱い列：とくにありません。どの列も、戻り値を true / false で確かめています。
- このクラスでは ◯ が付かない行：
  - IN-1.4（`from(null)`）
  - IN-3.5（送信元と送信先が同じ機能ID）
  - IN-5.3（`action` が null）
  - OU-2.1（`NullPointerException`）
- 仕様 10.3 の 12 は、このクラスですべて確かめています（`@temp` のルールがないこと、和集合にまとめること、`hasAnyRule` が向きを問わないこと）。不変であること・スレッド間で共有できること（仕様 3.3）は確かめていません。
