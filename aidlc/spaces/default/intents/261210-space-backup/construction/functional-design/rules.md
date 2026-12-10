# 業務規則：領域の退避

F は現在の有効な機能ID（束縛されていて、設定にある機能ID）を表す。「ルート」は対象の領域の領域ルートの実パス、「退避先」は `ルート/backup/<日時>` を表す。項目の種類（ディレクトリ・通常のファイル・シンボリックリンク・その他）は、リンクをたどらずに読んだ属性で決める（entities.md の `BackupItem`）。

```yaml
rules:
  - id: BR1.1
    statement: FileSpaceManager に、領域を 1 つ受け取って退避する操作 backup(Space) を足す
    category: policy
    applies_to: FileSpaceManager / DefaultFileSpaceManager
    trigger: 利用側が退避を呼ぶ
    logic: IF 呼ばれた THEN BR4 の判定を通った領域について、BR1.2〜BR6.4 のとおり退避し、退避先の SpacePath を返す
    violation: 引数が null なら NullPointerException（既存の操作と同じ）
    source: FR1.1
  - id: BR1.2
    statement: 退避先は ルート/backup/<日時> とし、<日時> は退避を始めたときの時刻を yyyy-MM-dd_HHmmssSSS の形にしたもの
    category: calculation
    applies_to: BackupName
    trigger: 退避の開始
    logic: 時計から時刻を 1 回だけ取り、年4桁-月2桁-日2桁_時2桁分2桁秒2桁ミリ秒3桁（0 埋め）にする
    violation: なし
    source: FR1.2
  - id: BR1.3
    statement: 戻り値は、対象の領域の backup/<日時> を指す SpacePath
    category: calculation
    applies_to: BackupOperation
    trigger: 退避の完了
    logic: space.path("backup/" + <日時>) を返す。toString は "<領域ID>:/backup/<日時>"
    violation: なし
    source: FR1.3
  - id: BR1.4
    statement: ルートの直下に backup がなければ、ディレクトリとして作る。あれば、そのまま使う
    category: policy
    applies_to: BackupRoot
    trigger: 退避の開始（BR4 の判定と BR6.2 の検査の後）
    logic: IF backup がない THEN ディレクトリを作る。作ろうとしたときに別の主体が先に作っていた場合は、それがディレクトリなら使う（BR6.2 の検査をし直す）
    violation: 作れない場合は SpaceIoException（BR6.3 の前の段階なので、何も移していない）
    source: FR1.4

  - id: BR2.1
    statement: ルートの配下を、リンクをたどらずに上から順に歩き、除外しない項目を、退避先の同じ相対パスへ写す
    category: policy
    applies_to: BackupItem
    trigger: 退避先を作った後
    logic: ルートから深さ優先で歩く。ディレクトリは中に入る前に BR2.2 を、それ以外の項目は BR2.3〜BR2.6 を行う。歩く順番は決めない（結果は順番によらない）
    violation: 歩けない（読めないディレクトリなど）場合は BR6.3
    source: FR2.1
  - id: BR2.2
    statement: ディレクトリは元の場所に残し、退避先の同じ相対パスにディレクトリを作ってから中に入る。中が空のディレクトリも作る。作るディレクトリは既定の属性で作り、元の権限・更新時刻は引き継がない
    category: policy
    applies_to: BackupItem(DIRECTORY)
    trigger: 歩いている途中でディレクトリに入る前
    logic: IF 除外しないディレクトリ THEN 退避先に同じ相対パスのディレクトリを作る（親は先に作ってある）。元のディレクトリは消さない
    violation: 作れない場合は BR6.3
    source: FR2.2
  - id: BR2.3
    statement: シンボリックリンクは、リンクそのものを移す。リンク先のディレクトリの中には入らず、リンク先には触れない
    category: policy
    applies_to: BackupItem(SYMBOLIC_LINK)
    trigger: 歩いている途中でリンクに出会ったとき
    logic: IF シンボリックリンク THEN BR2.6 の方法でリンクそのものを退避先の同じ相対パスへ移す
    violation: 移せない場合は BR6.3
    source: FR2.3
  - id: BR2.4
    statement: 特殊ファイルと、ライブラリのパスの規則で表せない名前の項目も、その項目そのものを同じ相対パスで移す。中身は開かない
    category: policy
    applies_to: BackupItem(OTHER) と、名前が規則（仕様 6.1）に合わない項目
    trigger: 歩いている途中で出会ったとき
    logic: IF 特殊ファイル、または規則で表せない名前 THEN BR2.6 の方法で移す。名前の検査（SpacePath への変換）はしない
    violation: 移せない場合は BR6.3
    source: FR2.4
  - id: BR2.5
    statement: 名前が . で始まる項目も、ほかの項目と同じに扱う
    category: policy
    applies_to: BackupItem
    trigger: 歩いている途中
    logic: 隠しファイル・隠しディレクトリを特別扱いしない（除外は BR3.1・BR3.2 だけ）
    violation: なし
    source: FR2.5
  - id: BR2.6
    statement: 移すときはまず名前の付け替え（アトミックな移動。AtomicMover）を使う。付け替えられない（AtomicMoveNotSupportedException）項目だけ、種類ごとに切り替える
    category: policy
    applies_to: BackupItem（ディレクトリ以外）
    trigger: 項目を移すとき
    logic: |
      まず AtomicMover で移す。AtomicMoveNotSupportedException のときだけ、次のとおりにする。
      - 名前が規則で表せない項目：BR6.3 の失敗にする
      - 通常のファイル：既存の move のフォールバックと同じく、一時名経由でコピーして（書きかけを見せない）から元を消す
      - シンボリックリンク：退避先に、元と同じリンク先を指すリンクを作ってから元のリンクを消す。リンク先は読まない
      - その他（特殊ファイル）：BR6.3 の失敗にする
    violation: BR6.3
    source: FR2.6

  - id: BR3.1
    statement: ルートの直下の backup とその配下は退避しない。ルートより下の階層の backup という名前のディレクトリは、普通のディレクトリとして退避する
    category: constraint
    applies_to: BackupItem
    trigger: 歩いている途中でディレクトリに入る前
    logic: IF 項目がルート/backup そのもの THEN 中に入らず飛ばす。IF ルート/IN/backup のように下の階層 THEN BR2.2 のとおり扱う
    violation: なし
    source: FR3.1
  - id: BR3.2
    statement: 名前が .filespace-tmp- で始まる項目は、どの階層にあっても退避しない。元の場所にそのまま残し、ディレクトリなら中にも入らない
    category: constraint
    applies_to: BackupItem
    trigger: 歩いている途中
    logic: IF 名前が予約接頭辞で始まる THEN ディレクトリなら中に入らず飛ばし、それ以外は移さずに飛ばす。判定は既存の SpacePathSupport.isReservedName と同じもの（大文字小文字を区別しない）を使う。大文字小文字を区別しないファイルシステム（macOS・Windows）でも .FILESPACE-TMP-x を退避しないため
    violation: なし
    source: FR3.2

  - id: BR4.1
    statement: 退避できるのは、対象の領域が自領域のときだけ（直接操作と同じ判定）
    category: authorization
    applies_to: BackupOperation
    trigger: 退避の開始（ファイルシステムに触れる前）
    logic: |
      自領域は次のとおり（既存の isOwn と同じ）。
      - FunctionSpace(F)
      - F に許可された共用領域
      - 実行領域：F と実行識別名 R を束縛した処理では RunSpace(F, R) だけ。F だけを束縛した処理では F のすべての実行領域
    violation: 自領域でなければ BR4.2
    source: FR4.1
  - id: BR4.2
    statement: 自領域でない領域の退避は、許可ルールがあっても拒否し、何も作らず何も移さない
    category: authorization
    applies_to: BackupOperation
    trigger: BR4.1 で自領域でないとき
    logic: |
      IF 共用領域 THEN 共用領域の拒否の文（既存の deniedShared）。
      IF 同じ機能ID の別の実行の実行領域 THEN 実行領域の拒否の文（既存の deniedRun）。
      ELSE 「自領域ではないため退避できません」。TransferRule は見ない
    violation: SpaceAccessDeniedException
    source: FR4.2
  - id: BR4.3
    statement: 設定にない領域（未定義の機能ID・共用領域・実行領域の組）の退避は拒否し、何も作らず何も移さない
    category: authorization
    applies_to: BackupOperation
    trigger: 退避の開始
    logic: IF 領域ルートが引けない THEN 拒否（既存の rootOf と同じ文）。自領域の判定でも、設定にない領域は自領域にならない
    violation: SpaceAccessDeniedException
    source: FR4.3
  - id: BR4.4
    statement: 一時領域を渡されたら、払い出したものかどうかによらず拒否し、何も作らず何も移さない
    category: authorization
    applies_to: BackupOperation
    trigger: 退避の開始（自領域の判定より先）
    logic: IF space が TempSpace THEN 「一時領域は退避できません」で拒否
    violation: SpaceAccessDeniedException（質問 Q1）
    source: FR4.4
  - id: BR4.5
    statement: 閉じたインスタンスでは、ほかのどの検査よりも先に拒否する
    category: authorization
    applies_to: BackupOperation
    trigger: 退避の開始
    logic: IF close 済み THEN 拒否（null の検査よりも先。既存の ensureOpen）
    violation: SpaceAccessDeniedException
    source: FR4.5

  - id: BR5.1
    statement: 時刻は、サーバーの既定のタイムゾーンで表す
    category: calculation
    applies_to: BackupClock
    trigger: 退避の開始
    logic: 標準の時計は、既定のタイムゾーンの時計（Clock.systemDefaultZone に当たるもの）。時計の時刻をそのタイムゾーンの日時にして BR1.2 の形にする
    violation: なし
    source: FR5.1
  - id: BR5.2
    statement: 時計はテストで差し替えられる。差し替え口はパッケージ内だけにし、利用側には公開しない
    category: policy
    applies_to: BackupClock / FileSpaces
    trigger: テストでマネージャを開くとき
    logic: AtomicMover・LinkCreator と同じく、FileSpaces のパッケージ内の openManager の多重定義で時計を渡す。公開の openManager() は標準の時計を使う
    violation: なし
    source: FR5.2

  - id: BR6.1
    statement: 退避先が既にあれば失敗にし、何も移さない
    category: constraint
    applies_to: BackupDirectory
    trigger: 退避先を作るとき
    logic: 退避先を「なければ作る」1 回の操作で作る。IF 既にある（同じミリ秒の 2 回目、夏時間の重なりなど）THEN 失敗。確認と作成を分けない
    violation: SpaceIoException（原因 FileAlreadyExistsException。文に退避先の SpacePath）
    source: FR6.1
  - id: BR6.2
    statement: ルートの直下に backup という名前でディレクトリでないもの（ファイル・シンボリックリンク・特殊ファイル）があれば失敗にし、何も作らず何も移さない。シンボリックリンクの backup はたどらない
    category: validation
    applies_to: BackupRoot
    trigger: 退避の開始（BR4 の判定の後、backup を作る前）
    logic: IF backup がリンクをたどらずに見てディレクトリでない THEN 失敗
    violation: SpaceIoException（原因 NotDirectoryException。FileSystemException の一種）
    source: FR6.2
  - id: BR6.3
    statement: 退避先を作った後に失敗したら、そこで止めて例外を投げる。それまでに移した項目は戻さない。例外の文に退避先の SpacePath を載せる
    category: policy
    applies_to: BackupOperation
    trigger: BR2 の途中の失敗（ディレクトリを作れない、移せない、歩けない、BR2.6 で移せない種類だった）
    logic: IF 失敗 THEN 残りの項目には触れずに止め、「退避の途中で失敗しました。移した分は元に戻していません。退避先: <領域ID>:/backup/<日時>」の文で投げる。原因の IOException を付ける（作れなかった種類の項目なら、その旨の FileSystemException を原因にする）。BR2.6 のフォールバックで、コピーは済んだが元を消せずに失敗した場合は、その項目が退避先と元の両方に残る。この状態も運用のガイド（FR9.2）に書く
    violation: SpaceIoException
    source: FR6.3
  - id: BR6.4
    statement: 退避の対象が 1 つもない領域でも、空の退避先を作って返す
    category: policy
    applies_to: BackupOperation
    trigger: ルートの中が空、または backup と一時名しかないとき
    logic: BR1.4・BR6.1 のとおり退避先を作り、BR1.3 の SpacePath を返す
    violation: なし
    source: FR6.4
  - id: BR6.5
    statement: 拒否と失敗の例外の文に、実パスと設定の中身を書かない。退避先は SpacePath の形で示す。実パスは原因の IOException の側にだけ出てよい
    category: constraint
    applies_to: BackupException
    trigger: 例外を作るとき
    logic: 文には領域ID・SpacePath・固定の説明だけを書く
    violation: なし（書き方の決まり）
    source: NFR6

  - id: BR7.1
    statement: backup とその配下は普通のディレクトリとファイルとして扱い、既存の API（一覧・読み取り・削除・copy・move・書き込み）をそのまま使える
    category: policy
    applies_to: BackupRoot / BackupDirectory
    trigger: 退避の後に利用側が操作するとき
    logic: 既存の操作に backup の特別扱いを入れない。権限とパスの検査はほかと同じ
    violation: なし
    source: FR7.1, FR7.2

  - id: BR8.1
    statement: 事例に、自分の機能ID の機能ID領域を退避する API を足す
    category: policy
    applies_to: SampleBackupApi
    trigger: POST /{p}/backup
    logic: manager.backup(manager.currentSpace()) を呼び、BR8.4 の応答を返す
    violation: BR8.5
    source: FR8.1
  - id: BR8.2
    statement: 事例に、共用領域を退避する API を足す
    category: policy
    applies_to: SampleBackupApi
    trigger: POST /{p}/shared/{sharedId}/backup
    logic: 既存の共用領域の API と同じく sharedSpace で取り（設定にない共用領域は 404）、backup を呼ぶ。使ってよくない共用領域は 403
    violation: BR8.5
    source: FR8.1
  - id: BR8.3
    statement: 事例に、実行領域を退避する API と、接頭辞 batch → func-batch を足す
    category: policy
    applies_to: SampleBackupApi / SamplePrefixBatch
    trigger: POST /{p}/runs/{functionId}/{runName}/backup
    logic: 既存の実行領域の API と同じく runSpace で取り（設定にない組は 404）、backup を呼ぶ。/batch/runs/func-batch/run-1/backup は自領域なので退避できる。ほかの接頭辞からは 403
    violation: BR8.5
    source: FR8.1
  - id: BR8.4
    statement: 成功のときは 201 Created で、本文に退避先の領域ルートからの相対パスを返す
    category: policy
    applies_to: SampleBackupApi
    trigger: 退避の成功
    logic: '本文 {"backup": "backup/<日時>"}（戻り値の SpacePath の相対パス）'
    violation: なし
    source: FR8.2
  - id: BR8.5
    statement: 拒否と失敗は、既存の ApiExceptionHandler の対応で状態コードにする
    category: policy
    applies_to: SampleBackupApi
    trigger: 例外が投げられたとき
    logic: SpaceAccessDeniedException は 403。SpaceIoException は原因の型で決める（NoSuchFileException は 404、FileAlreadyExistsException は 409、NotDirectoryException は 400、それ以外は 500）。途中の失敗（BR6.3）も原因の型で決まるので、500 とは限らない（例：移している最中に別の主体が項目を消せば 404）。設定にない共用領域・実行領域は 404
    violation: なし
    source: FR8.2
  - id: BR8.6
    statement: 事例の結合テストで、成功（構造を保って移ること、応答の本文）と拒否（403・404）を確かめる
    category: policy
    applies_to: 事例のテスト
    trigger: テストの実行
    logic: 3 つの API の成功と、使ってよくない共用領域・他の機能ID の実行領域の 403、設定にない領域の 404 を確かめる
    violation: なし
    source: FR8.3
```

