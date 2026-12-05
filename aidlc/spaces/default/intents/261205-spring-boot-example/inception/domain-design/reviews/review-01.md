## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-05T02:14:33Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261205-spring-boot-example/inception/domain-design/components.md > FileController behaviour（POST /{p}/imports/{name}）、decisions.md > ADR-002 | 一時領域から機能ID の領域への move が転送ルールなしで通ることは、基盤のコードで確認できた（DefaultFileSpaceManager#checkTransfer の手順④で一時領域を現在の機能ID に置き換え、手順⑤で同じ ID どうしを許可する）。ただしこれが成り立つのは、移動先が現在束縛されている機能ID の領域のときだけである。設計は「機能ID の領域の imports/{name}」と書くのみで、移動先の取り方が決まっていない。URL の接頭辞から別の FunctionSpace を作ると、転送ルールがなく 403 になる。「転送ルールが要らない」ことは事例の見せ場なのに、設計に根拠が書かれていない。 | FileController の記述に、移動先は `manager.currentSpace()` から取ることと、一時領域と現在の機能ID の領域の間は転送ルールが要らないこと（基盤の checkTransfer の規則）を書く。YAML に転送ルールを書かないことも、決定として残す。 | New |
| R-02 | Minor | aidlc/spaces/default/intents/261205-spring-boot-example/inception/domain-design/decisions.md > ADR-004、components.md > BaseDirectoryInitializer | ArchUnit のルール NO_DIRECT_FILE_ACCESS は、基盤の 2 パッケージ（cherry.filespace、cherry.filespace.config）の外のクラスで、禁止型への依存を調べる。事例のパッケージ cherry.filespace.example は完全一致の外にあるので、ルールは事例に効く。クラス単位の ImportOption での除外は成り立つ。ただし、ネストしたクラス、匿名クラス、ラムダを持つクラスは、コンパイルで `BaseDirectoryInitializer$1` のような別のクラスファイルになる。完全修飾名の完全一致で除外すると、これらが除外から漏れて違反になる。また、除外するクラスの形（Spring の Bean か、静的なユーティリティか）も決まっていない。 | ImportOption の除外は、クラス名の完全一致ではなく、`BaseDirectoryInitializer` とその内部クラスを含む一致（名前が `BaseDirectoryInitializer` または `BaseDirectoryInitializer$` で始まる）にする。BaseDirectoryInitializer の形も、設計で 1 つに決める。ADR-004 に「小さく保つ。ネストした型を持たせない」を足すのもよい。 | New |
| R-03 | Minor | aidlc/spaces/default/intents/261205-spring-boot-example/inception/domain-design/components.md > SampleProperties、FileSpacesConfiguration | 基盤の FileSpacesConfig は構築時に、基底ディレクトリ `app` が必須であること、同じ基底ディレクトリの中で領域のルートが重ならないこと（サブパスが空だと全領域と重なる）を検査する（FileSpacesConfig の検証）。また FileSpaces#initialize は、基底ディレクトリが存在しなければ IllegalArgumentException を投げる。設計の起動時検査は接頭辞と機能ID の対応だけで、`app` が必須であることと、一時領域と機能ID 領域のサブパスを分けることが、既定値の設計として書かれていない。既定値を誤ると、起動時の失敗が基盤の例外のまま出る。なお、一時領域を `@temp` というキーではなく専用の属性（tempSpace）で受ける設計は、YAML で `@` が行頭に来られない問題とマップのキーの結合規則を避けられるので、適切である。 | SampleProperties の既定値に、基底ディレクトリ `app` と、機能ID ごと・一時領域ごとの重ならないサブパスを含めると明記する。基盤の IllegalArgumentException を、事例の起動失敗のメッセージとして読めるかどうかも、コード生成で確かめる。 | New |
| R-04 | Minor | aidlc/spaces/default/intents/261205-spring-boot-example/inception/domain-design/decisions.md > ADR-001 悪い点、components.md > FunctionIdFilter、ApiExceptionHandler | 「Filter の中の失敗には @ControllerAdvice が効かない」ので 404 を Filter で自分で書く、という前提は正しいが、書き方が決まっていない。Spring Boot 4 の Jackson 3 の JsonMapper を使うのか、HandlerExceptionResolver に委ねるのか（委ねれば ApiExceptionHandler の ProblemDetail の作り方を共有できる）が未定である。また、OncePerRequestFilter は既定ではエラーディスパッチ（/error）で動かない。束縛の外で処理が動く経路はこの 1 つだけで、事例はファイルを触らないので実害はないが、ADR-005 の「束縛なし」は実際にはほぼ到達しない。 | 404 の本文の作り方を 1 つに決める（ProblemDetail を共有できる方を勧める）。ADR-005 に、束縛なしはエラーディスパッチ（/error）など Filter の外の経路でだけ起きることを書く。 | New |
| R-05 | Minor | aidlc/spaces/default/intents/261205-spring-boot-example/inception/domain-design/components.md > FileController behaviour（{path} は複数の階層を受け） | 複数の階層を受けるには、Spring MVC では `{*path}` を使う。値は先頭に `/` が付いて渡るため、そのまま SpacePath に渡すと、基盤の検証で InvalidSpacePathException（400）になる。先頭の `/` を取る処理が設計にない。`GET /{p}/files` と `GET /{p}/files/{*path}` の振り分けも決まっていない。 | `{*path}` を使うことと、先頭の `/` を取ってから SpacePath に渡すことを書く。一覧（`dir` の既定は領域のルート）との URL の振り分けも明記する。 | New |
| R-06 | Minor | aidlc/spaces/default/intents/261205-spring-boot-example/inception/domain-design/components.md > ApiExceptionHandler behaviour | SpaceAccessDeniedException は、機能ID が束縛されていない場合のほか、一時領域（@temp）が設定されていない場合（createTempSpace）にも投げられる。後者は設定の誤りなのに、設計の表では 403 になる。事例は @temp を必ず定義するので到達しにくいが、ADR-005 の「サーバ側の誤りは 500」の考え方と一貫していない。 | 到達しないことを前提として注記する。または、FileSpacesConfiguration の起動時の検査に「一時領域が定義されていること」を加える。 | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| なし（このステージの検証ツールは定義されていない。トレーサビリティのセンサーは合格と報告されている） | 該当なし | 基盤のソースを直接読んで確かめた。ExecutionContext.FUNCTION_ID は ScopedValue で、isBound() は DefaultFileSpaceManager が自身でも使っている。FileSpaces#initialize は基底ディレクトリがないと IllegalArgumentException を投げ、領域のルートは自分で作る。@RestControllerAdvice は DispatcherServlet の中で動くので、Filter の ScopedValue の範囲に入る。 |

### Summary

設計は、基盤のコードと整合している。Critical と Major の指摘はない。確かめたのは次の点である。Filter での ScopedValue の束縛と、@RestControllerAdvice が束縛の内側で動くこと。ADR-005 の isBound() による見分け。一時領域から機能ID の領域への move に転送ルールが要らないこと。ArchUnit のルールが事例のパッケージに効き、クラス単位の除外が成り立つこと。残る 6 件はいずれも Minor で、コード生成の前に決めておくと手戻りが減る。
