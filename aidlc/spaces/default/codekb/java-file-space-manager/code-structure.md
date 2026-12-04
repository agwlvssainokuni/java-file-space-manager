# Code Structure — java-file-space-manager

## ディレクトリ構成

```text
./
├── build.gradle.kts            ビルド定義（Kotlin DSL）
├── settings.gradle.kts         rootProject.name = "java-file-space-manager"
├── gradle/wrapper/             Gradle Wrapper 9.9.0
├── gradlew, gradlew.bat        Wrapper のスクリプト
├── README.md                   使い方・設定・ビルド手順
├── docs/design-notes.md        設計判断・計測結果・既知の限界
├── LICENSE                     Apache License 2.0
└── src/
    ├── main/java/cherry/filespace/          本体（18 ファイル）
    │   └── config/                          設定（5 ファイル）
    └── test/java/cherry/filespace/          テスト・テスト支援・計測（20 ファイル）
        └── config/                          設定のテスト（1 ファイル）
```

ソースは Java のみ（main 1,957 行、test 2,964 行。合計 4,921 行）。リソース（`src/*/resources`）はない。

## パッケージ構成

| パッケージ | 役割 | 公開性 |
|-----------|------|--------|
| `cherry.filespace` | 公開 API（`FileSpaces`、`FileSpaceManager`、`Space` 系、`SpacePath`、`SpaceEntry`、`ExecutionContext`、`TransferPolicy`、例外）と実装（`DefaultFileSpaceManager`、`PathGuard`、`AtomicMover`、`LinkCreator`） | 実装クラスはパッケージプライベート |
| `cherry.filespace.config` | 設定の `record`（`FileSpacesConfig`、`BaseDirectory`、`SpaceDefinition`、`TransferRule`）と enum `TransferAction` | すべて public |

テストは本体と同じパッケージ名（`cherry.filespace`、`cherry.filespace.config`）に置き、パッケージプライベートの型（`PathGuard`、`AtomicMover`、`LinkCreator`、`SpacePathSupport.DefaultSpacePath`、`FileSpaces#openManager(AtomicMover, LinkCreator)`）を直接使う。`module-info.java` と `package-info.java` はない。

## ファイルの分類

各ファイルの責務と依存は `component-inventory.md` に一覧がある。ここでは分類だけを示す。

| 分類 | main | test |
|------|------|------|
| Service / ファサード | `FileSpaceManager`、`DefaultFileSpaceManager`、`FileSpaces` | — |
| Model / 値オブジェクト | `Space`、`FunctionSpace`、`TempSpace`、`SpacePath`、`SpaceEntry` | — |
| Utility / 検証 | `SpacePathSupport`、`PathGuard`、`TransferPolicy` | — |
| Adapter / 差し替え口 | `AtomicMover`、`LinkCreator` | — |
| Context | `ExecutionContext` | — |
| 例外 | `SpaceException`、`InvalidSpacePathException`、`SpaceAccessDeniedException`、`SpaceIoException` | — |
| Configuration | `config/FileSpacesConfig`、`BaseDirectory`、`SpaceDefinition`、`TransferRule`、`TransferAction` | `TestConfigs` |
| Test 支援 | — | `SpaceTestSupport`（抽象基底）、`PropagationWorkload` |
| Test | — | `AccessControlTest`、`AtomicCopyTest`、`BatchPropagationTest`、`CopyMoveTest`、`ExecutionContextTest`、`FileOperationsTest`、`FileSpacesInitTest`、`ForgedSpacePathTest`、`SpacePathTest`、`SpecialFileTest`、`TempSpaceLifecycleTest`、`TempSpacePermissionTest`、`TransferPolicyTest`、`TraversalAttackTest`、`WebPropagationTest`、`config/FileSpacesConfigTest` |
| 計測（テストではない） | — | `OverheadBenchmark`（`main` メソッドあり、`./gradlew benchmark` で実行） |

## コードのパターン

- **sealed による閉じた型**：`Space permits TempSpace, FunctionSpace`、`SpacePath permits SpacePathSupport.DefaultSpacePath`。`DefaultFileSpaceManager#isOwn` / `#rootOf` はパターンマッチの `switch` で網羅する。
- **record と compact コンストラクタでの検証**：`FunctionSpace`、`TempSpace`、`SpaceEntry`、設定の `record` 4 つ。リストは `List.copyOf`、集合は `Set.copyOf` で不変にする。
- **差し替え口の定数実装**：`AtomicMover.DEFAULT`（ラムダ）、`LinkCreator.DEFAULT`（メソッド参照）。テスト用のオーバーロード `FileSpaces#openManager(AtomicMover[, LinkCreator])` はパッケージプライベート。
- **例外の包み方**：`IOException` は `SpaceIoException(message, cause)` に包み、原因を必ず保持する（`getCause()` の戻り値を `IOException` に絞る）。後始末の失敗は `addSuppressed`。
- **リンクをたどらない操作**：`LinkOption.NOFOLLOW_LINKS` を定数 `NOFOLLOW` として多用する。
- **Javadoc とコメントは日本語**。要件ID（`FR2.1` など）とレビュー指摘ID（`R-01` など）をコメントで参照する。
- **テストの構成**：`SpaceTestSupport` が `@TempDir` の下に 3 つの基底ディレクトリと領域外の `outside` を作り、仕様書 4.2 の構成（`TestConfigs.specConfig`）で初期化する。`runAs` / `callAs` で機能IDを束縛する。POSIX 権限や `mkfifo` が要るテストは `assumeTrue` でスキップできる。
