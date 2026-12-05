# 設計の決定記録（ADR）：Spring Boot への組み込みの事例

出典：`domain-design-questions.md`（Q1〜Q6）、`requirements.md`、コード知識ベースの所見。

## ADR-001：機能ID の束縛は Filter で行う

- **Context**：基盤は、機能ID を `ScopedValue`（`ExecutionContext.FUNCTION_ID`）で受け取る。`ScopedValue` は「ある処理の間だけ束縛する」形でしか使えない。要件では、機能ID を URL の接頭辞から決め、リクエストの処理全体で束縛する（FR3）。
- **Decision**：`OncePerRequestFilter` で接頭辞から機能ID を決め、`ScopedValue.where(...)` の中で `chain.doFilter` を呼ぶ。チェック例外は包んでから取り出し直す。対応のない URL は、Filter が `ProblemDetail` の 404 を返す。
- **Consequences**：
  - 良い点：コントローラと例外の変換を含む処理全体で束縛が効き、機能ID の決め方を差し替える場所が 1 か所になる。
  - 悪い点：Filter の中の失敗には `@ControllerAdvice` が効かないため、404 の本文を Filter で自分で書く必要がある。
  - 制約：非同期の処理（別のスレッド）には束縛が引き継がれないので、事例は同期の処理に限る。
- **Alternatives Rejected**：
  - `HandlerInterceptor`：前後に分かれた呼び出し（`preHandle` / `afterCompletion`）では `ScopedValue` を束縛できないため、成り立たない。
  - コントローラの各メソッドで束縛する案：束縛の漏れが起きやすく、例外の変換が束縛の外になるため。

## ADR-002：`FileSpaceManager` はコントローラの各メソッドで開いて閉じる

- **Context**：基盤の `FileSpaceManager` は処理単位ごとに開き、閉じたときに払い出した一時領域を消す。一時領域は、払い出したマネージャの中だけで有効である（所見）。
- **Decision**：コントローラの各メソッドで `FileSpaces#openManager()` し、try-with-resources で閉じる。
- **Consequences**：
  - 良い点：寿命がコードで一目で分かり、一時領域の例（FR4.4）が 1 メソッドの中で完結する。Spring 以外の利用者にも同じ書き方を示せる。
  - 悪い点：各メソッドに try の書き方が繰り返し出る。
- **Alternatives Rejected**：
  - リクエストスコープの Bean：寿命が Spring の仕組みに隠れ、事例として読み取りにくいため。
  - Filter で開いて属性に入れる案：Filter とコントローラの結びつきが強くなり、型の安全も失われるため。

## ADR-003：設定は事例側のプロパティの record から組み立てる

- **Context**：基盤の設定の record（`FileSpacesConfig` など）は、コンストラクタで null と空を拒否する。Spring のプロパティを直接割り当てると、省略した値が null になって起動に失敗しやすい（所見）。起動時には、接頭辞の対応の検査も要る（FR2.5）。
- **Decision**：
  - 事例側に、既定値付きの `@ConfigurationProperties` の record（`SampleProperties`）を置く。
  - `@Configuration`（`FileSpacesConfiguration`）で、次のことを行う。
    - 基盤の `FileSpacesConfig` を組み立てる。
    - 基底ディレクトリを用意させる。
    - 対応を検査する。
    - `FileSpaces` の Bean を作る。
- **Consequences**：
  - 良い点：既定値と検査が 1 か所にまとまり、設定の誤りは起動時に分かる。
  - 悪い点：設定の形を、事例と基盤で 2 つ持つことになる。
- **Alternatives Rejected**：基盤の record への直接の割り当ては、null の扱いと検査の置き場所に困るため採らなかった。

## ADR-004：起動時のディレクトリ作成を、ArchUnit のルールの唯一の例外にする

- **Context**：基底ディレクトリを作るにはファイル API が要る。これは、事例のテストで当てる `NO_DIRECT_FILE_ACCESS`（基盤の外でファイル API を使わない）に違反する。
- **Decision**：ディレクトリの作成を `BaseDirectoryInitializer` の 1 クラスにまとめる。ArchUnit のテストでは、独自の `ImportOption` でこのクラスだけを取り込みの対象から外す。理由はテストのコメントに書く。
- **Consequences**：
  - 良い点：基盤のルールをそのまま使える。例外がテストのコードに見える形で 1 か所にまとまる。
  - 悪い点：除外したクラスにファイル操作を足しても、ルールでは検出されない。そのため、このクラスは小さく保つ。
- **Alternatives Rejected**：
  - `archunit_ignore_patterns.txt`：例外がテストのコードから見えないため。
  - アプリの外でディレクトリを作る案：要件 FR2.3 を変えることになるため。

## ADR-005：機能ID が束縛されていない場合は 500 にする

- **Context**：機能ID が束縛されていない状態で基盤を呼ぶと、`SpaceAccessDeniedException` になる。そのまま変換すると、利用者の権限の問題と同じ 403 になる。
- **Decision**：例外の変換で、`ExecutionContext.FUNCTION_ID.isBound()` が偽のときの `SpaceAccessDeniedException` を 500 にする。
- **Consequences**：
  - 良い点：Filter の作りの誤り（事例の不具合）が、権限の問題と区別して見える。
  - 悪い点：例外の変換が、基盤の束縛の状態に依存する。
- **Alternatives Rejected**：403 のままにする案は、原因の切り分けを難しくするため採らなかった。

## ADR-006：1 つのパッケージに役割ごとのクラスを置く

- **Context**：事例は最小限で、利用者が全体を読んで真似ることが目的である。ArchUnit のルールの検査対象にするには、基盤のパッケージ（完全一致）の外に置く必要がある。
- **Decision**：`cherry.filespace.example` の 1 パッケージに 7 クラスを置く（`components.md`）。
- **Consequences**：
  - 良い点：1 か所で全体が読める。
  - 悪い点：規模が大きくなると、パッケージを分ける必要が出る。
- **Alternatives Rejected**：層ごとのパッケージ（`config`、`web`、`filter`）は、最小限の事例では読む場所が散らばるため採らなかった。

## ADR-007：事例は別のビルドにし、Wrapper も持たせる（要件で決定済み）

- **Context**：本体は「JSpecify 以外に依存しない」方針で、事例の依存（Spring Boot）を本体のビルドに入れたくない。要件で、事例は自前のビルドと Wrapper を持つと決めた（Q4）。
- **Decision**：`examples/spring-boot-sample/` に `settings.gradle.kts`・`build.gradle.kts`・Wrapper を置き、本体は `includeBuild("../..")` で取り込む。
- **Consequences**：
  - 良い点：本体のビルドと検査に影響しない。事例のディレクトリだけで動かせる。
  - 悪い点：
    - Wrapper を 2 つ持つので、Gradle の版の更新が 2 か所になる。
    - 本体の `spotlessCheck` は事例に届かないので、事例のビルドで同じ検査を設定する（NFR1）。
- **Alternatives Rejected**：ルートの Wrapper を `-p` で使う案（Q4 の A）は、本人の判断で採らなかった。
