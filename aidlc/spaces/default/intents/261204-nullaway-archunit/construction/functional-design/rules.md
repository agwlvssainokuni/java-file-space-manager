# ルール：JSpecify・NullAway の導入と、ファイル操作を基盤に限る ArchUnit ルール

## Sources

- `inception/requirements-analysis/requirements.md`（FR1〜FR5、NFR1〜NFR3）
- `construction/functional-design/functional-design-questions.md`（Q1、Q2、まとめの確認）
- `entities.md`（この段階）

```yaml
rules:
  # --- BR1 null 注釈（JSpecify） ---
  - id: BR1.1
    statement: 本体は JSpecify に api で依存する。そのために Gradle のプラグインを java から java-library に替える。
    category: constraint
    applies_to: SourceSet(main)
    trigger: ビルドの構成
    logic: IF 本体の依存を宣言する THEN JSpecify を api に置き、ほかのライブラリは実行時の依存に入れない
    violation: 本体の実行時の依存に JSpecify 以外があれば、NFR2 の確認（runtimeClasspath の一覧）で不合格
    source: FR1.1, NFR2
  - id: BR1.2
    statement: cherry.filespace と cherry.filespace.config の package-info.java に @NullMarked を付ける。
    category: constraint
    applies_to: NullnessScope
    trigger: 本体のコンパイル
    logic: IF 型に注釈がない THEN 非 null として扱う
    violation: NullAway がコンパイルエラーとして報告する
    source: FR1.2
  - id: BR1.3
    statement: null を取りうる戻り値・フィールド・引数に @Nullable を付ける。対象は FR1.3 の 4 箇所と、NullAway が指摘し実際に null を取りうる箇所。
    category: constraint
    applies_to: NullableSite
    trigger: 本体のコンパイル
    logic: IF 値が実際に null を取りうる THEN @Nullable を付ける。IF null を取りえないのに NullAway が指摘する THEN コードで非 null を示すか、BR2.3 のとおり理由付きで抑止する
    violation: NullAway がコンパイルエラーとして報告する
    source: FR1.3
  - id: BR1.4
    statement: 引数の null を実行時に拒否する既存の検査は残し、例外の種類と動作を変えない。
    category: validation
    applies_to: 公開 API の引数
    trigger: 公開 API の呼び出し
    logic: IF 利用者が null を渡す THEN 今と同じ例外（NullPointerException、IllegalArgumentException、InvalidSpacePathException など）で拒否する
    violation: 既存のテスト（null を渡して拒否を確かめるもの）が失敗する
    source: FR1.4

  # --- BR2 NullAway ---
  - id: BR2.1
    statement: NullAway は本体（main）のコンパイルだけで有効にし、test と testFixtures のコンパイルでは無効にする。
    category: policy
    applies_to: SourceSet
    trigger: 各ソースセットのコンパイル
    logic: IF ソースセットが main THEN NullAway を有効にする。ELSE NullAway だけを無効にし、Error Prone のほかのチェックは残す
    violation: テストで null を渡す箇所がコンパイルエラーになる（無効にし忘れ）、または本体が検査されない（有効にし忘れ。BR2.4 の確認で検出）
    source: FR2.1
  - id: BR2.2
    statement: NullAway の対象範囲は @NullMarked で決め、JSpecify モードを使い、重大度は ERROR とする。
    category: policy
    applies_to: NullAwaySettings
    trigger: 本体のコンパイル
    logic: IF クラスが @NullMarked の範囲にある THEN NullAway が検査し、指摘をエラーとして報告する
    violation: 指摘が警告になると、-Werror で失敗はするが重大度の要件を満たさない。設定の値で防ぐ
    source: FR2.2
  - id: BR2.3
    statement: 本体は NullAway の指摘 0 件でコンパイルできる。抑止は、null にならないことをコードで説明できる箇所に限り、理由をコメントに書く。
    category: constraint
    applies_to: SourceSet(main)
    trigger: ./gradlew compileJava
    logic: IF 指摘が出る THEN @Nullable を付けるか、コードを直すか、理由のコメント付きで抑止する
    violation: compileJava が失敗する
    source: FR2.3
  - id: BR2.4
    statement: NullAway が効いていることを、JUnit のテストで毎回確かめる。違反用ソースは NullAway のエラーでコンパイルに失敗し、比較用ソースはエラーなくコンパイルできることを確かめる。
    category: validation
    applies_to: NullAwayProbe
    trigger: ./gradlew test（check に含まれる）
    logic: IF 違反用ソースのコンパイルで NullAway のエラーが報告されない THEN テストを失敗させる。IF 比較用ソースがコンパイルできない THEN 仕組みが壊れているとしてテストを失敗させる（飛ばさない）
    violation: テストが失敗し、check が止まる
    source: FR2.4
  - id: BR2.5
    statement: NullAway の設定値は build.gradle.kts の 1 か所で定義し、本体のコンパイルと BR2.4 のテストの両方に同じ値を渡す。
    category: constraint
    applies_to: NullAwaySettings
    trigger: ビルドの構成
    logic: NullAway の設定は Error Prone の引数の列として 1 か所で定義し、本体のコンパイルにはそのまま、テストにはシステムプロパティ filespace.nullaway.args で渡す。IF NullAway の設定を変える THEN その 1 か所だけを変え、本体とテストに同時に反映される
    violation: 本体とテストで設定がずれ、本体で NullAway が無効でもテストだけが成功する（R-09）
    source: FR2.4

  # --- BR3 Error Prone ---
  - id: BR3.1
    statement: Error Prone の標準チェックは main・testFixtures・test のすべてのコンパイルで有効にし、-Xlint:all -Werror は残す。
    category: policy
    applies_to: SourceSet
    trigger: 各ソースセットのコンパイル
    logic: IF Error Prone が指摘する THEN 警告も含めてビルドの失敗になる。この作業で直すか、BR3.2 のとおり無効にする
    violation: ビルドが失敗する
    source: FR3.1, NFR1
  - id: BR3.2
    statement: 直すのが妥当でない指摘は、チェックを個別に無効にし、名前と理由を build.gradle.kts のコメントと docs/design-notes.md に記録する。
    category: policy
    applies_to: DisabledCheck
    trigger: 既存コードで Error Prone の指摘が出たとき
    logic: IF チェックを無効にする THEN 2 箇所に名前と理由を記録する。まとめて無効にすること（全体を警告扱いにする等）はしない
    violation: Build and Test の確認で、記録のない無効化を不合格とする
    source: FR3.2
  - id: BR3.3
    statement: Error Prone と NullAway が Java 25 のツールチェーンで動かない場合は、実装を止めて本人に相談する。Java のバージョンを下げる、NullAway を外す、などの回避策を勝手に採らない。
    category: policy
    applies_to: ビルドの構成
    trigger: Code Generation で最初にビルドの構成を変えたとき
    logic: IF JDK の内部 API へのアクセスが拒まれる THEN --add-exports / --add-opens を渡す（通常の設定作業で、停止の対象ではない）。IF その設定をしても Java 25 で Error Prone か NullAway が起動しない THEN 実装を止め、事象と選択肢を示して本人に判断を仰ぐ
    violation: 本人の承認のない回避策は不合格
    source: NFR3

  # --- BR4 ArchUnit ルール ---
  - id: BR4.1
    statement: ルールは java-test-fixtures プラグインの testFixtures ソースセットに置く。ArchUnit（archunit-junit5）は testFixtures の api 依存とし、本体は ArchUnit に依存しない。
    category: constraint
    applies_to: FileAccessRule, SourceSet(testFixtures)
    trigger: ビルドの構成
    logic: IF ArchUnit を依存に加える THEN testFixturesApi にだけ加える
    violation: NFR2 の確認で、本体の実行時の依存に ArchUnit が出る
    source: FR4.1, NFR2
  - id: BR4.2
    statement: ルールの検査対象は、cherry.filespace と cherry.filespace.config（完全一致。サブパッケージは含まない）以外のパッケージにあるクラスである。
    category: authorization
    applies_to: FileAccessRule, AllowedPackage
    trigger: ルールの評価
    logic: IF クラスのパッケージが 2 つのどちらかと完全に一致する THEN 検査しない。ELSE 検査する（cherry.filespace.archunit や利用側のパッケージは検査する）
    violation: 対象のクラスが ForbiddenApi に依存すると違反を報告する
    source: FR4.2
  - id: BR4.3
    statement: 検査対象のクラスは、ForbiddenApi の型に依存してはならず、ForbiddenApi のメソッドを呼んではならない。型への依存には、メソッドの呼び出し、インスタンスの生成、フィールドの参照、引数・戻り値・フィールドの型、継承、を含む。
    category: constraint
    applies_to: FileAccessRule, ForbiddenApi
    trigger: ルールの評価
    logic: IF 対象クラスが type の ForbiddenApi に依存する、または method の ForbiddenApi を呼ぶ THEN 違反を 1 件報告する
    violation: ArchUnit が AssertionError を投げ、テストが失敗する
    source: FR4.2
    note: ローカル変数の宣言の型だけの依存は、コンパイル後のクラスファイルに残らないため検出できない。ただし、その変数の値は禁止 API の呼び出しなどから得るので、そちらで検出される。functional-spec.md の「検出の限界」に書く。
  - id: BR4.4
    statement: Path 型を引数・フィールド・戻り値に持つこと、および Path.of、Path#resolve などファイルシステムに触れない Path の操作は許可する。
    category: authorization
    applies_to: FileAccessRule
    trigger: ルールの評価
    logic: IF 対象クラスの依存が Path 型と、Path#toFile・Path#toRealPath 以外の Path のメソッドだけである THEN 違反としない
    violation: 違反を報告してしまうと、検出の確認テストの「違反しないサンプル」が失敗する
    source: FR4.2
  - id: BR4.5
    statement: ルールは FileSpaceArchRules.NO_DIRECT_FILE_ACCESS の 1 つの定数で公開する。説明文を付け、違反メッセージには説明文・違反したクラス名・使った API 名が含まれる。
    category: constraint
    applies_to: FileAccessRule
    trigger: ルールの評価で違反があったとき
    logic: IF 違反がある THEN メッセージに、説明文、違反したクラスの完全修飾名、依存した API の完全修飾名を含める
    violation: 違反メッセージの内容を確かめるテストが失敗する
    source: FR4.3, FR4.5
  - id: BR4.6
    statement: 検査対象が 0 件でもルールは失敗しない（ArchUnit の「空の should」を許可する）。
    category: policy
    applies_to: FileAccessRule
    trigger: ルールの評価
    logic: IF 取り込んだクラスがすべて許可するパッケージにある THEN 違反 0 件として合格する
    violation: 回帰の見張りのテストが、検査対象 0 件を理由に失敗する
    source: FR4.4
  - id: BR4.7
    statement: このリポジトリにルールを当てるテストを 2 種類置く。本体のクラスだけを取り込む回帰の見張り（現時点で検査対象 0 件であることをコメントに書く）と、違反用サンプルを取り込む検出の確認。
    category: validation
    applies_to: ViolationSample
    trigger: ./gradlew test
    logic: 取り込みはパッケージ名ではなく、main の出力ディレクトリ、またはサンプルのクラスの指定で絞る（test のクラスを含めない）。IF main の出力ディレクトリのクラスを取り込む THEN 1 件以上取り込めて、違反 0 件で合格する。IF 分類ごとの違反用サンプルを取り込む THEN 違反を報告する。IF 違反しないサンプルを取り込む THEN 違反を報告しない
    violation: テストが失敗する
    source: FR4.4
  - id: BR4.8
    statement: testFixtures のルールのクラスは、ファイル API を使わない。
    category: constraint
    applies_to: FileAccessRule
    trigger: ルールのクラスの実装
    logic: IF ルールのクラスを書く THEN ForbiddenApi に依存しない。確かめるときは testFixtures の出力ディレクトリのクラスだけを取り込み（test のクラスと samples を含めない）、1 件以上取り込めて違反 0 件であることを確かめる
    violation: ルールのクラスを取り込んだ検査で違反が出る
    source: FR4.2

  # --- BR5 文書 ---
  - id: BR5.1
    statement: README に、null 注釈の方針と、利用側でのルールの使い方を書く。使い方には、includeBuild またはプロジェクト依存で testFixtures を取り込む例、ImportOption.DoNotIncludeTests で利用側のテストのクラスを除外して取り込むテストの例、公開は別の作業であること、を含める。
    category: policy
    applies_to: README.md
    trigger: Code Generation
    logic: IF 利用者が README の例をそのまま使う THEN 利用側のテストのクラスは検査されない（R-08）
    violation: Build and Test の文書の確認で不合格
    source: FR5.1
  - id: BR5.2
    statement: design-notes に、本体の依存の方針の変更、無効にした Error Prone のチェック、ルールの考え方と禁止範囲の理由、網羅を目指さないことと対象外の経路の例、検出の限界（ローカル変数の型）を書く。
    category: policy
    applies_to: docs/design-notes.md
    trigger: Code Generation
    logic: IF 設計の判断をした THEN design-notes に理由とともに残す
    violation: Build and Test の文書の確認で不合格
    source: FR5.2
```

