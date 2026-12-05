# Requirements Analysis — 確認事項

依頼は、この基盤を Spring Boot（MVC）に組み込む最小限の事例アプリを `examples/` に作ることです。範囲は意図の記述で決まっています。ここでは、事例が何をどう見せるかと、合否の基準を決めるための点だけを確認します。

Filter と Interceptor のどちらを使うか、Bean の組み立て方といった組み込み方の細部は、次の設計の段階で、代わりの案と比べて決めます。

参考にしたのは、コード知識ベースの所見（`code-quality-assessment.md` の「このワークフローに関わる所見」）です。各問に、私の推奨（Recommended）とその理由を付けています。

## Q1. [プロダクト] 機能ID の受け取り方

意図の記述では、認証は入れず、機能ID は簡単な方法で受け取ることにしています。

A. リクエストヘッダ（例：`X-Function-Id`）で受け取る。ヘッダがなければ 400 にする。README と事例のコメントに、「実際のアプリでは、認証した利用者や呼び出し元から決める」と書く。 — (Recommended) 最も単純で、URL のパスを基盤の `SpacePath` だけに使えるため。差し替える場所が Filter の 1 か所だけなので、実際のアプリへの置き換え方も示しやすいため。
B. URL のパスで受け取る（例：`/functions/{functionId}/files/...`）。
C. エンドポイントごとに固定する（URL の接頭辞と機能ID の対応を設定に書く）。
X. Other (please specify)

[Answer]: C

## Q2. [プロダクト] 事例のエンドポイント

A. 次の 4 つにする。 — (Recommended) 基盤の主な使い方（読む・書く・一覧・一時領域・領域間の移動）と、今回足したメソッドを、最小限の数で一通り見せられるため。
   - アップロード：`PUT /files/{path}`。`overwrite` をクエリで指定し、`write` を使う。
   - ダウンロード：`GET /files/{path}`。`readAllBytes` を使う。
   - 一覧：`GET /files?dir=...`。`listFiles` を使う。
   - 一時領域の例：`POST /imports/{name}`。受け取った内容をまず一時領域に書き、拡張子（`extension()`）を確かめてから、機能ID の領域へ移す。1 リクエストの中で完結させる。
B. アップロードとダウンロードの 2 つだけにする。
C. A に加えて、削除（`DELETE /files/{path}`）も入れる。
X. Other (please specify)

[Answer]: A

## Q3. [開発者] Spring Boot の版

A. Spring Boot 4.2.0 を使う（このマシンの Gradle のキャッシュにある最新）。Java 25 で動くことは、コード作成の段階で確かめる。動かない場合は、作業を止めて相談する。 — (Recommended) Java 25 にいちばん合いそうな新しい版で、オフラインでも試せるため。
B. 3 系（3.5 など）を使う。
X. Other (please specify)

[Answer]: A

## Q4. [開発者] 事例のビルドの置き方

A. `examples/spring-boot-sample/` に、自前の `settings.gradle.kts` と `build.gradle.kts` を置く。本体は `includeBuild("../..")` で取り込む。Wrapper はルートのものを使い、`./gradlew -p examples/spring-boot-sample build` で動かす。 — (Recommended) Wrapper を二重に持たずに済み、README に書いた取り込み方（includeBuild）の実例になるため。本体のビルドには一切手を入れずに済むため。
B. A と同じだが、`examples/spring-boot-sample/` にも Wrapper を置く（単独で動かせる）。
X. Other (please specify)

[Answer]: B

## Q5. [開発者] 事例のコードに掛ける検査

A. ライセンスヘッダ（Spotless、本体と同じ文面）と、`-Xlint:all -Werror` だけを掛ける。Error Prone・NullAway・JaCoCo は掛けない。本体の ArchUnit のルール（`NO_DIRECT_FILE_ACCESS`）は、事例のテストで適用する。 — (Recommended) 事例は読みやすさを優先するので、検査は最小限にするため。基盤を迂回していないことは、ArchUnit のルールで確かめられるため。
B. 本体と同じ検査（Error Prone・NullAway・JaCoCo を含む）をすべて掛ける。
C. 検査は掛けない。
X. Other (please specify)

[Answer]: B

## Q6. [開発者] 基底ディレクトリの置き場所

