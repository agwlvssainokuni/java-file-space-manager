# Code Structure — java-file-space-manager

## ディレクトリ構成

```text
./
├── build.gradle.kts            ビルド定義（Kotlin DSL、213 行）
├── settings.gradle.kts         rootProject.name だけ
├── gradle/wrapper/             Gradle Wrapper 9.9.0（第三者のファイル）
├── gradlew, gradlew.bat        Wrapper のスクリプト
├── README.md                   使い方・設定・ビルド手順
├── docs/design-notes.md        設計判断・計測結果・既知の限界
├── LICENSE                     Apache License 2.0
└── src/
    ├── main/java/cherry/filespace/            本体（19 ファイル。package-info.java を含む）
    │   └── config/                            設定（6 ファイル。package-info.java を含む）
    ├── testFixtures/java/cherry/filespace/archunit/   配布用 ArchUnit ルール（1 ファイル）
    ├── test/java/cherry/filespace/            テスト・テスト支援・計測（20 ファイル）
    │   ├── config/                            設定のテスト（1 ファイル）
    │   └── archunit/                          ルールのテスト（1）と samples/（9）
    └── test/resources/nullaway-probe/         NullAway 確認用のソース（clean/・violation/ に各 2 ファイル）
```

行数（ライセンスヘッダを含む）：main 2,390（25 ファイル）、testFixtures 89、test（Java）3,834（31 ファイル）、test のリソース 98。ソースはすべて Java。`module-info.java` はない。IDE の設定 `.idea/` はリポジトリにあるが、ここでは扱わない。

## パッケージ構成

| パッケージ | ソースセット | 役割 |
|-----------|-------------|------|
| `cherry.filespace` | main | 公開 API と実装（実装クラスはパッケージプライベート）。`@NullMarked` |
| `cherry.filespace.config` | main | 設定の record と enum `TransferAction`（すべて public）。`@NullMarked` |
| `cherry.filespace.archunit` | testFixtures | `FileSpaceArchRules`（利用側に配る ArchUnit ルール） |
| `cherry.filespace`、`cherry.filespace.config` | test | 本体と同じパッケージに置き、パッケージプライベートの型を直接使う |
| `cherry.filespace.archunit`、`.samples` | test | ルールのテストと、違反用・非違反用のサンプル（取り込むだけで実行しない） |
| `probe` | test のリソース | `NullAwayProbeTest` が実行時にコンパイルする。Gradle のソースセットには入らない |

## ファイルの分類

各コンポーネントの責務と依存は `component-inventory.md` を参照。

| 分類 | main / testFixtures | test |
|------|---------------------|------|
| Service / ファサード | `FileSpaceManager`、`DefaultFileSpaceManager`、`FileSpaces` | — |
| Model / 値オブジェクト | `Space`、`FunctionSpace`、`TempSpace`、`SpacePath`、`SpaceEntry` | — |
| Utility / 検証 | `SpacePathSupport`、`PathGuard`、`TransferPolicy` | — |
| Adapter / 差し替え口 | `AtomicMover`、`LinkCreator` | — |
| Context | `ExecutionContext` | — |
| 例外 | `SpaceException`、`InvalidSpacePathException`、`SpaceAccessDeniedException`、`SpaceIoException` | — |
| Configuration | `config/*` の 5 型、`package-info.java` 2 つ | `TestConfigs` |
| アーキテクチャ規則 | `FileSpaceArchRules`（testFixtures） | `archunit/FileSpaceArchRulesTest`、`archunit/samples/*`（9） |
| Test 支援 | — | `SpaceTestSupport`（抽象基底）、`PropagationWorkload` |
| Test | — | `AccessControlTest`、`AtomicCopyTest`、`BatchPropagationTest`、`CopyMoveTest`、`ExecutionContextTest`、`FileOperationsTest`、`FileSpacesInitTest`、`ForgedSpacePathTest`、`NullAwayProbeTest`、`SpacePathTest`、`SpecialFileTest`、`TempSpaceLifecycleTest`、`TempSpacePermissionTest`、`TransferPolicyTest`、`TraversalAttackTest`、`WebPropagationTest`、`config/FileSpacesConfigTest` |
| 計測（テストではない） | — | `OverheadBenchmark`（`main` メソッドあり、`./gradlew benchmark` で実行） |
| Static / リソース | — | `nullaway-probe/{clean,violation}/probe/{Probe,package-info}.java` |

## コードのパターン

- **ファイルの先頭**：すべてのソース（`*.gradle.kts`、`package-info.java`、`nullaway-probe` のリソースを含む）に Apache-2.0 のライセンスヘッダ（`Copyright 2026 agwlvssainokuni`）がある。Spotless が付与・検査する。
- **sealed による閉じた型**：`Space permits TempSpace, FunctionSpace`、`SpacePath permits SpacePathSupport.DefaultSpacePath`。パターンマッチの `switch` で網羅する。
- **record と compact コンストラクタでの検証**：値オブジェクトと設定。リスト・集合は `copyOf` で不変にする。
- **null 契約**：パッケージ単位の `@NullMarked` と、取りうる箇所だけの `@Nullable`（`FileSpaces#tempRoot`、`TransferPolicy` の `currentFunctionId`、`DefaultFileSpaceManager#ownFunctionId` など）。
- **例外の包み方**：`IOException` は `SpaceIoException(message, cause)` に包み、原因を必ず保持する。後始末の失敗は `addSuppressed`。
- **リンクをたどらない操作**：`LinkOption.NOFOLLOW_LINKS` を定数 `NOFOLLOW` として多用する。
- **直接操作の共通の入口**：`requireDirect`（閉じていないか・再検証・自領域か）→ `PathGuard.resolveFollowing`。
- **Javadoc とコメントは日本語**。要件ID（`FR2.1` など）とレビュー指摘ID（`R-01` など）を参照する。
- **テストの構成**：`SpaceTestSupport` が `@TempDir` の下に 3 つの基底ディレクトリと領域外の `outside` を作って初期化し、`runAs` / `callAs` で機能IDを束縛する。`write` / `read`（ストリーム経由の文字列の読み書き）、`writeRaw`（基盤を通さない書き込み）、`reservedEntries`（一時名の残り確認）、`CROSS_FS`（別ファイルシステムの模擬）がある。POSIX 権限や `mkfifo` が要るテストは `assumeTrue` でスキップできる。
