<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-10T15:05:00Z — 事例の「実行領域の退避」は、Web の機能ID の実行領域を対象とした。機能ID だけを束縛する Web では自機能のすべての実行領域が自領域になり、他機能の実行領域は退避できない（FR4）ため。前提として要件に書いた
- 2026-12-10T15:05:00Z — 時計の差し替え口は利用側に公開しない前提とした。相談で決めたのは「テストのため」だけだったため

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
