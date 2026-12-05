# Spring Boot への組み込みの事例（spring-boot-sample）

ファイル空間の管理の基盤（`cherry.filespace`）を、Spring Boot（MVC）のアプリに組み込む最小限の事例です。次の 3 つを、動くコードで示します。

- 設定から `FileSpaces` の Bean を作る方法
- リクエストごとに機能ID を束縛する方法
- 基盤の例外を HTTP の応答（`ProblemDetail`）に変える方法

認証、画面、非同期の処理、バッチ、自動設定のライブラリ（starter）は入れていません。

## 前提と構成

- Java 25（ツールチェーン）、Spring Boot 4.2.0（Spring MVC）。
- このディレクトリは、本体とは別の Gradle のビルドです。自前の Gradle Wrapper を持ち、本体は複合ビルド（`includeBuild("../..")`）で取り込みます。

```kotlin
// settings.gradle.kts
includeBuild("../..")

// build.gradle.kts
dependencies {
    implementation(platform(SpringBootPlugin.BOM_COORDINATES))
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("cherry.filespace:java-file-space-manager")
    testImplementation(testFixtures("cherry.filespace:java-file-space-manager"))  // ArchUnit のルール
}
```

- 本体と同じ検査を掛けています。Error Prone、NullAway（`@NullMarked`、ERROR）、`-Xlint:all -Werror`、Spotless のライセンスヘッダ、JaCoCo（下限なし）です。

| クラス（`cherry.filespace.example`） | 役割 |
|---|---|
| `SampleApplication` | 起動 |
| `SampleProperties` | `application.yml` の設定（既定値付きの record） |
| `BaseDirectoryInitializer` | 基底ディレクトリを、なければ作る |
| `FileSpacesConfiguration` | 設定の検査、基盤の設定の組み立て、`FileSpaces` の Bean |
| `FunctionIdFilter` | URL の接頭辞から機能ID を決めて束縛する |
| `FileController` | 4 つのエンドポイントと、共用領域の 3 つのエンドポイント |
| `ApiExceptionHandler` | 例外を `ProblemDetail` に変える |

## 動かし方

このディレクトリで実行します。

```bash
./gradlew build      # コンパイル・検査・テスト
./gradlew test       # テストだけ
./gradlew bootRun    # アプリを起動する（ポート 8080）
```

起動すると、基底ディレクトリ（既定は `build/sample-data/app`）がなければ作ります。

## 設定の書き方

設定は `src/main/resources/application.yml` の `sample.*` に書きます。

```yaml
sample:
  base-directory: build/sample-data/app   # 基底ディレクトリ app の実際のディレクトリ
  spaces:                                 # 機能ID の領域（機能ID: サブパス）
    func-ingest: functions/ingest
    func-report: functions/report
  temp-space: temp                        # 一時領域のサブパス
  prefixes:                               # URL の接頭辞: 機能ID
    ingest: func-ingest
    report: func-report
  allowed-extensions: [csv, txt]          # 取り込み（imports）で許す拡張子
  shared-spaces:                          # 共用領域（共用領域の ID: サブパスと使ってよい機能ID）
    exchange:
      sub-path: shared/exchange
      function-ids: [func-ingest]         # URL の接頭辞（ingest）ではなく機能ID を書く
```

- 省略した値には既定値が入ります。`base-directory` は `build/sample-data/app`、`temp-space` は `temp`、`allowed-extensions` は `csv` と `txt`、`spaces`、`prefixes`、`shared-spaces` は空です。
- 共用領域（`shared-spaces`）は、基底ディレクトリ `app` の中に置きます。`function-ids` に書いた機能ID の処理だけが使えます。この事例では `func-ingest` だけに許可しているので、`/ingest/shared/exchange/...` は使え、`/report/shared/exchange/...` は 403 になります。`sub-path` を省いた場合、`function-ids` が空の場合、`function-ids` に `spaces` にない機能ID を書いた場合は、基盤の設定の検査で起動に失敗します。
- `allowed-extensions` は、大文字や先頭のドットを含めて書いても（`CSV`、`.txt`）、小文字・ドットなしにそろえて扱います。取り込みの拡張子も、大文字と小文字を区別せずに比べます。
- 領域はすべて基底ディレクトリ `app`（基盤が必須とするもの）の中に置きます。領域どうしのサブパスは重ならないようにします。
- 起動時に次のことを検査します。満たさなければ、理由が分かるメッセージで起動に失敗します。
  - 一時領域が定義されていること（`temp-space` が空でない）
  - 接頭辞の対応先の機能ID が `spaces` にあること（複数の接頭辞が同じ機能ID を指すのは認めます）
  - 基盤の設定の検査（領域の重なり、不正なサブパスなど）
- 一時領域と、現在の機能ID の領域とのあいだの移動は、基盤の許可ルール（transfers）なしで認められます。そのため、この事例は許可ルールを設定していません。
- 機能ID と接頭辞の対応表のキーには、英小文字・数字・`-` を使ってください（Spring の対応表の割り当てでは、ほかの記号が落ちることがあります）。

