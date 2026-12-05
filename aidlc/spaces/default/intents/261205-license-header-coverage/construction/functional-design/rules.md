# ルール：ライセンスヘッダの追加と確認、カバレッジの計測

## Sources

- `inception/requirements-analysis/requirements.md`（FR1〜FR4、NFR1〜NFR4）
- `construction/functional-design/functional-design-questions.md`（Q1 とまとめの確認）
- `entities.md`（この段階）

```yaml
rules:
  # --- BR1 ヘッダの中身と付け方 ---
  - id: BR1.1
    statement: ヘッダの文面は build.gradle.kts の 1 か所（定数）で定義し、すべての対象で同じものを使う。著作権表示は Copyright $YEAR agwlvssainokuni、許諾文は LICENSE の付録と同じとする。Kotlin の文字列では $ がテンプレートとして読まれるので、定数の中では \$YEAR とエスケープして書く。
    category: constraint
    applies_to: LicenseHeader
    trigger: ビルドの構成
    logic: IF ヘッダの文面を変える THEN その定数だけを変え、すべての対象に反映される
    violation: 対象ごとに文面が食い違い、spotlessCheck の結果が対象によって変わる
    source: FR1.1
  - id: BR1.2
    statement: 年は $YEAR で表す。ヘッダのないファイルに付けるときは、その年を入れる。確認では、4 桁の西暦ならどの年でも受け入れ、年以外は完全に一致することを求める。既存の年を最新の年に書き換える設定（updateYearWithLatest）は使わない。
    category: validation
    applies_to: LicenseHeader
    trigger: spotlessApply、spotlessCheck
    logic: IF ヘッダの年が 4 桁の西暦で、年以外が定義と一致する THEN 合格。IF 年以外の文面が違う THEN 不合格
    violation: 年をまたいだファイルの混在でビルドが落ちる、または誤った文面を見逃す
    source: FR1.2, FR2.2
  - id: BR1.3
    statement: 区切り（delimiter）は、ヘッダの後ろに残す最初の行を表す正規表現である。区切りより前の行はヘッダとして置き換わるため、本文の最初の行が必ず区切りに当たるように設定する。
    category: constraint
    applies_to: HeaderTarget
    trigger: spotlessApply、spotlessCheck
    logic: >-
      java と javaProbe では、行の先頭が「package 」「import 」「/**」「@」のどれかで始まる最初の行を区切りとする。
      Spotless は区切りの正規表現の先頭に行頭の記号を 1 つ足すだけなので、4 つの選択肢は 1 つのかっこでまとめて書く（かっこがないと、行頭の指定が最初の選択肢にしか効かない）。
      package-info.java では先頭の /** の Javadoc が区切りになり、Javadoc と @NullMarked が残る。ヘッダ自身は「/*」で始め「/**」にしないので、ヘッダが区切りに当たることはない。
      kotlinGradle では、行の先頭が「/*」「 *」「 */」のどれでもない、空でない最初の行を区切りとする（今は import と rootProject で始まる）
    violation: package-info.java の Javadoc と @NullMarked が消え、本体の NullAway の検査が効かなくなる
    source: FR1.5
  - id: BR1.4
    statement: ヘッダと本文の間には、空行を 1 行置く。Spotless は空行を足さず「ヘッダ文字列 + 区切りの行から後ろ」を組み立てるので、空行はヘッダの定数の一部として、定数の末尾（「 */」の行のあと）に含める。それ以外の中身は変えない。
    category: constraint
    applies_to: HeaderTarget, LicenseHeader
    trigger: spotlessApply、spotlessCheck
    logic: IF spotlessApply でヘッダを付ける THEN 差分はヘッダと空行 1 行の追加だけになる。IF すでに空行 1 行付きのヘッダがある THEN spotlessCheck は合格する
    violation: git diff にヘッダ以外の変更が出る
    source: FR1.5
  - id: BR1.5
    statement: 対象は 3 つの format に分ける。java は Gradle のすべての Java のソースセット（今後加わるものを含む）、javaProbe は src/test/resources/nullaway-probe/**/*.java、kotlinGradle はルートの *.gradle.kts。ExcludedFile は対象に入れない。
    category: constraint
    applies_to: HeaderTarget, ExcludedFile
    trigger: spotlessApply、spotlessCheck
    logic: IF ファイルがどれかの format の対象に当たる THEN ヘッダを確かめる。ELSE 触れない
    violation: 対象の付け忘れを見逃す、または Gradle 自身のファイルを書き換える
    source: FR1.3, FR1.4

  # --- BR2 確認の仕組み ---
  - id: BR2.1
    statement: Spotless の Gradle プラグインを使い、licenseHeader の手順だけを設定する。整形の手順は加えない。
    category: policy
    applies_to: HeaderTarget
    trigger: ビルドの構成
    logic: IF Spotless の format を設定する THEN licenseHeader だけを置く
    violation: ヘッダ以外の中身が書き換わる
    source: FR2.1
  - id: BR2.2
    statement: spotlessCheck は check に含める（Spotless の既定）。ヘッダがない、または文面が違う対象があれば、ファイル名を示してビルドを失敗させる。
    category: validation
    applies_to: HeaderTarget
    trigger: ./gradlew check、./gradlew build
    logic: IF 対象のどれかが BR1.2 を満たさない THEN spotlessCheck が失敗し、そのファイル名を出す
    violation: ヘッダの付け忘れがビルドを通る
    source: FR2.2
  - id: BR2.3
    statement: spotlessApply でヘッダを付ける。今回のヘッダの追加も spotlessApply で行う。
    category: policy
    applies_to: HeaderTarget
    trigger: ./gradlew spotlessApply
    logic: IF spotlessApply を実行する THEN ヘッダのない対象にヘッダを付け、その後 spotlessCheck が合格する
    violation: 手で付けたヘッダの文面が食い違う
    source: FR2.3
  - id: BR2.4
    statement: 確認の効き目を手で確かめ、結果を記録する。ヘッダを消すと失敗する、年を 2027 に替えても合格する、著作者名を替えると失敗する、の 3 点。
    category: validation
    applies_to: HeaderTarget
    trigger: Code Generation
    logic: IF 3 点のどれかが期待どおりでない THEN 設定を直す。結果は code-summary.md と docs/design-notes.md に書く
    violation: 確認が効いていないことに気づかない
    source: FR2.2

  # --- BR3 カバレッジ ---
  - id: BR3.1
    statement: Gradle の jacoco プラグインを使い、JaCoCo の版を固定する。test タスクのエージェントは、計測の仕掛けを cherry.filespace.*（サブパッケージを含む）に限る。
    category: constraint
    applies_to: CoverageAgent
    trigger: ./gradlew test
    logic: IF クラスが cherry.filespace のパッケージにある THEN 仕掛けを入れる。ELSE 入れない（javac、Error Prone、NullAway、JUnit など）
    violation: NullAwayProbeTest の中で動く javac などに仕掛けが入り、テストが遅くなる
    source: FR3.1, NFR4
  - id: BR3.2
    statement: 報告は main のクラスだけを対象にし、HTML と XML を作る。CSV は作らない。
    category: constraint
    applies_to: CoverageReport
    trigger: jacocoTestReport
    logic: IF 報告を作る THEN main のクラス（cherry.filespace、cherry.filespace.config）だけを載せ、htmlPath と xmlPath に出す
    violation: testFixtures やテストのクラスが報告に混ざる
    source: FR3.2
  - id: BR3.3
    statement: test タスクは jacocoTestReport で終える（finalizedBy）。報告は test のあとに必ず作る。
    category: policy
    applies_to: CoverageReport
    trigger: ./gradlew test
    logic: IF test を実行する THEN そのあとに jacocoTestReport が動く
    violation: 報告が古いまま残る
    source: FR3.3
  - id: BR3.4
    statement: カバレッジの下限は設けない。jacocoTestCoverageVerification は設定せず、check にも入れない。
    category: policy
    applies_to: CoverageReport
    trigger: ./gradlew check
    logic: IF カバレッジがどの値でも THEN ビルドの合否には影響しない
    violation: 下限を設けると、環境によって飛ばされるテストのためにビルドが不安定になる
    source: FR3.4
  - id: BR3.5
    statement: 既存の test タスクの設定（useJUnitPlatform、システムプロパティ、jvmArgumentProviders、jvmArgs）はそのまま残し、JaCoCo のエージェントの引数と共存させる。
    category: constraint
    applies_to: CoverageAgent
    trigger: ./gradlew test
    logic: IF JaCoCo を有効にする THEN 既存の設定を消さずに加える。NullAwayProbeTest と FileSpaceArchRulesTest の結果は変わらない
    violation: NullAwayProbeTest がシステムプロパティや JVM 引数を失って失敗する
    source: FR3.5

  # --- BR4 文書と確認 ---
  - id: BR4.1
    statement: README のビルドの節に、ヘッダの確認と付け方、カバレッジの報告の作られ方と場所を書く。
    category: policy
    applies_to: README.md
    trigger: Code Generation
    logic: IF 利用者がビルドの節を読む THEN spotlessApply と報告の場所が分かる
    violation: Build and Test の文書の確認で不合格
    source: FR4.1
  - id: BR4.2
    statement: design-notes に、ヘッダの文面と対象と区切りの理由、Spotless を選んだ理由、静的解析ツールを加えなかった理由、カバレッジの方針と理由、今回測った値（行・分岐）、BR2.4 の確認の結果を書く。
    category: policy
    applies_to: docs/design-notes.md
    trigger: Code Generation
    logic: IF 判断をした THEN 理由とともに design-notes に残す
    violation: Build and Test の文書の確認で不合格
    source: FR4.2
  - id: BR4.3
    statement: ビルドの所要時間を、Spotless と JaCoCo を加える前と後で 1 回ずつ測って記録する。後が前の 2 倍を超えたら本人に報告する（失敗の基準ではない）。
    category: validation
    applies_to: ビルドの構成
    trigger: Code Generation
    logic: IF 後 > 前 × 2 THEN 本人に報告し、絞り込みを検討する
    violation: ビルドが遅くなったことに気づかない
    source: NFR4
  - id: BR4.4
    statement: 最後に全体を確かめる。./gradlew clean build が警告なしで成功し、テストがすべて合格すること。本体の runtimeClasspath が JSpecify だけであること。Spotless と JaCoCo の版が固定されていること。
    category: validation
    applies_to: ビルドの構成
    trigger: Code Generation の最後、Build and Test
    logic: IF どれかを満たさない THEN 直す。版の問題で直せない場合は、本人に相談する
    violation: ビルドの劣化や、本体の依存の混入に気づかない
    source: NFR1, NFR2, NFR3
```

