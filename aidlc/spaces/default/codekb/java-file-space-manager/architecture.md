# Architecture — java-file-space-manager

## Architecture Analysis

### System Overview

単一の Java 25 ライブラリ（Gradle の単一プロジェクト）。公開 API はパッケージ `cherry.filespace`（操作）と `cherry.filespace.config`（設定）の 2 つで、利用側に配る ArchUnit ルールを testFixtures（`cherry.filespace.archunit`）に置く。実行時の依存は JDK と注釈だけの JSpecify のみである。

### Architectural Style

ライブラリ（モノリシックな 1 モジュール）。アプリ全体で 1 つの不変な `FileSpaces` と、処理単位ごとの `FileSpaceManager` という 2 層の寿命を持つ。現在の機能IDは引数ではなく `ScopedValue` から暗黙に読む。

### Component Relationships

```mermaid
flowchart TD
    App[利用側のアプリ] -->|initialize 1 回| FS[FileSpaces]
    App -->|ScopedValue.where| EC[ExecutionContext.FUNCTION_ID]
    FS -->|openManager| FSM[FileSpaceManager / DefaultFileSpaceManager]
    FSM -->|読む| EC
    FSM --> TP[TransferPolicy]
    FSM --> PG[PathGuard]
    FSM --> SPS[SpacePathSupport]
    FS --> CFG[config: FileSpacesConfig ほか]
    TP --> CFG
    App -->|テストで適用| AR[FileSpaceArchRules]
```

テキストでの説明：アプリは起動時に `FileSpacesConfig` から `FileSpaces` を 1 回作る。処理ごとに機能IDを `ScopedValue` に束縛し、`FileSpaces#openManager()` で `FileSpaceManager`（実装は `DefaultFileSpaceManager`）を開く。マネージャは機能IDを読み、`TransferPolicy` で転送の可否を、`PathGuard` で実パスの境界を、`SpacePathSupport` で相対パスの規則を確かめる。アプリのテストは `FileSpaceArchRules` で迂回を検出する。

### Data Flow

1. 設定の `record` を構築（不正なら `IllegalArgumentException`）。
2. `FileSpaces.initialize`：基底ディレクトリの存在を確かめ、領域ルートを作り、実パスを解決して重なりを確かめる（`FileSpaces.java` L73-115）。
3. 操作：`SpacePath` の再検証 → 自領域か（または許可ルール）の判定 → 実パスの解決と境界検証 → `java.nio.file.Files` で実行（`DefaultFileSpaceManager.java`）。
4. `close()`：払い出した一時領域を消す（L391-413）。

### Key Design Decisions

- 機能IDは `ScopedValue`（Java 25 で正式機能）で渡す。束縛は同じスレッド内の呼び出しにだけ伝わる（`docs/design-notes.md` 5 章）。
- `SpacePath` と `Space` は `sealed`。利用側は検証を経ないパスを作れない。
- 実行時の失敗は非チェック例外 `SpaceException` 系、設定の誤りは `IllegalArgumentException`。
- 設定はファイルから読まず、Java コードで `record` を組み立てる。
- copy・`write` はアトミックな付け替え。move はアトミックな移動を試し、別ファイルシステムならコピー → 削除。

### Improvement Opportunities

- フレームワーク統合（Spring Boot の DI・フィルタ）がない。本ワークフローの対象。
- 一時領域と一時名の残骸を掃除する仕組みがない（`docs/design-notes.md` 7 章、10.5）。
- 子スレッドへの機能IDの引き継ぎは扱っていない（`StructuredTaskScope` は Java 25 でプレビュー）。

## Interaction Diagrams

### Web のリクエスト 1 件（ライブラリが想定する形）

```mermaid
sequenceDiagram
    participant C as クライアント
    participant E as 入口（フィルタなど）
    participant H as ハンドラ
    participant FS as FileSpaces
    participant M as FileSpaceManager
    C->>E: リクエスト
    E->>E: ScopedValue.where(FUNCTION_ID, id)
    E->>H: 束縛の中で呼ぶ
    H->>FS: openManager()
    FS-->>H: manager
    H->>M: createTempSpace / write / move など
    M->>M: FUNCTION_ID を読み、権限と境界を検証
    H->>M: close()
    M->>M: 払い出した一時領域を削除
    H-->>E: 結果
    E-->>C: 応答
```

テキストでの説明：入口で機能IDを `ScopedValue` に束縛し、その中でハンドラを呼ぶ。ハンドラはリクエストごとに `FileSpaceManager` を開き、操作のたびにマネージャが機能IDを読んで権限と実パスの境界を確かめる。最後に `close()` で一時領域を消す。束縛はスコープを抜けると消える（`WebPropagationTest` が JDK の `HttpServer` と仮想スレッドで確かめている）。

### copy / move の権限判定

```mermaid
flowchart TD
    A[copy / move] --> B{自分が払い出していない一時領域が絡むか}
    B -->|はい| X[SpaceAccessDeniedException]
    B -->|いいえ| C{送信元・送信先のどちらかが自領域か}
    C -->|いいえ| X
    C -->|はい| D{両方が自分の一時領域か}
    D -->|はい| OK[許可]
    D -->|いいえ| E{一時領域が絡み、機能IDが未束縛か}
    E -->|はい| X
    E -->|いいえ| F[一時領域を現在の機能IDに置き換える]
    F --> G{同じ機能IDどうしか}
    G -->|はい| OK
    G -->|いいえ| H{TransferPolicy に許可ルールがあるか}
    H -->|はい| OK
    H -->|いいえ| X
```

テキストでの説明：`DefaultFileSpaceManager#checkTransfer`（L494-540）の順序。他インスタンスの一時領域が絡めば拒否、どちらも自領域でなければ拒否。自分の一時領域どうしは許可。一時領域は現在の機能IDとして扱い、機能IDが束縛されていなければ一時領域と機能ID領域の間は拒否。同じ機能IDどうしは許可、それ以外は許可テーブルで判定する。