## ルールの一覧

| ID | 分類 | 内容 | 出典 |
|---|---|---|---|
| BR1.1 | constraint | JSpecify を `api` で依存。`java-library` に替える | FR1.1、NFR2 |
| BR1.2 | constraint | 2 パッケージに `@NullMarked` | FR1.2 |
| BR1.3 | constraint | null を取りうる箇所に `@Nullable` | FR1.3 |
| BR1.4 | validation | 実行時の null 検査を残し、例外は変えない | FR1.4 |
| BR2.1 | policy | NullAway は main だけ | FR2.1 |
| BR2.2 | policy | `@NullMarked` で範囲を決め、JSpecify モード、ERROR | FR2.2 |
| BR2.3 | constraint | 本体の指摘 0 件。抑止は理由付き | FR2.3 |
| BR2.4 | validation | 効き目を JUnit のテストで毎回確かめる | FR2.4 |
| BR2.5 | constraint | NullAway の設定を 1 か所で定義し共有 | FR2.4 |
| BR3.1 | policy | Error Prone の標準チェックを全ソースセットで。`-Werror` は残す | FR3.1、NFR1 |
| BR3.2 | policy | 無効にしたチェックは 2 箇所に記録 | FR3.2 |
| BR3.3 | policy | Java 25 で動かなければ止めて相談 | NFR3 |
| BR4.1 | constraint | ルールは testFixtures。ArchUnit は `testFixturesApi` | FR4.1、NFR2 |
| BR4.2 | authorization | 許可するのは 2 パッケージの完全一致 | FR4.2 |
| BR4.3 | constraint | 禁止する型への依存と、禁止するメソッドの呼び出し | FR4.2 |
| BR4.4 | authorization | `Path` 型と、ファイルシステムに触れない操作は許可 | FR4.2 |
| BR4.5 | constraint | 定数 1 つ。違反メッセージに説明文・クラス名・API 名 | FR4.3、FR4.5 |
| BR4.6 | policy | 検査対象 0 件でも合格 | FR4.4 |
| BR4.7 | validation | 回帰の見張りと、検出の確認 | FR4.4 |
| BR4.8 | constraint | ルールのクラス自身はファイル API を使わない | FR4.2 |
| BR5.1 | policy | README：使い方と、利用側のテストの除外 | FR5.1 |
| BR5.2 | policy | design-notes：方針、理由、対象外、検出の限界 | FR5.2 |
