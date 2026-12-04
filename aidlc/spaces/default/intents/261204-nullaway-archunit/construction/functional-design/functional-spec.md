# 機能仕様：JSpecify・NullAway の導入と、ファイル操作を基盤に限る ArchUnit ルール

この作業は refactor です。基盤の外から見た振る舞いは変えません（要件 §4）。この仕様では、ビルドとテストの流れ、配るルールの使い方、確認の仕組みを決めます。データ（エンティティ）は `entities.md`、判断のルールは `rules.md` が正本です。ここでの図とルールの一覧は、それらから作った写しです。

ユーザーストーリーの段階は、refactor の計画では行いません。そのため、この段階は要件定義の FR を直接満たします。

## Sources

- `inception/requirements-analysis/requirements.md`（FR1〜FR5、NFR1〜NFR3）
- `construction/functional-design/functional-design-questions.md`（Q1、Q2、まとめの確認）
- `entities.md`、`rules.md`（この段階）
- コード知識ベース：`aidlc/spaces/default/codekb/java-file-space-manager/code-structure.md`、`code-quality-assessment.md`（「このワークフローに関わる所見」）
- 既存の `build.gradle.kts`

## 1. 構成の全体

```mermaid
flowchart LR
  subgraph build["build.gradle.kts"]
    S["NullAwaySettings\n（1 か所で定義）"]
  end
  subgraph main["main（cherry.filespace, cherry.filespace.config）"]
    M["本体のクラス\n@NullMarked / @Nullable"]
  end
  subgraph tf["testFixtures（cherry.filespace.archunit）"]
    R["FileSpaceArchRules\nNO_DIRECT_FILE_ACCESS"]
  end
  subgraph test["test"]
    T1["既存のテスト（190 件）"]
    T2["回帰の見張り"]
    T3["検出の確認\n（違反用サンプル）"]
    T4["NullAway の効き目の確認"]
  end
  S -->|"本体のコンパイル"| M
  S -->|"システムプロパティ"| T4
  R --> T2
  R --> T3
  M --> T1
  M --> T2
```

テキストでの説明：`build.gradle.kts` の 1 か所で定義した NullAway の設定を、本体のコンパイルと、効き目を確かめるテストの両方に渡します。testFixtures のルールは、回帰の見張りのテストと検出の確認のテストが使います。

### ソースセットとコンパイルの設定

| ソースセット | パッケージ | Error Prone の標準チェック | NullAway | 主な依存 |
|---|---|---|---|---|
| main | `cherry.filespace`、`cherry.filespace.config` | 有効 | 有効（ERROR） | `api`：JSpecify |
| testFixtures | `cherry.filespace.archunit` | 有効 | 無効 | `api`：ArchUnit（`archunit-junit5`）、main |
| test | `cherry.filespace`、`cherry.filespace.archunit`、`cherry.filespace.archunit.samples` | 有効 | 無効 | JUnit、testFixtures、Error Prone と NullAway の本体（効き目の確認用） |

すべてのソースセットで `-Xlint:all -Werror` を残します（BR3.1）。

## 2. ワークフロー

### WF1 本体のビルド（BR1.1〜BR1.3、BR2.1〜BR2.3、BR2.5、BR3.1〜BR3.3）

1. Gradle が `java-library`、`java-test-fixtures`、Error Prone の Gradle プラグインを読み込む。
2. 本体（main）をコンパイルする。Error Prone の標準チェックと、NullAwaySettings を使う NullAway が動く。
3. `@NullMarked` の 2 パッケージで、NullAway が null の扱いを検査する。
   - 指摘が 0 件なら成功する。
   - 指摘があれば ERROR として失敗する（`-Werror` によらず失敗する）。
4. testFixtures と test をコンパイルする。Error Prone の標準チェックは動くが、NullAway は動かない。

**JDK の内部 API へのアクセス**：Error Prone は JDK のコンパイラの内部パッケージを使います。そのため、コンパイラの JVM に `--add-exports` / `--add-opens`（`jdk.compiler/com.sun.tools.javac.*`）を渡す設定が要ることがあります。これは通常の設定作業であり、停止の対象ではありません（R-02）。

**Java 25 で動かない場合**（BR3.3）：上の JVM 引数を渡しても、手順 2 で Error Prone か NullAway が起動できない場合（例：対応していない Java のバージョン、内部 API の変更による例外）は、Code Generation をそこで止め、事象と選択肢を本人に示します。

### WF2 NullAway の効き目の確認（BR2.4、BR2.5）

確かめるテスト（以下「効き目の確認」）は、`./gradlew test` の中で毎回動きます。

