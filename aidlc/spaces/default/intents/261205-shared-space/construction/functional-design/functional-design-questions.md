# Functional Design — 確認事項

要件（`inception/requirements-analysis/requirements.md`）で、共用領域の振る舞いはほぼ決まっています。この作業では Units Generation と Domain Design を飛ばしたので、既存のコードの構造（コード知識ベース `aidlc/spaces/default/codekb/java-file-space-manager/`）を部品の設計として扱います。

ここでは、要件で設計に送った点のうち、ご判断が要るものだけを確認します。各問に、私の推奨（Recommended）とその理由を付けています。

判定の順序（拒否を先に置く場所）、`switch` と `instanceof` の直し方、`FileSpaces` での保持のしかたは、要件と既存のコードから一意に決まるので、質問にせず設計に書きます。

## Q1. [アーキテクト] `FileSpacesConfig` の形

`FileSpacesConfig` は、いま 3 つの要素を持つ record です。

A. record の要素に `sharedSpaces`（`List<SharedSpaceDefinition>`）を 4 つ目として加える。正準コンストラクタは 4 引数になる。いまの 3 引数のコンストラクタは、共用領域を空にして 4 引数へ委ねる補助のコンストラクタとして残す。 — (Recommended) record のまま値として扱え、取得口 `sharedSpaces()` も record が作るため。既存の 3 引数の呼び出しは変更なしで動く（NFR2）。
B. record をやめて、ビルダーで組み立てる形に変える。
X. Other (please specify)

[Answer]: A

## Q2. [アーキテクト] 許可する機能ID の受け取り方

A. `SharedSpaceDefinition` の `functionIds` は `Set<String>` で受け、`Set.copyOf` で不変にする。null の要素は拒否する。 — (Recommended) 許可は「含まれるかどうか」だけを見るので、集合が意味に合うため。重複を書いても害がないため。
B. `List<String>` で受け、重複があれば `IllegalArgumentException` で拒否する（設定の書き間違いを見つけやすい）。
X. Other (please specify)

[Answer]: A

## Q3. [アーキテクト] 拒否のときの例外のメッセージ

許可されていない機能ID が共用領域を操作したときに、`SpaceAccessDeniedException` のメッセージに何を書くかです。

A. 共用領域の ID と、いまの機能ID だけを書く。許可されている機能ID の一覧は書かない。 — (Recommended) メッセージはログや応答に出うるので、権限の構成を漏らさないため。原因の調査には、設定を見れば足りるため。
B. 許可されている機能ID の一覧も書く（調査しやすい）。
X. Other (please specify)

[Answer]: A

## Q4. [開発者] 事例の設定で、許可する相手をどう書くか

事例は、URL の接頭辞（`ingest` など）から機能ID を決めています。

A. 事例の `application.yml` の共用領域の定義には、基盤と同じく機能ID を書く（`function-ids: [...]`）。 — (Recommended) 基盤の設定の形にそのまま対応し、事例が「基盤の設定をどう書くか」の例になるため。
B. 接頭辞を書き、事例の側で機能ID に変換する。
X. Other (please specify)

[Answer]: A

## Q5. [開発者] 事例で、未定義の共用領域を 404 にする方法

要件 FR6.3 で、`sharedSpace(id)` の時点の拒否は 404、その後の操作の時点の拒否は 403 にすると決めました。

A. コントローラで、`sharedSpace(id)` が投げた `SpaceAccessDeniedException` を捕まえて、404 の `ResponseStatusException` にする。基盤は変えない。 — (Recommended) 基盤の API を増やさずに済み、出し分けが 1 か所にまとまるため。
B. 基盤に「未定義の領域」を表す例外の型（`SpaceAccessDeniedException` の下位の型）を加え、事例はその型で 404 にする。
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
