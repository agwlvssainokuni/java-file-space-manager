# 業務規則：実行識別名と実行領域

F は現在の有効な機能ID（束縛されていて、設定にある機能ID）、R は束縛された実行識別名、G は実行領域の持ち主の機能ID を表す。

```yaml
rules:
  - id: BR1.1
    statement: 実行識別名は ExecutionContext の ScopedValue（RUN_NAME）で、機能ID と並べて束縛する
    category: policy
    applies_to: ExecutionContext
    trigger: 処理の入口で束縛する
    logic: IF 処理が実行識別名を使う THEN ScopedValue.where(FUNCTION_ID, F).where(RUN_NAME, R) のように束縛する。機能ID の束縛の仕組みと値の意味は変えない
    violation: なし（束縛しないことも許す）
    source: FR1.1
  - id: BR1.2
    statement: 実行識別名の束縛は、同じスレッドの中の呼び出しにだけ伝わり、スコープを抜けると消える
    category: constraint
    applies_to: ExecutionContext
    trigger: 束縛したスコープの中で別のスレッドに処理を渡したとき
    logic: IF 別のスレッドで動く THEN 実行識別名は束縛されていない
    violation: 別のスレッドでは、実行識別名の束縛を前提にした操作が拒否される
    source: FR1.2

  - id: BR2.1
    statement: 実行領域の定義は、機能ID・実行識別名・基底ディレクトリ名・サブパスを持つ。機能ID・実行識別名・基底ディレクトリ名は null・空文字を拒否する
    category: validation
    applies_to: RunSpaceDefinition
    trigger: 定義の構築
    logic: IF いずれかが null または空文字 THEN 拒否
    violation: IllegalArgumentException
    source: FR2.1, FR2.3
  - id: BR2.2
    statement: 実行識別名に / を含めない
    category: validation
    applies_to: RunSpaceDefinition
    trigger: 定義の構築
    logic: IF 実行識別名が / を含む THEN 拒否
    violation: IllegalArgumentException
    source: FR2.3
  - id: BR2.3
    statement: サブパスは null を拒否し、相対パスの規則（仕様 6.1）に違反すれば拒否する。空文字は受理する
    category: validation
    applies_to: RunSpaceDefinition
    trigger: 定義の構築
    logic: IF サブパスが null THEN 拒否。IF 規則に違反 THEN 拒否（原因に InvalidSpacePathException）
    violation: IllegalArgumentException
    source: FR2.3

  - id: BR3.1
    statement: 実行領域の機能ID は、定義済みの機能ID（一時領域でない領域定義の ID）でなければならない
    category: validation
    applies_to: FileSpacesConfig
    trigger: 設定の構築
    logic: IF 機能ID が領域定義にない、または @temp、または共用領域 ID THEN 拒否
    violation: IllegalArgumentException
    source: FR2.4
  - id: BR3.2
    statement: 同じ機能ID と実行識別名の組は 1 つだけ
    category: constraint
    applies_to: FileSpacesConfig
    trigger: 設定の構築
    logic: IF 同じ組の定義が 2 つ以上ある THEN 拒否
    violation: IllegalArgumentException
    source: FR2.4
  - id: BR3.3
    statement: 実行領域の基底ディレクトリ名は、定義済みの基底ディレクトリ名でなければならない
    category: validation
    applies_to: FileSpacesConfig
    trigger: 設定の構築
    logic: IF 基底ディレクトリ名が定義にない THEN 拒否
    violation: IllegalArgumentException
    source: FR2.4
  - id: BR3.4
    statement: 同じ基底ディレクトリの中で、実行領域のサブパスは、ほかのどの領域（機能ID領域・一時領域・共用領域・ほかの実行領域）のサブパスとも同じ・祖先・子孫であってはならない。比較は / 区切りの要素単位で行い、空のサブパスはすべての祖先とみなす
    category: constraint
    applies_to: FileSpacesConfig
    trigger: 設定の構築
    logic: IF 同じ基底ディレクトリで、要素単位の前方一致で一方が他方に含まれる（空のサブパスを含む） THEN 拒否
    violation: IllegalArgumentException
    source: FR2.4
  - id: BR3.5
    statement: 実行領域の定義の一覧は、null と null の要素を拒否し、変更できない複製として持つ
    category: validation
    applies_to: FileSpacesConfig
    trigger: 設定の構築、アクセサの呼び出し
    logic: IF 一覧が null または null の要素を含む THEN 拒否。アクセサは変更できない一覧を返す
    violation: IllegalArgumentException（構築）、UnsupportedOperationException（変更）
    source: FR2.5
  - id: BR3.6
    statement: 実行領域の一覧を受け取らないコンストラクタ（今の 3 引数・4 引数）は、空の一覧を渡したのと同じ設定を作る
    category: policy
    applies_to: FileSpacesConfig
    trigger: 設定の構築
    logic: IF 実行領域の一覧を渡さない THEN 空の一覧で同じ検証を行う
    violation: なし
    source: FR2.5

  - id: BR4.1
    statement: 初期化は、ほかの領域のルートの後に、実行領域のルートを作り（既にあればそのまま使い）、実パスに解決して、組から引ける対応表に持つ
    category: policy
    applies_to: FileSpaces.initialize
    trigger: 初期化
    logic: FOR EACH 実行領域の定義 DO ルートを作る（既存なら使う）→ 実パスに解決 → 対応表に記録
    violation: ルートを作れない・実パスに解決できない場合は SpaceIoException
    source: FR3.1
  - id: BR4.2
    statement: 初期化のときに、実行領域のルートが基底ディレクトリの外になる場合と、ほかの領域のルートと実パスで重なる場合を拒否する
    category: constraint
    applies_to: FileSpaces.initialize
    trigger: 初期化
    logic: IF ルートの実パスが基底ディレクトリの実パスの外 OR ほかのルートの実パスと同じ・祖先・子孫 THEN 拒否
    violation: IllegalArgumentException（既存の領域と同じ）
    source: FR3.2

  - id: BR5.1
    statement: RunSpace のハンドルは、機能ID・実行識別名の null を NullPointerException で、空文字と / を含む実行識別名を IllegalArgumentException で拒否する
    category: validation
    applies_to: RunSpace
    trigger: ハンドルの構築
    logic: IF null THEN NullPointerException。IF 空文字 OR 実行識別名が / を含む THEN IllegalArgumentException
    violation: NullPointerException / IllegalArgumentException
    source: FR4.1
  - id: BR5.2
    statement: 実行領域の ID は "<機能ID>/<実行識別名>"。SpacePath#toString は "<機能ID>/<実行識別名>:/<相対パス>"
    category: calculation
    applies_to: RunSpace, SpacePath
    trigger: ID・文字列表現の取得
    logic: id = functionId + "/" + runName
    violation: なし
    source: FR4.1, FR4.2
  - id: BR5.3
    statement: currentRunSpace() は、機能ID と実行識別名がどちらも束縛されていて、その組が設定にあれば、その実行領域のハンドルを返す
    category: authorization
    applies_to: FileSpaceManager.currentRunSpace
    trigger: 呼び出し
    logic: IF 機能ID が無効 OR 実行識別名が束縛されていない OR 組が設定にない THEN 拒否 ELSE RunSpace(F, R) を返す
    violation: SpaceAccessDeniedException
    source: FR4.3, FR2.2
  - id: BR5.4
    statement: runSpace(機能ID, 実行識別名) は、組が設定にあれば、束縛によらずハンドルを返す。ハンドルは権限を与えない
    category: authorization
    applies_to: FileSpaceManager.runSpace
    trigger: 呼び出し
    logic: IF 引数が null OR 組が設定にない THEN 拒否 ELSE RunSpace(G, R) を返す
    violation: SpaceAccessDeniedException（「設定にない実行領域です: <機能ID>/<実行識別名>」）
    source: FR4.4, FR2.2
  - id: BR5.5
    statement: 利用側が作った RunSpace のハンドルも使える。設定にない組のハンドルは、操作のときに拒否する
    category: authorization
    applies_to: FileSpaceManager の全操作
    trigger: 操作
    logic: IF 組が設定にない THEN 拒否（領域ルートを引くときに拒否する）
    violation: SpaceAccessDeniedException
    source: FR4.5
  - id: BR5.6
    statement: 閉じたインスタンスでは、currentRunSpace()・runSpace(...) と、実行領域へのすべての操作を、ほかのどの検査よりも先に拒否する
    category: authorization
    applies_to: FileSpaceManager
    trigger: close() の後の呼び出し
    logic: IF 閉じている THEN 拒否
    violation: SpaceAccessDeniedException
    source: FR4.6

  - id: BR6.1
    statement: RunSpace(G, R') が自領域になるのは、F が有効で G = F、組 (G, R') が設定にあり、かつ「実行識別名を束縛していない」または「束縛した実行識別名 R が R' と等しい」とき
    category: authorization
    applies_to: 自領域の判定
    trigger: 直接操作・一覧・転送の判定
    logic: IF F 有効 AND G = F AND (G, R') が設定にある AND (R が束縛されていない OR R = R') THEN 自領域 ELSE 自領域でない
    violation: 自領域でなければ、直接操作は SpaceAccessDeniedException
    source: FR5.1, FR5.2, FR5.3
  - id: BR6.2
    statement: 束縛した実行識別名が無効（空文字、/ を含む、または F に宣言していない）なら、実行領域はどれも自領域にならない
    category: authorization
    applies_to: 自領域の判定
    trigger: 判定
    logic: IF R が束縛されていて (F, R) が設定にない THEN どの RunSpace も自領域でない
    violation: SpaceAccessDeniedException
    source: FR5.4
  - id: BR6.3
    statement: 機能ID が無効（束縛なし、または設定にない値）なら、実行識別名を束縛していても、実行領域はどれも自領域にならない
    category: authorization
    applies_to: 自領域の判定
    trigger: 判定
    logic: IF F が無効 THEN どの RunSpace も自領域でない
    violation: SpaceAccessDeniedException
    source: FR5.5
  - id: BR6.4
    statement: 機能ID領域 FunctionSpace(F) が自領域かどうかは、実行識別名の束縛によらない
    category: authorization
    applies_to: 自領域の判定
    trigger: 判定
    logic: FunctionSpace(F) は、F が有効なら、R の束縛・有無・有効性によらず自領域
    violation: なし
    source: FR5.1, FR5.4
  - id: BR6.5
    statement: 自領域の実行領域では、すべての直接操作と listFiles ができる。パスと境界の検査（仕様 第 6 章）は、ほかの領域と同じく行う
    category: authorization
    applies_to: 直接操作・listFiles
    trigger: 操作
    logic: IF 自領域 THEN 許可し、実パスの境界検証を行う
    violation: 境界の違反は SpaceAccessDeniedException / InvalidSpacePathException
    source: FR5.6

  - id: BR7.1
    statement: copy / move の判定では、実行領域 RunSpace(G, R') の許可テーブル上の ID を、持ち主の機能ID G とする（置き換えない）
    category: calculation
    applies_to: 転送の判定（checkTransfer）
    trigger: copy / move
    logic: 実行領域の判定用の ID = G。一時領域・自領域の共用領域は、これまでどおり F に置き換える
    violation: なし
    source: FR6.1, FR6.2
  - id: BR7.2
    statement: F の自領域の実行領域と、FunctionSpace(F)・自分の一時領域・F に許可された共用領域・F のほかの自領域の実行領域の間の copy / move は、許可ルールなしで許可する
    category: authorization
    applies_to: 転送の判定
    trigger: copy / move
    logic: IF 送信元・送信先の判定用の ID がどちらも F THEN 許可（手順 ⑤）
    violation: なし
    source: FR6.1
  - id: BR7.3
    statement: ほかの機能ID の実行領域 RunSpace(G, R')（G ≠ F）は、FunctionSpace(G) と同じく、許可テーブルの F → G（送る）・G → F（受け取る）で判定する
    category: authorization
    applies_to: 転送の判定
    trigger: copy / move
    logic: IF G ≠ F THEN policy.allows(fromId, toId, action) で判定
    violation: SpaceAccessDeniedException
    source: FR6.2
  - id: BR7.4
    statement: 送信元・送信先のどちらかが、持ち主の機能ID が F でありながら自領域でない実行領域（同じ F の別の実行、または設定にない実行識別名を束縛したとき）なら、許可テーブルより先に拒否する
    category: authorization
    applies_to: 転送の判定
    trigger: copy / move
    logic: IF (from または to が RunSpace(G, R')) AND G = F AND 自領域でない THEN 拒否（手順 ① と同じ位置）
    violation: SpaceAccessDeniedException
    source: FR6.4
  - id: BR7.5
    statement: 設定にない組の実行領域は、送信元にも送信先にもできない
    category: authorization
    applies_to: 転送の判定
    trigger: copy / move
    logic: IF 組が設定にない THEN 拒否（領域ルートを引くときに拒否する）
    violation: SpaceAccessDeniedException
    source: FR6.5

  - id: BR8.1
    statement: ほかの機能ID G の実行領域は、F と G の間に向きを問わず許可ルールがあり、組が設定にあれば一覧できる（仕様 5.4 の他の機能ID領域と同じ）
    category: authorization
    applies_to: listFiles
    trigger: 一覧
    logic: IF RunSpace(G, R') が自領域でない AND G ≠ F AND (G, R') が設定にある AND policy.hasAnyRule(F, G) THEN 許可
    violation: SpaceAccessDeniedException
    source: FR6.3
  - id: BR8.2
    statement: 持ち主の機能ID が F でありながら自領域でない実行領域は、一覧も拒否する
    category: authorization
    applies_to: listFiles
    trigger: 一覧
    logic: IF RunSpace(G, R') が自領域でない AND G = F THEN 拒否
    violation: SpaceAccessDeniedException
    source: FR6.4

  - id: BR9.1
    statement: 基盤は実行領域の中身を消さない。close() が消すのは払い出した一時領域だけ
    category: policy
    applies_to: FileSpaceManager.close
    trigger: close()
    logic: 実行領域には何もしない
    violation: なし
    source: FR7.1
  - id: BR9.2
    statement: 実行領域のルートは、ほかの領域と同じく保護する（ルートの delete・move の送信元・書き込みは拒否、ルートを送信先にした copy / move は既に存在するので失敗）
    category: constraint
    applies_to: delete, move, write, newOutputStream, copy
    trigger: 操作
    logic: 仕様 6.7 の規則を、実行領域のルートにも同じく当てはめる
    violation: SpaceAccessDeniedException / SpaceIoException（仕様 6.7 のとおり）
    source: FR7.2

  - id: BR10.1
    statement: 事例の設定（YAML）に、実行領域の定義（機能ID・実行識別名・サブパス）と許可ルール（送信元・送信先・操作）を書けるようにし、誤りは起動時に失敗させる
    category: validation
    applies_to: 事例の SampleProperties・FileSpacesConfiguration
    trigger: 起動
    logic: 定義と許可ルールを FileSpacesConfig に渡す。基盤の検証が失敗すれば起動を止める
    violation: 起動の失敗（IllegalArgumentException）
    source: FR8.1
  - id: BR10.2
    statement: 事例の「送る」API は、Web の機能ID の領域にあるファイルを、別の機能ID の実行領域へ copy する
    category: policy
    applies_to: 事例の FileController
    trigger: HTTP リクエスト
    logic: runSpace(機能ID, 実行識別名) でハンドルを取り、manager.copy(自分の機能ID領域のパス, 実行領域のパス)
    violation: BR10.4 の応答
    source: FR8.2
  - id: BR10.3
    statement: 事例の「受け取る」API は、別の機能ID の実行領域にあるファイルを、Web の機能ID の領域へ copy する
    category: policy
    applies_to: 事例の FileController
    trigger: HTTP リクエスト
    logic: runSpace(機能ID, 実行識別名) でハンドルを取り、manager.copy(実行領域のパス, 自分の機能ID領域のパス)
    violation: BR10.4 の応答
    source: FR8.2
  - id: BR10.4
    statement: 事例の送る・受け取る API の応答は、成功 201、許可ルールがない 403、設定にない実行領域 404、送信元がない 404、送信先が既にある 409、不正なパス 400
    category: policy
    applies_to: 事例の FileController・ApiExceptionHandler
    trigger: HTTP リクエストの結果
    logic: runSpace の拒否は 404、操作の SpaceAccessDeniedException は 403、SpaceIoException は原因で 404 / 409、InvalidSpacePathException は 400
    violation: なし
    source: FR8.2

  - id: BR11.1
    statement: 実行領域の拒否も SpaceAccessDeniedException で行い、例外の文に実パスや設定の中身（宣言済みのほかの実行識別名の一覧など）を書かない。対象は SpacePath の文字列表現や ID で示す
    category: policy
    applies_to: 実行領域の拒否すべて
    trigger: 拒否
    logic: 文には操作の対象（SpacePath#toString）か、組の ID だけを書く
    violation: なし
    source: NFR6
```

## 規則の一覧

| ID | 規則 | 出どころ |
|---|---|---|
| BR1.1・BR1.2 | 実行識別名の束縛と伝わり方 | FR1 |
| BR2.1〜BR2.3 | 実行領域の定義の入力検証 | FR2.1・FR2.3 |
| BR3.1〜BR3.6 | 設定全体の検証（機能ID・重複・基底ディレクトリ・重なり・一覧） | FR2.2・FR2.4・FR2.5 |
| BR4.1・BR4.2 | 初期化（ルートの作成、基底外と重なりの拒否） | FR3 |
| BR5.1〜BR5.6 | ハンドルの検証と取得、閉じたインスタンス | FR4 |
| BR6.1〜BR6.5 | 自領域の判定 | FR5 |
| BR7.1〜BR7.5 | copy / move の判定 | FR6.1・FR6.2・FR6.4・FR6.5 |
| BR8.1・BR8.2 | 一覧の判定 | FR6.3・FR6.4 |
| BR9.1・BR9.2 | 寿命とルートの保護 | FR7 |
| BR10.1〜BR10.4 | 事例の設定と API | FR8.1・FR8.2 |
| BR11.1 | 拒否の文 | NFR6 |
