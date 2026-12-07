# エンティティ：実行識別名と実行領域

この作業で足す・変える型を挙げる。既存の型の全体は、コードの知識ベース（`aidlc/spaces/default/codekb/java-file-space-manager/component-inventory.md`）を参照する。

```yaml
entities:
  - name: RunName
    kind: context-value
    description: 実行識別名。機能ID と並べて ExecutionContext に束縛する値（ScopedValue）。同じ機能ID の実行を区別する
    attributes:
      - name: value
        type: string
        required: false
        constraints: 束縛しないこともある。束縛した値が空文字または / を含む場合は、どの実行領域とも組にならない（無効な実行識別名として扱う）
    relationships:
      - target: FunctionId
        cardinality: many-to-one
        direction: RunName -> FunctionId
        note: 実行識別名は機能ID ごとの名前で、単独では意味を持たない

  - name: RunSpace
    kind: value-object
    description: 実行領域のハンドル。Space の 4 つ目の種類（ほかは FunctionSpace・TempSpace・SharedSpace）。権限は与えず、使えるかどうかは操作のときに判定する
    attributes:
      - name: functionId
        type: string
        required: true
        constraints: null 不可（NullPointerException）、空文字不可（IllegalArgumentException）
      - name: runName
        type: string
        required: true
        constraints: null 不可（NullPointerException）、空文字・/ を含む値は不可（IllegalArgumentException）
      - name: id
        type: string
        derived: "<functionId>/<runName>"
        constraints: 機能ID・共用領域 ID・@temp は / を含まないので、ほかの領域の ID とぶつからない
    relationships:
      - target: RunSpaceDefinition
        cardinality: many-to-one
        direction: RunSpace -> RunSpaceDefinition
        note: 同じ (functionId, runName) の定義があるときだけ、領域ルートがある
      - target: SpacePath
        cardinality: one-to-many
        direction: SpacePath -> RunSpace
        note: SpacePath#toString は "<functionId>/<runName>:/<相対パス>"

  - name: RunSpaceDefinition
    kind: configuration-record
    description: 実行領域の宣言。実行ごとに 1 つ。置き場を基底ディレクトリ名とサブパスで指定する（SharedSpaceDefinition と同じ形）
    attributes:
      - name: functionId
        type: string
        required: true
        constraints: null・空文字は不可。FileSpacesConfig で、定義済みの機能ID（一時領域でない領域定義の ID）であることを確かめる
      - name: runName
        type: string
        required: true
        constraints: null・空文字・/ を含む値は不可
      - name: baseDirectory
        type: string
        required: true
        constraints: null・空文字は不可。FileSpacesConfig で定義済みの基底ディレクトリ名であることを確かめる
      - name: subPath
        type: string
        required: true
        constraints: null 不可。相対パスの規則（仕様 6.1）に従う。空文字は受理（基底ディレクトリそのものがルート）
    entity_constraints:
      - 同じ (functionId, runName) の組は 1 つだけ
      - 置き場は、ほかのすべての領域（機能ID領域・一時領域・共用領域・ほかの実行領域）と重ならない

  - name: FileSpacesConfig
    kind: configuration-record
    change: extended
    description: 設定の全体。実行領域の定義の一覧を 5 つ目の要素として足す
    attributes:
      - name: runSpaces
        type: list<RunSpaceDefinition>
        required: true
        constraints: null・null の要素は不可。変更できない複製を持つ。実行領域を使わない設定のために、今の 3 引数・4 引数のコンストラクタは空の一覧を渡す

  - name: FileSpaces
    kind: shared-runtime
    change: extended
    description: 初期化した基盤。実行領域のルートの実パスを、(functionId, runName) の組から引ける対応表として持つ（不変）
    attributes:
      - name: runRoots
        type: map<(functionId, runName), real path>
        required: true

  - name: FileSpaceManager
    kind: service-interface
    change: extended
    description: 処理単位の操作。実行領域のハンドルを取るメソッドを 2 つ足す
    attributes:
      - name: currentRunSpace
        type: operation
        constraints: 束縛した機能ID と実行識別名の組が設定にあればハンドルを返す。なければ SpaceAccessDeniedException
      - name: runSpace
        type: operation(functionId, runName)
        constraints: 組が設定にあれば、束縛によらずハンドルを返す。なければ SpaceAccessDeniedException
```

## まとめ

- **足す型**：`RunSpace`（領域のハンドル）、`RunSpaceDefinition`（設定）。`ExecutionContext` に実行識別名の束縛（`RUN_NAME`）を足す。
- **広げる型**：`FileSpacesConfig`（実行領域の定義の一覧）、`FileSpaces`（実行領域のルートの対応表）、`FileSpaceManager`（`currentRunSpace()`・`runSpace(機能ID, 実行識別名)`）。
- `Space` は閉じた型の集合なので、`RunSpace` を足すと、種類で分ける `switch` はコンパイラが網羅の漏れを知らせる。`instanceof` で分ける箇所は、functional-spec.md の WF4〜WF6 で漏れなく直す。
