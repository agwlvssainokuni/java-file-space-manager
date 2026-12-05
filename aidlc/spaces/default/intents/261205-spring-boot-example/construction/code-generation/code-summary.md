# コード作成のまとめ：Spring Boot への組み込みの事例

承認された計画（`code-generation-plan.md`）の Step 1〜8 を、すべて実行しました。ステップごとにコミットしています（`92747ea`〜`c2ed4d0`、7 件）。Spring Boot 4.2.0 は Java 25 で動き、検査もすべて通ったので、止めて相談する場面はありませんでした。

## 作ったファイル・変えたファイル

### 新規（`examples/spring-boot-sample/`）

- ビルドの設定：
  - `settings.gradle.kts`：`includeBuild("../..")`
  - `build.gradle.kts`
  - Wrapper（`gradlew`、`gradlew.bat`、`gradle/wrapper/*`）：ルートから写した。元は変えていない
- `src/main/java/cherry/filespace/example/`：
  - 7 クラス：`SampleApplication`、`SampleProperties`、`BaseDirectoryInitializer`、`FileSpacesConfiguration`、`FunctionIdFilter`、`FileController`、`ApiExceptionHandler`
  - `package-info.java`（`@NullMarked`）
- `src/main/resources/application.yml`
- `src/test/java/cherry/filespace/example/`：
  - `FileApiIntegrationTest`（18 件）
  - `StartupValidationTest`（9 件）
  - `ApiExceptionHandlerTest`（4 件）
  - `FileAccessArchTest`（3 件）
- `README.md`

### 変更

- ルートの `README.md`：事例へのリンクを 1 行加えた（FR7.2）。

本体のソースとビルドの設定（`src/`、`build.gradle.kts`、`settings.gradle.kts`、`gradle/`、`gradlew*`）は、`git diff 822d2d2..HEAD` で差分がない（NFR2）。

## 主な実装の判断

### ビルド（FR1、NFR1）

- Spring Boot の BOM は、Gradle の標準の `platform(SpringBootPlugin.BOM_COORDINATES)` で入れた。`io.spring.dependency-management` は使っていない。
- 本体は、版を書かない座標 `cherry.filespace:java-file-space-manager` で依存し、`includeBuild` で置き換える。
- ArchUnit は `testFixtures` で取り込む。BOM で JUnit は 6.1.3 にそろうが、archunit-junit5 1.5.1 は動いた。
- 本体と同じ検査を掛けた。
  - Error Prone
  - NullAway（main だけ ERROR。test は OFF で、本体と同じ扱い）
  - `-Xlint:all -Werror`
  - Spotless のヘッダ
  - JaCoCo

### 設定（FR2、決めること 3・6）

- `SampleProperties` は、入れ子の型を持たない平らな record にした。項目と既定値は次のとおり。

| 項目 | 内容 | 既定値 |
|---|---|---|
| `baseDirectory` | 基底ディレクトリ | `build/sample-data/app` |
| `spaces` | 機能ID → サブパス | 空 |
| `tempSpace` | 一時領域 | `temp` |
| `prefixes` | 接頭辞 → 機能ID | 空 |
| `allowedExtensions` | 許す拡張子 | `csv`、`txt` |

- 基底ディレクトリは `app` の 1 つだけ。
- 機能ID は `func-ingest`、`func-report` にした。Spring の Map のキーでは `_` が落ちるので、それを避けるため。
- 起動時の検査（`FileSpacesConfiguration`）は、次の順で行う。
  1. 一時領域があることを確かめる。
  2. 接頭辞の対応先の機能ID が、領域にあることを確かめる。
  3. `FileSpacesConfig` を組み立てる。基盤の検査で問題があれば、ここで失敗する。
  4. `BaseDirectoryInitializer` でディレクトリを用意する。
  5. `FileSpaces.initialize` を呼ぶ。

  どの段階でも、失敗すれば理由の分かるメッセージで起動を止める。

### 束縛（FR3、ADR-001、決めること 4）

