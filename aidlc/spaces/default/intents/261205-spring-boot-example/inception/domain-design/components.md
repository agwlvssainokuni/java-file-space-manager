# 構成要素の一覧：Spring Boot への組み込みの事例

事例アプリ（`examples/spring-boot-sample`、パッケージ `cherry.filespace.example`）の構成要素を書きます。基盤（`cherry.filespace`）は事例から見て外部のライブラリなので、構成要素ではなく外部の依存として扱います。

## Sources

- `inception/requirements-analysis/requirements.md`（FR1〜FR7、NFR1〜NFR4）
- `inception/domain-design/domain-design-questions.md`（Q1〜Q6。すべて推奨の A）
- コード知識ベース：`aidlc/spaces/default/codekb/java-file-space-manager/` の `architecture.md`、`component-inventory.md`、`api-documentation.md`、`code-quality-assessment.md`

```yaml
components:
  - name: SampleApplication
    summary: Spring Boot アプリを起動する。
    behaviour: >
      @SpringBootApplication の起点。@ConfigurationPropertiesScan で SampleProperties を有効にする。
      それ以外の処理は持たない。
    responsibilities:
      - アプリの起動
    depends_on: []
    dependents: []
    external_dependencies:
      - name: Spring Boot 4.2.0
        kind: other
        purpose: アプリの起動と Bean の管理
    entities: []

  - name: SampleProperties
    summary: application.yml の事例の設定を、既定値付きの record で受け取る。
    behaviour: >
      @ConfigurationProperties の record。省略された値には既定値を入れ、null を作らない（FR2.2）。
      持つ値は、基底ディレクトリ、領域の定義、一時領域、接頭辞と機能ID の対応、
      一時領域の例で許す拡張子。値の整合（対応先の機能ID が領域にあるか）はここでは見ず、
      FileSpacesConfiguration が起動時に検査する。
    responsibilities:
      - 事例の設定の受け取りと既定値
    depends_on: []
    dependents:
      - component: FileSpacesConfiguration
        interaction: 基盤の設定を組み立てるための値を読む
      - component: FunctionIdFilter
        interaction: 接頭辞と機能ID の対応を読む
      - component: FileController
        interaction: 一時領域の例で許す拡張子を読む
    external_dependencies: []
    entities:
      - name: FunctionPrefixMapping
        identifier: prefix
        attributes: [prefix, functionId]
      - name: ImportPolicy
        identifier: name
        attributes: [allowedExtensions]
      - name: SampleSpaceSettings
        identifier: name
        attributes: [baseDirectories, spaces, tempSpace]

  - name: BaseDirectoryInitializer
    summary: 基底ディレクトリを、なければ作る。
    behaviour: >
      起動時に、設定にある基底ディレクトリをファイル API で作る（FR2.3）。事例の中で、ファイル API を直接使う唯一のクラスである。
      ArchUnit のテストでは、独自の ImportOption でこのクラスだけを検査の対象から外す（ADR-004）。
      作れなければ、理由が分かるメッセージで起動を失敗させる。
    responsibilities:
      - 基底ディレクトリの作成
    depends_on: []
    dependents:
      - component: FileSpacesConfiguration
        interaction: FileSpaces を作る前にディレクトリを用意させる
    external_dependencies:
      - name: JDK のファイル API
        kind: other
        purpose: ディレクトリの作成（ArchUnit のルールの例外）
    entities: []

  - name: FileSpacesConfiguration
    summary: 設定から基盤の FileSpacesConfig を組み立て、FileSpaces の Bean を作る。
    behaviour: >
      @Configuration。SampleProperties から FileSpacesConfig（BaseDirectory、SpaceDefinition など）を組み立てる。
      起動時に、接頭辞と機能ID の対応を検査する（FR2.5）。対応先の機能ID が領域の定義になければ、
      理由が分かるメッセージで起動を失敗させる。複数の接頭辞が同じ機能ID を指すのは認める。
      BaseDirectoryInitializer でディレクトリを用意してから、FileSpaces#initialize で FileSpaces の Bean を作る。
    responsibilities:
      - 基盤の設定の組み立て
      - 起動時の対応の検査
      - FileSpaces の Bean の提供
    depends_on:
      - component: SampleProperties
        interaction: 設定の値を読む
        style: sync
      - component: BaseDirectoryInitializer
        interaction: 基底ディレクトリを用意させる
        style: sync
    dependents:
      - component: FileController
        interaction: FileSpaces の Bean を注入して使う
    external_dependencies:
      - name: cherry.filespace（基盤）
        kind: other
        purpose: FileSpacesConfig の組み立てと FileSpaces#initialize
    entities: []

  - name: FunctionIdFilter
    summary: URL の接頭辞から機能ID を決め、リクエストの処理の間 ScopedValue に束縛する。
    behaviour: >
      OncePerRequestFilter。URL の先頭の 1 要素を接頭辞とし、SampleProperties の対応から機能ID を決める（FR3.1）。
      対応がない、または接頭辞がない場合は、ProblemDetail（404、実際のパスを含まない）を自分で書いて返す（FR3.3）。
      対応があれば、ScopedValue.where(ExecutionContext.FUNCTION_ID, id) の中で chain.doFilter を呼ぶ（FR3.2、ADR-001）。
      チェック例外（IOException、ServletException）は包んでから取り出し直す。
      認証はしない。実際のアプリで機能ID の決め方を差し替える場所であることを、コメントに書く（FR3.4）。
    responsibilities:
      - 機能ID の決定
      - 機能ID の束縛
      - 対応のない URL の 404
    depends_on:
      - component: SampleProperties
        interaction: 接頭辞と機能ID の対応を読む
        style: sync
    dependents: []
    external_dependencies:
      - name: cherry.filespace（基盤）
        kind: other
        purpose: ExecutionContext.FUNCTION_ID（ScopedValue）
      - name: Spring MVC（Servlet）
        kind: other
        purpose: Filter の仕組み
    entities: []

  - name: FileController
    summary: 4 つのエンドポイントで、基盤の読み書き・一覧・一時領域の使い方を示す。
    behaviour: >
      @RestController。各メソッドで FileSpaces#openManager() し、try-with-resources で閉じる（ADR-002）。
      PUT /{p}/files/{path} は write、GET /{p}/files/{path} は readAllBytes、GET /{p}/files は listFiles を使う。
      POST /{p}/imports/{name} は、一時領域に書いてから拡張子（SpacePath#extension()）を確かめ、
      機能ID の領域の imports/{name} へ移す（FR4.4）。拡張子がない、または許していない場合は 400 を投げる。
      {path} は複数の階層を受け、URL をデコードした値を SpacePath に渡す。パスの検証は基盤に任せる（FR4）。
      本文は application/octet-stream のバイト列で受け、MultipartFile#transferTo は使わない。
      ファイル API は直接使わない（ArchUnit のルールの対象）。
    responsibilities:
      - 4 つのエンドポイント
      - リクエストごとの FileSpaceManager の開閉
    depends_on:
      - component: FileSpacesConfiguration
        interaction: FileSpaces の Bean を使う
        style: sync
      - component: SampleProperties
        interaction: 許す拡張子を読む
        style: sync
    dependents: []
    external_dependencies:
      - name: cherry.filespace（基盤）
        kind: other
        purpose: FileSpaceManager の read / write / list / move と一時領域
    entities: []

  - name: ApiExceptionHandler
    summary: 基盤の例外を、ProblemDetail の HTTP の応答に変える。
    behaviour: >
      @RestControllerAdvice。要件 FR5.1 の表のとおりに状態コードを決める。
      SpaceIoException は原因の型で分ける。ファイルがない（NoSuchFileException）は 404、既にある（FileAlreadyExistsException）は 409、
      ディレクトリでない（NotDirectoryException）は 400、それ以外は 500。
      SpaceAccessDeniedException は 403。ただし機能ID が束縛されていない場合は、サーバ側の誤りとして 500 にする（ADR-005）。
      InvalidSpacePathException と、許していない拡張子は 400。表にない例外は 500。
      本文に実際のパスや原因のメッセージを出さない（FR5.2）。
    responsibilities:
      - 例外から HTTP の応答への変換
    depends_on: []
    dependents: []
    external_dependencies:
      - name: cherry.filespace（基盤）
        kind: other
        purpose: 例外の型と ExecutionContext.FUNCTION_ID の束縛の有無
    entities: []
```

