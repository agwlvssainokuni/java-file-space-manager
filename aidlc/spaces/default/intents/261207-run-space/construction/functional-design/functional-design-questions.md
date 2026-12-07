# 機能設計の確認：実行識別名と実行領域

要件と、要件の確認で出た 3 点（束縛なしの処理が `runSpace(F, R)` で操作すること、空のサブパスとの重なり、事例の API の応答）は、設計で決めます。設計の中身はまとめの確認で示します。ここでは、事例の API の振る舞いだけを確かめます。

## Q1. [開発者] 事例の「送る」「受け取る」API を、copy にするか move にするか

事例に、Web の機能ID（`func-ingest`・`func-report`）から、バッチの機能ID（新しく足す `func-batch`）の実行領域へファイルを送る API と、実行領域から結果を受け取る API を足します。どちらも許可ルールで判定する転送で、送るときは `func-ingest → func-batch`、受け取るときは `func-batch → func-report` のルールを使います。

A. 送る・受け取るとも copy にする。許可ルールは `COPY` だけを書く（推奨：送った元のファイルも、受け取った後の実行領域の結果も残るので、再送や再取得ができ、片付けは利用側に任せる方針（要件 FR7.1）と合う）
B. 送る・受け取るとも move にする。許可ルールは `MOVE` を書く
C. 送るのは copy、受け取るのは move にする（実行領域に結果を残さない）
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- 型：`RunSpace(functionId, runName)` を `Space` の 4 つ目の種類として足す。ID は `<機能ID>/<実行識別名>`。束縛は `ExecutionContext.RUN_NAME`。設定は `RunSpaceDefinition(functionId, runName, baseDirectory, subPath)` を `FileSpacesConfig` の 5 つ目の一覧にし、今の 3 引数・4 引数のコンストラクタは残す
- 自領域の判定：実行識別名を束縛していれば、その組の実行領域だけ（組が設定になければどれも自領域にならない）。束縛していなければ、現在の機能ID のすべての実行領域。機能ID領域は、実行識別名にかかわらず自領域のまま
- 実行識別名を束縛しない処理（振り分け・準備）は、`runSpace(F, R)` でハンドルを取って操作する。`currentRunSpace()` は実行識別名の束縛が要る（要件の確認の R-01）
- 転送の判定：実行領域は、その機能ID の領域として許可テーブルを引く（置き換え不要）。そのうえで、現在の機能ID と同じ機能ID の、自領域でない実行領域（別の実行、または設定にない実行識別名を束縛したとき）は、許可テーブルより先に拒否する（要件 FR6.4）
- 一覧：自領域でない実行領域は、別の機能ID のものなら、その機能ID との間にルールがあれば一覧できる。同じ機能ID のものは拒否する
- 重なり：実行領域も、ほかのすべての領域と同じ検査（同じ基底ディレクトリでのサブパスの要素単位の比較、空のサブパスはすべての祖先、初期化時の実パスの検査）に入れる（要件の確認の R-02）
- 事例：`func-batch` と実行領域 2 つ、許可ルール `func-ingest → func-batch`・`func-batch → func-report`（どちらも `COPY`）を YAML に足す。「送る」「受け取る」API はどちらも copy。応答は、成功 201、許可ルールがない 403、設定にない実行領域 404、送信元がない 404、送信先が既にある 409、不正なパス 400（要件の確認の R-03）

- Looks correct
- Request changes

[Answer]: Looks correct
