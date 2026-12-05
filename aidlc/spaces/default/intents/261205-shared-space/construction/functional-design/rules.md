# ルール：共用領域（SharedSpace）

## Sources

- `inception/requirements-analysis/requirements.md`（FR1〜FR7、NFR1〜NFR5）
- `construction/functional-design/functional-design-questions.md`（Q1〜Q5、まとめの確認）
- `entities.md`（この段階）
- コード知識ベース：`aidlc/spaces/default/codekb/java-file-space-manager/code-quality-assessment.md` の「このワークフローに関わる所見」

```yaml
rules:
  # --- BR1 設定の検証（構築時） ---
  - id: BR1.1
    statement: 共用領域の ID は、空でなく、/ を含まず、@ で始まらない。
    category: validation
    applies_to: SharedSpaceDefinition.id
    trigger: SharedSpaceDefinition の構築
    logic: IF ID が null または空 THEN 拒否。IF / を含む THEN 拒否。IF @ で始まる THEN 拒否（@ は特別な ID のために予約）
    violation: IllegalArgumentException（null は NullPointerException）
    source: FR1.4
  - id: BR1.2
    statement: 共用領域の基底ディレクトリ名とサブパスは、SpaceDefinition と同じ規則で検証する。
    category: validation
    applies_to: SharedSpaceDefinition.baseDirectory, SharedSpaceDefinition.subPath
    trigger: SharedSpaceDefinition の構築
    logic: IF 基底ディレクトリ名が空 THEN 拒否。IF サブパスが相対パスの規則（SpacePathSupport.validate）に違反 THEN 拒否
    violation: IllegalArgumentException
    source: FR1.1
  - id: BR1.3
    statement: 使ってよい機能ID の集合は、1 つ以上で、null の要素を含まない。Set.copyOf で不変にする。
    category: validation
    applies_to: SharedSpaceDefinition.functionIds
    trigger: SharedSpaceDefinition の構築
    logic: IF 集合が null THEN NullPointerException。IF 空 THEN 拒否。Set.copyOf の前に、要素を 1 つずつ見て null があれば拒否する（Set.copyOf は null の要素に NullPointerException を投げるので、先に検査する。設計レビュー R-06）。ELSE Set.copyOf で不変の集合として持つ
    violation: IllegalArgumentException（集合自体が null なら NullPointerException）
    source: FR1.5
  - id: BR1.4
    statement: 共用領域の ID は、機能ID、@temp、他の共用領域の ID と重ならない（領域の ID は 1 つの名前空間）。
    category: validation
    applies_to: FileSpacesConfig
    trigger: FileSpacesConfig の構築
    logic: IF 共用領域の ID が、spaces の ID か、先に見た共用領域の ID と同じ THEN 拒否
    violation: IllegalArgumentException（「領域ID が重複しています」）
    source: FR1.4
  - id: BR1.5
    statement: 使ってよい機能ID は、どれも spaces に定義された機能ID（一時領域でない定義）である。
    category: validation
    applies_to: FileSpacesConfig
    trigger: FileSpacesConfig の構築
    logic: IF 集合の要素が、一時領域でない SpaceDefinition の ID でない THEN 拒否（未定義の ID、@temp、共用領域の ID はすべてここで拒否される）
    violation: IllegalArgumentException
    source: FR1.5
  - id: BR1.6
    statement: 共用領域は、定義済みの基底ディレクトリだけを参照できる。
    category: validation
    applies_to: FileSpacesConfig
    trigger: FileSpacesConfig の構築
    logic: IF 共用領域の baseDirectory が baseDirectories にない THEN 拒否
    violation: IllegalArgumentException
    source: FR1.1
  - id: BR1.7
    statement: 共用領域の置き場所も、同じ基底ディレクトリの他の領域（機能ID・一時・共用）と要素単位で重なってはならない。
    category: constraint
    applies_to: FileSpacesConfig
    trigger: FileSpacesConfig の構築
    logic: IF 同じ基底ディレクトリの 2 つの領域のサブパスで、一方が他方の要素単位の接頭辞（同じを含む）THEN 拒否。既存の checkNoOverlap に共用領域も入れる
    violation: IllegalArgumentException
    source: FR1.7
  - id: BR1.8
    statement: 許可ルールの送り元・送り先に、共用領域の ID は書けない。
    category: validation
    applies_to: FileSpacesConfig.transfers
    trigger: FileSpacesConfig の構築
    logic: IF ルールの from または to が共用領域の ID THEN 拒否（@temp と同じ理由：共用領域は現在の機能ID として判定する）
    violation: IllegalArgumentException
    source: FR1.6
  - id: BR1.9
    statement: FileSpacesConfig は 4 つの要素（sharedSpaces を追加）の record とし、3 引数のコンストラクタは sharedSpaces を空にして 4 引数に委ねる。
    category: constraint
    applies_to: FileSpacesConfig
    trigger: FileSpacesConfig の構築
    logic: IF 3 引数で作る THEN 共用領域なしの設定として、いまと同じ検証だけが効く
    violation: なし（既存の呼び出しとテストが変更なしで通ることを NFR2 で確かめる）
    source: FR1.2, FR1.3
  # --- BR2 初期化 ---
  - id: BR2.1
    statement: 初期化では、共用領域のルートも、他の領域と同じく作成し、実パスに解決し、基底ディレクトリの配下か、他の領域のルートと重ならないかを確かめる。
    category: constraint
    applies_to: FileSpaces.initialize
    trigger: FileSpaces の初期化
    logic: 共用領域ごとに、ルートを作る → 実パスに解決 → 基底ディレクトリの実パスの配下でなければ拒否 → すべての領域のルート（基底ディレクトリをまたぐ）と、どちらの向きでも重なれば拒否
    violation: IllegalArgumentException（作成の失敗は既存と同じ扱い）
    source: FR1.7
  - id: BR2.2
    statement: 共用領域のルートと、使ってよい機能ID の集合を、ID ごとに不変の表として FileSpaces に持つ。パッケージ内の取得口から引く。
    category: constraint
    applies_to: FileSpaces
    trigger: FileSpaces の初期化
    logic: sharedRoots（ID → 実パス）と sharedMembers（ID → 集合）を Map.copyOf で持つ。取得口は sharedRoot(id) と isSharedMember(id, functionId)
    violation: なし
    source: FR1.3
  # --- BR3 ハンドル ---
  - id: BR3.1
    statement: SharedSpace は ID だけを持つ record で、null と空文字だけを拒否する。設定にあるかは見ない。
    category: validation
    applies_to: SharedSpace
    trigger: SharedSpace の構築
    logic: IF ID が null THEN NullPointerException。IF 空 THEN IllegalArgumentException。ELSE 作る（FunctionSpace と同じ）
    violation: NullPointerException または IllegalArgumentException
    source: FR2.1, FR2.3
  - id: BR3.2
    statement: FileSpaceManager#sharedSpace(id) は、設定にある共用領域の ID ならハンドルを返し、そうでなければ拒否する。許可は見ない。
    category: authorization
    applies_to: FileSpaceManager.sharedSpace
    trigger: sharedSpace の呼び出し
    logic: 閉じていれば拒否。IF id が null、または sharedRoots にない（機能ID・@temp を含む）THEN 拒否。ELSE new SharedSpace(id)
    violation: SpaceAccessDeniedException（「設定にない共用領域です: <id>」）
    source: FR2.2
  - id: BR3.3
    statement: space(functionId) に共用領域の ID を渡すと、いまと同じく拒否する。
    category: authorization
    applies_to: FileSpaceManager.space
    trigger: space の呼び出し
    logic: functionRoots にないので、いまの判定のまま拒否される（変更なし）
    violation: SpaceAccessDeniedException
    source: FR2.4
  # --- BR4 直接の操作 ---
  - id: BR4.1
    statement: 共用領域は、機能ID が束縛され、設定にあり、その共用領域の使ってよい機能ID に含まれるときだけ「自領域」とする。
    category: authorization
    applies_to: DefaultFileSpaceManager.isOwn
    trigger: 直接の操作（listFiles、newInputStream、readAllBytes、newOutputStream、write、createDirectories、delete）と転送の判定
    logic: isOwn の switch に SharedSpace の分岐を加える。current = ownFunctionId()。IF current が null THEN false。ELSE isSharedMember(id, current)
    violation: 自領域でないので、直接の操作は SpaceAccessDeniedException
    source: FR3.1
  - id: BR4.2
    statement: 許可されていない機能ID と、束縛されていない状態では、共用領域のすべての操作を拒否する。一覧も認めない。
    category: authorization
    applies_to: DefaultFileSpaceManager
    trigger: 共用領域の直接の操作
    logic: IF isOwn が false THEN 拒否。isListableOther は FunctionSpace だけを対象とするので、共用領域の一覧の例外にはならない（instanceof の判定はそのまま正しい）
    violation: SpaceAccessDeniedException
    source: FR3.2, FR3.3
  - id: BR4.3
    statement: 共用領域のルートは sharedRoot(id) から引き、設定にない ID は拒否する。
    category: authorization
    applies_to: DefaultFileSpaceManager.rootOf
    trigger: 操作で領域のルートが要るとき
    logic: rootOf の switch に SharedSpace の分岐を加える。IF sharedRoot(id) が空 THEN 拒否
    violation: SpaceAccessDeniedException（「設定にない共用領域です: <id>」）
    source: FR2.3, FR3.4
  - id: BR4.4
    statement: パスの検査（相対パスの再検証、実パスでの領域外の拒否、リンクの扱い、ルートの削除の拒否）は、他の領域と同じものを共用領域にも掛ける。
    category: constraint
    applies_to: DefaultFileSpaceManager
    trigger: 共用領域の直接の操作と転送
    logic: requireDirect、PathGuard、delete のルート拒否は種類に依存しないので、そのまま効く（変更なし）
    violation: InvalidSpacePathException または SpaceAccessDeniedException（既存と同じ）
    source: FR3.4
  - id: BR4.5
    statement: close() は払い出した一時領域だけを消し、共用領域には触れない。
    category: policy
    applies_to: DefaultFileSpaceManager.close
    trigger: close の呼び出し
    logic: 変更なし（issuedTemps だけを消す）
    violation: なし
    source: FR3.5
  - id: BR4.6
    statement: 許可された機能ID は、同じ共用領域の中の、他の機能ID が置いたファイルも上書き・削除できる。持ち主は区別しない。
    category: policy
    applies_to: 共用領域の中のファイル
    trigger: 共用領域の書き込み・削除
    logic: 共用領域の中では、ファイルごとの権限を持たない（BR4.1 を満たせば、どのファイルも操作できる）
    violation: なし
    source: FR3.1
  - id: BR4.7
    statement: 共用領域の拒否のメッセージには、共用領域の ID と現在の機能ID だけを書き、使ってよい機能ID の一覧は書かない。実際のパスも書かない（既存の方針どおり）。
    category: policy
    applies_to: SpaceAccessDeniedException のメッセージ
    trigger: 共用領域に関わる拒否
    logic: 例：「共用領域 <id> の使用は許可されていません（機能ID: <current>）」。束縛されていない場合は「機能ID が束縛されていません」の旨。出す箇所は requireDirect、listFiles、checkTransfer の手順 ①' で、共通の補助メソッドで文を作る（functional-spec.md WF3。設計レビュー R-02）
    violation: なし（テストでメッセージに一覧が含まれないことを確かめる）
    source: FR3.2, NFR4
  # --- BR5 コピー・移動の判定 ---
  - id: BR5.1
    statement: 送り元か送り先に、自領域でない共用領域があれば、許可ルールを見る前に拒否する。
    category: authorization
    applies_to: DefaultFileSpaceManager.checkTransfer
    trigger: copy または move
    logic: 既存の手順 ①（自領域でない一時領域の拒否）の直後に、IF (from が SharedSpace かつ isOwn(from) が false) または (to が SharedSpace かつ isOwn(to) が false) THEN 拒否
    violation: SpaceAccessDeniedException
    source: FR4.4, FR4.5
  - id: BR5.2
    statement: 自分の一時領域と、自領域の共用領域を、判定用に「現在の機能ID」に置き換える。
    category: authorization
    applies_to: DefaultFileSpaceManager.checkTransfer
    trigger: copy または move
    logic: 既存の fromTemp / toTemp を、fromMapped（from が TempSpace または SharedSpace）/ toMapped に一般化する。手順 ③（両方が自分の一時領域なら束縛を問わず許可）は TempSpace どうしに限ったまま残す。IF mapped が絡み current が null THEN 拒否。ELSE mapped 側の ID を current に置き換える
    violation: SpaceAccessDeniedException
    source: FR4.1, FR4.5
  - id: BR5.3
    statement: 置き換えた後の ID が同じなら、許可ルールなしで許可する。
    category: authorization
    applies_to: DefaultFileSpaceManager.checkTransfer
    trigger: copy または move
    logic: IF fromId と toId が等しい THEN 許可（共用領域 ⇔ 自分の機能ID 領域・自分の一時領域・別の許可された共用領域、同じ共用領域の中）
    violation: なし
    source: FR4.1
  - id: BR5.4
    statement: 置き換えた後の ID が異なれば、現在の機能ID を当てはめた許可ルールで判定する。
    category: authorization
    applies_to: DefaultFileSpaceManager.checkTransfer
    trigger: copy または move
    logic: allows(fromId, toId, action, current)。共用領域 → 機能ID Y は (current, Y)、Y → 共用領域 は (Y, current) のルールが要る（既存の手順 ⑥ のまま）
    violation: SpaceAccessDeniedException（「<action> の許可ルールがありません」）
    source: FR4.2, FR4.3
  - id: BR5.5
    statement: コピー・移動のアトミックな確定と、別のファイルシステムの間の扱いは、種類に依存しない既存の処理をそのまま使う。
    category: constraint
    applies_to: DefaultFileSpaceManager.copy, DefaultFileSpaceManager.move
    trigger: copy または move
    logic: 変更なし
    violation: 既存と同じ
    source: FR4.6
  # --- BR6 同時の書き込み ---
  - id: BR6.1
    statement: 基盤は共用領域にロックを持たない。write とファイルのコピーはアトミックに確定し、最後に確定したものが残る。排他はアプリの責務とする。
    category: policy
    applies_to: 共用領域
    trigger: 複数の処理からの同時の書き込み
    logic: 変更なし。既知の限界（ディレクトリの付け替えの競合、TOCTOU）が起きやすくなることを design-notes に書く
    violation: なし
    source: FR5.1, FR5.2
  # --- BR7 事例 ---
  - id: BR7.1
    statement: 事例の設定 record は共用領域の一覧（id、base-directory、sub-path、function-ids）を受け、省略時は空のリストにして、基盤の SharedSpaceDefinition に変換する。
    category: constraint
    applies_to: 事例の SampleProperties と FileSpacesConfiguration
    trigger: 事例の起動
    logic: function-ids には機能ID を書く（Q4）。検証は基盤の構築時の検査に任せる。application.yml には共用領域を 1 つ定義し、2 つの接頭辞の機能ID のうち片方だけを許可する
    violation: 起動の失敗（基盤の IllegalArgumentException）
    source: FR6.1
  - id: BR7.2
    statement: 事例に PUT と GET の /{p}/shared/{sharedId}/files/{*path} と、GET の /{p}/shared/{sharedId}/files?dir= を加える。動きは既存のファイル API と同じにする。
    category: constraint
    applies_to: 事例の FileController
    trigger: HTTP リクエスト
    logic: manager.sharedSpace(sharedId).path(path) に対して write、readAllBytes、listFiles を呼ぶ
    violation: 例外は BR7.3 と既存の変換のとおり
    source: FR6.2
  - id: BR7.3
    statement: 事例では、sharedSpace(sharedId) の拒否を 404、その後の操作の拒否を 403 にする。
    category: policy
    applies_to: 事例の FileController と ApiExceptionHandler
    trigger: 共用領域のエンドポイントの例外
    logic: コントローラで sharedSpace の SpaceAccessDeniedException を捕まえ、404 の ResponseStatusException にする（Q5）。操作の拒否は既存の変換で 403。本文に実際のパスを出さない
    violation: なし
    source: FR6.3
  - id: BR7.4
    statement: 事例のテストで、許可された側の読み書きと一覧、許可されていない側の 403、未定義の共用領域の 404 を確かめる。README に設定と呼び出しの例を加える。
    category: policy
    applies_to: 事例のテストと README
    trigger: 事例のビルド
    logic: 2 つの接頭辞から同じ共用領域を呼ぶ
    violation: テストの不合格
    source: FR6.4, FR6.5
  # --- BR8 文書 ---
  - id: BR8.1
    statement: 基盤の README に、共用領域の概念、設定の例、sharedSpace の使い方、転送の判定の表、他の機能のファイルも削除できること、中身を外へ渡せることを書く。
    category: policy
    applies_to: README.md
    trigger: 作業の完了
    logic: 受け入れ条件（FR7）の項目があるかで確かめる
    violation: レビューでの指摘
    source: FR7.1
  - id: BR8.2
    statement: design-notes に、共用領域の判定の規則、中身を外へ渡す経路、同時の書き込みの限界、FileSpaceManager に抽象メソッドを加えた互換性の影響を書く。
    category: policy
    applies_to: docs/design-notes.md
    trigger: 作業の完了
    logic: 受け入れ条件（FR7）の 4 項目があるかで確かめる。あわせて、許可されていない機能にも共用領域の ID の有無が分かること（事例の 404 と 403）を、受け入れた事項として書く（設計レビュー R-04）
    violation: レビューでの指摘
    source: FR7.2
  # --- BR9 非機能（設計レビュー R-05） ---
  - id: BR9.1
    statement: 基盤と事例の新しいコードは、Error Prone、NullAway、-Xlint:all -Werror、Spotless のライセンスヘッダ、ArchUnit を、抑止なしで通す。
    category: constraint
    applies_to: 基盤と事例のビルド
    trigger: ビルド
    logic: IF 新しいコードで検査が通らない THEN コードを直す。抑止や検査の緩和はしない
    violation: ビルドの失敗
    source: NFR1
  - id: BR9.2
    statement: 共用領域を定義しない設定では、いまの動きを変えない。基盤と事例の既存のテストは、変更なしですべて合格する。
    category: constraint
    applies_to: 基盤と事例
    trigger: ビルド
    logic: 既存のテストのファイルを変えずに実行し、すべて合格することを確かめる
    violation: テストの不合格
    source: NFR2
  - id: BR9.3
    statement: 公開 API に加えるのは SharedSpace、SharedSpaceDefinition、FileSpacesConfig の要素と 4 引数のコンストラクタ、FileSpaceManager#sharedSpace だけとし、ほかの公開の型とシグネチャは変えない。
    category: constraint
    applies_to: 基盤の公開 API
    trigger: Build and Test
    logic: 作業の開始時点との差分で、公開の型とメソッドのシグネチャの変化を確かめる。FileSpaceManager の抽象メソッドの追加と、FileSpacesConfig の record の分解への影響は、design-notes に互換性の影響として書く
    violation: 差分での不一致
    source: NFR3
  - id: BR9.4
    statement: 共用領域を使えるのは明示的に許可した機能ID だけで、判定の漏れは拒否側に倒れる。
    category: authorization
    applies_to: DefaultFileSpaceManager
    trigger: 共用領域の操作と転送
    logic: BR4.1、BR4.2、BR5.1 の組み合わせで、束縛なし・設定にない機能ID・手作りのハンドル・閉じたマネージャのすべてを拒否する
    violation: SpaceAccessDeniedException
    source: NFR4
  - id: BR9.5
    statement: 共用領域の判定は、許可・拒否・未束縛の組み合わせごとに、別の設定の構成でテストする。
    category: policy
    applies_to: 基盤のテスト
    trigger: ビルド
    logic: functional-spec.md §7 のとおり。WF3・WF4 の表の各行をテストにする
    violation: テストの不足（レビューでの指摘）
    source: NFR5
```

## まとめ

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
