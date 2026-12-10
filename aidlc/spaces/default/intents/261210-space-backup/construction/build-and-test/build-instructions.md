# ビルドの手順：領域の退避

## 前提

- JDK 25（Temurin で確かめている）。ほかの依存は Gradle Wrapper が取ってくる。
- 環境変数・設定ファイル・常駐のサービスは要らない。テストは `@TempDir` の一時ディレクトリだけを使う。

## 依存の取得とビルド

ワークスペースのルートから、書いたとおりに走らせる。

```bash
./gradlew clean build
```

- コンパイル（`-Xlint:all -Werror`、Error Prone、本体だけ NullAway）、テスト、JaCoCo の報告、Spotless のライセンスヘッダの確認、Javadoc、jar の作成を行う。
- 本体の依存は JSpecify だけ。この作業で依存は足していない。

事例（独立した Gradle ビルド。ライブラリを includeBuild で取り込む）：

```bash
examples/spring-boot-sample/gradlew -p examples/spring-boot-sample clean build
```

この作業のテストだけを走らせるコマンドは、コード生成の `unit-test-instructions.md`（`construction/code-generation/unit-test-instructions.md`）にある。手順は `code-generation-plan.md`、作ったものは `code-summary.md` を参照する。

## ビルドの確かめ方

- どちらのコマンドも終了コード 0 で終わること。
- テストの結果は `build/test-results/test/*.xml`（ライブラリ）と `examples/spring-boot-sample/build/test-results/test/*.xml`（事例）にある。失敗・エラーが 0 件であること。
- カバレッジの報告は `build/reports/jacoco/test/html/index.html`。下限は設けていない。
- 3 つの OS（ubuntu・macOS・Windows）では、GitHub Actions の CI（`.github/workflows/ci.yml` から `build.yml`）が、main への push で同じ 2 つのビルドを走らせる。

## よくある問題

- **ライセンスヘッダがないと言われる**：新しい Java ファイルに Apache 2.0 のヘッダを付ける。`./gradlew spotlessApply` で付けられる。
- **NullAway の警告でコンパイルが止まる**：本体（`@NullMarked`）で null を取りうる値には `@Nullable` を付ける。
- **Error Prone の JavaTimeDefaultTimeZone で止まる**：既定のタイムゾーンの時計は `Clock.system(ZoneId.systemDefault())` と、タイムゾーンをはっきり書く。
- **シンボリックリンクや FIFO を作れない環境**：それらを使うテストは `assumeTrue` で飛ばされる（Windows の既定など）。失敗にはならない。
- **POSIX でない環境**：権限や、`\` を含む名前を使うテストは飛ばされる。
