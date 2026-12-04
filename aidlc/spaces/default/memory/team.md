# Team-Level Rules

> This team's affirmed practices and corrections. Loaded after `org.md` as
> strict-additive guidance.
> Populated by the practices-discovery affirmation gate. Edit at the gate,
> not directly.

## Way of Working

<!-- Affirmed during practices-discovery. Example: -->
<!-- We use GitHub Flow with feature branches. Branches live 3-5 days max. -->
<!-- Hotfixes branch from main and merge back via expedited review. -->

- コミットは初稿作成時・レビュー反映時・ステージ完了時にこまめに行い、コミットメッセージは日本語で書く。 (learned 2026-12-04) <!-- cid:261204-file-space-poc:intent-capture:b9398152ad5da90f0973c93c119f8475638b84e4859b49ad8f3b6b9be91b3170 -->

- コード作成では、計画のステップごとにコミットする。 (learned 2026-12-04) <!-- cid:261204-file-space-poc:code-generation:af24a978ca90da93259660393748c36bc3ebe79b6beb342e5b0e45d344ba5695 -->

- コミットには AI-DLC の文書（aidlc/）と .idea/ も含め、変更をすべて一緒にコミットする（.gitignore で除外したものは除く）。 (learned 2026-12-04) <!-- cid:261204-file-space-poc:code-generation:2eeba7b4ced428ec6a3af923afec518161d821ceafadae437922438a96284930 -->

## Walking Skeleton

<!-- Affirmed during practices-discovery. Example: -->
<!-- We don't run a walking skeleton — our deployment pipeline is mature -->
<!-- and the slice cost outweighs the value at our maturity stage. -->

## Testing Posture

<!-- Affirmed during practices-discovery. Example: -->
<!-- We use BDD. Specifications drive scenarios; scenarios drive code. -->
<!-- Each Unit ships with feature files in /features/. -->

## Guard Policy

<!-- Affirmed by the team. Mode: strict, relaxed, or off. Strict here holds for every intent, whatever one person asks in chat; relaxed or off here applies to every intent whose policy came from its scope, unless project.md or the person sets another; changing this line changes it. A section under the retired Change Control heading, written by an earlier release, is still read. -->

## Deployment

<!-- Affirmed during practices-discovery. -->

## Code Style

<!-- Team-specific conventions beyond the linter. Example: -->
<!-- - Prefer named exports over default exports -->
<!-- - All async functions return Result<T, E>, never throw -->

## Forbidden

<!-- Team-specific forbidden patterns -->

## Mandated

<!-- Team-specific mandates -->

## Corrections

<!-- Self-learning loop appends here. -->
- 選択肢を示すときは、AI の推奨（Recommended）とその理由もあわせて示す。 (learned 2026-12-04) <!-- cid:261204-file-space-poc:intent-capture:2bca4cced6f0d85c20a4fa4d60a93099b330b8560dc4afe3c37627d545b71b7a -->
