# Business Overview — java-file-space-manager

## 目的

Web アプリとバッチアプリの両方から使える、ディレクトリトラバーサルに強いファイル操作の基盤である（`README.md` L1-7）。アプリに生の `java.nio.file.Path` を扱わせず、「領域（`Space`）」と「領域の中の相対パス」の組である `SpacePath` を通して操作させる。すべての操作で、対象の実パスが領域ルートの配下にあることを確かめる。

PoC として始まり、その後の変更（一時領域の権限の見直し、アトミックなコピー、null 注釈と ArchUnit のルール、全部読む・全部書くメソッド、Spring Boot への組み込みの事例）が積み重なっている（`docs/design-notes.md` 9〜14 章）。

## 主な利用者

- **基盤を組み込むアプリの開発者**：起動時に設定（`FileSpacesConfig`）を組み立てて `FileSpaces` を作り、処理単位（1 リクエスト、1 バッチ処理）ごとに `FileSpaceManager` を開いて閉じる。
- **アプリの処理（機能）**：機能ID（`ExecutionContext.FUNCTION_ID`、`ScopedValue`）で区別される。自分の機能ID領域と、自分が払い出した一時領域を読み書きでき、許可ルールがあれば他の機能ID領域との間で copy / move できる。
- **外部の連携先（SFTP など）**：連携用の基底ディレクトリ（`sftp-partner-a` など）に置かれた機能ID領域を通して、ファイルを受け渡す。

## 主な機能

| 機能 | 内容 | 根拠 |
|------|------|------|
| 領域の定義 | 基底ディレクトリ（`app` は必須）の下に、機能ID領域と一時領域 `@temp`（1 つまで）を定義する | `FileSpacesConfig.java` L48-111、`SpaceDefinition.java` L30-92 |
| 直接操作 | 一覧・読む・書く・ディレクトリ作成・削除。自領域（自分の機能ID領域と自分の一時領域）だけ | `DefaultFileSpaceManager.java` L117-334、L476-484 |
| 領域間の転送 | copy / move。どちらかが自領域で、許可ルールがあるとき。一時領域は現在の機能IDとして判定 | `DefaultFileSpaceManager.java` L338-386、L494-540 |
| 一時領域 | 処理ごとに払い出し、`close()` で消す | `DefaultFileSpaceManager.java` L77-91、L390-413 |
| 境界検証 | 文字列の検証（`..` などを一律に拒否）と、実パスによる検証（シンボリックリンクで外に出ない） | `SpacePathSupport.java` L63-94、`PathGuard.java` L51-125 |
| 迂回の検出 | 利用側のアプリが基盤を通さずにファイル API を使うことを、ArchUnit のルールで検出する | `FileSpaceArchRules.java` L79-85 |

## 業務の用語

- **機能ID**：アプリの処理の種類を表す ID。機能ID領域の ID でもある。
- **自領域**：現在の機能IDの機能ID領域と、このマネージャが払い出した一時領域（`FileSpaceManager.java` L29-31）。
- **許可ルール**：機能ID領域どうしの、向きを持つ copy / move の許可（`TransferRule`）。
- **一時領域**：処理ごとの作業場。許可判定では現在の機能IDの領域として扱う（`docs/design-notes.md` 9.1）。

## このワークフロー（shared-space）との関わり

依頼は、機能IDの間で共用できる領域（共用領域）を加えることである。共用領域は ID で区別して複数を定義でき、使える機能IDを設定で許可する。許可された機能IDは自分の機能ID領域と同じように読み書きでき、それ以外の機能IDは拒否される。共用領域と他の領域の間の copy / move は、自分の機能ID領域と同じ判定（いまの一時領域と同じく、現在の機能IDの領域として扱う）にする。

いまのコードは領域を 2 種類（機能ID領域と一時領域）に限っている（`Space.java` L25）。権限の判定は `DefaultFileSpaceManager` の数か所に集まっており、共用領域はそこと設定・初期化の層に手を入れることになる。詳しくは `code-quality-assessment.md` の「このワークフローに関わる所見」を参照。
