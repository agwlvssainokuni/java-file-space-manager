# マトリクス型 PCL：`FileSpacesInitTest`（領域ルートの初期化）

対象：`src/test/java/cherry/filespace/FileSpacesInitTest.java`
仕様：`docs/specification.md` 2.1、3.4（`initialize`）、4.3、10.4 の 10〜13

共用領域のルートの初期化は `SharedSpaceInitTest.md` で扱います。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。テストは `@TempDir` の下に基底ディレクトリ `app`・`sftp-partner-a`・`sftp-partner-b` を作り（列によっては作らない・ファイルにする）、`TestConfigs.specConfig` の標準の構成で初期化します。

- 領域定義：`@temp`（`app` / `temp`）、`FUNC_INGEST`（`app` / `functions/FUNC_INGEST`）、`FUNC_SFTP_A_ROOT`（`sftp-partner-a` / 空文字）、`FUNC_SFTP_B_OUT`（`sftp-partner-b` / `outbox`）

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[設定]** |   |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ 標準の構成 | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |
| IN | IN-1.2 | └ null |   |   |   |   |   |   |   |   |   |
| IN | IN-2 | **[基底ディレクトリの状態]** |   |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ ディレクトリとして存在する | ◯ | ◯ | ◯ | ◯ | ◯ |   |   | ◯ | ◯ |
| IN | IN-2.2 | └ 存在しない |   |   |   |   |   | ◯ |   |   |   |
| IN | IN-2.3 | └ ファイルである |   |   |   |   |   |   | ◯ |   |   |
| IN | IN-2.4 | └ リンクで、ディレクトリを指す |   |   |   |   |   |   |   |   |   |
| IN | IN-3 | **[領域ルートの状態（初期化の前）]** |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ 存在しない | ◯ | ◯ | ◯ |   |   |   |   |   |   |
| IN | IN-3.2 | └ 既にあり、中にファイルがある |   |   |   | ◯ | ◯ |   |   |   |   |
| IN | IN-3.3 | └ 作れない |   |   |   |   |   |   |   |   |   |
| IN | IN-4 | **[サブパスの実パス]** |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1 | └ 途中がリンクで、基底ディレクトリの外を指す |   |   |   |   |   |   |   | ◯ |   |
| IN | IN-5 | **[領域ルートどうしの実パス]** |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1 | └ 重なる基底ディレクトリ（同じパス）に置いた領域どうしが重なる |   |   |   |   |   |   |   |   | ◯ |
| IN | IN-5.2 | └ リンクで、別の領域のルートの中を指す |   |   |   |   |   |   |   |   |   |
| IN | IN-6 | **[確かめる領域ルート]** |   |   |   |   |   |   |   |   |   |
| IN | IN-6.1 | └ 一時領域の置き場（`app/temp`） | ◯ |   |   |   |   |   |   |   |   |
| IN | IN-6.2 | └ 機能ID領域（`app` の下の 2 段のサブパス） |   | ◯ |   |   | ◯ |   |   |   |   |
| IN | IN-6.3 | └ 機能ID領域（別の基底ディレクトリ `sftp-partner-b` の `outbox`） |   |   | ◯ |   |   |   |   |   |   |
| IN | IN-6.4 | └ 機能ID領域（サブパスが空文字） |   |   |   |   |   |   |   |   |   |
| OU | OU-1 | **[成功]** |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ 例外にならず、初期化が終わる |   |   |   | ◯ |   |   |   |   |   |
| OU | OU-1.2 | └ 領域ルートのディレクトリができる | ◯ | ◯ | ◯ |   |   |   |   |   |   |
| OU | OU-1.3 | └ 既にある領域ルートの中のファイルが残る |   |   |   |   | ◯ |   |   |   |   |
| OU | OU-2 | **[拒否]** |   |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ `IllegalArgumentException` になる |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ |
| OU | OU-2.2 | └ `NullPointerException` になる |   |   |   |   |   |   |   |   |   |
| OU | OU-2.3 | └ `SpaceIoException` になる |   |   |   |   |   |   |   |   |   |
| OU | OU-2.4 | └ 失敗までに作ったディレクトリが残る |   |   |   |   |   |   |   |   |   |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `createsSpaceRoots`（`app/temp`） — 一時領域の置き場を作る
- C02: `createsSpaceRoots`（`app/functions/FUNC_INGEST`） — 途中も含めて機能ID領域のルートを作る
- C03: `createsSpaceRoots`（`sftp-partner-b/outbox`） — 別の基底ディレクトリにも作る
- C04: `reusesExistingRoots`（2 回目の初期化） — 既にあるルートでも例外にならない。一連の流れとして 1 列（1 回目の初期化 → ルートにファイルを書く → 2 回目の初期化が例外にならない）
- C05: `reusesExistingRoots`（`keep.txt`） — 既にあるルートの中のファイルが残る。一連の流れとして 1 列（1 回目の初期化 → ルートにファイルを書く → 2 回目の初期化 → ファイルが残る）
- C06: `rejectsMissingBaseDirectory` — `sftp-partner-b` がなければ拒否する
- C07: `rejectsBaseDirectoryThatIsAFile` — `sftp-partner-b` がファイルなら拒否する
- C08: `rejectsSubPathEscapingThroughSymlink` — `app/functions` が外を指すリンクなら拒否する
- C09: `rejectsOverlappingBaseDirectories` — 同じパスの基底ディレクトリ `app`・`inner` に置いた一時領域とルートの領域が重なるので拒否する

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [設定]：IN-1.2（`initialize(null)` が `NullPointerException`、仕様 3.4）が空です。
  - [基底ディレクトリの状態]：IN-2.4（リンクをたどってディレクトリと認める）が空です。
  - [領域ルートの状態]：IN-3.3（ルートを作れない、`SpaceIoException`）が空です。
  - [領域ルートどうしの実パス]：IN-5.2（リンクで別の領域のルートの中を指す）が空です。
  - [確かめる領域ルート]：IN-6.4（サブパスが空文字の `FUNC_SFTP_A_ROOT`）は、初期化はしていますが、ルートを確かめるアサーションがありません。
  - [拒否]：OU-2.2・OU-2.3・OU-2.4 が空です。拒否はすべて `IllegalArgumentException` の型だけで、文（どの基底ディレクトリ・領域か）は確かめていません。
