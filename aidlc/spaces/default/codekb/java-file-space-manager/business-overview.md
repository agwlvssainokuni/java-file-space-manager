# Business Overview — java-file-space-manager

## 目的

Web アプリとバッチアプリの両方から使える、**ディレクトリトラバーサル耐性を持ったファイル操作基盤**の概念検証（PoC）である（`README.md` L1-5）。アプリには生の `java.nio.file.Path` を扱わせず、「領域（`Space`）」と「領域内の相対パス」の組である `SpacePath` を通してだけファイルを操作させる。すべての操作で、対象の実パスが領域ルートの配下にあることを検証する。

## 主な利用者

- **アプリの開発者**：基盤を取り込み、機能IDを束縛して `FileSpaceManager` で操作する。
- **運用・セキュリティの担当**：設定（基底ディレクトリ、領域、許可ルール）で、機能ごとに触れる場所と、機能間の転送を決める。

## 主な機能

| 機能 | 内容 |
|------|------|
| 領域 | 機能IDごとの領域（`FunctionSpace`）と、処理ごとに払い出す一時領域（`TempSpace`） |
| 権限 | 直接操作は自領域だけ。領域間の copy / move は明示の許可ルール（向きあり）で判定 |
| トラバーサル対策 | 相対パスの規則（`..`、先頭 `/` などを拒否）と、実パスによる境界検証。領域外を指すリンクは拒否 |
| アトミックな書き込み | copy と `write` は一時名 `.filespace-tmp-` に書いてから付け替える |
| 機能IDの伝播 | `ScopedValue`（`ExecutionContext.FUNCTION_ID`）。HTTP やバッチのフレームワークに依存しない |
| 迂回の検出 | testFixtures で配る ArchUnit ルール `NO_DIRECT_FILE_ACCESS` |

## このワークフロー（spring-boot-example）との関わり

依頼は「本機能を Spring Boot のプロジェクトへ組み込むときの事例プロジェクト」を、同じリポジトリの `examples/` に最小限で作ることである。リポジトリにはまだ Spring も `examples/` もない。`docs/design-notes.md` 7 章は「フレームワーク統合」を PoC の扱わなかった観点に挙げ、「`FileSpaces` をシングルトンにし、リクエストごとに `FileSpaceManager` を開閉する仕組みを作る」ことを判断材料として示している。設定についても「YAML などからの読み込みが必要なら、読み込んだ値から `record` を組み立てる層を足す」とある。
