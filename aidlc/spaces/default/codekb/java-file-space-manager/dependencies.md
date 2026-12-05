# Dependencies — java-file-space-manager

## 外部の依存（`build.gradle.kts` L46-57）

| 構成 | 依存 | 利用側への見え方 |
|------|------|----------------|
| `api` | `org.jspecify:jspecify:1.0.0` | 利用側のコンパイルクラスパスにも載る |
| `errorprone` | `com.google.errorprone:error_prone_core:2.53.0`、`com.uber.nullaway:nullaway:0.14.4` | 載らない（コンパイル時だけ） |
| `testFixturesApi` | `com.tngtech.archunit:archunit-junit5:1.5.1` | `testFixtures(...)` を取り込むと一緒に入る |
| `testImplementation` / `testRuntimeOnly` | JUnit BOM 5.13.4、`junit-jupiter`、`junit-platform-launcher` | 載らない |

独自の構成 `nullawayProbe`（L69-73）は `errorprone` を引き継ぐテスト用で、公開されない（`isCanBeConsumed = false`）。

## 内部の依存（パッケージ間）

```
cherry.filespace.config  ──→ cherry.filespace（SpacePathSupport.validate、InvalidSpacePathException）
cherry.filespace         ──→ cherry.filespace.config（FileSpacesConfig ほか）
cherry.filespace.archunit（testFixtures）──→ ArchUnit のみ（本体の型は参照しない）
```

`config` と本体は互いに参照する（`SpaceDefinition.java` L19-20 が `SpacePathSupport` を使い、`FileSpaces`・`TransferPolicy` が設定を読む）。同じライブラリの中の 2 パッケージなので、実害はない。

## 利用側からの取り込み（README L165-190）

- 座標：`cherry.filespace:java-file-space-manager:0.0.0`（`group` L28、`version` L29、`rootProject.name` は `settings.gradle.kts` L17）。
- 複合ビルド：利用側の `settings.gradle.kts` で `includeBuild("<このリポジトリへのパス>")`。Gradle は `group:name` が一致する依存を、含めたビルドのプロジェクトに置き換える。
- testFixtures：`testImplementation(testFixtures("cherry.filespace:java-file-space-manager:0.0.0"))` で、ArchUnit も一緒に入る。
- 公開（Maven Central など）はしていない（README L212）。