## ルールの一覧

| ID | 分類 | 内容 | 出典 |
|---|---|---|---|
| BR1.1 | constraint | ヘッダの文面を 1 か所で定義 | FR1.1 |
| BR1.2 | validation | 年は `$YEAR`。どの 4 桁の年も受け入れ、年以外は完全一致 | FR1.2、FR2.2 |
| BR1.3 | constraint | 区切りの設定（`package-info.java` を守る） | FR1.5 |
| BR1.4 | constraint | ヘッダと本文の間は空行 1 行（定数に含める）、ほかは変えない | FR1.5 |
| BR1.5 | constraint | 対象は java・javaProbe・kotlinGradle の 3 つ | FR1.3、FR1.4 |
| BR2.1 | policy | Spotless は licenseHeader だけ | FR2.1 |
| BR2.2 | validation | `spotlessCheck` を `check` に含める | FR2.2 |
| BR2.3 | policy | `spotlessApply` で付ける | FR2.3 |
| BR2.4 | validation | 確認の効き目を手で 3 点確かめる | FR2.2 |
| BR3.1 | constraint | JaCoCo の版を固定し、計測を `cherry.filespace.*` に限る | FR3.1、NFR4 |
| BR3.2 | constraint | 報告は main だけ、HTML と XML | FR3.2 |
| BR3.3 | policy | `test` のあとに報告を作る | FR3.3 |
| BR3.4 | policy | 下限なし | FR3.4 |
| BR3.5 | constraint | 既存の `test` の設定と共存 | FR3.5 |
| BR4.1 | policy | README | FR4.1 |
| BR4.2 | policy | design-notes | FR4.2 |
| BR4.3 | validation | 所要時間の記録 | NFR4 |
| BR4.4 | validation | 全体のビルド、依存、版の確認 | NFR1、NFR2、NFR3 |
