# Dependencies — java-file-space-manager

## 外部依存

バージョンと用途は `technology-stack.md` の「ライブラリ」に一覧がある。要点だけを示す。

| 構成 | 依存 |
|------|------|
| `implementation` / `api`（main） | なし（JDK のみ。NFR4） |
| `testImplementation` | JUnit BOM 5.13.4、`junit-jupiter` |
| `testRuntimeOnly` | `junit-platform-launcher` |

JDK の主なモジュール：`java.base`（`java.nio.file`、`java.util`、`ScopedValue`）。テストだけ `jdk.httpserver`（`com.sun.net.httpserver`）と `java.net.http` を使う。`module-info.java` はないため、モジュールの宣言はない。

## 内部依存（パッケージ間）

```mermaid
flowchart LR
    core["cherry.filespace"] --> cfg["cherry.filespace.config"]
    cfg --> core
```

テキストによる代替：`cherry.filespace` → `cherry.filespace.config`（`FileSpaces`・`TransferPolicy`・`DefaultFileSpaceManager` が設定の型と `TransferAction` を使う）。`cherry.filespace.config` → `cherry.filespace`（`SpaceDefinition` が `SpacePathSupport.validate` と `InvalidSpacePathException` を使う）。2 つのパッケージは相互に参照しており、パッケージ単位の循環がある（クラス単位の循環ではない）。

## 内部依存（クラス間の主なもの）

| 依存元 | 依存先 |
|--------|--------|
| `FileSpaces` | `FileSpacesConfig`、`BaseDirectory`、`SpaceDefinition`、`TransferPolicy`、`DefaultFileSpaceManager`、`AtomicMover`、`LinkCreator` |
| `DefaultFileSpaceManager` | `FileSpaces`、`PathGuard`、`SpacePathSupport`、`TransferPolicy`、`AtomicMover`、`LinkCreator`、`ExecutionContext`、`Space`/`FunctionSpace`/`TempSpace`、`SpaceEntry`、例外 3 種、`TransferAction` |
| `PathGuard` | 例外 3 種 |
| `SpacePath` ⇔ `SpacePathSupport` | `SpacePath.of` が `SpacePathSupport.create` を呼び、`SpacePath` の `permits` が `SpacePathSupport.DefaultSpacePath` を挙げる（同じパッケージ内の相互参照） |
| `FunctionSpace` / `TempSpace` | `SpacePath`（`root`、`of`） |
| `TransferPolicy` | `FileSpacesConfig`、`TransferRule`、`TransferAction` |
| `SpaceDefinition` | `SpacePathSupport`、`InvalidSpacePathException` |
| テスト | `SpaceTestSupport` ← 12 のテストクラス（`FileSpacesInitTest`、`SpacePathTest`、`TransferPolicyTest`、`config/FileSpacesConfigTest` 以外）。`TestConfigs` ← ほぼすべてのテストと `OverheadBenchmark` |

## このワークフローとの関係

- JSpecify を足すと、main に初めて外部の依存（注釈）が入る。NFR4 との整合（`compileOnly` にするか、`api` で公開するか）を決める必要がある。
- ArchUnit で「ファイル API は本体の実装の中だけ」を表すとき、`config` → `cherry.filespace` の参照と、テストが同じパッケージにあることを考慮する（`code-quality-assessment.md` を参照）。