A. `application.yml` に基底ディレクトリのパスを書く（既定は事例のディレクトリの下の `build/` の中）。起動時に、なければ作る。テストでは JUnit の一時ディレクトリを使い、そのパスを設定に渡す。 — (Recommended) 基盤は基底ディレクトリがないと起動できないので、事例ではそれを用意する手順も見せる必要があるため。テストが実行環境を汚さないため。
B. 起動する前に、手でディレクトリを作る前提にする。
X. Other (please specify)

[Answer]: A

## Q7. [開発者] 例外の HTTP への変換

A. `@ControllerAdvice` で、Spring の `ProblemDetail`（RFC 9457 の形式）で返す。 — (Recommended) Spring の標準の形式で、利用側がそのまま真似できるため。基盤の例外をどう扱えばよいかを、1 か所で示せるため。
   - `InvalidSpacePathException` → 400
   - `SpaceAccessDeniedException` → 403
   - `SpaceIoException` のうち、原因が「ファイルがない」→ 404、「既にある」→ 409、それ以外 → 500
   - 機能ID がない → 400
   - レスポンスの本文にファイルの実際のパスは出さない（原因のメッセージを返さない）。
B. 状態コードだけを返し、本文は空にする。
X. Other (please specify)

[Answer]: A

## Q8. [アーキテクト] 機能ID を URL の接頭辞で決めるときの URL の形（Q1 の回答 C の続き）

Q1 で、機能ID はエンドポイントごとに固定する（URL の接頭辞と機能ID の対応を設定に書く）と決まりました。Q2 のエンドポイント（`/files/{path}` など）と組み合わせるため、URL の形を決めます。

A. URL の先頭の 1 要素を接頭辞とし、`application.yml` に接頭辞と機能ID の対応を書く（例：`/ingest/...` → `ingest`、`/sftp-a/...` → `sftp-a`）。Filter が接頭辞から機能ID を決めて束縛する。エンドポイントは `/{接頭辞}/files/{path}`、`/{接頭辞}/files?dir=...`、`/{接頭辞}/imports/{name}` の形にする。設定にない接頭辞は 404 にする。 — (Recommended) Q1 の「接頭辞と機能ID の対応を設定に書く」をそのまま形にでき、コントローラは 1 つで済むため。機能ID の決め方が Filter と設定の 2 か所にまとまり、実際のアプリへの置き換え方も示しやすいため。
B. コントローラごとに機能ID を固定する（例：`IngestController` は `ingest` 専用で、`/ingest/...` を受け持つ）。対応は設定ではなくコードに書く。
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- 機能ID の受け取り方（Q1・Q8）：URL の先頭の 1 要素を接頭辞とし、`application.yml` に接頭辞と機能ID の対応を書く（例：`/ingest/...` → `ingest`）。Filter が接頭辞から機能ID を決めて束縛する。設定にない接頭辞は 404。コントローラは 1 つ。
- エンドポイント（Q2）：`PUT /{接頭辞}/files/{path}`（`write`、`overwrite` はクエリ）、`GET /{接頭辞}/files/{path}`（`readAllBytes`）、`GET /{接頭辞}/files?dir=...`（`listFiles`）、`POST /{接頭辞}/imports/{name}`（一時領域に書き、拡張子を確かめてから機能ID の領域へ移す。1 リクエストで完結）。
- Spring Boot の版（Q3）：4.2.0。Java 25 で動くことはコード作成で確かめ、動かなければ止めて相談する。
- ビルドの置き方（Q4）：`examples/spring-boot-sample/` に自前の `settings.gradle.kts`・`build.gradle.kts` と Wrapper を置き、単独で動かせるようにする。本体は `includeBuild("../..")` で取り込む。
- 検査（Q5）：本体と同じ検査をすべて掛ける（Error Prone、NullAway、`-Xlint:all -Werror`、Spotless のライセンスヘッダ、JaCoCo）。テストで ArchUnit の `NO_DIRECT_FILE_ACCESS` を適用する。
- 基底ディレクトリ（Q6）：`application.yml` に書き（既定は事例の `build/` の中）、起動時になければ作る。テストは JUnit の一時ディレクトリを使う。
- 例外（Q7）：`@ControllerAdvice` で `ProblemDetail`。パスの規則違反 400、権限なし 403、ファイルがない 404、既にある 409、それ以外 500。本文に実際のパスを出さない。

- Looks correct
- Request changes

[Answer]: Looks correct
