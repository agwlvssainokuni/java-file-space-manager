# 機能仕様：共用領域（SharedSpace）

この文書は、共用領域の判定の手順（ワークフロー）の正本です。データの形は `entities.md`、判定の規則は `rules.md` が正本で、この文書の ER 図とルールの一覧はそこからの写しです。

この作業は 1 つのライブラリ（と事例）への追加で、作業単位（Unit）には分けていません。ユーザーストーリー（`stories.md`）もありません。

## Sources

- `inception/requirements-analysis/requirements.md`（FR1〜FR7、NFR1〜NFR5）
- `construction/functional-design/functional-design-questions.md`（Q1〜Q5、まとめの確認）
- `entities.md`、`rules.md`（この段階）
- コード知識ベース：`aidlc/spaces/default/codekb/java-file-space-manager/code-quality-assessment.md` の「このワークフローに関わる所見」1〜11
- 既存のコード：`DefaultFileSpaceManager`（`isOwn`、`isListableOther`、`rootOf`、`requireDirect`、`checkTransfer`）、`FileSpaces.initialize`、`FileSpacesConfig`

## 1. 変更の全体

| 部品 | パッケージ | 変化 | ルール |
|---|---|---|---|
| `SharedSpaceDefinition` | `cherry.filespace.config` | 新規の record | BR1.1〜BR1.3 |
| `FileSpacesConfig` | `cherry.filespace.config` | 要素 `sharedSpaces` を追加、3 引数のコンストラクタは補助として残す | BR1.4〜BR1.9 |
| `SharedSpace` | `cherry.filespace` | 新規の record、`Space` の permits に追加 | BR3.1 |
| `Space` | `cherry.filespace` | `permits TempSpace, FunctionSpace, SharedSpace` | BR3.1 |
| `FileSpaces` | `cherry.filespace` | 共用領域のルートと、使ってよい機能ID の表を持つ | BR2.1、BR2.2 |
| `FileSpaceManager` | `cherry.filespace` | 抽象メソッド `SharedSpace sharedSpace(String id)` を追加 | BR3.2 |
| `DefaultFileSpaceManager` | `cherry.filespace` | `sharedSpace`、`isOwn`、`rootOf`、`checkTransfer` を変更 | BR3.2、BR4.1〜BR4.3、BR5.1〜BR5.4 |
| 事例 | `cherry.filespace.example` | 設定、エンドポイント、テスト、README | BR7.1〜BR7.4 |
| 文書 | README、`docs/design-notes.md` | 共用領域の節を追加 | BR8.1、BR8.2 |

### 型で分岐する箇所の一覧（所見 4、7）

`Space` の permits に `SharedSpace` を加えたときに、直す必要がある箇所は次の 5 つです。

| 箇所 | 書き方 | コンパイラが教えるか | 直し方 |
|---|---|---|---|
| `isOwn` | 網羅の `switch` | はい | `SharedSpace` の分岐を加える（BR4.1） |
| `rootOf` | 網羅の `switch` | はい | `SharedSpace` の分岐を加える（BR4.3） |
| `isListableOther` | `instanceof FunctionSpace` | いいえ | 変えない。共用領域は「他の機能ID の領域」ではないので false のままが正しい（BR4.2）。コメントでそのことを明記する |
| `checkTransfer` 手順 ① | `instanceof TempSpace` | いいえ | 変えない。直後に共用領域の拒否（手順 ①'）を加える（BR5.1） |
| `checkTransfer` の置き換え | `instanceof TempSpace`（`fromTemp` / `toTemp`） | いいえ | 「現在の機能ID に置き換える領域か」に一般化する（BR5.2）。手順 ③ は一時領域どうしに限ったまま残す |

この 5 つを漏れなく直したことは、テスト（§2 の WF3、WF4 の表のすべての組み合わせ）で確かめます。

## 2. ワークフロー

### WF1 設定の構築（BR1.1〜BR1.9）

