# エンティティ：共用領域（SharedSpace）

この作業は、単一のライブラリに領域の種類を 1 つ加えるものです。Units Generation と Domain Design は飛ばしたので、既存のコードの構造（コード知識ベース）を部品の設計として扱い、変わる型と新しい型だけを定義します。

## Sources

- `inception/requirements-analysis/requirements.md`（FR1〜FR7、NFR1〜NFR5）
- `construction/functional-design/functional-design-questions.md`（Q1〜Q5、まとめの確認）
- コード知識ベース：`aidlc/spaces/default/codekb/java-file-space-manager/code-quality-assessment.md` の「このワークフローに関わる所見」、`api-documentation.md`、`component-inventory.md`

```yaml
entities:
  - name: SharedSpaceDefinition
    description: 共用領域の定義（新規、cherry.filespace.config の record）。設定の構築時に検証する。
    attributes:
      - name: id
        type: string
        required: true
        unique: true
        constraints: "空でない。/ を含まない。@ で始まらない（BR1.1）。機能ID・@temp・他の共用領域の ID と重ならない（BR1.4）"
      - name: baseDirectory
        type: string
        required: true
        references: BaseDirectory.name
        constraints: "定義済みの基底ディレクトリ名（BR1.6）"
      - name: subPath
        type: string
        required: true
        constraints: "SpaceDefinition と同じ規則。空文字は基底ディレクトリそのもの（BR1.2）"
      - name: functionIds
        type: set<string>
        required: true
        references: SpaceDefinition.id（機能ID の定義だけ）
        constraints: "1 つ以上。null の要素は不可。Set.copyOf で不変（BR1.3、Q2）。どれも定義済みの機能ID（BR1.5）"
    relationships:
      - target: BaseDirectory
        cardinality: "SharedSpaceDefinition → BaseDirectory（N:1）"
        direction: "共用領域から基底ディレクトリを参照する"
      - target: SpaceDefinition
        cardinality: "SharedSpaceDefinition → SpaceDefinition（機能ID）（N:M）"
        direction: "共用領域から、使ってよい機能ID を参照する"

  - name: FileSpacesConfig
    description: 設定全体（既存の record、要素を 1 つ追加）。
    attributes:
      - name: baseDirectories
        type: list<BaseDirectory>
        required: true
        constraints: "変更なし"
      - name: spaces
        type: list<SpaceDefinition>
        required: true
        constraints: "変更なし"
      - name: transfers
        type: list<TransferRule>
        required: true
        constraints: "送り元・送り先に共用領域の ID を書けない（BR1.8）"
      - name: sharedSpaces
        type: list<SharedSpaceDefinition>
        required: true
        default: "空のリスト（3 引数のコンストラクタのとき）"
        constraints: "新規。List.copyOf で不変（BR1.9、Q1）"
    entity_constraints:
      - "領域の ID（機能ID、@temp、共用領域の ID）は、全体で重ならない（BR1.4）"
      - "同じ基底ディレクトリの中で、どの 2 つの領域のルートも、要素単位で重ならない（BR1.7）"
    relationships:
      - target: SharedSpaceDefinition
        cardinality: "FileSpacesConfig → SharedSpaceDefinition（1:N、0 個でよい）"
        direction: "設定が共用領域の定義を持つ"

  - name: SharedSpace
    description: 共用領域のハンドル（新規、cherry.filespace の record。Space の 3 つ目の種類）。ID だけを持ち、権限を与えない。
    attributes:
      - name: sharedSpaceId
        type: string
        required: true
        constraints: "null・空文字は不可（BR3.1）。設定にあるかは、取得時（sharedSpace）か操作時に確かめる"
    entity_constraints:
      - "id() は sharedSpaceId をそのまま返す"
      - "等価は record の等価（型と ID）。同じ文字列の FunctionSpace とは等しくない"
    relationships:
      - target: Space
        cardinality: "SharedSpace は Space を実装する（sealed の permits に加える）"
        direction: "型の継承"

  - name: FileSpaces
    description: 初期化済みの領域の集まり（既存、保持する状態を追加）。不変。
    attributes:
      - name: sharedRoots
        type: map<string, path>
        required: true
        constraints: "共用領域の ID → ルートの実パス。Map.copyOf で不変（BR2.2）"
      - name: sharedMembers
        type: map<string, set<string>>
        required: true
        constraints: "共用領域の ID → 使ってよい機能ID の集合。不変（BR2.2）"
    relationships:
      - target: FileSpacesConfig
        cardinality: "FileSpaces → FileSpacesConfig（1:1）"
        direction: "初期化に使った設定を持つ"

  - name: DefaultFileSpaceManager
    description: 権限の判定を行うマネージャ（既存、判定を変更）。状態は増やさない。
    attributes:
      - name: issuedTemps
        type: map<string, path>
        required: true
        constraints: "変更なし。共用領域は持たない（close で消さない、BR4.5）"
```

## まとめ

| エンティティ | 変化 | 要点 |
|---|---|---|
| `SharedSpaceDefinition` | 新規 | 共用領域の ID、置き場所、使ってよい機能ID の集合 |
| `FileSpacesConfig` | 要素を追加 | `sharedSpaces`。3 引数のコンストラクタは補助として残す |
| `SharedSpace` | 新規 | `Space` の 3 つ目の種類。ID だけを持つ |
| `FileSpaces` | 状態を追加 | 共用領域のルートと、使ってよい機能ID |
| `DefaultFileSpaceManager` | 判定を変更 | 自領域の判定と転送の判定に共用領域を加える |

`SpaceDefinition`、`BaseDirectory`、`TransferRule`、`TransferPolicy`、`PathGuard`、`SpacePath` は変えません。
