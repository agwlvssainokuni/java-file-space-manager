## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-05T00:03:40Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | src/testFixtures/java/cherry/filespace/archunit/FileSpaceArchRules.java > FORBIDDEN_PATH_CALL | Path#toFile と Path#toRealPath の検出は、呼び出しの対象の型が java.nio.file.Path と完全に一致する場合だけである。Path を継承した型の変数を通した呼び出しは、検出されない可能性がある。この限界は design-notes 12.5 の「検出の限界」に書かれていない。 | 「検出の限界」に、Path の継承型を通した toFile・toRealPath の呼び出しは対象外になりうる、と 1 行足す。ルールを広げる必要はない。 | New |
| R-02 | Minor | build.gradle.kts > compileJava の errorproneArgs と NullAwayProbeTest | NullAway の効き目の確認は、nullAwayArgs と同じ値で小さなソースをコンパイルして確かめる。本体の compileJava が実際にその引数を使っているかは、このテストでは確かめられない。引数を compileJava に渡す行を外した場合、テストは合格したままになる。共有する値は 1 か所で、現状の設定は正しく、README も正しい。 | 対応は任意。気になる場合は、compileJava に渡す行が nullAwayArgs を使っていることをコメントで明記するか、レビューで見る点として設計メモに残す。 | New |
| R-03 | Minor | src/test/java/cherry/filespace/archunit/FileSpaceArchRulesTest.java > mainClassesHaveNoViolation | 回帰の見張りは、本体のクラスがすべて許可するパッケージにあるので、検査対象が 0 件で合格する。非空の取り込みは確かめているが、検査が実際に走ることは確かめていない。これは BR4.6、BR4.7 の設計どおりで、コメントにも書かれている。 | 対応は不要。基盤の外のパッケージを本体に加えるときに、この見張りの意味を見直す。 | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| ./gradlew test --offline --rerun-tasks（archunit と NullAwayProbeTest に絞る） | 成功。FileSpaceArchRulesTest は 12 件、NullAwayProbeTest は 1 件で、失敗とスキップは 0 | 計画と、コード作成のまとめの記録と一致する |
| ./gradlew dependencies --configuration runtimeClasspath | org.jspecify:jspecify:1.0.0 だけ | NFR2 を満たす |

### Summary

ArchUnit ルールは、パッケージを完全一致で判定し、禁止する型への依存と Path#toFile・Path#toRealPath の呼び出しを検出する。8 つの違反用サンプルがそれぞれ検出され、違反しないサンプルは通る。クラスの場所からの取り込み（JAR とディレクトリ）は、空でないことを確かめている。NullAway の確認は、比較用ソースの成功と違反用ソースの NullAway 限定のエラーを両方確かめるので、空振りで合格することはない。@Nullable の位置、公開 API の署名、実行時の例外は変わっていない。README と design-notes は FR5.1、FR5.2 を満たす。Critical と Major の指摘はなく、実装できる状態である。
