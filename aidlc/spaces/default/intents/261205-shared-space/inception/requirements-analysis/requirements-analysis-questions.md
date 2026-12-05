# Requirements Analysis — 確認事項

依頼は、機能ID の間で共用できる領域（共用領域）を足すことです。チャットで、次の考え方は確認済みです。
- 共用領域は ID で区別し、複数作れる。
- 設定で許可した機能ID だけが、自分の機能ID の領域と同じように読み書きできる。
- 共用領域と他の領域の間のコピー・移動は、自分の機能ID の領域と同じ判定にする（一時領域と同じく、いまの機能ID の領域とみなす）。

ここでは、コード知識ベースの所見（`code-quality-assessment.md` の「このワークフローに関わる所見」）でわかった決めどころを確認します。各問に、私の推奨（Recommended）とその理由を付けています。

## Q1. [アーキテクト] 共用領域の ID の名前空間

A. 機能ID と同じ名前空間にする。共用領域の ID は、機能ID・`@temp`・他の共用領域の ID と重ならないことを、設定の構築時に検査する。特別な接頭辞は付けない。`/` は使えない（機能ID と同じ）。 — (Recommended) いまの重複の検査をそのまま使えるため。例外のメッセージ（`SpacePath#toString` は種類を出さない）で、機能ID と共用領域を取り違えないため。
B. 別の名前空間にし、予約した接頭辞（例：`shared:`）で区別する。
X. Other (please specify)

[Answer]: A

## Q2. [アーキテクト] 設定の形

A. 共用領域の定義を、新しい record `SharedSpaceDefinition(id, baseDirectory, subPath, functionIds)` として分ける。`FileSpacesConfig` に共用領域の一覧を足す。いまの 3 引数のコンストラクタは残し、共用領域なしの設定として使えるようにする。 — (Recommended) 既存の `SpaceDefinition` を変えずに済み、いまの設定のコードとテストがそのまま動くため。共用領域だけが持つ「許可する機能ID」を、型ではっきり表せるため。
B. `SpaceDefinition` の種類を列挙型（機能ID・一時・共用）にし、許可する機能ID の集合を足す（公開の正準コンストラクタが変わり、既存のコードに影響する）。
X. Other (please specify)

[Answer]: A

## Q3. [アーキテクト] 許可する機能ID の検査

A. 許可する機能ID は 1 つ以上とし、どれも定義済みの機能ID でなければならない（`@temp` や共用領域の ID は不可）。違反は設定の構築時に `IllegalArgumentException` にする。 — (Recommended) 誰も使えない共用領域や、書き間違いの機能ID を起動時に見つけられるため。いまの `@temp` の検査と同じ流儀であるため。
B. 空も認める（使う機能ID がない共用領域を定義できる）。ほかは A と同じ。
X. Other (please specify)

[Answer]: A

## Q4. [アーキテクト] 許可ルール（転送のルール）に共用領域の ID を書けるか

A. 書けないようにする（`@temp` と同じく、設定の構築時に拒否する）。 — (Recommended) 共用領域は「いまの機能ID の領域」とみなして判定するので、共用領域の ID を書いたルールは意味を持たず、誤解のもとになるため。
B. 書けるようにする（共用領域を送り元・送り先とするルールを別に持つ）。
X. Other (please specify)

[Answer]: A

## Q5. [アーキテクト] 共用領域の中身を他の機能ID の領域へ渡せること

いまの判定のままだと、許可された機能ID は、自分の転送ルールを使って、共用領域の中身を他の機能ID の領域へコピー・移動できます。例：機能 A に「A → 外部連携の機能ID」のルールがあれば、A は共用領域のファイルをそこへ送れます。

A. これを仕様として認め、要件と文書に明記する。 — (Recommended) 「自機能ID 領域と同じ判定」というご意図どおりで、共用領域を使える機能ID は信頼された機能だから。
B. 認めない。共用領域から他の機能ID の領域への転送には、別のルール（共用領域ごと）を要求する。
X. Other (please specify)

[Answer]: A

## Q6. [アーキテクト] 許可されていない場合と、機能ID が束縛されていない場合

A. 許可されていない機能ID は、その共用領域のすべての操作（一覧を含む）とすべての転送を拒否する（`SpaceAccessDeniedException`）。機能ID が束縛されていない場合も、共用領域は使えない（機能ID の領域と同じ）。転送の判定では、許可されていない共用領域が絡んだら、許可ルールを見る前に拒否する。 — (Recommended) 共用領域は許可制なので、許可のない機能に何も見せないのが安全なため。転送の判定で先に拒否すると、設定の検査（Q4）に頼らない多重の防御になるため（所見 5 の穴を塞ぐ）。
B. 許可されていない機能ID にも、一覧だけは認める（他の機能ID の領域と同じ扱い）。
X. Other (please specify)

[Answer]: A

## Q7. [開発者] 共用領域のハンドルの取得

A. `FileSpaceManager` に `SharedSpace sharedSpace(String id)` を足す（抽象メソッド）。設定にない ID だけを拒否し、許可の判定は操作のときに行う（`space(functionId)` と同じ考え方）。手作りの `new SharedSpace(id)` でも操作でき、判定は操作のときに行う。 — (Recommended) 機能ID の領域と同じ考え方で、使い方を覚えやすいため。抽象メソッドの追加で利用者の独自実装が壊れる点は、前回（design-notes 14.7）と同じく受け入れる。
B. ハンドルの取得メソッドは足さず、`new SharedSpace(id)` だけで使う。
X. Other (please specify)

[Answer]: A

## Q8. [開発者] 同時の書き込み

A. 基盤ではロックを持たない。`write` とコピーはアトミックに確定し、同じファイルに同時に書けば最後に確定したものが残る。ディレクトリの付け替えの競合などの既知の限界は、共用領域では起きやすくなることを文書に書く。 — (Recommended) 基盤の責務を「安全な場所の提供」に絞り、排他はアプリの責務とするため。既存の領域と同じ動きで、覚えることが増えないため。
B. 共用領域にはロックの仕組みを用意する。
X. Other (please specify)

[Answer]: A

## Q9. [プロダクト] Spring Boot の事例アプリ

A. 今回は変えない（基盤の変更だけ）。共用領域の使い方は、基盤の README と design-notes で示す。 — (Recommended) 事例は「最小限」と決めて作ったため。基盤の変更が終わってから、必要なら別の作業で足せるため。
B. 事例にも、共用領域を使うエンドポイントを足す。
X. Other (please specify)

[Answer]: B

## Q10. [プロダクト] 事例に足す共用領域のエンドポイントの形（Q9 = B の追加の確認）

A. 既存のファイル API と同じ形で、共用領域用のエンドポイントを足す：`PUT` / `GET /{p}/shared/{sharedId}/files/{*path}`（書き込み・読み込み）と `GET /{p}/shared/{sharedId}/files?dir=`（一覧）。設定（`application.yml`）に共用領域を 1 つ定義し、2 つの接頭辞のうち片方だけを許可する。テストで、許可された機能は読み書きでき、許可されていない機能は 403 になること、未定義の共用領域は 404 になることを確かめる。 — (Recommended) 既存の API の形に揃うので、事例の読み手が「自分の領域と同じように使える」ことをそのまま見られるため。許可と拒否の両方を見せられるため。
B. A に加えて、共用領域と自分の領域の間のコピー・移動のエンドポイントも足す。
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
