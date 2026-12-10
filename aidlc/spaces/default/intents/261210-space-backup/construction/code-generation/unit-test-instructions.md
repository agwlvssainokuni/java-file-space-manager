# テストの実行方法：領域の退避

## テストの枠組みと設定

- ライブラリ：JUnit 6（JUnit Jupiter）と AssertJ。設定は `build.gradle.kts` にあり、この作業では変えない。テストは `@TempDir` の一時ディレクトリだけを使う。
- 事例：Spring Boot Test（MockMvc）と JUnit 6。設定は `examples/spring-boot-sample/build.gradle.kts` にあり、この作業では変えない。
- 前提は JDK 25 だけ。依存は Gradle Wrapper が取ってくる。環境変数・設定ファイル・常駐のサービスは要らない。

## この作業のテストだけを走らせる

ワークスペースのルートから、書いたとおりに走らせる。

ライブラリ（この作業で足すテストクラス 3 つ）：

```bash
./gradlew test --tests 'cherry.filespace.BackupStructureTest' --tests 'cherry.filespace.BackupAccessTest' --tests 'cherry.filespace.BackupFailureTest'
```

事例（この作業で足すテストクラス 1 つ）：

```bash
examples/spring-boot-sample/gradlew -p examples/spring-boot-sample test --tests 'cherry.filespace.example.BackupApiIntegrationTest'
```

テストの基盤を確かめるとき（Step 1。既存のテストクラスを 1 つだけ指定して走ることを見る）：

```bash
./gradlew test --tests 'cherry.filespace.CopyMoveTest'
```

## テストの範囲（Minimal：要件ごとに 1 つ以上、部品ごとに正常系 1 つ以上）

| テストクラス | 確かめること | 主な要件 |
|---|---|---|
| `BackupStructureTest` | 同じ相対パスで移ること、入れ子と空のディレクトリ、ディレクトリが元に残ること、隠しファイル、シンボリックリンクそのものを移すこと、特殊ファイル（FIFO）と規則で表せない名前を移すこと、ルートの直下の `backup` と下の階層の `backup`、作業中の一時名（大文字小文字を区別しない）、空の領域、戻り値の `SpacePath`、退避先を既存の API で一覧・読み取り・削除できること、3 種類の領域（機能ID領域・共用領域・実行領域） | FR1・FR2.1〜FR2.5・FR3・FR6.4・FR7 |
| `BackupAccessTest` | 他の機能ID の機能ID領域と実行領域・許可されていない共用領域・同じ機能ID の別の実行の実行領域の拒否（許可ルールがあっても拒否）、設定にない領域、一時領域（払い出したものも）、閉じたインスタンス、null、拒否したときに何も作らず何も移さないこと、機能ID だけを束縛した処理ですべての実行領域を退避できること、拒否の文に実パスが出ないこと | FR4・NFR6 |
| `BackupFailureTest` | 差し替えた時計での名前（0 埋めの形）、同じ時刻の衝突（何も移さない）、`backup` がファイル・シンボリックリンクのとき（何も作らず何も移さない）、途中の失敗で止まり移した分が残ること・例外の文に退避先、別のファイルシステムの模擬（通常のファイルはコピーして元を消す、リンクは作り直す、特殊ファイルと規則で表せない名前は失敗）、退避先のディレクトリが属性を引き継がないこと | FR1.2・FR2.6・FR5・FR6.1〜FR6.3・FR2.2・NFR6 |
| `BackupApiIntegrationTest`（事例） | 3 つの API の成功（201・本文・構造を保って移ること）、使ってよくない共用領域と他の機能ID の実行領域の 403、設定にない共用領域と実行領域の 404 | FR8 |

おおよその件数：ライブラリ 35〜45 件、事例 6〜8 件。

## 環境によって飛ばすテスト

- シンボリックリンクを作るテストは、リンクを作れない環境（Windows の既定など）では `assumeTrue` で飛ばす（既存のテストと同じ）。
- FIFO を作るテストは、`mkfifo` が使えない環境では飛ばす（既存の `SpecialFileTest` と同じやり方）。
- 規則で表せない名前（`\` を含む名前など）のテストは、そのような名前のファイルを作れない環境（Windows）では飛ばす。
- 属性（POSIX の権限）を見るテストは、POSIX でない環境では飛ばす。

## 期待するカバレッジ

- プロジェクトに行カバレッジの下限はない（refactor の計画の範囲の下限は「既存のテストがすべて通る」）。閾値は設けず、変えない。
- 参考として、Build and Test で全体のテストの JaCoCo の報告（`build/reports/jacoco/test/html/index.html`）を見る。

## 模擬と差し替え

- 別のファイルシステムの模擬：既存の `SpaceTestSupport.CROSS_FS`（`AtomicMover` が `AtomicMoveNotSupportedException` を投げる）を、パッケージ内の `FileSpaces#openManager` の多重定義で渡す。
- 途中の失敗の模擬：特定の項目で `IOException` を投げる `AtomicMover` をテストの中で作って渡す。
- 時計：固定の `Clock`（`Clock.fixed`）を、パッケージ内の `openManager` の多重定義で渡す。タイムゾーンは時計に持たせ、サーバーの既定のタイムゾーンに頼らない。
- 機能ID・実行識別名の束縛：既存の `SpaceTestSupport.runAs` / `callAs` と、`ScopedValue.where` を使う。

## テストデータ

- 各テストが `@TempDir` の下に基底ディレクトリと領域を作り、テストの中でファイルを置く。テストどうしでデータを共有しない。
- 設定は既存の `TestConfigs`（機能ID領域）、`SharedSpaceTestConfigs`（共用領域）、`RunSpaceTestConfigs`（実行領域）を使う。
- 事例は、既存の結合テストと同じく、テストごとの一時ディレクトリを基底ディレクトリにする。
