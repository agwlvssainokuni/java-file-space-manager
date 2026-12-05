## Review

**Verdict:** READY
**Reviewer:** aidlc-product-lead-agent
**Date:** 2026-12-05T02:09:39Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261205-spring-boot-example/inception/requirements-analysis/requirements.md > FR3.1、FR2.1、FR2.2 | 接頭辞と機能ID の対応が、領域の定義と食い違ったときの扱いが書かれていない。たとえば、対応先の機能ID が `spaces` に定義されていない場合、接頭辞が重複している場合、複数の接頭辞が同じ機能ID を指す場合である。基盤は未定義の機能ID を `SpaceAccessDeniedException` で拒否するので（`api-documentation.md`、`FileSpaceManager#space` の行）、FR5.1 の表では 403 になる。つまり設定の誤りが、起動時ではなく最初のリクエストで 403 として現れる。FR2.2 は「省略された値で起動に失敗しない」ことだけを求めている。 | 対応の整合性をどう扱うかを決めて書く。たとえば「領域に定義のない機能ID を指す対応は起動時に失敗させる」「接頭辞の重複は起動時に失敗させる」、または「検査しない（理由つきの前提）」のいずれかを要件にし、受け入れ条件に加える。 | Resolved (reviewer) |
| R-02 | Major | aidlc/spaces/default/intents/261205-spring-boot-example/inception/requirements-analysis/requirements.md > FR3 受け入れ条件、FR6.1 | この事例の中心の価値は「機能ID ごとに領域が分かれる」ことだが、受け入れ条件は「その機能ID の領域を操作する」とだけあり、確かめ方が決まっていない。FR6.1 の試験項目にも、2 つの接頭辞で同じパスに書いたとき別々のファイルになること、片方の接頭辞から他方のファイルが見えないことが入っていない。これが入っていないと、束縛が効いていない実装（たとえば常に同じ機能ID に束縛する実装）でもテストが通る。 | FR3 の受け入れ条件と FR6.1 に、2 つの接頭辞を使った分離の確認を加える。例：「`/a/files/x` に書いたファイルは、`/b/files/x` では 404 になる」。 | Resolved (reviewer) |
| R-03 | Minor | aidlc/spaces/default/intents/261205-spring-boot-example/inception/requirements-analysis/requirements.md > FR5.1 の表 | 表にない例外の場合が、500 に落ちるのか未定義かが分からない。コードに由来する例は 3 つある。(1) `listFiles` の対象がディレクトリでない（原因は `NotDirectoryException`。所見は 400 か 409 としている）。(2) `readAllBytes` の上限超え（原因は素の `IOException` で、型では区別できない）。(3) 通常のファイルでないものを `GET` したときの `SpaceAccessDeniedException`（403 になる）。さらに、機能ID 未束縛の `SpaceAccessDeniedException` はサーバ側の誤りだが、表では 403 のままである。 | 表に「上の表にない例外は 500」と明記するか、(1) から (3) の扱いを 1 行ずつ決める。未束縛の 403 は、設計に送る点として §5 に書く。 | Resolved (reviewer) |
| R-04 | Minor | aidlc/spaces/default/intents/261205-spring-boot-example/inception/requirements-analysis/requirements.md > FR3.3、FR5.1 | 設定にない接頭辞の 404 は Filter で返すことになる（FR3.2）。`@ControllerAdvice` は Filter の中の失敗には効かないので、この 404 の本文が `ProblemDetail` になるのか、本文にパスが含まれないのかが、要件からは読み取れない。`/` や `/error` のように、接頭辞がない・対応の対象外のリクエストの扱いも書かれていない。受け入れ条件は「表のとおりの状態コード」としか言っていない。 | FR3.3 に「404 の本文も `ProblemDetail` で、実際のパスを含まない」と書く。接頭辞を持たない URL（`/`、`/error` など）を 404 にするかどうかも、1 行で決める。 | Resolved (reviewer) |
| R-05 | Minor | aidlc/spaces/default/intents/261205-spring-boot-example/inception/requirements-analysis/requirements.md > FR4.1、FR4.2、FR6.1 | `{path}` が複数の階層（`a/b/c.txt`）を取れるかが書かれていない。コード上、`write` は親ディレクトリを作る（`DefaultFileSpaceManager#write`）ので、複数階層の受け付けが自然だが、Spring MVC の既定では `{path}` は 1 要素しか受けない。URL のエンコード（`%2e%2e` など）をデコードしてから `SpacePath` に渡す点（README L140 の注意）も要件にない。FR6.1 の「`..` を含むパスで 400」も、MockMvc がパスを正規化するかどうかで、再現のしかたが変わる。 | 複数階層を受けるかどうかと、デコード後の値を基盤に渡すことを FR4 に 1 行で書く。FR6.1 の 400 の試験では、どの URL の形で `..` を送るかを例示する。 | Resolved (reviewer) |
| R-06 | Minor | aidlc/spaces/default/intents/261205-spring-boot-example/inception/requirements-analysis/requirements.md > NFR1、FR1.3 | 版が動かない場合は止めて相談する、という手当は FR1.3 にあるが、NFR1 の検査（Error Prone、NullAway、`-Werror`）が Spring Boot 4.2.0 のクラスや Java 25 の組み合わせで通らない場合の手当がない。「検査を緩めない」とだけあるので、通らないときに実装者が判断できない。 | NFR1 に、「通らない場合は FR1.3 と同じく、止めて相談する。個別の除外は本人の承認を得る」といった扱いを書く。 | Resolved (reviewer) |
| R-07 | Minor | aidlc/spaces/default/intents/261205-spring-boot-example/inception/requirements-analysis/requirements.md > FR4.1、FR4.4 | リクエストの本文の大きさの扱いが書かれていない。`write` は `byte[]` で受けるので、本文全体をメモリに載せる。空の本文、大きな本文（Spring の既定の上限、`readAllBytes` の上限）を、要件として扱うか、対象外として理由つきで書くかが決まっていない。FR4.4 の拡張子検査も、拡張子がないファイル名（`extension()` が空文字を返す）が許可リストに含まれるかが書かれていない。 | 本文の大きさは「事例は上限を設けない。大きなファイルは対象外」のように前提として書く。拡張子がない場合は、400 にする、と FR4.4 に 1 行で明記する。 | Resolved (reviewer) |

