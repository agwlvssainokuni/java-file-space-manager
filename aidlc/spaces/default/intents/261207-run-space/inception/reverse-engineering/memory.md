<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-07T12:30:00Z — 実行識別名は ExecutionContext に ScopedValue を 1 つ足す形が自然。束縛は FunctionIdFilter と同じ入口で where(...).where(...) と並べられる
- 2026-12-07T12:30:00Z — 共用領域を足したときの形（SharedSpaceDefinition、事例の sample.shared-spaces、SharedSpaceTestConfigs）が、実行領域を足すときの手本になる

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-07T12:30:00Z — 要件で決める：実行領域を checkTransfer ④ の「現在の機能ID への置き換え」の対象にするか、RunSpace#id() の値と既存 ID との衝突の避け方、実行領域の寿命（誰が消すか）、事例（Web）で実行識別名を束縛するか
- 2026-12-07T12:30:00Z — Space は sealed。switch は種類の追加をコンパイラが知らせるが、checkTransfer・listFiles・requireDirect・isListableOther の instanceof 分岐は手で漏れなく直す必要がある
- 2026-12-07T12:30:00Z — 文書の版が実体とずれている（仕様 9.1 の版・依存、設計メモ 9.8 のテスト件数、project.md の「バージョンは 0.0.0」）