## エンドポイントと `curl` の例

`{p}` は URL の接頭辞です。`{path}` は複数の階層（`a/b/c.txt`）を受けます。

| メソッドと URL | 内容 | 成功 |
|---|---|---|
| `PUT /{p}/files/{path}?overwrite=false` | 本文（`application/octet-stream`）を書く | 204 |
| `GET /{p}/files/{path}` | 読む（`application/octet-stream`） | 200 |
| `GET /{p}/files?dir=...` | 一覧する（名前と種別の JSON。`dir` を省略すると領域のルート） | 200 |
| `POST /{p}/imports/{name}` | 一時領域に書き、拡張子を確かめてから `imports/{name}` へ移す | 201 |
| `PUT /{p}/shared/{sharedId}/files/{path}?overwrite=false` | 共用領域に本文を書く | 204 |
| `GET /{p}/shared/{sharedId}/files/{path}` | 共用領域のファイルを読む | 200 |
| `GET /{p}/shared/{sharedId}/files?dir=...` | 共用領域の中を一覧する | 200 |

```bash
# 書く・読む・一覧する
curl -X PUT -H 'Content-Type: application/octet-stream' --data-binary 'hello' http://localhost:8080/ingest/files/a/b/c.txt
curl http://localhost:8080/ingest/files/a/b/c.txt
curl 'http://localhost:8080/ingest/files?dir=a/b'
# → [{"name":"c.txt","type":"FILE"}]

# 上書き（既にあるファイルに overwrite なしで書くと 409）
curl -X PUT -H 'Content-Type: application/octet-stream' --data-binary 'again' 'http://localhost:8080/ingest/files/a/b/c.txt?overwrite=true'

# 一時領域を経た取り込み（許していない拡張子・拡張子なしは 400、既にあれば 409）
curl -X POST -H 'Content-Type: application/octet-stream' --data-binary 'id,name' http://localhost:8080/ingest/imports/data.csv
curl http://localhost:8080/ingest/files/imports/data.csv

# 機能ID ごとに領域が分かれている（report からは見えない → 404）
curl http://localhost:8080/report/files/a/b/c.txt
# → {"detail":"ファイルがありません","status":404,"title":"Not Found"}

# 共用領域 exchange に書く・読む・一覧する（func-ingest に許可しているので ingest から使える）
curl -X PUT -H 'Content-Type: application/octet-stream' --data-binary 'shared' http://localhost:8080/ingest/shared/exchange/files/daily/x.txt
curl http://localhost:8080/ingest/shared/exchange/files/daily/x.txt
curl 'http://localhost:8080/ingest/shared/exchange/files?dir=daily'
# → [{"name":"x.txt","type":"FILE"}]

# func-report には許可していないので、書く・読む・一覧するのどれも 403
curl http://localhost:8080/report/shared/exchange/files/daily/x.txt
# → {"detail":"この操作は許可されていません","status":403,"title":"Forbidden"}

# 設定にない共用領域は 404
curl http://localhost:8080/ingest/shared/unknown/files
```

### 共用領域の 404 と 403

共用領域のエンドポイントでは、まず基盤の `FileSpaceManager#sharedSpace(sharedId)` で共用領域のハンドルを取り、設定にない共用領域なら 404 にします（`FileController` が `SpaceAccessDeniedException` を 404 の `ResponseStatusException` に変えます）。ハンドルを取った後の操作で、現在の機能ID が使ってよくない場合は、基盤の拒否を `ApiExceptionHandler` が 403 にします。そのほか（400、404、409）は、既存のファイル API と同じです。

**注意**：このため、使ってよくない機能ID にも、共用領域の ID があるかどうか（404 か 403 か）は分かります。ID は秘密の情報ではなく、共用領域の中身と構成は見えないので、この事例では受け入れています。ID の有無も隠したいアプリでは、両方を同じ状態コード（たとえば 404）にしてください。

### 失敗したときの応答

本文は `ProblemDetail`（RFC 9457、`application/problem+json`）です。

| 例外・状況 | 状態コード |
|---|---|
| `InvalidSpacePathException`（`..` を含むパスなど） | 400 |
| 許していない拡張子、拡張子がない（取り込み） | 400 |
| `SpaceAccessDeniedException`（ディレクトリを `GET` した場合、使ってよくない共用領域を操作した場合など） | 403 |
| 設定にない共用領域（共用領域のエンドポイント） | 404 |
| `SpaceIoException` のうち、原因が「ファイルがない」 | 404 |
| `SpaceIoException` のうち、原因が「既にある」 | 409 |
| `SpaceIoException` のうち、原因が「ディレクトリでない」（一覧の対象がファイル） | 400 |
| それ以外の `SpaceIoException` | 500 |
| 設定にない接頭辞、接頭辞のない URL | 404 |
| 機能ID が束縛されていないときの `SpaceAccessDeniedException` | 500 |
| 上の表にない例外 | 500 |