## Component Diagram

```mermaid
graph TD
  FileSpacesConfiguration -->|設定の値を読む| SampleProperties
  FileSpacesConfiguration -->|ディレクトリを用意させる| BaseDirectoryInitializer
  FunctionIdFilter -->|接頭辞の対応を読む| SampleProperties
  FileController -->|FileSpaces の Bean を使う| FileSpacesConfiguration
  FileController -->|許す拡張子を読む| SampleProperties
  SampleApplication
  ApiExceptionHandler
```

テキストでの説明：`FileSpacesConfiguration` は、設定（`SampleProperties`）を読み、`BaseDirectoryInitializer` にディレクトリを作らせてから、`FileSpaces` の Bean を作ります。`FunctionIdFilter` は、設定の対応から機能ID を決めます。`FileController` は、`FileSpaces` の Bean と許す拡張子を使います。`SampleApplication`（起動）と `ApiExceptionHandler`（例外の変換）は、ほかの構成要素を呼びません。

リクエストの流れは次のとおりです。
1. `FunctionIdFilter` が機能ID を束縛する。
2. その中で `FileController` が動く。
3. 例外が出れば `ApiExceptionHandler` が応答に変える。

## Component Summary

| Component | Purpose | Depends On | Dependents | Entities Owned |
|---|---|---|---|---|
| SampleApplication | 起動 | なし | なし | なし |
| SampleProperties | 設定の受け取りと既定値 | なし | FileSpacesConfiguration、FunctionIdFilter、FileController | FunctionPrefixMapping、ImportPolicy、SampleSpaceSettings |
| BaseDirectoryInitializer | 基底ディレクトリの作成 | なし | FileSpacesConfiguration | なし |
| FileSpacesConfiguration | 基盤の設定の組み立て、起動時の検査、FileSpaces の Bean | SampleProperties、BaseDirectoryInitializer | FileController | なし |
| FunctionIdFilter | 機能ID の決定と束縛、対応のない URL の 404 | SampleProperties | なし | なし |
| FileController | 4 つのエンドポイント | FileSpacesConfiguration、SampleProperties | なし | なし |
| ApiExceptionHandler | 例外の変換 | なし | なし | なし |

