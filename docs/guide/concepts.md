# 考え方とファイルシステムの構成

[ユーザーガイド](README.md) ＞ 考え方とファイルシステムの構成

この章では、基盤がファイルシステムをどう区切って見せるかを説明します。

## アプリは「パス」ではなく「領域と相対パス」を扱う

この基盤を使うアプリは、`/var/app/data/functions/FUNC_INGEST/inbox/a.csv` のような実際のパスを扱いません。代わりに、次の 2 つの組（`SpacePath`）でファイルを指します。

- **領域**（`Space`）：「`FUNC_INGEST` の領域」「この処理の一時領域」のような、ファイルの置き場の単位
- **相対パス**：領域の中での位置（`inbox/a.csv`）

```java
FunctionSpace own = manager.currentSpace();     // 自分の機能IDの領域
SpacePath file = own.path("inbox/a.csv");      // 領域の中の inbox/a.csv
```

実際のパスに変えるのは基盤の中だけです。そのため、アプリのコードに `../` を含む値が紛れ込んでも、領域の外には届きません（`..` を含む相対パスは、作る時点で拒否されます）。

## 3 つの層：基底ディレクトリ、領域、相対パス

```
基底ディレクトリ（BaseDirectory）   実際のディレクトリに名前を付けたもの。例：app → /var/app/data
  └─ 領域（Space）                  基底ディレクトリの中のサブパスに置く。例：functions/FUNC_INGEST
       └─ 相対パス                  領域の中の位置。例：inbox/a.csv
```

- **基底ディレクトリ**は、設定で名前と実際のパスを対応づけます。`app` は必須で、アプリ自身のファイルを置きます。外部連携のマウント先など、別の場所を使うときは基底ディレクトリを足します。
- **領域**は、基底ディレクトリとサブパスで置き場を決めます。サブパスが空文字なら、基底ディレクトリそのものが領域になります。
- 領域どうしは重なってはいけません（ある領域の中に別の領域を置くことはできません）。

## 4 種類の領域

| 種類 | 型 | 何のためのものか | 誰が使えるか |
|---|---|---|---|
| 機能ID領域 | `FunctionSpace` | 機能ごとの置き場。中身は残り続ける | その機能IDの処理。ほかの機能IDは、許可ルールがあれば一覧とコピー・移動だけできる |
| 一時領域 | `TempSpace` | 処理ごとの作業場。処理の終わりに消える | 払い出した処理（`FileSpaceManager`）だけ |
| 共用領域 | `SharedSpace` | 複数の機能で使う置き場。中身は残り続ける | 設定で許可した機能IDの処理 |
| 実行領域 | `RunSpace` | 同じ機能を並行に動かすときの、実行ごとの置き場。中身は残り続ける | その機能IDの処理のうち、その実行識別名を束縛した処理と、実行識別名を束縛していない処理。ほかの機能IDは、許可ルールがあれば一覧とコピー・移動だけできる |

「機能ID」は、アプリの中の機能（取り込み、帳票、連携など）を表す文字列です。処理を始めるときに「いまはこの機能の処理だ」と束縛し、基盤はそれを見て、どの領域を使えるかを決めます（[組み込み](setup.md)）。同じ機能を並行に動かすときは、機能IDと並べて「実行識別名」（どの実行か）も束縛します。実行領域は、このガイドの例の設定には入れていません。使い方は [同じ機能のバッチを並行に動かす](recipes/run-space.md) にあります。

## 構成の例

このガイドを通して使う設定です。