1. `SharedSpaceDefinition` の構築で、ID（BR1.1）、基底ディレクトリ名とサブパス（BR1.2）、使ってよい機能ID の集合（BR1.3）を検証する。
2. `FileSpacesConfig` の 4 引数のコンストラクタで、次の順に検証する。
   1. 基底ディレクトリ（既存のまま）。
   2. 領域の定義（既存のまま）。ID の集合 `spaceIds` と、一時領域でない ID の集合 `functionIds` を作る。
   3. 共用領域ごとに、
      - ID が `spaceIds` にあれば拒否する。あわせて、共用領域の ID の集合 `sharedIds` に加え、重複していれば拒否する（BR1.4）。
      - 基底ディレクトリが未定義なら拒否する（BR1.6）。
      - 使ってよい機能ID がどれも `functionIds` にあるかを確かめる（BR1.5）。
      - 基底ディレクトリごとの重なりの検査の対象に加える（BR1.7）。
   4. 重なりの検査（既存の `checkNoOverlap` を、機能ID・一時・共用の領域をまとめて掛ける）。
   5. 許可ルール：`@temp` の拒否（既存）に続けて、`sharedIds` にある ID を書いたルールを拒否する（BR1.8）。そのあとの未定義の ID の検査は既存のまま。
3. 3 引数のコンストラクタは、`sharedSpaces` を空のリストにして 4 引数に委ねる（BR1.9）。

`checkNoOverlap` はいま `SpaceDefinition` のリストを受けます。共用領域も対象にするため、ID・基底ディレクトリ・サブパスだけを見る形にします（具体的な型の作りは Code Generation で決めます）。

### WF2 初期化（BR2.1、BR2.2）

1. 既存のとおり、基底ディレクトリを実パスに解決し、`spaces` のルートを作って検査する。
2. 続けて、共用領域ごとに同じ手順を行う。ルートを作り、実パスに解決し、基底ディレクトリの配下かを確かめ、それまでのすべての領域のルートと重ならないかを確かめる（BR2.1）。
3. `sharedRoots`（ID → 実パス）と `sharedMembers`（ID → 集合）を不変の表として持つ（BR2.2）。パッケージ内の取得口は `sharedRoot(String id)`（`Optional<Path>`）と `isSharedMember(String id, String functionId)`。

### WF3 直接の操作（BR3.2、BR4.1〜BR4.7）

`sharedSpace(id)`：

1. 閉じていれば拒否する。
2. `id` が null か、`sharedRoot(id)` が空なら拒否する（「設定にない共用領域です: <id>」）。
3. `new SharedSpace(id)` を返す。許可は見ない。

直接の操作（`listFiles`、`newInputStream`、`readAllBytes`、`newOutputStream`、`write`、`createDirectories`、`delete`）は、既存の `requireDirect` を通る。

1. 閉じていれば拒否する。相対パスを再検証する。
2. `isOwn(space)`：`SharedSpace` なら、`ownFunctionId()` が null でなく、`isSharedMember(id, current)` のとき true（BR4.1）。
3. false なら拒否する（BR4.2）。`listFiles` だけは、`isListableOther` も見る。これは `FunctionSpace` 以外で false なので、共用領域には一覧の例外がない。
4. `rootOf(space)`：`sharedRoot(id)` を返し、なければ拒否する（BR4.3）。
5. 以後は既存の処理（`PathGuard`、ルートの削除の拒否など）のまま（BR4.4）。

判定の結果は次のとおりです。

| 現在の機能ID | その共用領域で許可されているか | 結果 |
|---|---|---|
| 束縛され、設定にある | 許可されている | 自分の機能ID の領域と同じように操作できる |
| 束縛され、設定にある | 許可されていない | すべて拒否（一覧も） |
| 束縛されているが、設定にない | — | すべて拒否 |
| 束縛されていない | — | すべて拒否 |

拒否のメッセージには、共用領域の ID と現在の機能ID だけを書きます（BR4.7）。例：「共用領域 shared-a の使用は許可されていません（機能ID: report）」。

