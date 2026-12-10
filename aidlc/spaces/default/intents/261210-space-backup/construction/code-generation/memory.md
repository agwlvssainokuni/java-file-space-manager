<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-10T20:40:00Z — 既定の時計を Clock.systemDefaultZone() でなく Clock.system(ZoneId.systemDefault()) と書いた。Error Prone の JavaTimeDefaultTimeZone が -Werror で止めるため。動きは同じ
- 2026-12-10T20:40:00Z — 仕様書の置き場を計画の「第 5 章」から、判定は 5.10、操作の意味は 7.12 に分けた。章の役割に合わせるため
- 2026-12-10T20:40:00Z — テストの実行方法は AssertJ を前提に書いたが、ライブラリの依存に AssertJ はなく、JUnit のアサーションで書いた

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
