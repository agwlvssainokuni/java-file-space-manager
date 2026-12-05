# Domain Design — 確認事項

事例アプリの組み込み方を、代わりの案と比べて決めます。何を作るかは要件定義（`requirements.md`）で決まっています。要件定義 §5 で設計に送った点と、組み込み方の骨組みだけを確認します。各問には、私の推奨（Recommended）とその理由を付けています。

## Q1. [アーキテクト] 機能ID を束縛する仕組み

A. Servlet の Filter（`OncePerRequestFilter`）にする。Filter が URL の接頭辞から機能ID を決め、`ScopedValue.where(ExecutionContext.FUNCTION_ID, id)` の中で、残りの処理（`chain.doFilter`）を呼ぶ。チェック例外（`IOException`、`ServletException`）は、包んでから取り出し直す。 — (Recommended) 束縛の範囲がリクエストの処理全体（コントローラと例外の変換を含む）になるため。要件定義（Q8）で決めた Filter のとおりで、差し替える場所が 1 か所にまとまるため。
B. `HandlerInterceptor` にする。ただし、`ScopedValue` は「この処理の間だけ束縛する」形でしか使えない。前後に分かれた `preHandle` / `afterCompletion` では束縛できないので、この案は成り立たない（比較のために挙げる）。
C. コントローラの各メソッドの中で、その都度束縛する。
X. Other (please specify)

[Answer]: A

## Q2. [アーキテクト] `FileSpaceManager` の開き方と閉じ方

基盤の `FileSpaceManager` は、処理単位ごとに開いて閉じます。閉じたときに、払い出した一時領域を消します。

A. コントローラの各メソッドで、注入した `FileSpaces` から `openManager()` し、try-with-resources で閉じる。 — (Recommended) 開いてから閉じるまでがコードで一目で分かり、一時領域の寿命（FR4.4）も読み取りやすいため。Spring の仕組み（リクエストスコープ）に頼らないので、Spring 以外の利用者にも同じ書き方を示せるため。
B. リクエストスコープの Bean（`@RequestScope`）にし、リクエストの終わりに Spring が閉じる。
C. Filter で開いてリクエストの属性に入れ、Filter の終わりに閉じる。
X. Other (please specify)

[Answer]: A

## Q3. [アーキテクト] 設定から Bean を作る方法

A. 事例の側に、既定値付きのプロパティの record（`@ConfigurationProperties`）を置く。`@Configuration` のクラスで、そこから基盤の `FileSpacesConfig` を組み立てる。同じクラスで、基底ディレクトリを作り（FR2.3）、接頭辞の対応を検査し（FR2.5）、`FileSpaces` の Bean を作る。 — (Recommended) 基盤の record に直接割り当てると、省略した値が null になって起動に失敗しやすいため（所見）。事例の設定の形を、利用者が読みやすく決められるため。
B. 基盤の record（`FileSpacesConfig` など）に、Spring のプロパティを直接割り当てる。
X. Other (please specify)

[Answer]: A

## Q4. [アーキテクト] 起動時のディレクトリ作成と ArchUnit のルール（要件定義 §5）

基底ディレクトリを作るにはファイル API が要ります。これは、事例のテストで当てる `NO_DIRECT_FILE_ACCESS` に違反します。

A. ディレクトリを作る処理を、1 つのクラス（例：`BaseDirectoryInitializer`）にまとめる。ArchUnit のテストでは、そのクラスだけを取り込みの対象から外す（独自の `ImportOption`）。外す理由はテストのコメントに書く。 — (Recommended) 基盤のルールはそのまま使えるため。例外がテストのコードに見える形で 1 か所にまとまり、利用者が真似るときにも分かりやすいため。
B. ArchUnit の無視の仕組み（`archunit_ignore_patterns.txt`）で、そのクラスの違反を無視する。
C. ディレクトリは、アプリの外（Gradle のタスクや起動の手順）で作る。要件 FR2.3（起動時になければ作る）を変えることになる。
X. Other (please specify)

[Answer]: A

## Q5. [アーキテクト] 機能ID が束縛されていないときの扱い（要件定義 §5）

A. 例外の変換で、機能ID が束縛されていない（`ExecutionContext.FUNCTION_ID.isBound()` が偽）ときの `SpaceAccessDeniedException` は、サーバ側の誤りとして 500 にする。 — (Recommended) Filter が必ず束縛する作りなので、起きたら事例の不具合であり、利用者の権限の問題（403）と区別すべきため。
B. 403 のままにする（基盤の例外どおり）。
X. Other (please specify)

[Answer]: A

## Q6. [アーキテクト] クラスとパッケージの分け方

A. 1 つのパッケージ（`cherry.filespace.example`）に、役割ごとのクラスを置く。 — (Recommended) 最小限の事例なので、1 か所で全体が読めるほうがよいため。`cherry.filespace.example` は基盤のパッケージ（完全一致）の外なので、ArchUnit のルールの検査対象になるため。
   - `SampleApplication`：起動
   - `SampleProperties`：設定
   - `FileSpacesConfiguration`：Bean の組み立て
   - `BaseDirectoryInitializer`：ディレクトリの作成
   - `FunctionIdFilter`：機能ID の束縛
   - `FileController`：エンドポイント
   - `ApiExceptionHandler`：例外の変換
B. 層ごとにパッケージを分ける（`config`、`web`、`filter` など）。
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- 束縛（Q1）：`OncePerRequestFilter` が URL の接頭辞から機能ID を決め、`ScopedValue.where(...)` の中で残りの処理を呼ぶ。チェック例外は包んでから取り出し直す。
- `FileSpaceManager`（Q2）：コントローラの各メソッドで `openManager()` し、try-with-resources で閉じる。
- 設定（Q3）：事例側の既定値付きプロパティの record から、`@Configuration` で `FileSpacesConfig` を組み立てる。基底ディレクトリの作成、接頭辞の対応の検査、`FileSpaces` の Bean の作成も同じクラスで行う。
- ArchUnit の例外（Q4）：ディレクトリの作成を `BaseDirectoryInitializer` にまとめ、ArchUnit のテストでは独自の `ImportOption` でそのクラスだけを外す。理由はテストのコメントに書く。
- 未束縛（Q5）：機能ID が束縛されていないときの `SpaceAccessDeniedException` は 500 にする。
- 構成（Q6）：`cherry.filespace.example` の 1 パッケージに 7 クラス（`SampleApplication`、`SampleProperties`、`FileSpacesConfiguration`、`BaseDirectoryInitializer`、`FunctionIdFilter`、`FileController`、`ApiExceptionHandler`）。

- Looks correct
- Request changes

[Answer]: Looks correct