このメッセージを出す箇所は次の 3 つです（設計レビュー R-02）。共通の補助メソッド（例：`deniedShared(SharedSpace)`）で文を作り、文がばらつかないようにします。

| 箇所 | 条件 | メッセージ |
|---|---|---|
| `requireDirect` | 対象が `SharedSpace` で `isOwn` が false | 共用領域用の文。束縛されていなければ「機能ID が束縛されていません」の旨 |
| `listFiles` | 対象が `SharedSpace` で `isOwn` が false | 同上 |
| `checkTransfer` 手順 ①' | 送り元または送り先が自領域でない `SharedSpace` | 同上に、送り元と送り先の `SpacePath` を添える |

`rootOf` で設定にない共用領域を拒否するときは「設定にない共用領域です: <id>」とします。対象が `FunctionSpace` と `TempSpace` のときの文は、いまのまま変えません。

**追加の行**（設計レビュー R-03）：

| 場面 | 結果 | 拒否する箇所 |
|---|---|---|
| 設定にない ID で手作りした `SharedSpace` を操作する | 拒否（許可されていない、と同じ扱い） | `isOwn`（`isSharedMember` が false）→ `requireDirect` |
| 閉じたマネージャで `sharedSpace` または共用領域を操作する | 拒否 | `ensureOpen` |

### WF4 コピー・移動の判定（BR5.1〜BR5.5）

`checkTransfer(source, target, action)` の手順です。既存の手順に、①' を加え、④ を一般化します。

```
① 自分のものでない一時領域が絡む                    → 拒否（既存）
①' 自領域でない共用領域が絡む                       → 拒否（BR5.1、新規）
② どちらも自領域でない                              → 拒否（既存）
   rootOf(from)、rootOf(to)                        （設定にないものはここで拒否）
③ 両方が自分の一時領域                              → 許可（既存。束縛を問わない。一時領域どうしに限る）
④ 置き換える領域（自分の一時領域、自領域の共用領域）が絡み、現在の機能ID が null → 拒否
   置き換える領域の ID を、現在の機能ID に置き換える（BR5.2）
⑤ 置き換えた ID が同じ                              → 許可（BR5.3）
⑥ allows(fromId, toId, action, current) で判定     （BR5.4）
```

手順 ①' を手順 ② より前に置くのは、自領域でない共用領域と自分の機能ID の領域の組み合わせが手順 ② を通ってしまい、手順 ⑥ で共用領域の ID のまま許可テーブルを引く穴を塞ぐためです（所見 5）。設定の検査（BR1.8）でもルールには書けませんが、それに頼らない多重の防御にします（NFR4）。

自領域の共用領域は、`isOwn` が true のときだけ（つまり束縛されているときだけ）なので、④ で「現在の機能ID が null」になるのは、実際には自分の一時領域が絡む場合だけです。手順としては両方をまとめて書きます。

判定の結果は次のとおりです（現在の機能ID を `X`、S と S2 は `X` に許可された共用領域、N は `X` に許可されていない共用領域、`Y` は他の機能ID）。

| 送り元 | 送り先 | 結果 | 根拠 |
|---|---|---|---|
| S | `X` の領域 | 許可 | ⑤ |
| `X` の領域 | S | 許可 | ⑤ |
| S | 自分の一時領域 | 許可 | ⑤ |
| 自分の一時領域 | S | 許可 | ⑤ |
| S | S2 | 許可 | ⑤ |
| S | S（同じ共用領域の中） | 許可 | ⑤ |
| S | `Y` の領域 | `X → Y` のルールがあれば許可 | ⑥ |
| `Y` の領域 | S | `Y → X` のルールがあれば許可 | ⑥ |
| N | どこでも | 拒否 | ①' |
| どこでも | N | 拒否 | ①' |
| S（束縛なし） | どこでも | 拒否 | S が自領域でないので ①' |
| S（束縛されているが、機能ID が設定にない） | どこでも | 拒否 | `ownFunctionId()` が null なので S は自領域でなく ①'（設計レビュー R-03） |
| S | 他の機能の一時領域（このマネージャが払い出していない `TempSpace`） | 拒否 | ①（設計レビュー R-03） |
| S | 設定にない機能ID の `FunctionSpace` | 拒否 | `rootOf`（設計レビュー R-03） |
| 設定にない ID で手作りした `SharedSpace` | どこでも | 拒否 | 自領域でないので ①'（設計レビュー R-03） |
| どれでも（閉じたマネージャ） | どれでも | 拒否 | `ensureOpen`（設計レビュー R-03） |