**設定の共有（BR2.5、R-03）**：`build.gradle.kts` に、NullAway の設定を Error Prone の引数の列として 1 か所で定義します（例：`-Xep:NullAway:ERROR`、`-XepOpt:NullAway:OnlyNullMarked=true`、`-XepOpt:NullAway:JSpecifyMode=true`）。この同じ列を次の 2 か所で使います。
- 本体のコンパイル：Error Prone の Gradle プラグインの設定に渡す。
- 効き目の確認：空白区切りの 1 つの文字列にして、システムプロパティ `filespace.nullaway.args` でテストのタスクに渡す。

テストのタスクには、ほかに次のシステムプロパティを渡します。
- `filespace.errorprone.path`：Error Prone と NullAway の実行に要るクラスパス（専用の Gradle の構成から作る）
- `filespace.probe.classpath`：JSpecify のクラスパス

**手順**

1. テストは、上の 3 つのシステムプロパティを読む。どれかがなければ、テストを失敗させる（飛ばさない）。
2. JDK のコンパイラ（`javax.tools.ToolProvider.getSystemJavaCompiler()`）を取得する。取得できない場合は、テストを失敗させる（飛ばさない）。
3. コンパイラに渡す引数を組み立てる。最小の一式は次のとおり。
   - `-XDcompilePolicy=simple`
   - `--should-stop=ifError=FLOW`
   - `-processorpath <filespace.errorprone.path>`
   - `-classpath <filespace.probe.classpath>`
   - `-d <一時ディレクトリ>`
   - `-Xplugin:ErrorProne <filespace.nullaway.args>`（Error Prone の引数は、この 1 つの引数の中に空白区切りで並べる）
4. **比較用ソース**をコンパイルする。
   - エラーなくコンパイルできることを確かめる。できなければ、仕組みが壊れているとして失敗させる。
5. **違反用ソース**をコンパイルする。
   - コンパイルが失敗し、エラーの診断に NullAway の印（`[NullAway]`）が含まれることを確かめる。
   - 失敗しない、または NullAway 以外の理由で失敗した場合は、テストを失敗させる。
6. 出力は一時ディレクトリに書き、テストの後に消す。

**2 つのソースの構成（R-04）**：比較用と違反用は同じ構成にします。違いは、null を返すメソッド 1 つだけです。
- どちらも、`package-info.java`（`@NullMarked`）と、同じ名前のクラス 1 つで構成する。
- 比較用は、そのメソッドが非 null の値を返す。違反用は、同じメソッドが `null` を返す。
- テストのリソースの、別々のディレクトリ（例：`nullaway-probe/clean/`、`nullaway-probe/violation/`）に置く。

2 つのソースは、テストのリソースとして置きます。テストのソースとしてはコンパイルしないので、NullAway の無効・有効に関係なくテストのビルドは通ります。

**JVM 引数**：テストの JVM で Error Prone を動かすには、JDK のコンパイラの内部パッケージを開く JVM 引数（`--add-exports` / `--add-opens`、`jdk.compiler/com.sun.tools.javac.*` を `ALL-UNNAMED` へ）が要ります。この引数は、`build.gradle.kts` でテストのタスクに渡します。WF1 と同じく、通常の設定作業です。

**受け入れとの対応**：NullAwaySettings から NullAway を外す（または OFF にする）と、手順 4 でエラーが出なくなり、テストが失敗します（FR2.4 の受け入れ条件）。

### WF3 ルールの評価（BR4.2〜BR4.6）

1. 呼び出し側（テスト）が、検査したいクラスを ArchUnit で取り込む。
2. `NO_DIRECT_FILE_ACCESS` を評価する。
   1. 取り込んだクラスのうち、パッケージが `cherry.filespace` か `cherry.filespace.config` と完全に一致するものを外す（BR4.2）。
   2. 残ったクラスについて、ForbiddenApi への依存を調べる（BR4.3）。
      - type の ForbiddenApi：その型への依存すべて（呼び出し、生成、フィールドの参照、引数・戻り値・フィールドの型、継承）。
      - method の ForbiddenApi：`Path#toFile`、`Path#toRealPath` の呼び出し。
   3. `Path` 型と、それ以外の `Path` のメソッドは違反としない（BR4.4）。
3. 結果を返す。
   - 違反が 0 件なら合格する。検査対象が 0 件でも合格する（BR4.6）。
   - 違反があれば、`AssertionError` を投げる。メッセージには、説明文、違反したクラスの完全修飾名、依存した API の完全修飾名が含まれる（BR4.5）。

