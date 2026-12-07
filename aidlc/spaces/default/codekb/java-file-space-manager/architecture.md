# アーキテクチャ

## Architecture Analysis

### System Overview

単一の Java ライブラリ（本体 `cherry.filespace` と設定 `cherry.filespace.config`）と、利用側に配る ArchUnit ルール（testFixtures の `cherry.filespace.archunit`）、および別ビルドの Spring Boot 事例からなる。本体は JDK と JSpecify（注釈）以外に依存しない。

役割は 3 層に分かれる。

1. **設定層**（`cherry.filespace.config`）：不変の record で設定を組み立て、構築時に検証する。
2. **初期化と共有の層**（`FileSpaces`、`TransferPolicy`）：設定から領域ルートを作って実パスに解決し、不変の対応表として持つ。アプリ全体で 1 つ。
3. **処理単位の層**（`FileSpaceManager` / `DefaultFileSpaceManager`、`PathGuard`、`SpacePath`/`SpacePathSupport`）：処理（1 リクエスト、1 バッチ処理）ごとに開き、権限判定・境界検証・ファイル操作を行う。スレッドセーフではない。

### Architectural Style

モノリシックなライブラリ（in-process）。サーバもデータベースも持たない。根拠：`build.gradle.kts` は `java-library` だけで、本体の依存は `api("org.jspecify:jspecify:1.0.1")` のみ。

設計上の特徴：
- **閉じた型の集合**：`Space` と `SpacePath` は `sealed`。`SpacePath` の実装は検証済みの経路でしか作れない `SpacePathSupport.DefaultSpacePath` だけ。
- **ハンドルと権限の分離**：`Space` は ID だけを持つ record で権限を与えない。可否は `DefaultFileSpaceManager` が操作のたびに判定する。
- **暗黙の文脈**：現在の機能ID は引数でなく `ScopedValue`（`ExecutionContext.FUNCTION_ID`）から読む。
- **多重の防御**：相対パスの検証（`SpacePathSupport.validate`）を作成時と操作時（`revalidate`）の両方で行い、さらに実パスで領域ルート配下を確かめる（`PathGuard`）。
- **差し替え口**：`AtomicMover`・`LinkCreator`（パッケージ内）でアトミックな移動とハードリンク作成をテストから差し替える。

### Component Relationships

```mermaid
flowchart TD
    App[利用側アプリ / 事例] -->|ScopedValue.where FUNCTION_ID| EC[ExecutionContext]
    App -->|initialize| FS[FileSpaces]
    App -->|openManager| FSM[FileSpaceManager]
    FS -->|from config| TP[TransferPolicy]
    FS -->|reads| CFG[FileSpacesConfig]
    CFG --> BD[BaseDirectory]
    CFG --> SD[SpaceDefinition]
    CFG --> SSD[SharedSpaceDefinition]
    CFG --> TR[TransferRule]
    FSM -.implemented by.-> DFSM[DefaultFileSpaceManager]
    DFSM -->|roots, members, policy| FS
    DFSM -->|reads| EC
    DFSM -->|resolveFollowing / resolveEntry| PG[PathGuard]
    DFSM -->|validate| SPS[SpacePathSupport]
    DFSM --> AM[AtomicMover]
    DFSM --> LC[LinkCreator]
    SP[SpacePath] -->|space| SPC[Space: FunctionSpace / TempSpace / SharedSpace]
    SPS -->|creates| SP
    SD -->|validate subPath| SPS
    SSD -->|validate subPath| SPS
    AR[FileSpaceArchRules] -.checks.-> App
```

テキストによる代替：利用側は `FileSpaces.initialize(config)` で基盤を作り、機能ID を `ExecutionContext.FUNCTION_ID` に束縛してから `openManager()` で `FileSpaceManager` を開く。実装 `DefaultFileSpaceManager` は、`FileSpaces` の領域ルートと共用領域のメンバーと `TransferPolicy`、`ExecutionContext` の機能ID を使って権限を判定し、`PathGuard` で実パスを検証してから `Files` を呼ぶ。設定の record はサブパスの検証に `SpacePathSupport` を使う。`FileSpaceArchRules` は利用側のクラスがファイル API を直接使わないことを検査する。

### Data Flow

- **設定 → 初期化**：`FileSpacesConfig`（基底ディレクトリ・領域定義・許可ルール・共用領域定義）→ `FileSpaces.initialize` が基底ディレクトリを実パスに解決し、領域定義・共用領域定義の順に `createRoot` でルートを作って実パス化、基底ディレクトリ外と重なりを検査 → `functionRoots`・`tempRoot`・`sharedRoots`・`sharedMembers` と `TransferPolicy` を保持。
- **操作**：`SpacePath`（`Space` + 相対パス）→ `revalidate` → 権限判定（`isOwn`、`requireDirect` / `checkTransfer` / `isListableOther`）→ `rootOf` で領域ルートの実パス → `PathGuard` で対象の実パスを解決・検証 → `Files` で操作。
- **一時領域**：`createTempSpace` が `@temp` のルート直下に UUID 名のディレクトリを作り、`issuedTemps`（ID → 実パス）に記録。`close()` で記録した一時領域を配下ごと削除。

### Key Design Decisions