- `FunctionIdFilter` は、`ScopedValue.where(...).call(...)` の中で `chain.doFilter` を呼ぶ。
- 例外は別の型で包まない。`call` のチェック例外の型の引数を `Exception` に推論させ、`IOException`、`ServletException`、`RuntimeException` をそのまま投げ直す。
- 機能ID が決まらないときは、`ResponseStatusException(NOT_FOUND)` を `HandlerExceptionResolver` に渡し、`ApiExceptionHandler` で `ProblemDetail` にする。
- `ApiExceptionHandler` は `ResponseEntityExceptionHandler` を継承した。Spring MVC の標準の例外も、それぞれの状態コードの `ProblemDetail` になる。

### エンドポイント（FR4、決めること 1・5）

| メソッドとパス | 処理 | 応答 |
|---|---|---|
| `PUT /{p}/files/{*path}` | 書き込み | 204 |
| `GET /{p}/files/{*path}` | 読み込み | 200 |
| `GET /{p}/files?dir=` | 一覧（`dir` を省いたら領域のルート） | 200 |
| `POST /{p}/imports/{name}` | 取り込み | 201 |

- `{*path}` は、Spring がデコードした値から先頭の `/` を取って使う。
- 取り込みは、一時領域に書いてから拡張子を確かめる（大文字と小文字は区別しない）。そのあと `currentSpace()` の `imports/{name}` へ move する。転送ルールは設定していない。

### ArchUnit（FR6.2、ADR-004、決めること 2）

- テストの中の独自の `ImportOption` で、`BaseDirectoryInitializer` とその `$` で始まる内部クラスだけを外す。`DoNotIncludeTests` と一緒に使う。
- 外すのはこのクラスだけであることと、外さなければこのクラスだけがルールに反することを、別のテストで確かめている。

## 無効にしたチェックと抑止

- どちらもない。

## テストの結果

| コマンド | 結果 |
|---|---|
| `./gradlew clean build --offline`（ルート、Step 1） | 成功。229 件合格 |
| `./gradlew clean build --warning-mode all`（`examples/spring-boot-sample` で実行、Step 8） | 成功。警告なし。34 件合格。失敗・エラー・スキップは 0 |
| `./gradlew clean build --offline`（ルート、Step 8） | 成功。229 件合格（着手前と同じ） |
| `examples/spring-boot-sample/gradlew -p examples/spring-boot-sample test`（テストの手順のコマンド） | 成功（作成者と、この段階のまとめの 2 回） |
| 手での確認（`java -jar` で起動し、`curl` で呼ぶ） | 正常、400（`%2e%2e`）、403、404、409 を確かめた。本文に絶対パスは出ない |

書いたが実行していないテストは、ない。

**JVM の通知**：`@SpringBootTest` の実行で、JVM が次の通知を出す。

```
OpenJDK 64-Bit Server VM warning: Sharing is only supported for boot loader classes because bootstrap classpath has been appended
```

- テストの仕組みが Mockito のインラインのモックを読み込むことで出る、実行時の通知である。
- コンパイラや Gradle の警告ではなく、ビルドは成功する。
- 消してはいない（消すかどうかは本人の判断）。

## 事例の実行時の依存

- `spring-boot-starter-webmvc` 4.2.0（Spring Framework 7.1.0、組み込みの Tomcat、Jackson 3）
- 本体（included build。推移的に `jspecify` 1.0.0）

## 計画との違い

1. **テストのメソッド名**：本体と同じく、英語の camelCase にした。日本語で空白を含む名前は、コンパイルできなかったため。
2. **「基盤の設定の誤り（`app` がない、など）」のテスト**：事例は `app` 固定で組み立てるので、「`app` がない」は設定からは起こせない。代わりに、基盤の検査で失敗する次の 2 つを確かめた。
   - 領域の重なり
   - 不正なサブパス
3. **チェック例外の扱い**：別の型で包むのではなく、元の型のまま投げ直す形にした。目的は同じ。
4. **応答の状態コード**：計画に定めがなかったので、`PUT` は 204、`POST /imports` は 201 にした。
5. **テストの件数**：計画にない確認を加えたので、34 件になった（計画の目安は約 20 件）。加えた確認は次のとおり。
   - 大文字の拡張子
   - 上書き
   - ディレクトリの `GET` が 403 になること
   - 既定値
   - 基底ディレクトリを作れない場合
