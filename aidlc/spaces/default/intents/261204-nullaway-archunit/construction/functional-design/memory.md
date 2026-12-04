<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-05T00:00:00Z — ルールの許可パッケージは完全一致（サブパッケージを含まない）と解釈した。cherry.filespace.archunit もルールの対象になり、例外扱いが要らない

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-05T00:00:00Z — FR2.4 の「Gradle のタスク」を、本人の Q2 回答（A）に従い JUnit のテストで満たす。違反用ソースはテストのリソースに置く
- 2026-12-05T00:00:00Z — FR4.2 の「ローカル変数の型」はクラスファイルに残らず ArchUnit で検出できない。値の出どころで検出されるため実害なしと判断し、functional-spec.md §3 に限界として記録

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-05T00:00:00Z — ArchUnit は検査対象 0 件で失敗するのが既定のため、ルールに空の should を許可した（回帰の見張りが成り立つように）。利用側でパッケージ指定を誤っても気づきにくくなる

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