| 決定 | 内容 | 影響 |
|---|---|---|
| 一時領域・共用領域を「現在の機能ID」に置き換えて判定 | `checkTransfer` ④ で、自分の一時領域と使ってよい共用領域の ID を現在の機能ID に置き換えてから `TransferPolicy` を引く。許可ルールに `@temp` や共用領域 ID は書けない | 権限は機能ID の単位で閉じる。新しい領域の種類を足すときも、この置き換えに加えるかが設計の中心になる |
| 拒否は許可テーブルより先 | ①（他インスタンスの一時領域）・①'（自領域でない共用領域）を ② より前に置く | 設定の検査だけに頼らない多重の防御 |
| ID の名前空間は 1 つ | 機能ID・`@temp`・共用領域 ID は重複不可。共用領域 ID は `/` と先頭 `@` を禁止 | `SpacePath#toString`（`<領域ID>:/<相対パス>`）が一意になる |
| 領域ルートの重なり禁止 | 設定時（同じ基底ディレクトリでサブパスの要素単位）と初期化時（実パス、基底ディレクトリをまたぐ）の 2 段 | 一方の領域の操作で他方に届かない |
| 不変の `FileSpaces` | 起動時に全ルートを決める | 実行時に領域を増やせない |
| 書きかけを見せない | 一時名 `.filespace-tmp-<UUID>` に作ってからハードリンク（ファイル）/アトミックな移動（ディレクトリ）で付け替える | 予約接頭辞はパスで使えず一覧にも出ない |

### Improvement Opportunities

- 領域の種類ごとの分岐が `switch`（網羅をコンパイラが検査）と `instanceof`（検査されない）に分かれている。種類を足すたびに `instanceof` 側の漏れが起きうる（code-quality-assessment.md）。
- 権限判定（`isOwn`・`checkTransfer` など）とファイルツリー操作が `DefaultFileSpaceManager`（841 行）に同居している。
- 領域ルートの対応表が種類ごとの別フィールド（`functionRoots`・`tempRoot`・`sharedRoots`）で、初期化のループも種類ごとに書かれている。

## Interaction Diagrams

### 起動時の初期化

```mermaid
sequenceDiagram
    participant App as 利用側アプリ
    participant Cfg as FileSpacesConfig
    participant FS as FileSpaces
    participant TP as TransferPolicy
    App->>Cfg: new FileSpacesConfig(bases, spaces, transfers, shared)
    Cfg->>Cfg: 名前空間・参照・重なり・ルールの検証
    App->>FS: initialize(config)
    FS->>FS: 基底ディレクトリを実パスに解決
    loop 領域定義、続けて共用領域定義
        FS->>FS: createRoot（作成・実パス化・基底外と重なりの検査）
    end
    FS->>TP: from(config)
    FS-->>App: 不変の FileSpaces
```

テキストによる代替：設定の record は構築時に検証される。`initialize` は基底ディレクトリを実パスにし、領域・共用領域のルートを作って検査し、許可テーブルを作って不変の `FileSpaces` を返す。

### 処理単位の直接操作（例：`write`）

```mermaid
sequenceDiagram
    participant Entry as 入口（Filter / ジョブ）
    participant M as DefaultFileSpaceManager
    participant EC as ExecutionContext
    participant FS as FileSpaces
    participant PG as PathGuard
    Entry->>Entry: ScopedValue.where(FUNCTION_ID, id)
    Entry->>M: openManager() / write(spacePath, data, overwrite)
    M->>M: ensureOpen, revalidate
    M->>EC: FUNCTION_ID.isBound / get
    M->>FS: functionRoot / isSharedMember
    M->>M: isOwn → 否なら SpaceAccessDeniedException
    M->>FS: rootOf（領域ルートの実パス）
    M->>PG: resolveFollowing(root, relativePath)
    PG-->>M: 領域内の実パス（外なら拒否）
    M->>M: 一時名に書いて付け替え（writeAtomically）
    Entry->>M: close()（一時領域を削除）
```

テキストによる代替：入口で機能ID を束縛し、マネージャを開く。`write` は閉じていないことと相対パスを確かめ、束縛された機能ID と `FileSpaces` の情報で自領域かを判定する。自領域ならルートの実パスを引き、`PathGuard` で対象の実パスが領域内かを確かめてから、一時名に書いて最終名に付け替える。処理の終わりに `close()` で一時領域を消す。

### 領域間の copy / move の判定

```mermaid
flowchart TD
    S[checkTransfer] --> A{自分のものでない一時領域?}
    A -- yes --> X[拒否]
    A -- no --> B{自領域でない共用領域?}
    B -- yes --> X
    B -- no --> C{どちらも自領域でない?}
    C -- yes --> X
    C -- no --> R[rootOf 両方 / 未定義なら拒否]
    R --> D{両方とも自分の一時領域?}
    D -- yes --> OK[許可]
    D -- no --> E{一時領域か共用領域が絡む?}
    E -- yes, 機能ID 無効 --> X
    E -- yes, 有効 --> F[その ID を現在の機能ID に置き換え]
    E -- no --> G[各領域の ID のまま]
    F --> H{fromId == toId?}
    G --> H
    H -- yes --> OK
    H -- no --> P{TransferPolicy.allows}
    P -- true --> OK
    P -- false --> X
```

テキストによる代替：① 他インスタンスの一時領域、①' 自領域でない共用領域、② どちらも自領域でない、のどれかなら拒否。両方のルートを引いた後、③ 両方が自分の一時領域なら許可。④ 一時領域か共用領域が絡めば、機能ID が無効なら拒否、有効ならその ID を現在の機能ID に置き換える。⑤ 置き換えた ID が同じなら許可。⑥ それ以外は許可テーブルで判定する。