```java
import static cherry.filespace.config.TransferAction.COPY;
import static cherry.filespace.config.TransferAction.MOVE;

FileSpacesConfig config = new FileSpacesConfig(
        // 基底ディレクトリ
        List.of(
                new BaseDirectory("app", Path.of("/var/app/data")),
                new BaseDirectory("sftp-a", Path.of("/var/sftp/partner-a"))),
        // 領域
        List.of(
                SpaceDefinition.temp("app", "temp"),
                SpaceDefinition.function("FUNC_INGEST", "app", "functions/FUNC_INGEST"),
                SpaceDefinition.function("FUNC_REPORT", "app", "functions/FUNC_REPORT"),
                SpaceDefinition.function("FUNC_SFTP_A", "sftp-a", "")),
        // 許可ルール（機能IDどうし。向きがある）
        List.of(
                TransferRule.of("FUNC_SFTP_A", "FUNC_INGEST", COPY, MOVE),
                TransferRule.of("FUNC_REPORT", "FUNC_SFTP_A", COPY)),
        // 共用領域
        List.of(new SharedSpaceDefinition("master", "app", "shared/master",
                Set.of("FUNC_INGEST", "FUNC_REPORT"))));
```

この設定で初期化すると、次のディレクトリができます（基底ディレクトリ自体は、あらかじめ作っておきます）。

```
/var/app/data/                         基底ディレクトリ app
├── temp/                              一時領域の置き場（@temp）
│   └── 6f1c…-…/                       処理ごとに払い出す一時領域（UUID の名前。処理の終わりに消える）
├── functions/
│   ├── FUNC_INGEST/                   FUNC_INGEST の領域
│   │   └── inbox/a.csv                ← own.path("inbox/a.csv")
│   └── FUNC_REPORT/                   FUNC_REPORT の領域
└── shared/
    └── master/                        共用領域 master（FUNC_INGEST と FUNC_REPORT が使う）

/var/sftp/partner-a/                   基底ディレクトリ sftp-a = FUNC_SFTP_A の領域（サブパスが空）
├── incoming/                          取引先 A が置くファイル
└── outgoing/                          取引先 A へ渡すファイル
```

この構成で、たとえば次のことができます（詳しくはレシピ）。

- `FUNC_INGEST` の処理は、取引先 A が置いたファイルを `FUNC_SFTP_A` から自分の領域へ移せる（`FUNC_SFTP_A → FUNC_INGEST` のルール）。
- `FUNC_REPORT` の処理は、作った帳票を `FUNC_SFTP_A` へコピーできる（`FUNC_REPORT → FUNC_SFTP_A` のルール）。
- `FUNC_INGEST` と `FUNC_REPORT` は、共用領域 `master` を自分の領域と同じように読み書きできる。
- `FUNC_SFTP_A` の領域へ `FUNC_INGEST` から書くことはできない（ルールがない）。

## 許可ルールの考え方

ほかの機能ID領域とのやり取り（コピー・移動）は、設定に書いた**許可ルール**があるときだけ許されます。

- ルールは `(送り元の機能ID, 送り先の機能ID, 操作)` で、向きがあります。`A → B` のルールで `B → A` はできません。
- 送り元か送り先のどちらかは、自分の使える領域でなければなりません。無関係な 2 つの領域の間では転送できません。
- 一時領域と、使ってよい共用領域は、「いまの機能IDの領域」として判定します。たとえば `FUNC_REPORT` の処理なら、一時領域や `master` から `FUNC_SFTP_A` へも、`FUNC_REPORT → FUNC_SFTP_A` のルールでコピーできます。
- 実行領域は、「持ち主の機能IDの領域」として判定します。ルールには機能IDだけを書き、実行領域の ID は書きません。
- 自分の機能ID領域・自分の一時領域・使ってよい共用領域の間は、ルールなしで行き来できます。

許可の全体の表は、ルートの [README](../../README.md) の「操作の許可」にあります。

## 相対パスの規則

相対パスは `/` 区切りで書きます。空文字は領域のルートを表します。次のものを含む相対パスは、作る時点で `InvalidSpacePathException` になります。

- `..` の要素（`a/../b` も含む）、`.` だけの要素、空の要素（`a//b`、末尾の `/`）
- 先頭の `/`、バックスラッシュ、NUL 文字
- `.filespace-tmp-` で始まる要素（基盤が作業中に使う名前です）

URL から取り出した値は、デコードしてから渡してください。`%2e%2e` のようにエンコードされた `..` も、デコード後に同じ規則で拒否されます。

次は [組み込み](setup.md) です。
