# コードの要約：領域の退避

承認済みの計画（`code-generation-plan.md`）の Step 1〜Step 9 を済ませた。この作業は Units を分けていないので、全体を 1 回で作った。

## 作った・変えたファイル

### 本体

| ファイル | 変更 |
|---|---|
| `src/main/java/cherry/filespace/FileSpaceManager.java` | `SpacePath backup(Space space)` と Javadoc を足した |
| `src/main/java/cherry/filespace/DefaultFileSpaceManager.java` | 時計（`Clock`）を持たせ、`backup` を実装した（判定 → 準備 → 移す → 完了） |
| `src/main/java/cherry/filespace/FileSpaces.java` | パッケージ内に、時計を渡す `openManager(Clock)`・`openManager(AtomicMover, LinkCreator, Clock)` を足した。公開の `openManager()` は既定のタイムゾーンの時計を使う |

### テスト（ライブラリ）

| ファイル | 件数 | 主な内容 |
|---|---:|---|
| `src/test/java/cherry/filespace/BackupStructureTest.java` | 13 | 構造の保ち方、ディレクトリが残ること、隠しファイル、リンク・FIFO・規則で表せない名前、`backup` と一時名の除外、空の領域、3 種類の領域、退避先を既存の API で扱えること |
| `src/test/java/cherry/filespace/BackupAccessTest.java` | 10 | 自領域でない領域・設定にない領域・一時領域・閉じたインスタンス・null の拒否、拒否で何も変えないこと、機能ID だけの束縛、拒否の文に実パスが出ないこと |
| `src/test/java/cherry/filespace/BackupFailureTest.java` | 11 | 時計と名前の形、同じ時刻の衝突、`backup` がファイル・リンクのとき、途中の失敗、別のファイルシステムの模擬、属性を引き継がないこと |

### 事例

| ファイル | 変更 |
|---|---|
| `examples/spring-boot-sample/src/main/java/cherry/filespace/example/FileController.java` | `POST /{p}/backup`、`POST /{p}/shared/{sharedId}/backup`、`POST /{p}/runs/{functionId}/{runName}/backup` を足した。201 と `{"backup": "backup/<日時>"}` を返す |
| `examples/spring-boot-sample/src/main/resources/application.yml` | 接頭辞 `batch: func-batch` を足した |
| `examples/spring-boot-sample/src/test/java/cherry/filespace/example/BackupApiIntegrationTest.java` | 6 件。3 つの API の成功、403、404 |

### 文書

- `docs/specification.md`：公開 API、5.10（退避の判定と拒否の文）、7.12（退避先・移し方・除外・別のファイルシステム・失敗）、受け入れ基準、第 11 章（既知の限界）。
- `docs/design-notes.md`：退避の設計判断。
- `README.md`、`docs/guide/README.md`、`docs/guide/recipes/backup.md`（新規）、`docs/guide/troubleshooting.md`、`docs/guide/operations.md`、`examples/spring-boot-sample/README.md`。
- PCL：`docs/pcl/BackupStructureTest.md`、`BackupAccessTest.md`、`BackupFailureTest.md`、`docs/pcl/spring-boot-sample/BackupApiIntegrationTest.md`（いずれも新規）と、`docs/pcl/README.md` の目次。

## 実装の主な判断

- 退避は既存の `move` を使わず、`Files.walkFileTree`（リンクをたどらない）で歩き、項目ごとに `AtomicMover` で移す。付け替えられないときだけ、通常のファイルは既存の一時名経由のコピーをしてから元を消し、リンクは作り直し、特殊ファイルと規則で表せない名前は失敗にする。
- 判定は既存の `isOwn`・`rootOf` と拒否の文を使い、ファイルシステムに触れる前に済ませる。
- 既定の時計は `Clock.system(ZoneId.systemDefault())` と書いた。計画は `Clock.systemDefaultZone()` と書いていたが、Error Prone の JavaTimeDefaultTimeZone 検査が `-Werror` でビルドを止めるため、同じ動きの書き方にした（検査は緩めていない）。
- 大文字小文字を区別しないファイルシステムでは、ルートの直下の `Backup` なども `backup` に当たるので、名前の比較に加えて `Files.isSameFile` で実体を確かめて除外する。
- 「規則で表せない名前」は、項目自身の名前（1 要素）を `SpacePathSupport.validate` で判定する。使うのは別のファイルシステムで移すときだけ。
- 途中の失敗の文は、コピーのフォールバックの失敗も含めて「退避の途中で失敗しました。…退避先: <SpacePath>」に揃え、原因の `IOException` を付ける。

## テストの結果

| 対象 | 件数 | 失敗 | スキップ |
|---|---:|---:|---:|
| 変更前のライブラリ | 387 | 0 | 0 |
| 変更前の事例 | 49 | 0 | 0 |
| 新しいライブラリのテスト（3 クラス） | 34 | 0 | 0 |
| ライブラリ全体 | 421 | 0 | 0 |
| 新しい事例のテスト | 6 | 0 | 0 |
| 事例全体 | 55 | 0 | 0 |

- `./gradlew build`（ライセンスヘッダ・Error Prone・NullAway・`-Xlint:all -Werror`・Javadoc を含む）と事例の `build` は、どちらも成功した（macOS）。
- 既存のテストは変えていない。

## 書いたが、この段階で走らせていないテスト

- なし。この段階のテストはすべて macOS で走った。
- リンク・FIFO・規則で表せない名前・POSIX の権限を使うテストは、作れない環境（Windows など）では `assumeTrue` で飛ばす。Windows での振る舞いは、Build and Test で GitHub Actions の CI（3 つの OS）を走らせて確かめる。

## テストのない分岐（PCL に未作成と記録）

- 別のファイルシステムで、コピーは済んだが元を消せなかった場合
- `backup` を作ろうとしたときに、別の主体が先に作っていた場合
- 大文字の `Backup` の除外（大文字小文字を区別しないファイルシステム）
- 事例の 409・400 と、途中の失敗の状態コード

## 計画からずれた点

- 既定の時計の書き方（上の「実装の主な判断」）。
- 仕様書の置き場所：計画は「第 5 章に退避の節」としたが、第 5 章はアクセス制御、第 7 章が操作の意味なので、判定と拒否の文を 5.10、操作の意味を 7.12 に分けた。
- unit-test-instructions.md はライブラリに AssertJ があると書いたが、ライブラリの依存に AssertJ はない。既存のテストと同じく JUnit のアサーションで書いた（依存は足していない）。
- ライブラリの新しいテストは 34 件で、目安（35〜45 件）をわずかに下回る。テストの方針（Minimal：要件ごとに 1 件以上、部品ごとに正常系 1 件以上）は満たしている。
- 作業の途中で、計画のチェックボックスを 1 回だけシェル（`sed -i`）で書き換えた。変わったのはチェックボックスの 5 行だけで、内容は変えていない。
