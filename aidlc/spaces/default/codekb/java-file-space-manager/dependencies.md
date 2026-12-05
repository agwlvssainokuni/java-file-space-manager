# Dependencies — java-file-space-manager

## 外部の依存（`build.gradle.kts` L46-57）

| 構成 | 依存 | 用途 |
|------|------|------|
| `api` | `org.jspecify:jspecify:1.0.0` | null 注釈。本体の実行時の唯一の依存 |
| `errorprone` | `com.google.errorprone:error_prone_core:2.53.0`、`com.uber.nullaway:nullaway:0.14.4` | コンパイル時の検査 |
| `testFixturesApi` | `com.tngtech.archunit:archunit-junit5:1.5.1` | 利用側に配るルール |
| `testImplementation` | `org.junit:junit-bom:5.13.4`、`junit-jupiter` | テスト |
| `testRuntimeOnly` | `junit-platform-launcher` | テストの実行 |
| `nullawayProbe`（独自の構成） | `errorprone` を引き継ぐ | `NullAwayProbeTest` のクラスパス（L71-75） |

事例（`examples/spring-boot-sample/build.gradle.kts` L38-52）：Spring Boot BOM 4.2.0、`spring-boot-starter-webmvc`、`cherry.filespace:java-file-space-manager`（`includeBuild` で本体に置き換わる）、テストに `spring-boot-starter-test`、`spring-boot-starter-webmvc-test`、`testFixtures("cherry.filespace:java-file-space-manager")`。

## 内部の依存（パッケージ間）

```
cherry.filespace           → cherry.filespace.config（FileSpaces、TransferPolicy、DefaultFileSpaceManager）
cherry.filespace.config    → cherry.filespace（SpaceDefinition → SpacePathSupport、InvalidSpacePathException）
cherry.filespace.archunit  → ArchUnit だけ（本体のクラスには依存しない。禁止の型は完全修飾名の文字列）
cherry.filespace.example   → cherry.filespace、cherry.filespace.config（公開 API だけ）
```

- `cherry.filespace` と `cherry.filespace.config` の間に循環がある。どちらも ArchUnit のルールで「ファイル API を使ってよいパッケージ」に入っている（`FileSpaceArchRules.java` L36）。
- クラス間の主な依存：`DefaultFileSpaceManager` → `FileSpaces`（`functionRoot`、`tempRoot`、`policy`）、`ExecutionContext`、`PathGuard`、`SpacePathSupport`、`TransferPolicy`、`AtomicMover`、`LinkCreator`。`FileSpaces` → `FileSpacesConfig`、`SpaceDefinition`（`ephemeral`、`id`、`baseDirectory`、`subPath`）、`TransferPolicy`。`TransferPolicy` → `FileSpacesConfig#transfers`。

## 共用領域の追加で依存が変わる箇所

- `Space` の permits に共用領域の型を足すと、`Space` で switch するすべての箇所（`DefaultFileSpaceManager` L443、L463）が新しい型に依存する。
- `FileSpaces` は、共用領域のルートと、共用領域ごとの許可された機能IDの集合を `SpaceDefinition`（またはそれに代わる型）から受け取る必要がある。
- 事例は公開 API の `SpaceDefinition.function` / `temp` と `FileSpacesConfig` の 3 引数の正準コンストラクタだけを使う（`FileSpacesConfiguration.java` L87-98）。これらの形を保てば事例は影響を受けない。

## 利用側からの取り込み

- 事例は `settings.gradle.kts` の `includeBuild("../..")` で本体を取り込み、座標 `cherry.filespace:java-file-space-manager` で依存する（`examples/spring-boot-sample/settings.gradle.kts` L18-20）。
- ArchUnit のルールは `testFixtures(...)` で取り込む（`README.md` の「取り込み方」）。
