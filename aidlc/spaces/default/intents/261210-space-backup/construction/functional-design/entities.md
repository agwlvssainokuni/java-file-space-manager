# エンティティ：領域の退避

この作業で足す・変える型と値を挙げる。設定の型（`FileSpacesConfig` と各定義）は変えない（要件の制約）。既存の型の全体は、コードの知識ベース（`aidlc/spaces/default/codekb/java-file-space-manager/component-inventory.md`）を参照する。この作業は Units を分けていないので、今のコードの構成をそのまま設計の土台にする。

```yaml
entities:
  - name: BackupOperation
    kind: operation
    description: FileSpaceManager に足す退避の操作。領域を 1 つ受け取り、その領域の中の項目を backup/<日時>/ の下へ同じ相対パスで移し、退避先を返す
    attributes:
      - name: space
        type: Space
        required: true
        constraints: null 不可（NullPointerException）。FunctionSpace・SharedSpace・RunSpace を受け付ける。TempSpace は拒否する
      - name: result
        type: SpacePath
        required: true
        derived: "space.path(\"backup/\" + BackupName)"
        constraints: 退避先のディレクトリを指す。toString は "<領域ID>:/backup/<日時>"
    relationships:
      - target: Space
        cardinality: many-to-one
        direction: BackupOperation -> Space
        note: 対象の領域。自領域でなければ拒否する
      - target: BackupDirectory
        cardinality: one-to-one
        direction: BackupOperation -> BackupDirectory
        note: 1 回の退避で退避先を 1 つ作る

  - name: BackupRoot
    kind: directory
    description: 領域ルートの直下の backup ディレクトリ。退避先をまとめて置く。普通のディレクトリとして扱い、既存の API で一覧・読み取り・削除・copy・move できる
    attributes:
      - name: name
        type: string
        required: true
        allowed_values: ["backup"]
        constraints: 固定。設定では変えない
      - name: location
        type: path
        derived: "<領域ルート>/backup"
        constraints: ディレクトリでなければならない。ファイル・シンボリックリンク（たどらない）・特殊ファイルなら退避を拒否する。なければ作る
    relationships:
      - target: BackupDirectory
        cardinality: one-to-many
        direction: BackupRoot -> BackupDirectory

  - name: BackupDirectory
    kind: directory
    description: 1 回の退避で作るディレクトリ backup/<BackupName>。領域の中の構造を、同じ相対パスで写す
    attributes:
      - name: name
        type: BackupName
        required: true
        unique: true
        constraints: 同じ領域の backup の中で一意。既にあれば退避を拒否する（作成は「なければ作る」の 1 回の操作で行い、確認と作成の間の競合を残さない）
      - name: attributes
        type: file-attributes
        constraints: 既定の属性で作る。元のディレクトリの権限・更新時刻は引き継がない（下に作るディレクトリも同じ）

  - name: BackupName
    kind: value-object
    description: 退避先の名前。退避を始めたときの時刻を、サーバーの既定のタイムゾーンで "yyyy-MM-dd_HHmmssSSS" の形にしたもの（例 2026-12-10_153012345）
    attributes:
      - name: value
        type: string
        required: true
        min: 21
        max: 21
        constraints: 年 4 桁・月日時分秒 2 桁・ミリ秒 3 桁、0 埋め。時刻は BackupClock から 1 回だけ取る
    relationships:
      - target: BackupClock
        cardinality: many-to-one
        direction: BackupName -> BackupClock

  - name: BackupClock
    kind: test-hook
    description: 退避の時刻を取る時計。標準はサーバーの既定のタイムゾーンの時計。テストで差し替える。AtomicMover・LinkCreator と同じく、FileSpaces のパッケージ内の openManager の多重定義で渡し、利用側には公開しない
    attributes:
      - name: zone
        type: time-zone
        default: サーバーの既定のタイムゾーン（標準の時計）
        constraints: 利用側からは選べない

  - name: BackupItem
    kind: value-object
    description: 退避で扱う 1 つの項目（領域の中の、ルート以外のもの）。種類によって扱いが変わる
    attributes:
      - name: relativePath
        type: path
        required: true
        constraints: 領域ルートからの相対パス。ライブラリのパスの規則で表せない名前を含んでもよい（SpacePath にはしない）
      - name: kind
        type: enum
        required: true
        allowed_values: [DIRECTORY, REGULAR_FILE, SYMBOLIC_LINK, OTHER]
        constraints: リンクをたどらずに読んだ属性で決める。OTHER は FIFO・デバイスファイルなどの特殊ファイル
      - name: excluded
        type: boolean
        derived: ルートの直下の backup とその配下、または名前が .filespace-tmp- で始まる項目（SpacePathSupport.isReservedName と同じく大文字小文字を区別しない）とその配下なら真
    relationships:
      - target: BackupDirectory
        cardinality: many-to-one
        direction: BackupItem -> BackupDirectory
        note: 除外しない項目は、退避先の同じ相対パスに写る

  - name: BackupException
    kind: error-mapping
    description: 退避の拒否と失敗に使う既存の例外（新しい型は作らない）
    attributes:
      - name: denied
        type: SpaceAccessDeniedException
        constraints: 閉じたインスタンス、一時領域、自領域でない領域、設定にない領域
      - name: failed
        type: SpaceIoException
        constraints: 退避先が既にある（原因 FileAlreadyExistsException）、backup がディレクトリでない（原因 FileSystemException）、backup や退避先を作れない、移している途中の失敗（文に退避先の SpacePath を載せる）

  - name: SampleBackupApi
    kind: http-endpoint
    description: Spring Boot の事例に足す退避の API。Web の機能ID の自領域を退避する
    attributes:
      - name: functionSpace
        type: endpoint
        constraints: "POST /{p}/backup。自分の機能ID の機能ID領域を退避する"
      - name: sharedSpace
        type: endpoint
        constraints: "POST /{p}/shared/{sharedId}/backup。使ってよい共用領域を退避する"
      - name: runSpace
        type: endpoint
        constraints: "POST /{p}/runs/{functionId}/{runName}/backup。自分の機能ID の実行領域を退避する"
      - name: response
        type: json
        constraints: '201 Created、本文 {"backup": "backup/<日時>"}（退避先の領域ルートからの相対パス）'
    relationships:
      - target: BackupOperation
        cardinality: many-to-one
        direction: SampleBackupApi -> BackupOperation

  - name: SamplePrefixBatch
    kind: configuration-entry
    description: 事例の設定（application.yml の sample.prefixes）に足す接頭辞。運用の担当が Web からバッチの実行領域を退避する場面を見せる
    attributes:
      - name: prefix
        type: string
        allowed_values: ["batch"]
      - name: functionId
        type: string
        allowed_values: ["func-batch"]
        constraints: 機能ID だけを束縛するので、func-batch のすべての実行領域（run-1・run-2）が自領域になる
```

## 要約

- **退避の操作**（`BackupOperation`）が中心である。対象の領域（`Space`）を受け取り、`backup`（`BackupRoot`）の下に 1 回分の退避先（`BackupDirectory`）を作って、その `SpacePath` を返す。
- 退避先の名前（`BackupName`）は、差し替えられる時計（`BackupClock`）から 1 回だけ取った時刻で決める。
- 領域の中の項目（`BackupItem`）は 4 種類に分かれる。ディレクトリは写して元に残し、それ以外は移す。`backup` と作業中の一時名は除外する。
- 例外は既存の 2 つの型（`SpaceAccessDeniedException`・`SpaceIoException`）だけを使う（質問 Q1）。
- 事例には、3 種類の領域を退避する API と、接頭辞 `batch` を足す（質問 Q2・Q3）。
- 設定の型は変えない。

出どころ：要件 `aidlc/spaces/default/intents/261210-space-backup/inception/requirements-analysis/requirements.md`、この段階の質問と答え `functional-design-questions.md`、今のコード（`DefaultFileSpaceManager`・`FileSpaces`・事例の `FileController`・`ApiExceptionHandler`・`application.yml`）。
