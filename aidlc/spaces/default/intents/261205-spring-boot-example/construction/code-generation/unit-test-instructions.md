# テストの手順：Spring Boot への組み込みの事例

## テストの仕組みと設定

- 事例のビルド（`examples/spring-boot-sample`）で、Spring Boot のテストのスターター（JUnit 5、MockMvc、AssertJ）を使う。
- ArchUnit のルールは、本体の testFixtures から取り込む（`testImplementation(testFixtures(...))`）。
- テストのあとに、JaCoCo のカバレッジの報告ができる。下限はない。
- 事例のテストのファイルにも、Spotless のライセンスヘッダを付ける。`./gradlew spotlessApply` で付けられる。

## この作業のテストの動かし方

ワークスペースのルートで、そのまま実行する。

```bash
examples/spring-boot-sample/gradlew -p examples/spring-boot-sample test
```

- 事例のテストだけを動かす（この作業の範囲そのもの）。
- 本体の既存のテストが合格のままであることは、Build and Test がルートの `./gradlew clean build` で確かめる。

## 期待する網羅の目安

テスト戦略は Minimal なので、要件ごとに 1 件以上のテストを置く（合計 約 20 件）。

| 要件 | テスト |
|---|---|
| FR3、FR4 | 4 つのエンドポイントの正常な動き、機能ID ごとの分離 |
| FR3.3、FR5 | 400・404・409、本文にパスが出ないこと |
| FR2.5 | 起動時の検査（失敗する設定） |
| ADR-005 | 例外の変換の単独のテスト（403、束縛なしの 500） |
| FR6.2 | ArchUnit のルール |

カバレッジの下限はない。

## モックとスタブ

- モックのライブラリは使わない。
- 本物の基盤と、JUnit の一時ディレクトリを使う。
- 例外の変換の単独のテストでは、`ApiExceptionHandler` に基盤の例外を直接渡す。

## テストのデータ

- 基底ディレクトリは JUnit の `@TempDir` に作り、`@DynamicPropertySource` で設定に渡す。
- 接頭辞は 2 つ（`ingest`、`report`）で、別々の機能ID に対応させる。
- 本文は、小さなバイト列（テキスト、バイナリ）にする。