違反メッセージは、ArchUnit の標準の形式を使います。説明文は、ルールに付けた説明（例：「基盤（cherry.filespace）の外のクラスはファイル API を直接使ってはならない」）です。違反の 1 行ごとに、クラス名と API 名が出ます。

### WF4 このリポジトリでの確認（BR4.7、BR4.8）

`src/test/java` に次のテストを置きます。

**取り込み方（R-01）**：パッケージ名では取り込みません。main と test、testFixtures と test は同じパッケージ名を共有するため、パッケージ名で取り込むと、テストのクラスや違反用サンプルまで入ってしまうからです。代わりに、次のとおりクラスの場所（出力ディレクトリ）か、クラスそのもので絞ります。

| テスト | 取り込むもの | 絞り方 |
|---|---|---|
| 回帰の見張り | main のクラスだけ | main の出力ディレクトリ（`FileSpaceManager` のクラスの場所）から取り込む |
| ルールのクラス自身 | testFixtures のクラスだけ | testFixtures の出力ディレクトリ（`FileSpaceArchRules` のクラスの場所）から取り込む |
| 検出の確認 | サンプル 1 つ | サンプルのクラスを指定して取り込む |

1. **回帰の見張り**：本体（main）のクラスだけを取り込み、`NO_DIRECT_FILE_ACCESS` を当てる。違反 0 件で合格する。
   - テストのコメントに、「本体のクラスはすべて許可するパッケージにあるので、現時点では検査対象が 0 件である。基盤の外のパッケージが本体に加わったときの見張りである」と書く。
   - 取り込んだクラスが 1 件以上あることも確かめる（取り込み方を誤って空になっていないことの確認）。
2. **検出の確認**：`cherry.filespace.archunit.samples` の違反用サンプルを 1 つずつ取り込み、ルールを当てる。

| サンプル | 中身 | 期待 |
|---|---|---|
| files | `Files` のメソッドを呼ぶ | 違反 |
| java-io-file | `FileInputStream` などを生成する | 違反 |
| java-io-file-param-only | `java.io.File` 型の引数を持つだけ | 違反 |
| channel | `FileChannel` を開く | 違反 |
| path-escape | `Path#toFile` と `Path#toRealPath` を呼ぶ（それぞれ別のサンプル） | 違反 |
| file-system | `FileSystems` と `FileSystemProvider` を使う（それぞれ別のサンプル） | 違反 |
| allowed-path-only | `Path.of`、`Path#resolve` だけを使い、`Path` 型の引数を持つ | 違反なし |

3. **メッセージの確認**：files のサンプルに対する違反メッセージに、ルールの説明文、サンプルのクラス名、`java.nio.file.Files` が含まれることを確かめる（BR4.5）。
4. **ルールのクラス自身**：testFixtures の出力ディレクトリのクラスだけを取り込み（test のクラスと `samples` は含めない）、違反 0 件であることを確かめる（BR4.8）。取り込んだクラスが 1 件以上あることも確かめる。

サンプルはテストの中だけで使い、実行はしません（ファイルには触れません）。Error Prone の標準チェック（戻り値を使わない、など）に掛からないように書きます。

### WF5 利用側のアプリでの使い方（BR5.1）

1. 利用側は、Gradle の複合ビルド（`includeBuild`）またはプロジェクト依存で、この基盤を取り込む。
2. テストの依存に `testImplementation(testFixtures(...))` を加える。
3. テストで、自分のクラスを取り込む。このとき `ImportOption.DoNotIncludeTests` で、自分のテストのクラスを除外する（テストでは `Files` を使うことが多いため。R-08）。
4. `FileSpaceArchRules.NO_DIRECT_FILE_ACCESS` を当てる。

例（README に載せる形の概略）：

```java
@AnalyzeClasses(packages = "com.example.app",
                importOptions = ImportOption.DoNotIncludeTests.class)
class FileAccessArchTest {
    @ArchTest
    static final ArchRule noDirectFileAccess = FileSpaceArchRules.NO_DIRECT_FILE_ACCESS;
}
```

成果物の公開（パッケージリポジトリへの配布）は、この作業の対象外です。README にそのことを書きます。

## 3. 検出の限界

- **ローカル変数の型**：要件 FR4.2 は、ローカル変数の型として持つことも「依存」に含めています。しかし、ローカル変数の宣言の型は、コンパイル後のクラスファイルに残りません（デバッグ情報を除く）。そのため ArchUnit では検出できません。
  - 実際には、ローカル変数の値は、禁止 API の呼び出し・生成、または禁止型を返すメソッドから得ます。そちらの依存として検出されるので、ルールの効き目は保たれます。
  - この限界は design-notes に書きます（BR5.2）。
