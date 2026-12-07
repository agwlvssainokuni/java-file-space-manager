<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-07T13:55:00Z — 実行領域は許可テーブル上で持ち主の機能ID として扱い、一時領域・共用領域のような置き換えはしない。代わりに、同じ機能ID の自領域でない実行領域を ①'' で先に拒否する。置き換え方式にすると ⑤ で同じ F の別の実行が許可されてしまうため

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-07T13:55:00Z — 確認で出た Minor 4 件（BR7.4 の位置の文、判定用 ID は RunSpace.functionId() から取ること、許可ルールに実行領域の ID を書けないこと、NFR2・NFR3 のテスト計画への引き継ぎ）は、コード生成の計画で反映する
