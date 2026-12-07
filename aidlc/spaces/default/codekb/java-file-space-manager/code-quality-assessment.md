# コード品質の評価

今回のスキャンではテストもビルドも実行していない。数値は文書に記録された値と、ソースの読み取りによる。

## テスト

- **量**：本体 24 のテストクラス（`@Test`/`@ParameterizedTest`/`@ArchTest` の注釈 約 234）、事例 5 クラス（注釈 41）。テストクラスごとにマトリクス型 PCL（`docs/pcl/`）がある。
- **範囲**：トラバーサル攻撃、権限（機能ID領域・一時領域・共用領域）、転送の判定、設定と初期化、アトミックな確定、特殊ファイル、検証を経ない `SpacePath`、機能ID の伝播（プラットフォームスレッドと仮想スレッドの HTTP サーバ）、ArchUnit ルール、NullAway の効き目。仕様書 10 章の受け入れ基準と対応する。
- **カバレッジ**：`docs/design-notes.md` 9.8 の記録（2026-12-05、テスト 203 件の時点）は行 92.1%・分岐 87.7%。下限の検査はない（環境でスキップされるテストがあるため、と設計メモに理由がある）。
- **同じ機能ID の並行実行**：`BatchPropagationTest` は異なる 2 つの機能ID を 2 スレッドで動かす。同じ機能ID を並行に動かしたときの分離を確かめるテストはない（今回の意図で必要になる）。

## 静的検査と CI

- javac `-Xlint:all -Werror`、Error Prone（全ソースセット、無効にするチェックなし）、NullAway（本体）、Spotless（ライセンスヘッダだけ）。コード整形ツールはない。
- CI は main への push と PR で、ubuntu・macos・windows の 3 つで基盤と事例の `./gradlew build`。報告を artifact として保存。
- リリースはタグと `build.gradle.kts` のバージョンを照合し、4 つの jar の存在を確かめてから作る。Actions は SHA で固定し、Dependabot で更新。

## 文書

- README、仕様書（受け入れ基準つき）、設計メモ（判断の理由・計測・既知の限界）、ユーザーガイド（レシピ・トラブルシュート・運用）、PCL。Javadoc は日本語で、非公開メソッドにも理由まで書かれている。
- 利用者向け文書は「領域は 3 種類」を前提に多くの箇所で書かれており、種類を足すと書き換えの範囲が広い。

## 簡易評価

| 観点 | 評価 | 根拠 |
|---|---|---|
| 命名の明確さ | good | 型・メソッドが役割どおり。日本語の Javadoc と例外の文が具体的 |
| 関数の大きさ | fair | 多くは小さいが、`checkTransfer` は約 60 行、`listFiles` は約 45 行 |
| エラー処理 | good | 境界ごとに `SpaceIoException`（原因を必ず保持）・`SpaceAccessDeniedException`。後始末の失敗は suppressed に加える |
| テストの存在 | good | 重要な経路に対応するテストと PCL がある |
| 重複 | fair | `requireDirect` と `listFiles` と `checkTransfer` に、共用領域の拒否の同じ分岐がある。`SpaceTestSupport` と `SharedSpaceTestConfigs` に `runAs`/`callAs` が重複 |
| 死んだコード | good | 未使用・コメントアウトは見当たらない |

## 技術的負債と注意点

1. **領域の種類の分岐が 2 系統**：網羅をコンパイラが検査する `switch`（`DefaultFileSpaceManager#isOwn` 461〜471 行、`#rootOf` 500〜515 行）と、検査されない `instanceof`（`listFiles` 137 行、`requireDirect` 522 行、`isListableOther` 492 行、`checkTransfer` 558〜599 行）。種類を足すと `instanceof` 側の漏れが起きうる。今回の意図で最も注意が要る箇所。
2. **`DefaultFileSpaceManager` の大きさ**：841 行に権限判定とファイルツリー操作が同居。
3. **文書の版のずれ**：`docs/specification.md` 9.1 は `0.0.0`・JSpecify `1.0.0`・`junit-bom:5.13.4` と書くが、`build.gradle.kts` は `0.1.2`・`1.0.1`・`6.1.3`。設計メモ 9.8 のテスト件数も古い。
4. **AI-DLC の規則の陳腐化**：`aidlc/spaces/default/memory/project.md` の「プロジェクトのバージョンは 0.0.0 とする」は、実際の `0.1.2` と食い違う。
5. **既知の限界（仕様 11 章）**：TOCTOU、一時領域と一時名の残骸を掃除しない、`fsync` しない、ロックしない、ディレクトリの付け替えの競合、子スレッドへ機能ID が伝わらない。
6. **`TODO`/`FIXME`/`@SuppressWarnings`**：0 件。資格情報や秘密の埋め込みもない（事例の既定値は `build/sample-data/app` の相対パスだけ）。

## セキュリティの観点

- パスは「疑わしい表記は一律に拒否」（`..`、先頭 `/`、`.`、空要素、`\`、NUL、予約接頭辞）し、作成時と操作時の 2 回検証、さらに実パスで領域内を確認する多重の防御。
- 拒否の文に実パスや使ってよい機能ID の一覧を出さない（共用領域）。事例の HTTP 応答にも実パスを出さない。
- 機能ID の決定（認証）は利用側の責務で、事例は URL の接頭辞から決める（認証なし）。