- **対象外の経路**：`java.util.zip.ZipFile`、`Scanner(File)` / `Scanner(Path)`、`Class#getResourceAsStream`、`Path#getFileSystem`、`ProcessBuilder` などは禁止の対象外です。ルールは網羅を目指しません（要件 §6）。これも design-notes に書きます。
- **リフレクション**：リフレクションでの呼び出しは検出できません。

## 4. エラーの扱い

| 場面 | 振る舞い | 種類 |
|---|---|---|
| 本体に NullAway の指摘がある | コンパイルが失敗する | 致命（直すまで先に進まない） |
| Error Prone の標準チェックの指摘 | コンパイルが失敗する（`-Werror`） | 致命（直すか、BR3.2 で無効にする） |
| Error Prone が JDK の内部 API にアクセスできない | `--add-exports` / `--add-opens` を渡す | 通常の設定作業 |
| 上の JVM 引数を渡しても、Error Prone か NullAway が Java 25 で起動しない | 実装を止めて本人に相談する | 致命（BR3.3） |
| 効き目の確認で、システムプロパティがない | テストを失敗させる | 致命（飛ばさない） |
| 効き目の確認で、JDK のコンパイラを取得できない | テストを失敗させる | 致命（飛ばさない） |
| 効き目の確認で、比較用ソースがコンパイルできない | テストを失敗させる | 致命（仕組みの故障） |
| ルールの違反 | `AssertionError`（説明文・クラス名・API 名を含む） | テストの失敗 |

## 5. ER 図（entities.md からの写し）

```mermaid
erDiagram
  SourceSet ||--o{ NullnessScope : "main に属する"
  NullnessScope ||--o{ NullableSite : "含む"
  NullAwaySettings ||--|| SourceSet : "main に適用"
  NullAwaySettings ||--|| NullAwayProbe : "同じ値を渡す"
  SourceSet ||--o{ DisabledCheck : "無効にしたチェック"
  FileAccessRule ||--|| SourceSet : "testFixtures に置く"
  FileAccessRule ||--|{ AllowedPackage : "許可する"
  FileAccessRule ||--|{ ForbiddenApi : "禁止する"
  ViolationSample }o--o| ForbiddenApi : "分類を確かめる（allowed-path-only は対応なし）"
  NullAwayProbe }o--|| SourceSet : "test に置く"
```

テキストでの説明：本体のソースセットに 2 つの NullnessScope があり、その中に NullableSite があります。NullAwaySettings は本体と効き目の確認に同じ値を渡します。FileAccessRule は testFixtures にあり、2 つの AllowedPackage と 13 件の ForbiddenApi を持ちます。ViolationSample は ForbiddenApi の分類ごとにあります。

## 6. ルールの一覧（rules.md からの写し）

| ID | 内容 |
|---|---|
| BR1.1〜BR1.4 | JSpecify の依存、`@NullMarked`、`@Nullable`、実行時の null 検査を残す |
| BR2.1〜BR2.5 | NullAway は main だけ、ERROR、指摘 0 件、効き目の確認、設定の共有 |
| BR3.1〜BR3.3 | Error Prone の標準チェック、無効化の記録、Java 25 で動かないときは相談 |
| BR4.1〜BR4.8 | ルールの置き場所、対象、禁止範囲、許可範囲、メッセージ、空の検査、確認のテスト、ルール自身 |
| BR5.1〜BR5.2 | README と design-notes |

## 7. 要件からの補足と決定

- **FR2.4 の「Gradle のタスク」**：本人の Q2 の回答（A）により、JUnit のテストで満たします。違反用ソースは「本体にもテストにも入れない」という要件の趣旨（ビルドを壊さない）を守るため、テストのソースではなくテストのリソースに置きます。`./gradlew check` で毎回動くという受け入れ条件は、そのまま満たします。
- **FR4.2 の「ローカル変数の型」**：上の「検出の限界」のとおり、ArchUnit では検出できません。値の出どころで検出されるので、実害はないと判断します。Code Generation に進む前に、本人の承認でこの判断を確定します。
- **R-08、R-09**：WF5 と WF2 のとおり設計で決めました。
- **機能設計のレビュー指摘 R-01〜R-05**：本人の Request Changes で、次のとおり反映しました。取り込み方（WF4）、JVM 引数の扱い（WF1、BR3.3）、コンパイラ引数と設定の渡し方（WF2）、2 つのソースの構成（WF2）、サンプルと禁止 API の関係（entities.md）。
