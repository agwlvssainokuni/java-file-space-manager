# Architecture — java-file-space-manager

## Architecture Analysis

### System Overview

単一の Java ライブラリ（JAR）である。外部への依存は null 注釈の JSpecify だけで、HTTP やバッチのフレームワークには依存しない（`build.gradle.kts` L41-57）。現在の機能IDは JDK 25 の `ScopedValue`（`ExecutionContext.FUNCTION_ID`）から読む。

リポジトリには、別の Gradle ビルドとして Spring Boot（MVC）への組み込みの事例 `examples/spring-boot-sample/` がある。事例は `includeBuild("../..")` で本体を取り込む（`examples/spring-boot-sample/settings.gradle.kts` L20）。

### Architectural Style

層の薄いライブラリで、次の 3 段で構成される。

1. **設定の層**（`cherry.filespace.config`）：不変の record。構築時に検証し、不正なら `IllegalArgumentException`。
2. **初期化の層**（`FileSpaces`）：設定から領域ルートを作り、実パスに解決して保持する。アプリ全体で 1 つ、不変、スレッド間で共有できる。
3. **操作の層**（`FileSpaceManager` / `DefaultFileSpaceManager`）：処理単位ごとに作る。スレッドセーフではない。すべての操作で権限の判定と境界の検証を行う。

境界の検証は `PathGuard`（実パス）と `SpacePathSupport`（文字列）に分けている。copy の最終段の付け替えとアトミックな移動は、パッケージ内の差し替え口 `LinkCreator` / `AtomicMover` を通す（テストで別ファイルシステムや割り込みを模擬するため）。

### Component Relationships

```mermaid
flowchart TD
    App["利用側のアプリ"] -->|"initialize(config)"| FS["FileSpaces"]
    App -->|"openManager()"| FS
    App -->|"ScopedValue.where(FUNCTION_ID)"| EC["ExecutionContext"]
    FS --> CFG["config: FileSpacesConfig / SpaceDefinition / BaseDirectory / TransferRule"]
    FS --> TP["TransferPolicy"]
    FS -->|"new"| DFM["DefaultFileSpaceManager"]
    DFM -->|"implements"| FSM["FileSpaceManager"]
    DFM --> EC
    DFM --> TP
    DFM --> PG["PathGuard"]
    DFM --> SPS["SpacePathSupport"]
    DFM --> AM["AtomicMover"]
    DFM --> LC["LinkCreator"]
    SP["SpacePath (sealed)"] --> SPS
    SP --> SPC["Space (sealed)"]
    SPC --> FSP["FunctionSpace"]
    SPC --> TSP["TempSpace"]
    CFG -->|"validate(subPath)"| SPS
```

テキストの代替：利用側のアプリは `FileSpaces` を設定から作り、処理ごとに `openManager()` で `DefaultFileSpaceManager`（`FileSpaceManager` の唯一の実装）を受け取る。マネージャは `ExecutionContext` から機能IDを読み、`TransferPolicy` で転送を判定し、`PathGuard` と `SpacePathSupport` で境界を検証し、`AtomicMover` / `LinkCreator` でファイルを付け替える。`SpacePath` は sealed で、実装は `SpacePathSupport.DefaultSpacePath` だけである。`Space` も sealed で、`FunctionSpace` と `TempSpace` だけを許す。設定の層の `SpaceDefinition` は、サブパスの検証に `SpacePathSupport` を使う（設定 → 本体、本体 → 設定の、パッケージ間の循環がある）。

### Data Flow

1. 起動時：`FileSpacesConfig` を組み立てる（L65-111 で検証）→ `FileSpaces.initialize` が基底ディレクトリを実パスに解決し、領域ルートを作って実パスに解決し、基底ディレクトリの外に出ないこと、ほかの領域ルートと重ならないことを確かめる（`FileSpaces.java` L73-115）。機能ID領域は `functionRoots`（ID → 実パス）に、一時領域は `tempRoot` に入る（L108-112）。
2. 処理ごと：`openManager()` が `DefaultFileSpaceManager` を作る（L122-134）。
3. 操作ごと：`SpacePath` を受け取る → 相対パスを再検証（`revalidate` L427-431）→ 権限を判定（`requireDirect` L477-484、または `checkTransfer` L494-540）→ 領域ルートの実パスを得る（`rootOf` L462-474）→ `PathGuard` で対象の実パスを解決し、領域ルートの配下か確かめる → ファイルを操作する。
4. 終了時：`close()` が払い出した一時領域を配下ごと消す（L390-413）。

### Key Design Decisions

- **自領域の定義**：現在の機能IDの機能ID領域と、このマネージャが払い出した一時領域（`isOwn` L442-447）。一時領域は ID からルートへの表 `issuedTemps`（L66）にあるものだけで、同じ ID で手作りした `TempSpace` は自領域にならない（`TempSpace.java` L24-26）。
- **一時領域は現在の機能IDとして判定**：copy / move の許可判定では、自分の一時領域を現在の機能IDに置き換える（`checkTransfer` L516-530、`docs/design-notes.md` 9.1）。許可テーブルは設定に書いた明示ルールだけを持ち、`@temp` のルールは書けない（`FileSpacesConfig.java` L99-103）。
- **疑わしい表記は一律に拒否**：`..`、先頭 `/`、`.`、空要素、バックスラッシュ、NUL、予約接頭辞を拒否する（`SpacePathSupport.java` L63-94、`docs/design-notes.md` 1.2）。
- **実パスでの境界検証**：領域ルートは初期化時に実パスで保持し、操作ごとに対象を実パスに解決する（`PathGuard.java` L51-79、`docs/design-notes.md` 3 章）。
- **アトミックなコピーと書き込み**：送信先と同じディレクトリの予約名 `.filespace-tmp-<UUID>` に作ってから付け替える（`DefaultFileSpaceManager.java` L590-680、`docs/design-notes.md` 10 章、14.3）。
- **別ファイルシステムの move**：`ATOMIC_MOVE` を試し、`AtomicMoveNotSupportedException` のときだけコピー → 元の削除に切り替える（L353-386、`docs/design-notes.md` 1.3）。
- **`SpacePath` の偽造の防止**：sealed にし、マネージャは受け取ったパスを再検証し、`PathGuard.resolveEntry` は末尾の `.` / `..` を拒否する（`docs/design-notes.md` 8.1）。

