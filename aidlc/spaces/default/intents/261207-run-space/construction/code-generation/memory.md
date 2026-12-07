<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-07T14:35:00Z — 束縛した実行識別名が無効な場合は、isOwnRun の等値比較だけで、どの実行領域も自領域にならない（宣言していない名前は宣言済みの名前と一致しない）。FileSpaces の対応表のキーには RunSpace をそのまま使った

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-07T14:35:00Z — Step 4 で Space に RunSpace を足すと網羅的な switch がコンパイルできなくなるため、isOwn に仮の「自領域にしない」（安全側）を入れ、Step 6 で本来の判定に置き換えた
- 2026-12-07T14:35:00Z — 計画の「既存 320 件」は、変更前のビルドで数えると 318 件だった（数え方の違い）。変更後は 387 件

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-07T14:35:00Z — R-03 は専用の検査を足さず、既存の「未定義の領域ID」の拒否で足りることを回帰テストで確かめた

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-07T14:35:00Z — 3 つの OS での CI（NFR5）は push 後の GitHub Actions で確かめる。RunSpaceInitTest のリンクを使う 3 件は、リンクを作れない環境では飛ばされる
- 2026-12-07T14:35:00Z — 計画の範囲外として残したもの：README の「取り込み方」の例が 0.0.0、本文が「JUnit 5」のまま。memory/project.md の「バージョンは 0.0.0」が実体（0.1.2）と食い違う
- 2026-12-07T14:35:00Z — 確認の Minor：機能ID だけを束縛した処理は、その機能ID のすべての実行領域を使える（意図どおり）。運用のガイドに「1 つの実行を動かす入口では、実行識別名も束縛する」と書く提案
