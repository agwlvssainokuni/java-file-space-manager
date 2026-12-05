# Dependencies — java-file-space-manager

## 外部依存

バージョンと用途は `technology-stack.md` の「ライブラリ」に一覧がある。構成ごとの要点：

| 構成 | 依存 |
|------|------|
| `api`（main） | JSpecify 1.0.0 だけ（NFR4 の例外。`build.gradle.kts:41-45` のコメント） |
| `errorprone`（コンパイル時のみ） | Error Prone 2.53.0、NullAway 0.14.4 |
| `nullawayProbe`（`errorprone` を継承） | `NullAwayProbeTest` に渡す Error Prone のクラスパス |
| `testFixturesApi` | ArchUnit（`archunit-junit5`）1.5.1 |
| `testImplementation` / `testRuntimeOnly` | JUnit BOM 5.13.4、`junit-jupiter`、`junit-platform-launcher` |
| Gradle プラグイン | Error Prone 5.2.0、Spotless 8.12.0、`jacoco`（ツール 0.8.16） |

JDK のモジュール：`java.base`。テストは `jdk.httpserver`、`java.net.http`、`java.compiler`／`jdk.compiler`（`tasks.test` の `--add-exports`／`--add-opens` で内部パッケージを開く）も使う。`module-info.java` はない。

このワークフローの 2 メソッドは JDK の API（`Files`、`InputStream`、`StandardOpenOption`）だけで作れ、外部依存は増えない見込みである。

## 内部依存（ソースセット間）

```mermaid
flowchart LR
    main["main"] --> tf["testFixtures"]
    main --> test["test"]
    tf --> test
```

テキストによる代替：testFixtures は main に依存し（`java-test-fixtures` の既定）、test は main と testFixtures の両方に依存する。`benchmark` タスクは test の実行時クラスパスを使う。

## 内部依存（パッケージ間）

```mermaid
flowchart LR
    core["cherry.filespace"] --> cfg["cherry.filespace.config"]
    cfg --> core
    arch["cherry.filespace.archunit（testFixtures）"] -.文字列で参照.-> core
```

テキストによる代替：`cherry.filespace` → `cherry.filespace.config`（`FileSpaces`・`TransferPolicy`・`DefaultFileSpaceManager` が設定の型を使う）。`cherry.filespace.config` → `cherry.filespace`（`SpaceDefinition` が `SpacePathSupport.validate` と `InvalidSpacePathException` を使う）。パッケージ単位の相互参照がある（クラス単位の循環ではない）。`FileSpaceArchRules` は基盤のパッケージ名を文字列で持つだけで、型としては依存しない。

## 内部依存（クラス間の主なもの）

| 依存元 | 依存先 |
|--------|--------|
| `FileSpaces` | `FileSpacesConfig`、`BaseDirectory`、`SpaceDefinition`、`TransferPolicy`、`DefaultFileSpaceManager`、`AtomicMover`、`LinkCreator` |
| `DefaultFileSpaceManager` | `FileSpaces`、`PathGuard`、`SpacePathSupport`、`TransferPolicy`、`AtomicMover`、`LinkCreator`、`ExecutionContext`、`Space` 系、`SpaceEntry`、例外 3 種、`TransferAction` |
| `PathGuard` | 例外 3 種 |
| `SpacePath` ⇔ `SpacePathSupport` | 同じパッケージ内の相互参照（`permits` と `create`） |
| `TransferPolicy` | `FileSpacesConfig`、`TransferRule`、`TransferAction` |
| `SpaceDefinition` | `SpacePathSupport`、`InvalidSpacePathException` |
| テスト | `SpaceTestSupport` ← 多くのテストクラス。`TestConfigs` ← ほぼすべてのテストと `OverheadBenchmark`。`FileSpaceArchRulesTest` ← `FileSpaceArchRules`、`samples/*` |

## このワークフローの変更の波及

| 変更 | 影響を受けるもの |
|------|-----------------|
| `SpacePath` に抽象メソッドを足す | 実装は `DefaultSpacePath` だけ（sealed）なので、利用側の実装を壊さない。default メソッドにすれば `DefaultSpacePath` の変更も要らない |
| `FileSpaceManager` に抽象メソッドを足す | 実装は `DefaultFileSpaceManager` だけ（パッケージ内）。ただし公開 interface なので、利用側がテスト用に独自実装していれば壊れる（default メソッドにするかは設計で決める） |
| `DefaultFileSpaceManager` の private メソッドの再利用 | `copyAtomically`・`installFile`・`installByMove` を共有する。copy / move の既存テスト（`AtomicCopyTest`、`CopyMoveTest`）が回帰の確認になる |
