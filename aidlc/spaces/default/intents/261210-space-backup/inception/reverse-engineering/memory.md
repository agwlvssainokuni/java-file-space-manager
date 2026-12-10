<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-11T00:00:00Z — 知識ベースが実行領域の作業の後で古くなっていた（STALE）ため、本人の選択で全体を読み直した。新しい範囲は前のものをすべて含む（COVERS）

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-11T00:00:00Z — 退避で listFiles が除くもの（シンボリックリンク以外の特殊ファイル、SpacePath で表せない名前）の扱い、サブパスが空の領域で backup/ が連携先から見えること、仕様書 11 章と運用のガイドの「退避は利用側の責務」の書き直しは、要件の分析で決める