## 規則の要約

| ID | 内容 | 出どころ |
|---|---|---|
| BR1.1〜BR1.4 | 退避の操作、退避先の名前と戻り値、`backup` を作る | FR1.1〜FR1.4 |
| BR2.1〜BR2.6 | リンクをたどらずに歩き、ディレクトリは写して残し、それ以外は移す。付け替えられない項目の種類ごとの扱い | FR2.1〜FR2.6 |
| BR3.1〜BR3.2 | ルートの直下の `backup` と、作業中の一時名を除外する | FR3.1〜FR3.2 |
| BR4.1〜BR4.5 | 自領域だけ。拒否のときは何もしない。一時領域と閉じたインスタンスを拒否 | FR4.1〜FR4.5 |
| BR5.1〜BR5.2 | 既定のタイムゾーンの時計。テストで差し替える（パッケージ内） | FR5.1〜FR5.2 |
| BR6.1〜BR6.5 | 衝突・`backup` がディレクトリでない・途中の失敗・空の領域・例外の文 | FR6.1〜FR6.4、NFR6 |
| BR7.1 | `backup` は普通のディレクトリ | FR7.1〜FR7.2 |
| BR8.1〜BR8.6 | 事例の 3 つの API、接頭辞 `batch`、応答、状態コード、結合テスト | FR8.1〜FR8.3 |

文書（FR9）は設計の規則ではなく、コード生成で書く成果物なので、traceability.json で後の段階に回す。
