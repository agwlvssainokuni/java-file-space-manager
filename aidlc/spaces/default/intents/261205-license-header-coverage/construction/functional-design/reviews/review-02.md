## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-05T00:40:51Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261205-license-header-coverage/construction/functional-design/rules.md > BR1.4、functional-spec.md > WF1 手順 3 と「ヘッダの形」 | 「ヘッダと本文の間の空行 1 行は Spotless の既定」と書いてあるが、これは誤り。Spotless 4.12.0 の LicenseHeaderStep（ソース確認済み）は、ヘッダ文字列の末尾に改行が 1 つ無ければ 1 つ足すだけで、空行は足さない。結果は「ヘッダ文字列 + 区切りに当たった行から後ろ」になる。ヘッダ定数が「 */」の行で終わると、spotlessApply は「 */」の直後に package 行が続く形を作る。さらに、すでに空行があるファイルに対しても、年を取り出したあとにヘッダ + 本文へ組み直すので空行が消え、spotlessCheck が失敗する。仕様どおりに実装すると、WF1 手順 3〜4 の想定（ヘッダと空行 1 行だけの差分）と食い違い、FR1.5 の「空行 1 行は認める」とも合わない。 | ヘッダ定数の末尾に空行 1 行を含める（本文は「 */」で終わり、そのあとに空行 1 行がある文字列にする）と明記する。BR1.4、WF1 手順 3、「ヘッダの形」の説明を「空行はヘッダ定数の一部」に直す。WF3 の確認に「spotlessApply 後の差分が、ヘッダと空行 1 行だけであること」を加える。 | Resolved (reviewer) |
| R-02 | Minor | aidlc/spaces/default/intents/261205-license-header-coverage/construction/functional-design/rules.md > BR1.3、functional-spec.md > 「対象と区切り」の表 | Spotless は区切りの正規表現の先頭に行頭記号を 1 つ付けるだけ（「行頭記号 + 区切り」をそのまま正規表現にする）。「package 」「import 」「/**」「@」を選択肢でつないだだけの文字列だと、行頭記号は最初の選択肢にしか効かず、「import 」と「@」は行の途中でも当たる。今のソースは先頭行が package か /** なので実害は出ないが、仕様の「行の先頭が…」と実際の動きが一致しない。kotlinGradle の例（先頭が否定の先読み）は、行頭記号が二重になるだけで動く。 | 区切りを、選択肢全体をかっこで囲んだ形（パッケージ行、import 行、Javadoc の開始、アノテーションの 4 つを 1 つのかっこにまとめる）で書くと明記し、Spotless が行頭記号を自動で足すことも注記する。 | Resolved (reviewer) |
| R-03 | Minor | aidlc/spaces/default/intents/261205-license-header-coverage/construction/functional-design/functional-spec.md > 「ヘッダの形」、rules.md > BR1.1 | ヘッダ定数を Kotlin の文字列で書くと、「$YEAR」は文字列テンプレートとして解釈され、コンパイルエラーになる（変数 YEAR がないため）。仕様はこの落とし穴に触れていない。 | 定数では「$YEAR」をエスケープして書く（たとえば 1 文字目をバックスラッシュで打ち消す）と注記し、Code Generation が迷わないようにする。 | Resolved (reviewer) |
| R-04 | Minor | aidlc/spaces/default/intents/261205-license-header-coverage/construction/functional-design/traceability.json > upstream_ids、coverage | 要件の NFR1（clean build が警告なしで成功、既存のテストは全件合格）、NFR2（本体の実行時の依存は JSpecify だけ）、NFR3（環境と版の固定）が、上流の ID と対応表に載っていない。NFR3 はエラー表に、NFR4 は BR4.3 にあるが、NFR1 と NFR2 の確認手順（clean build と runtimeClasspath の確認）は機能仕様のどこにもない。 | traceability.json に NFR1〜NFR3 を加える。WF5 または別のワークフローに、clean build の成功とテスト全件合格、runtimeClasspath が JSpecify だけであることの確認を書く。 | Resolved (reviewer) |

> R-01 Reviewer note: 空行をヘッダ定数の末尾に含める旨が BR1.4、「ヘッダの形」、WF1 手順 3 に入った。WF3 にも差分確認の行がある。Spotless 4.12.0 のソース（LicenseHeaderStep）では、ヘッダ末尾の改行だけを補い、空行は足さない。定数に空行を含める設計は実装と合う。

> R-02 Reviewer note: 区切りの 4 つの選択肢を 1 つのかっこでまとめると明記された。Spotless が先頭に行頭の記号を足すことも書かれている（ソースの `'^' + delimiter` と一致）。

> R-03 Reviewer note: 「ヘッダの形」と BR1.1 に `$YEAR` のエスケープが入った。

> R-04 Reviewer note: traceability.json に NFR1 から NFR3 が入り（BR4.4 へ対応）、WF6 に clean build と runtimeClasspath の確認がある。

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| なし（段階の定義にない） | - | 代わりに実物で確かめた。Spotless 4.12.0 のソースでは、区切りは先頭に行頭の記号を足した複数行モードの正規表現になり、見つからないと例外になる。現在の全 Java ファイルの先頭行は `package`、`import`、`/**` のどれかで、区切りに当たる。`settings.gradle.kts` の先頭行は `rootProject` で、`build.gradle.kts` は `import` で、kotlinGradle の区切りに当たる。`NullAwayProbeTest` は行番号に依存せず、診断に NullAway が含まれるかだけを見るので、プローブ用ソースにヘッダを足しても影響しない。 |

### Summary

前回の指摘 R-01 から R-04 はすべて反映され、新たに実装を失敗させたり要件を取りこぼしたりする欠陥は見つからなかった。区切りの正規表現、ヘッダ末尾の空行、対象の分け方は Spotless のソースと現在のファイル構成に合っている。Spotless と JaCoCo の版が Gradle 9.9 と Java 25 で動くかは実装時に確かめる前提で、NFR3 に従って止める手順がある。