### Improvement Opportunities

- 領域の種類が増えると、`DefaultFileSpaceManager` の中の `instanceof` の判定（L454、L501、L510-511）は網羅の検査を受けないので、漏れやすい。種類ごとの性質（自領域か、転送の判定でどの ID に写すか）を 1 か所に集めると、共用領域のような種類の追加が安全になる。
- `SpaceDefinition` の `boolean ephemeral`（L30）は 2 種類しか表せない。種類を列挙型か sealed な型で表すと、3 つ目の種類を足せる。
- `TransferPolicy` の引数 `currentFunctionId` は使われていない（L75-76、L93）。
- TOCTOU とディレクトリの付け替えの競合は、既知の限界のまま（`docs/design-notes.md` 3 章、10.2）。

## Interaction Diagrams

### Web のリクエスト 1 件（事例アプリの形）

```mermaid
sequenceDiagram
    participant C as クライアント
    participant F as FunctionIdFilter
    participant Ctl as FileController
    participant FS as FileSpaces
    participant M as DefaultFileSpaceManager
    participant PG as PathGuard
    C->>F: PUT /ingest/files/a.txt
    F->>F: 接頭辞 ingest を機能ID func-ingest に変える
    F->>Ctl: ScopedValue.where(FUNCTION_ID, func-ingest) の中で呼ぶ
    Ctl->>FS: openManager()
    FS-->>Ctl: manager
    Ctl->>M: currentSpace().path("a.txt")
    Ctl->>M: write(path, body, false)
    M->>M: requireDirect（自領域か）
    M->>PG: resolveFollowing(rootReal, "a.txt")
    PG-->>M: 領域内の実パス
    M->>M: 一時名に書いてから付け替える
    Ctl->>M: close()（一時領域を消す）
    Ctl-->>C: 204
```

テキストの代替：`FunctionIdFilter` が URL の接頭辞から機能IDを決めて `ScopedValue` に束縛し、その中でコントローラを呼ぶ。コントローラは `openManager()` でマネージャを開き、`currentSpace()` の領域のパスで `write` を呼ぶ。マネージャは自領域かを確かめ、`PathGuard` で実パスを領域内に解決し、一時名に書いてから最終名に付け替える。最後に try-with-resources で `close()` し、204 を返す。

### copy / move の権限判定（`checkTransfer` L494-540）

```mermaid
flowchart TD
    S["copy / move(source, target)"] --> A{"自分のものでない一時領域が絡む?"}
    A -->|"はい"| D1["拒否 ①"]
    A -->|"いいえ"| B{"どちらも自領域でない?"}
    B -->|"はい"| D2["拒否 ②"]
    B -->|"いいえ"| R["rootOf(from), rootOf(to)"]
    R --> T{"両方が自分の一時領域?"}
    T -->|"はい"| OK1["許可 ③"]
    T -->|"いいえ"| U{"一時領域が絡み、機能IDが未束縛?"}
    U -->|"はい"| D3["拒否 ④"]
    U -->|"いいえ"| M["一時領域を現在の機能IDに置き換える ④"]
    M --> E{"置き換えた from と to が同じ?"}
    E -->|"はい"| OK2["許可 ⑤"]
    E -->|"いいえ"| P{"許可テーブルに (from, to, 操作) がある?"}
    P -->|"はい"| OK3["許可 ⑥"]
    P -->|"いいえ"| D4["拒否 ⑥"]
```

テキストの代替：① 自分が払い出していない一時領域が送信元か送信先にあれば拒否する。② 送信元と送信先のどちらも自領域でなければ拒否する。両方の領域ルートを得る（設定にない機能IDならここで拒否）。③ 両方が自分の一時領域なら、機能IDの束縛を問わず許可する。④ 一時領域が絡むのに機能IDが束縛されていなければ拒否し、束縛されていれば一時領域を現在の機能IDに置き換える。⑤ 置き換えた ID が同じなら（同じ領域の中、または一時領域 ⇔ 自分の機能ID領域）許可する。⑥ それ以外は、置き換えた ID で許可テーブルを引き、ルールがあれば許可、なければ拒否する。

### move の実行（L353-386）

```mermaid
sequenceDiagram
    participant M as DefaultFileSpaceManager
    participant AM as AtomicMover
    participant FSys as ファイルシステム
    M->>M: checkTransfer(MOVE)
    M->>M: resolveSource / resolveTarget
    M->>FSys: ensureTransferable（配下のリンク・予約名を拒否）
    M->>AM: move(src, dst)（ATOMIC_MOVE）
    alt 成功
        AM-->>M: 完了
    else AtomicMoveNotSupportedException（別ファイルシステム）
        M->>FSys: copyAtomically(src, dst)（一時名 → 付け替え）
        M->>FSys: deleteTree(src)
    end
```

テキストの代替：move は権限を判定し、送信元と送信先を解決し、配下にシンボリックリンクや予約名がないことを確かめてから、`AtomicMover` でアトミックに移動する。別ファイルシステムのためにアトミックに移動できなければ、一時名を経由するアトミックなコピーで送信先を作ってから、送信元を消す。それ以外の I/O の失敗は、切り替えずに `SpaceIoException` にする。
