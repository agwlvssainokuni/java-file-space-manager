## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-05T00:35:24Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261205-license-header-coverage/construction/functional-design/rules.md > BR1.4、functional-spec.md > WF1 手順 3 と「ヘッダの形」 | 「ヘッダと本文の間の空行 1 行は Spotless の既定」と書いてあるが、これは誤り。Spotless 4.12.0 の LicenseHeaderStep（ソース確認済み）は、ヘッダ文字列の末尾に改行が 1 つ無ければ 1 つ足すだけで、空行は足さない。結果は「ヘッダ文字列 + 区切りに当たった行から後ろ」になる。ヘッダ定数が「 */」の行で終わると、spotlessApply は「 */」の直後に package 行が続く形を作る。さらに、すでに空行があるファイルに対しても、年を取り出したあとにヘッダ + 本文へ組み直すので空行が消え、spotlessCheck が失敗する。仕様どおりに実装すると、WF1 手順 3〜4 の想定（ヘッダと空行 1 行だけの差分）と食い違い、FR1.5 の「空行 1 行は認める」とも合わない。 | ヘッダ定数の末尾に空行 1 行を含める（本文は「 */」で終わり、そのあとに空行 1 行がある文字列にする）と明記する。BR1.4、WF1 手順 3、「ヘッダの形」の説明を「空行はヘッダ定数の一部」に直す。WF3 の確認に「spotlessApply 後の差分が、ヘッダと空行 1 行だけであること」を加える。 | New |
| R-02 | Minor | aidlc/spaces/default/intents/261205-license-header-coverage/construction/functional-design/rules.md > BR1.3、functional-spec.md > 「対象と区切り」の表 | Spotless は区切りの正規表現の先頭に行頭記号を 1 つ付けるだけ（「行頭記号 + 区切り」をそのまま正規表現にする）。「package 」「import 」「/**」「@」を選択肢でつないだだけの文字列だと、行頭記号は最初の選択肢にしか効かず、「import 」と「@」は行の途中でも当たる。今のソースは先頭行が package か /** なので実害は出ないが、仕様の「行の先頭が…」と実際の動きが一致しない。kotlinGradle の例（先頭が否定の先読み）は、行頭記号が二重になるだけで動く。 | 区切りを、選択肢全体をかっこで囲んだ形（パッケージ行、import 行、Javadoc の開始、アノテーションの 4 つを 1 つのかっこにまとめる）で書くと明記し、Spotless が行頭記号を自動で足すことも注記する。 | New |
| R-03 | Minor | aidlc/spaces/default/intents/261205-license-header-coverage/construction/functional-design/functional-spec.md > 「ヘッダの形」、rules.md > BR1.1 | ヘッダ定数を Kotlin の文字列で書くと、「$YEAR」は文字列テンプレートとして解釈され、コンパイルエラーになる（変数 YEAR がないため）。仕様はこの落とし穴に触れていない。 | 定数では「$YEAR」をエスケープして書く（たとえば 1 文字目をバックスラッシュで打ち消す）と注記し、Code Generation が迷わないようにする。 | New |
| R-04 | Minor | aidlc/spaces/default/intents/261205-license-header-coverage/construction/functional-design/traceability.json > upstream_ids、coverage | 要件の NFR1（clean build が警告なしで成功、既存のテストは全件合格）、NFR2（本体の実行時の依存は JSpecify だけ）、NFR3（環境と版の固定）が、上流の ID と対応表に載っていない。NFR3 はエラー表に、NFR4 は BR4.3 にあるが、NFR1 と NFR2 の確認手順（clean build と runtimeClasspath の確認）は機能仕様のどこにもない。 | traceability.json に NFR1〜NFR3 を加える。WF5 または別のワークフローに、clean build の成功とテスト全件合格、runtimeClasspath が JSpecify だけであることの確認を書く。 | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Spotless 4.12.0 LicenseHeaderStep のソース確認 | 区切りの先頭に行頭記号が付く。空行は自動では足されない。年は 4 桁なら保持される（updateYearWithLatest を使わない場合） | 年の混在を受け入れる設計（BR1.2）は正しい。空行の主張（BR1.4）は誤り。区切りの書き方は注意が必要 |
| 対象ファイルの先頭行の調査 | 全 Java ファイルの先頭は package か /** のどちらか（package-info 4 ファイルは /** で始まる）。Kotlin スクリプトは import と rootProject で始まる | 提案した区切りは、現在のすべてのファイルで本文の最初の行に当たる。package-info の Javadoc と @NullMarked は残る |
| JaCoCo と既存テストの相互作用の確認 | ArchUnit はクラスファイルをディスクから読む。NullAwayProbeTest は行番号に依存しない。JaCoCo のキャッシュには 0.8.16 がある。エージェントは jvmArgumentProviders として加わる | 仕様の共存（BR3.5）と includes の書き方（サブパッケージを含む）に問題はない。finalizedBy は test が失敗しても報告を作る |

### Summary

Critical は 0 件、Major は 1 件（空行は Spotless の既定ではなく、ヘッダ定数に含める必要がある）で、READY とする。区切りの書き方、`$YEAR` のエスケープ、NFR の対応表は、直してから Code Generation に進むのが望ましいが、ブロックはしない。
