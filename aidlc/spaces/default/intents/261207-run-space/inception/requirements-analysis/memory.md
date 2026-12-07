<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-07T13:45:00Z — 相談で決めた事項（束縛、宣言の形、自領域の範囲、ほかの機能ID からの扱い、ハンドル）は質問にせず、そのまま要件にした。質問は未決の 2 点（寿命、事例の範囲）だけにした
- 2026-12-07T13:45:00Z — FR6.4 を独立した要件にした：実行領域を F に置き換えると、同じ F の別の実行領域どうしが「ID が同じ」で許可されてしまうため、許可テーブルより先に拒否する必要がある

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-07T13:45:00Z — 実行識別名の文字の決まり、領域の ID の形（F/R）、実行識別名だけの束縛の扱い、既存コンストラクタの維持は、質問にせず前提としてまとめの確認で示した（Minimal の深さ）

## Open questions (from review, for design)
- 2026-12-07T13:45:00Z — 確認で出た Minor 3 件（束縛なしの処理が runSpace(F, R) で操作する想定の明記、空のサブパスとの重なり、事例の API の応答コード）は設計の段階で決める

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