- 1 つの `@Test` に入っている独立した検証は、列に分けています。6 メソッドで 9 列です。1 列にまとめた判断は対応表に書いています。`createsSpaceRoots` は領域ごとに 3 列（C01〜C03）、`reusesExistingRoots` は「例外にならない」と「ファイルが残る」の 2 列（C04・C05）です。
- C04 は `assertDoesNotThrow` だけで、2 回目の初期化の後にルートがディレクトリのままであることは確かめていません。
- C06〜C09 は、仕様 4.3 のどの手順で拒否されたかを文で区別していません。C09 は「重なる 2 つの基底ディレクトリ」（10.4 の 13）のうち、同じパスの場合だけです。一方が他方の配下にある場合は確かめていません。
- C08 は `Files.createSymbolicLink` を使いますが、`SharedSpaceInitTest` と違い、リンクを作れない環境で飛ばす仕組みがありません。リンクを作れない環境では、`createSymbolicLink` の例外（`IOException` や `UnsupportedOperationException`）がそのままテストの外へ出るので、この列は飛ばされずに失敗（エラー）になります。
- このクラスでは ◯ が付かない行：
  - IN-1.2（設定が null）・OU-2.2（`NullPointerException`、仕様 3.4）：【未作成】どのテストクラスにも列がありません。
  - IN-2.4（基底ディレクトリがリンクで、ディレクトリを指す、仕様 4.3 の 1）：【未作成】どのテストクラスにも列がありません。
  - IN-3.3（領域ルートを作れない）・OU-2.3（`SpaceIoException`、仕様 3.4・4.3）：【未作成】どのテストクラスにも列がありません。事例の `StartupValidationTest.failsWhenBaseDirectoryCannotBeCreated` は、事例が自分で基底ディレクトリを作れない場合で、`initialize` の領域ルートの作成ではありません。
  - OU-2.4（失敗までに作ったディレクトリが残る、仕様 4.3）：【未作成】どのテストクラスにも列がありません。
  - IN-5.2（リンクで、別の領域のルートの中を指す、仕様 10.4 の 13）：【未作成】どのテストクラスにも列がありません。`SharedSpaceInitTest.rejectsSharedRootOverlappingAnotherRootThroughSymlink` は、共用領域のルートが別の領域のルートそのものを指す場合で、「中」を指す場合ではありません。
  - IN-6.4（サブパスが空文字の機能ID領域 `FUNC_SFTP_A_ROOT` のルート）：【未作成】初期化の結果として確かめる列は、どのテストクラスにもありません。この領域は `CopyMoveTest` などで送信先として使っていますが、ルートは基底ディレクトリそのものなので、初期化の前からあります。
