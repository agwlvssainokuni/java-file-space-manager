# Business Overview — java-file-space-manager

## 目的

Web アプリとバッチアプリの両方から使える、**ディレクトリトラバーサル耐性を持ったファイル操作基盤**の Java ライブラリである（`README.md`）。アプリに生の `java.nio.file.Path` を扱わせず、「領域（`Space`）」と「領域内の相対パス」の組である `SpacePath` を通して操作させる。すべての操作で、対象の実パスが領域ルートの配下にあることを検証する。ライセンスは Apache License 2.0（`LICENSE`）。

## 業務上の概念

| 概念 | 意味 |
|------|------|
| 基底ディレクトリ | 実ディレクトリに付けた名前。アプリ単独用の `app` は必須、連携用（SFTP の受け渡し先など）は任意個 |
| 機能ID領域（`FunctionSpace`） | 機能ID ごとの作業領域。同じ機能IDの処理の間で共有され、残り続ける |
| 一時領域（`TempSpace`） | 処理単位ごとに払い出す使い捨ての領域。`@temp` の配下に作られ、`close()` で消える |
| 機能ID | 現在の処理の主体。`ScopedValue`（`ExecutionContext.FUNCTION_ID`）で束縛する |
| 許可ルール | 機能ID領域どうしの copy / move の許可（向きあり）。設定に明示したものだけが有効 |
| 自領域 | 現在の機能IDの機能ID領域と、このインスタンスが払い出した一時領域 |

## 主な機能

- 自領域への直接操作：読み込み、書き込み、ディレクトリ作成、削除
- 領域間の copy / move：許可ルールで判定。自分の一時領域は「現在の機能ID」として判定する
- 一覧（`listFiles`）：自領域と、現在の機能IDとの間にルールがある他の機能ID領域
- アトミックなコピー：送信先と同じディレクトリに一時名 `.filespace-tmp-<UUID>` で完成させてから付け替える
- 別ファイルシステム間の move：アトミックな移動ができなければ「コピー → 元を削除」に切り替える
- トラバーサル対策：文字列規則と実パスによる境界検証、シンボリックリンクの扱い
- 利用側のアプリに配る ArchUnit ルール（`FileSpaceArchRules.NO_DIRECT_FILE_ACCESS`、testFixtures）：基盤の外のクラスがファイル API を直接使うことを禁止する
- null 契約：JSpecify の `@NullMarked`（パッケージ単位）と `@Nullable` を公開 API に付け、NullAway で main を検査する

## 利用者と利用場面

- Web：リクエストの入口で機能IDを束縛し、リクエストごとに `FileSpaceManager` を開閉する
- バッチ：処理ごとに機能IDを束縛して同様に使う
- 運用者：起動時に Java コードで設定（`FileSpacesConfig`）を組み立て、`FileSpaces.initialize` を 1 回呼ぶ
- 利用側の開発者：testFixtures の ArchUnit ルールを自分のテストに取り込む

## 現在の状態

PoC は完了し、PoC 後の変更（一時領域の権限、アトミックなコピー、パッケージ名、null 注釈・NullAway・ArchUnit ルール）も反映済み（`docs/design-notes.md` 9〜12 章）。

## このワークフローとの関係

このワークフロー（`license-header-coverage`、refactor）は、ソースに Apache-2.0 のライセンスヘッダ（著作者 agwlvssainokuni）を付けてツールで検査することと、テストのカバレッジの計測を加える。基盤の振る舞いは変えない。現状の詳細は `code-quality-assessment.md` の「このワークフローに関わる所見」を参照。
