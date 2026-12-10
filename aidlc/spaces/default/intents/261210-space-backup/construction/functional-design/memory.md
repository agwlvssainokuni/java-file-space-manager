<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-10T15:18:00Z — backup がディレクトリでないときの原因は NotDirectoryException（FileSystemException の一種）とした。Q1 の答えの範囲で、事例の既存の対応（400）にそのまま乗るため
- 2026-12-10T15:18:00Z — 退避は既存の move を使わず、AtomicMover と一時名経由のコピーを直接使う設計にした。move は領域ルートを送信元にできず、配下のリンクと予約名を拒否するため

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