コピー・移動の実際の処理（アトミックな確定、別のファイルシステムの間の切り替え）は変えません（BR5.5）。

### WF5 事例（BR7.1〜BR7.4）

1. `application.yml` に共用領域を 1 つ定義する。例：ID `exchange`、基底ディレクトリ `app`、サブパス `shared/exchange`、`function-ids: [func-ingest]`。ここに書くのは機能ID で、URL の接頭辞（`ingest`）ではない（設計レビュー R-01）。2 つの接頭辞の機能ID（`func-ingest`、`func-report`）のうち、片方だけを許可する。
2. `SampleProperties` に共用領域の一覧（省略時は空）を加え、`FileSpacesConfiguration` で `SharedSpaceDefinition` に変換して、4 引数の `FileSpacesConfig` を作る（BR7.1）。
3. `FileController` に 3 つのエンドポイントを加える（BR7.2）。
   - 各エンドポイントでは、まず `manager.sharedSpace(sharedId)` を呼び、`SpaceAccessDeniedException` なら 404 の `ResponseStatusException` にする（BR7.3）。
   - 続けて、既存のファイル API と同じく `write`、`readAllBytes`、`listFiles` を呼ぶ。ここでの拒否は、既存の変換で 403 になる。
4. テストでは、2 つの接頭辞から同じ共用領域を呼ぶ（BR7.4）。
   - 許可された側：書いたものを読めること、一覧に出ること。
   - 許可されていない側：書き込み・読み込み・一覧が 403 になること。
   - 未定義の共用領域：404 になること。
   - どの応答の本文にも、実際のパスが出ないこと。
5. 事例の README に、設定と `curl` の例を加える。

## 3. 状態遷移

共用領域とそのハンドルには、状態の遷移はありません。

- `SharedSpace` は不変の値です。
- 共用領域の中身は、マネージャを閉じても残ります（BR4.5）。
- マネージャの「開いている → 閉じた」の遷移は既存のままで、閉じた後は `sharedSpace` も拒否します。

## 4. エラーの扱い

| 場面 | 例外 | 事例での HTTP |
|---|---|---|
| 設定の違反（BR1.x） | `IllegalArgumentException`（構築時） | 起動の失敗 |
| 初期化での重なり・領域外（BR2.1） | `IllegalArgumentException` | 起動の失敗 |
| `sharedSpace` の未定義の ID（BR3.2） | `SpaceAccessDeniedException` | 404（コントローラで変換） |
| 許可されていない・束縛されていない操作（BR4.2） | `SpaceAccessDeniedException` | 403 |
| 許可されていない共用領域の転送（BR5.1） | `SpaceAccessDeniedException` | 事例には転送のエンドポイントがない |
| パスの違反（BR4.4） | `InvalidSpacePathException` | 400（既存） |
| 入出力の失敗 | `SpaceIoException`（既存） | 既存のとおり |

## 5. ER 図（entities.md からの写し）

```mermaid
erDiagram
    FileSpacesConfig ||--o{ SharedSpaceDefinition : "sharedSpaces"
    FileSpacesConfig ||--o{ SpaceDefinition : "spaces"
    FileSpacesConfig ||--o{ BaseDirectory : "baseDirectories"
    SharedSpaceDefinition }o--|| BaseDirectory : "baseDirectory"
    SharedSpaceDefinition }o--o{ SpaceDefinition : "functionIds"
    FileSpaces ||--|| FileSpacesConfig : "config"
    SharedSpace ||..|| SharedSpaceDefinition : "same id"
```

