# コード構成

## ディレクトリ構成

```text
./
├── build.gradle.kts            ビルド定義（Java 25、JUnit 5、benchmark タスク）
├── settings.gradle.kts         rootProject.name
├── gradle/wrapper/             Gradle Wrapper 9.9.0
├── gradlew, gradlew.bat        Wrapper スクリプト（生成物）
├── README.md                   使い方（日本語）
├── docs/design-notes.md        設計判断・計測結果
├── LICENSE                     Apache License 2.0
└── src/
    ├── main/java/com/example/filespace/          コア API と実装（17 ファイル）
    │   └── config/                               設定（5 ファイル）
    └── test/java/com/example/filespace/          テスト・補助・計測（17 ファイル）
        └── config/                               設定のテスト（1 ファイル）
```

リソースディレクトリ（`src/*/resources`）はない。

## パッケージ

| パッケージ | 役割 |
|------|------|
| `com.example.filespace` | 公開 API（`FileSpaces`、`FileSpaceManager`、領域とパスの型、例外）とパッケージ内実装（`DefaultFileSpaceManager`、`PathGuard`、`AtomicMover`） |
| `com.example.filespace.config` | 設定の `record`（`FileSpacesConfig`、`BaseDirectory`、`SpaceDefinition`、`TransferRule`）と `TransferAction` |

## ファイルの分類（main）

| 分類 | ファイル |
|------|------|
| Service / UseCase | `DefaultFileSpaceManager.java`、`FileSpaces.java`、`TransferPolicy.java` |
| インタフェース（公開 API） | `FileSpaceManager.java`、`Space.java`、`SpacePath.java` |
| Model / 値オブジェクト | `FunctionSpace.java`、`TempSpace.java`、`SpaceEntry.java` |
| Utility / 検証 | `PathGuard.java`、`SpacePathSupport.java` |
| 差し替え口 | `AtomicMover.java` |
| 実行コンテキスト | `ExecutionContext.java` |
| 例外 | `SpaceException.java`、`SpaceAccessDeniedException.java`、`InvalidSpacePathException.java`、`SpaceIoException.java` |
| Configuration | `config/FileSpacesConfig.java`、`config/BaseDirectory.java`、`config/SpaceDefinition.java`、`config/TransferRule.java`、`config/TransferAction.java` |

テストファイルの分類は [code-quality-assessment.md](code-quality-assessment.md) の「テスト」を参照。

## コードのパターン

- **sealed interface と record**：`Space permits TempSpace, FunctionSpace`、`SpacePath permits SpacePathSupport.DefaultSpacePath`。権限判定は `switch` のパターンマッチ（`DefaultFileSpaceManager#isOwn`、`#rootOf`）
- **compact constructor での検証**：設定の record と値オブジェクトは構築時に検証し、不正なら `IllegalArgumentException`（設定）または `InvalidSpacePathException`（パス）
- **非チェック例外への変換**：I/O の `IOException` はすべて `SpaceIoException`（原因を必ず保持）に包む
- **不変の共有オブジェクトと可変の処理単位オブジェクトの分離**：`FileSpaces`・`TransferPolicy` は不変、`DefaultFileSpaceManager` は非スレッドセーフ
- **テスト用の差し替え口**：パッケージ内の `AtomicMover` と `FileSpaces#openManager(AtomicMover)`
- **要件 ID の参照**：Javadoc とコメントに FR / NFR / R-xx を記す

## 命名と言語

- 識別子は英語の Java 慣習（クラスは PascalCase、メソッドは camelCase）
- Javadoc・コメント・例外メッセージ・テストのメッセージは日本語
- ファイルは UTF-8（`options.encoding = "UTF-8"`）

## パッケージ名変更（今回の意図 (3)）で動くもの

- `src/main/java/com/example/filespace/` と `src/test/java/com/example/filespace/` のディレクトリ（`cherry/filespace/` へ）
- 40 個の Java ファイルの `package` 文と `import` / `import static` 文
- `build.gradle.kts` の `group`（5 行目）と `benchmark` タスクの `mainClass` 文字列（35 行目）
- `README.md` と `docs/design-notes.md` のパッケージ名・パス表記（箇所は [code-quality-assessment.md](code-quality-assessment.md) を参照）
