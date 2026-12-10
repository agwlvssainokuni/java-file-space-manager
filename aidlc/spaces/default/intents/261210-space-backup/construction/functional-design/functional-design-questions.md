# 機能設計の質問：領域の退避

要件（`inception/requirements-analysis/requirements.md`）と、コードの知識ベースをもとに設計します。この作業は Units を分けていない（refactor の計画）ので、今のコードの構成をそのまま設計の土台にします。要件で決まっていることは聞き直しません。

## Q1. [開発] 例外の型

要件で機能設計に任せた 4 つの場合の例外の型を決めます（要件の未決事項）。既存の例外の使い分けは次のとおりです。

- `SpaceAccessDeniedException`：権限がない、領域ルートを消す・移すなど、してはいけない操作
- `InvalidSpacePathException`：パスの規則に合わない
- `SpaceIoException`：ファイルの操作の失敗（原因の `IOException` を付ける）

A. 次の組み合わせにする（推奨：既存の使い分けにそのまま合う。事例の API の状態コードの対応（403・409 など）もそのまま使える）
  - 一時領域を渡したとき：`SpaceAccessDeniedException`（してはいけない操作として扱う。領域ルートを消せないのと同じ）
  - 退避先 `backup/<日時>/` が既にあるとき：`SpaceIoException`（原因は `FileAlreadyExistsException`。既存の「送信先が既に存在します」と同じ）
  - `backup` がディレクトリでないとき：`SpaceIoException`（原因は `FileSystemException`）
  - 移している途中の失敗（別のファイルシステムで特殊ファイルなどを移せない場合を含む）：`SpaceIoException`（文に退避先の `SpacePath` を載せる）
B. 一時領域は `IllegalArgumentException`（引数の誤り）にし、ほかは A と同じにする
X. Other (please specify)

[Answer]: A

## Q2. [プロダクト] 事例で実行領域の退避をどう見せるか

事例の実行領域は、Web の接頭辞を持たないバッチの機能ID（`func-batch`）のものだけです。Web の処理は自分の機能ID（`func-ingest` など）だけを束縛するので、今の設定のままでは、Web から退避できる実行領域がありません（退避できるのは自領域だけ。要件 FR4）。

A. 事例の設定に、接頭辞 `batch` → `func-batch` を足す。運用の担当が Web から「次の実行の前に、バッチの実行領域を退避する」場面として見せる（推奨：実行領域の退避のいちばんありそうな使い方を、そのまま見せられる。実行領域を新しく足さずに済む。機能ID だけを束縛するので、`func-batch` のすべての実行領域を退避できる）
B. Web の機能ID（`func-ingest`）に実行領域を 1 つ足し、それを退避する
C. 実行領域の退避は見せず、`func-batch` の実行領域を指定すると 403 になることだけを示す
X. Other (please specify)

[Answer]: A

## Q3. [プロダクト] 事例の退避の API の応答

A. `201 Created` で、本文に退避先の相対パス（例：`{"backup": "backup/2026-12-10_153012345"}`）を返す（推奨：作ったものが分かり、そのまま一覧（`GET /{p}/files?dir=...`）に使える。既存の送る・受け取る API も 201 を返している）
B. `201 Created` で本文なし、`Location` ヘッダに退避先を載せる
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Q1：一時領域を渡したときは `SpaceAccessDeniedException`。退避先が既にあるとき、`backup` がディレクトリでないとき、移している途中の失敗は `SpaceIoException`（途中の失敗の文に退避先の `SpacePath` を載せる）
- Q2：事例の設定に接頭辞 `batch` → `func-batch` を足し、Web から `func-batch` の実行領域を退避する場面として見せる
- Q3：事例の退避の API は `201 Created` で、本文に退避先の相対パス（`{"backup": "backup/<日時>"}`）を返す

- Looks correct
- Request changes

[Answer]: Looks correct
