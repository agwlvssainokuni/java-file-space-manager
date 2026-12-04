## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-04T23:48:00Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261204-nullaway-archunit/construction/functional-design/functional-spec.md > WF4 手順 1 と手順 4、ソースセット表（test 行）、BR4.7、BR4.8 | 取り込む対象の絞り方が決まっていない。本体（main）のクラスは `cherry.filespace` と `cherry.filespace.config` に、テストのクラスも同じ `cherry.filespace` と `cherry.filespace.config`（`FileSpacesConfigTest` など）にある。パッケージ名で取り込むと両方が入り、「本体のクラスだけ」（FR4.4 の 1）にならない。手順 4（ルールのクラス自身）も同様である。`cherry.filespace.archunit` をパッケージ名で取り込むと、testFixtures のクラスに加えて、同名パッケージにある test のクラスと、わざと違反させている `cherry.filespace.archunit.samples` が入る。サンプルは許可する 2 パッケージの完全一致の外にあるので、必ず違反が出て BR4.8 の確認が常に失敗する。 | WF4 に取り込み方を書く。例は次のとおり。本体は main の出力ディレクトリだけを取り込む（クラスの場所で絞る）。ルールのクラス自身は testFixtures の出力ディレクトリだけを取り込み、test のクラスと `samples` を含めない。あるいは、`samples` と test のクラスを除くパッケージ構成にする。BR4.7 と BR4.8 にも同じ条件を書く。 | Resolved (reviewer) |
| R-02 | Minor | aidlc/spaces/default/intents/261204-nullaway-archunit/construction/functional-design/functional-spec.md > WF1「Java 25 で動かない場合」と WF2 末尾の JVM 引数の段落 | WF1 は「JDK の内部 API にアクセスできない」を、実装を止めて本人に相談する事象（BR3.3）の例に挙げている。一方、WF2 は、テストの JVM に `--add-exports` と `--add-opens` を渡すのは通常の設定作業だとしている。Error Prone を JDK 17 以降で動かすには、本体のコンパイルにも同じ種類の JVM 引数が通常は要る。そのため、通常の設定で解決できる問題でも、Code Generation が BR3.3 の停止と読んでしまうおそれがある。 | BR3.3 と WF1 に、JVM 引数の追加（`--add-exports` と `--add-opens`）で解決できる場合は停止の対象にしない、と書く。停止の対象は、その設定をしても Error Prone か NullAway が起動しない場合に限る、と書く。 | Resolved (reviewer) |
| R-03 | Minor | aidlc/spaces/default/intents/261204-nullaway-archunit/construction/functional-design/functional-spec.md > WF2 手順 1 から 4（効き目の確認） | `javax.tools` で Error Prone と NullAway を動かすための引数が書かれていない。具体的には、`-Xplugin:ErrorProne`、`-XDcompilePolicy=simple`、`--should-stop=ifError=FLOW`、`-XepOpt:NullAway:AnnotatedPackages` または `JSpecifyMode` の渡し方、プラグインのクラスパスである。NullAwaySettings の「同じ値」をシステムプロパティで渡す形（文字列か、`-Xep` 引数の列か）も決まっていない。引数が足りないと、違反用ソースがエラーにならず（NullAway が動かず）、手順 4 が誤って失敗する。 | WF2 に、コンパイラ引数の最小の一式と、NullAwaySettings をテストへ渡す形（例：`-Xep` 系の引数をそのまま並べた 1 つのシステムプロパティ）を書く。本体のコンパイルが使う値と同じ文字列から作ることを明記する。 | Resolved (reviewer) |
| R-04 | Minor | aidlc/spaces/default/intents/261204-nullaway-archunit/construction/functional-design/functional-spec.md > WF2 手順 3 と手順 4 | 比較用ソースと違反用ソースを、同じパッケージ構成で別々にコンパイルする。しかし、`@NullMarked` を付ける場所（`package-info.java` かクラスへの付与か）と、2 つのソースのクラス名の関係が決まっていない。違反用ソースだけを `@NullMarked` のクラスにすると、手順 3 と手順 4 の差がテスト用の仕組みの差になり、確認の意味が弱くなる。 | 比較用ソースと違反用ソースは、`@NullMarked` の付け方と構成を同じにし、違いは null を返すメソッド 1 つだけにする、と書く。 | Resolved (reviewer) |
| R-05 | Minor | aidlc/spaces/default/intents/261204-nullaway-archunit/construction/functional-design/entities.md > ViolationSample の relationships（ForbiddenApi への N:1） | `allowed-path-only` のサンプルは、どの `ForbiddenApi` にも対応しない（違反なしのため）。しかし、関係は「ViolationSample → ForbiddenApi（N:1）」で、必須に見える。functional-spec.md の ER 図も同じ。 | 関係を 0..1 にするか、`allowed-path-only` だけが対応する ForbiddenApi を持たないことを書く。 | Resolved (reviewer) |

> R-01 Reviewer note: WF4 と BR4.7、BR4.8 が、パッケージ名ではなく出力ディレクトリとサンプルのクラス指定で取り込む形に改められた。1 件以上取り込めることの確認も加わり、test のクラスや samples が混ざらない。

> R-02 Reviewer note: WF1、WF2、BR3.3、エラー表のすべてで、JVM 引数（add-exports と add-opens）は通常の設定作業で停止の対象ではないと明記された。

> R-03 Reviewer note: WF2 に、コンパイラ引数の最小の一式と、設定を 1 か所で定義して 3 つのシステムプロパティで渡す方法が書かれた。

> R-04 Reviewer note: 比較用と違反用が、同じ構成で違いは戻り値の null だけと定められ、entities.md の制約とも一致した。

> R-05 Reviewer note: entities.md の ViolationSample と ForbiddenApi の関係が「N:0..1」になり、allowed-path-only は対応なしと明記された。functional-spec.md の ER 図も一致している。

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| なし | 該当なし | この段階には検証ツールの指定がない。ForbiddenApi は 13 件で、本文の件数と一致することを手で確かめた。 |

### Summary

前回の指摘 R-01 から R-05 はすべて設計に反映されており、Code Generation を止める新たな欠陥は見つからなかった。要件 FR1 から FR5 に対応する設計は、推測なしで実装できる水準にある。
