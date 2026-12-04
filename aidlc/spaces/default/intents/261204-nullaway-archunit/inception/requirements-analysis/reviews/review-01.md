## Review

**Verdict:** READY
**Reviewer:** aidlc-product-lead-agent
**Date:** 2026-12-04T23:28:23Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261204-nullaway-archunit/inception/requirements-analysis/requirements.md > FR4.4 受け入れ条件「本体を対象にしたルールのテストは合格する」 | FR4.2 のルールは「基盤の 2 パッケージ以外」だけを対象にする。本体のクラスはすべてその 2 パッケージの中にあるので、本体を取り込んでも検査される対象は 0 件になり、必ず合格する。実際に `Files`、`toRealPath` などが本体で使われている（`PathGuard`、`DefaultFileSpaceManager`、`FileSpaces`）。このためリポジトリへの適用（Q1）は何も確かめておらず、Q1 で B を選んだ効果が見えない。 | 次のどちらかを書く。(a) 自己適用のテストが空の検査にならない条件を加える。例：基盤の外に置いたサンプル（FR4.4 の 2 つ目）を取り込んだときだけ違反が出ることを確かめ、本体のテストは「検査対象が 0 件でも合格する」ことを承知のうえで残す、と明記する。(b) 「本体への適用は回帰の見張りであり、現時点では検査対象が空である」と前提に書き、受け入れ条件の意味を正しく言い直す。 | New |
| R-02 | Major | aidlc/spaces/default/intents/261204-nullaway-archunit/inception/requirements-analysis/requirements.md > FR4.1、FR5.1、§5 前提、§6 対象外 | 利用側が `testImplementation(testFixtures(...))` で取り込む前提だが、成果物の公開は対象外としているため、利用側がこの `testFixtures` をどう入手するか（Maven Local、複合ビルド、プロジェクト依存など）が決まっていない。FR5.1 の README に何を書くかも決まらない。また `api` 依存（FR1.1）には Gradle の `java-library` プラグインが要るが、現在の `build.gradle.kts` は `java` だけで、その追加が要件に出てこない。 | 利用側の取り込み方として、この作業で README に書く範囲（例：このリポジトリの Gradle 構成で `testFixtures(project(...))` を使う場合の例と、公開は別作業であること）を FR5.1 に明記する。`java-library` と `java-test-fixtures` の追加が必要なことは、NFR3 または FR1.1 に書く。 | New |
| R-03 | Minor | aidlc/spaces/default/intents/261204-nullaway-archunit/inception/requirements-analysis/requirements.md > FR4.2「直接使ってはならない」 | 「使う」が、メソッド呼び出し・フィールド参照・型としての依存（引数や戻り値に `java.io.File` を持つだけ）のどれを指すのか書かれていない。`Path` 型は持ってよいと書いているのと対になる `File` 型の扱いが曖昧で、設計・テストで解釈が割れる。`java.io.File` を引数に持つだけのサンプルが違反かどうかも判断できない。 | ArchUnit 上の検出の単位（呼び出し、フィールドアクセス、型への依存）を決め、`File` 型を持つだけの場合の扱いを 1 行で書く。 | New |
| R-04 | Minor | aidlc/spaces/default/intents/261204-nullaway-archunit/inception/requirements-analysis/requirements.md > FR4.3 | 「ルールの名前、違反したクラス、使った API が分かる説明」は、合否を機械的に判定できない書き方である。また、定数をいくつ公開するか（全体で 1 つか、分類ごとか）が決まっておらず、FR4.4 の「各分類について 1 件以上確かめる」の確かめ方が設計に委ねられている。 | 違反メッセージに含める文字列（ルールの名前と、違反したクラス名、API 名）をテストで確かめることを受け入れ条件に加える。公開する定数の構成（1 つか、分類ごとか）を決める。 | New |
| R-05 | Minor | aidlc/spaces/default/intents/261204-nullaway-archunit/inception/requirements-analysis/requirements.md > NFR3「Error Prone が Java 25 のツールチェーンで動くことを確かめる」、FR2.1、§5 前提 | Error Prone と NullAway が Java 25 で動かなかった場合の扱いが書かれていない。この作業の中心なので、実装の段階で止まるおそれがある。また testFixtures のコンパイルで Error Prone の標準チェックを有効にするか（FR2.1 は NullAway だけを無効、§5 は main と test のみ）が書かれていない。`-Werror` のもとでは Error Prone の警告もビルド失敗になる点も、FR3 では指摘の直し方しか書かれていない。 | Java 25 で動かない場合の方針（要確認として止める、など）を 1 行で書く。testFixtures での Error Prone の扱いを FR2.1 か §5 にそろえて書く。 | New |
| R-06 | Minor | aidlc/spaces/default/intents/261204-nullaway-archunit/inception/requirements-analysis/requirements.md > FR2.3 受け入れ条件 | 導入の効き目の確認が「一時的にコードを置いて元に戻す」手作業で、継続して確かめる手段にならない。 | 手作業の確認でよいなら、それを実施する担当の段階（Code Generation か Build and Test）と、結果の記録先を決める。あるいは自動化する。 | New |
| R-07 | Minor | aidlc/spaces/default/intents/261204-nullaway-archunit/inception/requirements-analysis/requirements.md > FR4.2 | 禁止の範囲は Q2 でそのとおりに確認済みだが、`java.util.zip.ZipFile`、`Scanner(File)`、`Class#getResourceAsStream`、`Path#getFileSystem`、`ProcessBuilder` など、ここに挙がっていない経路が残る。何を意図的に外したか書かれていない。 | 範囲外の経路があること（網羅は目指さない）を FR5.2 の考え方の記録に書く。 | New |

### Summary

要求の出典、確認事項との対応、受け入れ条件は概ね揃っており、実装に入れる水準である。ただし、リポジトリへの自己適用が検査対象 0 件の空の検査になる点と、利用側が `testFixtures` を入手する経路が決まっていない点は、承認の前に人が重みを判断してほしい。
