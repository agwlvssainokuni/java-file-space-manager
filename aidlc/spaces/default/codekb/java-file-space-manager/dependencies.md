# 依存関係

## 外部依存

版の一覧は technology-stack.md。ここでは構成（どこに入り、誰に伝わるか）だけを書く。

| 構成 | 依存 | 利用者に伝わるか |
|---|---|---|
| `api` | `org.jspecify:jspecify` | 伝わる（本体の唯一の実行時依存） |
| `errorprone` | `error_prone_core`、`nullaway` | 伝わらない（コンパイル時だけ） |
| `nullawayProbe`（独自の構成。`errorprone` を引き継ぐ） | 同上 | 伝わらない（`NullAwayProbeTest` のクラスパス） |
| `testFixturesApi` | `com.tngtech.archunit:archunit-junit5` | testFixtures を取り込む利用側のテストに伝わる |
| `testImplementation` / `testRuntimeOnly` | `junit-bom`、`junit-jupiter`、`junit-platform-launcher` | 伝わらない |
| 事例の `implementation` | Spring Boot の BOM、`spring-boot-starter-webmvc`、`cherry.filespace:java-file-space-manager`（複合ビルド） | ― |
| 事例の `testImplementation` | `spring-boot-starter-test`、`spring-boot-starter-webmvc-test`、`testFixtures(cherry.filespace:java-file-space-manager)` | ― |

ネットワークや外部サービス（DB、メッセージング、クラウド）への依存はない。ファイルシステム（基底ディレクトリ）だけが外部資源である。

## 内部依存

```mermaid
flowchart LR
    subgraph lib[java-file-space-manager]
        core[cherry.filespace]
        conf[cherry.filespace.config]
        fx[cherry.filespace.archunit（testFixtures）]
    end
    core <--> conf
    sample[cherry.filespace.example] --> core
    sample --> conf
    sampleTest[事例のテスト] --> fx
```

テキストによる代替：本体 `cherry.filespace` と設定 `cherry.filespace.config` は互いに参照する（本体は設定を読み、設定の record はサブパスの検証に `SpacePathSupport` を使う）。事例は本体と設定に依存し、事例のテストは testFixtures の ArchUnit ルールに依存する。testFixtures は本体に依存しない（禁止する型を完全修飾名の文字列で持つ）。

## 今回の意図で影響を受ける依存の経路

- `ExecutionContext` を読むもの：`DefaultFileSpaceManager`、事例の `FunctionIdFilter`・`ApiExceptionHandler`、テストの `SpaceTestSupport`・`SharedSpaceTestConfigs`・`PropagationWorkload`・`BatchPropagationTest`・`WebPropagationTest`・`ExecutionContextTest`・`OverheadBenchmark`。
- `FileSpacesConfig` の正準コンストラクタを呼ぶもの：`TestConfigs`（3 引数）、`SharedSpaceTestConfigs`（4 引数）、事例の `FileSpacesConfiguration#toFileSpacesConfig`（4 引数）、`config/FileSpacesConfigTest`・`config/SharedSpaceConfigTest`、README とユーザーガイドの例。
- `Space` の `permits` を前提にするもの：`DefaultFileSpaceManager` の `switch`（`isOwn`、`rootOf`）と `instanceof`、`SpacePathSupport.DefaultSpacePath#toString`（`space.id()`）。
