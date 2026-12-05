# テストの結果

- 実行日：2026-12-05
- 環境：macOS、JDK 25、Gradle 9.9.0

## ビルド

| コマンド | 終了コード | 結果 |
|---|---|---|
| `./gradlew clean build --offline`（ルート、本体） | 0 | 成功 |
| `./gradlew clean build --warning-mode all`（`examples/spring-boot-sample`） | 0 | 成功。コンパイルと Gradle の警告はなし。Spotless・Error Prone・NullAway・`-Werror`・JaCoCo も合格 |

事例のテストの実行中に、JVM が「Sharing is only supported for boot loader classes ...」という実行時の通知を出す。原因は、Mockito のエージェントの読み込みである。コンパイラや Gradle の警告ではない。

## テスト

| ビルド | 合計 | 合格 | 失敗 | エラー | スキップ |
|---|---|---|---|---|---|
| 本体 | 229 | 229 | 0 | 0 | 0 |
| 事例 | 35 | 35 | 0 | 0 | 0 |

事例の内訳は次のとおり。

| テストクラス | 件数 | 確かめること |
|---|---|---|
| `FileApiIntegrationTest` | 18 | MockMvc で、エンドポイント・分離・400/404/409・本文にパスが出ないこと |
| `StartupValidationTest` | 10 | 起動時の検査、既定値、拡張子の正規化 |
| `ApiExceptionHandlerTest` | 4 | 403 と、未束縛のときの 500 |
| `FileAccessArchTest` | 3 | ArchUnit のルールと除外 |

### この作業のテスト（`unit-test-instructions.md` のコマンド）

| コマンド | 終了コード | 結果 |
|---|---|---|
| `examples/spring-boot-sample/gradlew -p examples/spring-boot-sample test` | 0 | 合格（上のビルドの中で実行） |

## カバレッジ（事例の main。下限はない）

| 範囲 | 行 | 分岐 |
|---|---|---|
| 合計 | 93.8%（105/112） | 91.7%（33/36） |

## 依存と本体への影響

- 事例の実行時の依存：`spring-boot-starter-webmvc` 4.2.0（BOM `spring-boot-dependencies` 4.2.0）と、本体（`includeBuild` のプロジェクトに置き換わる）。
- 本体への影響（NFR2）：`git diff 822d2d2..HEAD` で、本体のソースとビルドの設定（`src/`、`build.gradle.kts`、`settings.gradle.kts`、`gradle/`、`gradlew*`）に差分はない。本体の外で変えたのは、ルートの `README.md` のリンク 1 行だけである。

## 手での確認（Code Generation で実施）

`java -jar` で事例を起動し、`curl` で次の結果を確かめた。応答の本文に、絶対パスは出なかった。

- 正常な呼び出し
- 400（`%2e%2e`）
- 403
- 404
- 409

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| FR1-build | requirements.md FR1 | 事例のディレクトリで `./gradlew build` が成功する | 成功 | 上の「ビルド」 | build-and-test | Met |
| FR1.3-versions | requirements.md FR1.3、NFR3 | Spring Boot 4.2.0 と Java 25 で動く | 動いた | 上の「ビルド」、`build.gradle.kts` | build-and-test | Met |
| FR6-tests | requirements.md FR6 | 事例のテストがすべて合格する（分離・ArchUnit を含む） | 35 件合格 | 上の「テスト」 | build-and-test | Met |
| NFR1-checks | requirements.md NFR1 | 事例に本体と同じ検査を掛け、警告がない | 合格、警告なし、抑止なし | 上の「ビルド」 | build-and-test | Met |
| NFR2-library | requirements.md NFR2 | 本体は変わらず、既存のテストがすべて合格する | 差分なし、229 件合格 | 上の「依存と本体への影響」 | build-and-test | Met |
| NFR4-no-path | requirements.md NFR4、FR5.2 | 応答の本文に実際のパスを出さない | 出ない（テストと手での確認） | 上の「テスト」「手での確認」 | build-and-test | Met |
| TC-ci | Testing Contract | CI での実行 | — | the plan runs no CI Pipeline | — | N/A |
| TC-coverage-floor | org の Testing Posture（bugfix を元にした計画） | 行のカバレッジの下限 | — | この計画の範囲は下限を加えない（既存のテストの合格を求める） | — | N/A |