## Entity Ownership

| Entity | Owning Component | Identifier | Attributes | References |
|---|---|---|---|---|
| FunctionPrefixMapping | SampleProperties | prefix | prefix、functionId | なし |
| ImportPolicy | SampleProperties | name | allowedExtensions | なし |
| SampleSpaceSettings | SampleProperties | name | baseDirectories、spaces、tempSpace | なし |

## External Dependencies

| Component | Dependency | Kind | Purpose |
|---|---|---|---|
| SampleApplication | Spring Boot 4.2.0 | other | 起動と Bean の管理 |
| BaseDirectoryInitializer | JDK のファイル API | other | ディレクトリの作成（ArchUnit のルールの例外） |
| FileSpacesConfiguration | cherry.filespace（基盤） | other | FileSpacesConfig の組み立てと FileSpaces#initialize |
| FunctionIdFilter | cherry.filespace（基盤） | other | ExecutionContext.FUNCTION_ID |
| FunctionIdFilter | Spring MVC（Servlet） | other | Filter の仕組み |
| FileController | cherry.filespace（基盤） | other | 読み書き・一覧・移動・一時領域 |
| ApiExceptionHandler | cherry.filespace（基盤） | other | 例外の型と束縛の有無 |

## Rationale

| Component | 分けた理由 |
|---|---|
| SampleApplication | 起動だけを担う、Spring Boot の決まりの形 |
| SampleProperties | 設定の形（事例の都合）と、基盤の設定の形を分けるため。既定値を 1 か所にまとめる |
| BaseDirectoryInitializer | ファイル API を直接使う処理を 1 か所に閉じ込め、ArchUnit のルールの例外を 1 クラスに限るため（ADR-004） |
| FileSpacesConfiguration | 基盤への変換と起動時の検査という、起動時だけの関心を分けるため |
| FunctionIdFilter | 機能ID の決め方（実際のアプリで差し替える部分）を 1 か所にまとめるため（ADR-001） |
| FileController | リクエストごとの処理と、基盤の使い方の例を 1 か所で読めるようにするため |
| ApiExceptionHandler | 例外の変換を 1 か所にまとめ、利用者が真似しやすくするため |

**Alternatives Rejected**：
- 層ごとにパッケージを分ける案は、最小限の事例では読む場所が散らばるので採らなかった（ADR-006）。
- 束縛を Interceptor やコントローラで行う案は、ADR-001 を参照。