- 本文には、ファイルの実際のパスや原因の例外のメッセージを出しません。基盤の例外の原因（`IOException`）のメッセージには絶対パスが入るためです。500 にした例外は、サーバのログに残します。
- Spring MVC の標準の例外（本文がない、`overwrite` の値が真偽値でない など）は、`ResponseEntityExceptionHandler` がそれぞれの状態コードにします。

## 機能ID の決め方（実際のアプリで差し替える場所）

この事例は認証をしません。`FunctionIdFilter` が、URL の先頭の 1 要素（接頭辞）を `sample.prefixes` で引いて機能ID を決め、`ScopedValue.where(ExecutionContext.FUNCTION_ID, id)` の中で後続の処理を呼びます。

**実際のアプリでは、`FunctionIdFilter#resolveFunctionId` を差し替えて、認証した利用者や呼び出し元から機能ID を決めてください。** 束縛の仕方（Filter で `ScopedValue` を束縛する）はそのまま使えます。

- 束縛を Filter で行うのは、コントローラと例外の変換を含む処理全体で束縛を効かせるためです。`HandlerInterceptor` の `preHandle` / `afterCompletion` のように前後に分かれた呼び出しでは、`ScopedValue` を束縛できません。
- 機能ID が決まらないリクエスト（設定にない接頭辞、`/` など接頭辞のない URL）は、Filter が `HandlerExceptionResolver` に 404 の例外を渡し、`ApiExceptionHandler` が本文を作ります。本文の作り方をコントローラの例外と 1 か所で共有するためです。
- **機能ID が束縛されないまま処理が進むのは、Filter の外の経路（Servlet のエラーの処理、たとえば `/error` への転送）だけです。** `OncePerRequestFilter` は既定でエラーの転送を対象にしないためです。そこで基盤を呼んでも、機能ID の領域は自領域にならず、`SpaceAccessDeniedException` になります。`ApiExceptionHandler` は、束縛がないときのこの例外を、利用者の権限の問題（403）と区別して 500 にします。

## 同期の処理に限る理由

`ScopedValue` の束縛は、束縛したスレッドの中にだけ伝わり、別のスレッドには引き継がれません。Spring MVC の非同期の処理（`StreamingResponseBody`、`Callable`、`DeferredResult`）や WebFlux は、本文の処理を別のスレッドで動かすので、そこでは機能ID が束縛されていません。そのため、この事例は同期の処理に限っています。

`FileSpaceManager` も、コントローラの各メソッドで `FileSpaces#openManager()` で開き、try-with-resources で閉じます。マネージャはスレッドセーフではなく、閉じると払い出した一時領域を消すので、1 リクエストの中だけで使います。一時領域を使う取り込み（`imports`）も、1 リクエストの中で完結させています。

## 本文の大きさ

本文は全体をバイト列としてメモリに載せます（`write` と `readAllBytes`）。事例としての独自の上限は設けず、Spring と組み込みのサーバの既定の上限に従います。大きなファイルは対象外です。大きなファイルを扱う場合は、基盤の `newInputStream` / `newOutputStream` を使ってください（応答の書き出しを同じスレッドで、Filter の中で終えることに注意してください）。

アップロードを `MultipartFile` で受ける場合も、`MultipartFile#transferTo` は使わないでください。基盤を迂回してファイルを書くためです。`getInputStream()` か `getBytes()` で受けて、基盤の `newOutputStream` / `write` に渡します。

## ArchUnit のルールと、その例外

`FileAccessArchTest` で、基盤が配るルール `FileSpaceArchRules.NO_DIRECT_FILE_ACCESS`（基盤の外でファイル API を直接使わない）を、事例の本体のクラスに当てています。テストのクラスは `ImportOption.DoNotIncludeTests` で外します。

**`BaseDirectoryInitializer` だけは、独自の `ImportOption` で検査の対象から外しています。** 基盤の `FileSpaces#initialize` は基底ディレクトリが既にあることを求めるので、起動時にディレクトリを作るために、このクラスだけが `Files#createDirectories` を直接使うためです。除外したクラスにファイル操作を足してもルールでは検出されないので、このクラスは小さく保ち、ネストした型やラムダを持たせていません。テストでは、除外しなければこのクラスだけがルールに反することも確かめています。

## テスト

| テスト | 確かめること |
|---|---|
| `FileApiIntegrationTest` | 4 つのエンドポイント、機能ID ごとの分離、400・403・404・409、本文にパスが出ないこと（`@SpringBootTest` と MockMvc） |
| `SharedSpaceApiIntegrationTest` | 共用領域の 3 つのエンドポイント、許可された側の読み書きと一覧、許可されていない側の 403、設定にない共用領域の 404、本文にパスが出ないこと（`@SpringBootTest` と MockMvc） |
| `StartupValidationTest` | 起動時の検査、既定値、基底ディレクトリの作成（`ApplicationContextRunner`） |
| `ApiExceptionHandlerTest` | 例外の変換の単独のテスト（403、束縛がないときの 500） |
| `FileAccessArchTest` | ArchUnit のルールと、その例外 |

テストは JUnit の一時ディレクトリを基底ディレクトリにし、`@DynamicPropertySource` などで設定に渡します。このディレクトリの中には書きません。