テキストでの代替：

- `FileSpacesConfig` は、`SharedSpaceDefinition` を 0 個以上持つ（ほかに、`SpaceDefinition` と `BaseDirectory` も持つ）。
- `SharedSpaceDefinition` は、`BaseDirectory` を 1 つ参照する。また、機能ID の `SpaceDefinition` を 1 つ以上参照する。
- `FileSpaces` は、`FileSpacesConfig` を 1 つ持つ。
- `SharedSpace` は、同じ ID の `SharedSpaceDefinition` を指す（参照は持たず、ID で引く）。

## 6. ルールの一覧（rules.md からの写し）

| グループ | ルール | 要点 |
|---|---|---|
| BR1 設定の検証 | BR1.1〜BR1.9 | ID の形と重複、使ってよい機能ID、置き場所の重なり、ルールへの記載の禁止、3 引数のコンストラクタ |
| BR2 初期化 | BR2.1〜BR2.2 | ルートの作成と実パスの検査、不変の表 |
| BR3 ハンドル | BR3.1〜BR3.3 | `SharedSpace`、`sharedSpace(id)`、`space` での拒否 |
| BR4 直接の操作 | BR4.1〜BR4.7 | 自領域の判定、拒否、ルート、パスの検査、close、持ち主の区別なし、メッセージ |
| BR5 転送 | BR5.1〜BR5.5 | 不許可の先の拒否、現在の機能ID への置き換え、同じ ID の許可、ルールでの判定 |
| BR6 同時の書き込み | BR6.1 | ロックなし |
| BR7 事例 | BR7.1〜BR7.4 | 設定、エンドポイント、404 と 403、テストと README |
| BR8 文書 | BR8.1〜BR8.2 | README と design-notes |
| BR9 非機能 | BR9.1〜BR9.5 | 静的な検査、既存の動き、公開 API の差分、安全側の既定、テスト |

## 7. テストの方針（NFR5）

- 共用領域用の設定は、既存の `TestConfigs.specSpaces()` を変えずに、別の構成を用意する（所見 8、10）。例：機能ID `a`・`b`・`c`、共用領域 `s1`（`a`・`b` に許可）・`s2`（`a` に許可）、ルール `a → c`。
- WF3 の表と WF4 の表の各行を、それぞれテストにする。
- 偽造した `SpacePath`（`ForgedSpacePathTest` と同じ作り）が、共用領域でも拒否されることを確かめる。
- 設定の違反（BR1.1〜BR1.8）を、1 つずつテストにする。
- 拒否のメッセージに、使ってよい機能ID の一覧と実際のパスが含まれないことを確かめる（BR4.7）。

## 8. 要件からの補足と決定

- `FileSpacesConfig` は record のまま 4 つの要素にする（Q1）。正準コンストラクタは 4 引数に変わる。3 引数で呼ぶコードはそのまま動くが、record の分解（パターン）で `FileSpacesConfig` を受けているコードは、要素が増えるので直す必要がある。これを互換性の影響として design-notes に書く（NFR3）。
- `functionIds` は `Set<String>` で受ける（Q2）。
- 拒否のメッセージに、使ってよい機能ID の一覧は書かない（Q3）。
- 事例の設定には機能ID を書く（Q4）。404 はコントローラで変換し、基盤は変えない（Q5）。
- 画面はないので、`frontend-components.md` は作らない。
- **共用領域の ID の存在が分かること**（設計レビュー R-04）：`sharedSpace(id)` は許可を見ずにハンドルを返すので、事例では未定義が 404、許可されていないものが 403 になる。そのため、許可されていない機能にも、その共用領域の ID が存在するかどうかは分かる。要件 FR6.3 の求めどおりで、ID は秘密の情報ではない（領域の中身と構成は見えない）ので、受け入れる。このことを事例の README と design-notes に書く（BR8.2、BR7.4）。あわせて、ID の有無も隠したいアプリでは、両方を同じ状態コード（例：404）にすればよいことを添える。