> R-01 Reviewer note: FR2.5 を追加。対応先の機能ID が領域の定義にない場合は起動を失敗させ、複数の接頭辞が同じ機能ID を指すことは認める。受け入れ条件と FR6.1 のテスト項目にも入っている。

> R-02 Reviewer note: FR3 の受け入れ条件に、2 つの接頭辞で同じパスに書くと別のファイルになり、片方で書いたファイルはもう片方で 404 になる条件を追加。FR6.1 にも、2 つの接頭辞で確かめるテストがある。

> R-03 Reviewer note: FR5.1 の表に「それ以外の SpaceIoException」と「表にない例外」の 500 の既定を明記。束縛なしの扱いは §5 で設計に送っており、事例の要件としては足りる。

> R-04 Reviewer note: FR3.3 で、Filter の 404 の本文を ProblemDetail にし、実際のパスを含めないと決めた。接頭辞のない URL も 404 と明記。受け入れ条件にも入っている。

> R-05 Reviewer note: FR4 の冒頭で、複数階層のパス、URL のデコード後に SpacePath へ渡すこと、検証は基盤に任せることを明記。FR6.1 で、`..` のテストはエンコードした `%2e%2e` で送ると決めた。

> R-06 Reviewer note: NFR1 に、検査が通らない場合は作業を止めて相談する、個別に外すには承認と理由の記録が要る、と明記。

> R-07 Reviewer note: FR4.4 で、拡張子がない場合を 400 とした。本文の大きさは §5 で、独自の上限を設けず Spring の既定に従い、README に書くと決めた。

### Summary

前回の指摘 R-01〜R-07 はすべて要件に反映されており、開発者が追加の確認なしに設計へ進める状態である。各要件に合否の基準があり、残る論点（束縛なしの扱い、起動時のディレクトリ作成と ArchUnit の例外）は §5 で設計に送られている。
