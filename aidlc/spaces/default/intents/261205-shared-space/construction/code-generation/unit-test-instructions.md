# テストの手順：共用領域（SharedSpace）

## テストの仕組みと設定

- 基盤：既存の JUnit の構成（`build.gradle.kts`）をそのまま使う。ArchUnit、Error Prone、NullAway、Spotless、JaCoCo も既存のまま。
- 事例：既存の Spring Boot のテストのスターター（JUnit、MockMvc、AssertJ）をそのまま使う。
- 新しいテストのファイルにも Spotless のライセンスヘッダを付ける（`./gradlew spotlessApply` で付けられる）。
- 既存のテストのファイル（`TestConfigs` を含む）は変えない。共用領域用の構成は、新しい補助 `SharedSpaceTestConfigs` に作る。

## この作業のテストの動かし方

ワークスペースのルートで、それぞれそのまま実行する。

```bash
./gradlew test --offline
examples/spring-boot-sample/gradlew -p examples/spring-boot-sample test
```

- 1 つ目は基盤のテスト（新しい 4 つのクラスと既存のテスト）。
- 2 つ目は事例のテスト（新しい 1 つのクラスと既存のテスト）。

## 期待する網羅の目安

テスト戦略は Standard なので、構成要素ごとに 5〜8 件以上を置き、主な境界（事例の HTTP）に結合テストを置く。合計は約 45 件。

| 構成要素 | テストのクラス | 件数の目安 | ルール |
|---|---|---|---|
| 設定（`SharedSpaceDefinition`、`FileSpacesConfig`） | `config/SharedSpaceConfigTest` | 約 14 | BR1.1〜BR1.9 |
| 初期化とハンドル（`FileSpaces`、`sharedSpace`） | `SharedSpaceInitTest` | 約 5 | BR2.1、BR2.2、BR3.1〜BR3.3 |
| 直接の操作の判定 | `SharedSpaceAccessTest` | 約 12 | BR4.1〜BR4.7、BR9.4 |
| 転送の判定 | `SharedSpaceTransferTest` | 約 14 | BR5.1〜BR5.5、BR9.4 |
| 事例のエンドポイント | `SharedSpaceApiIntegrationTest` | 約 7 | BR7.1〜BR7.4 |

functional-spec.md の WF3 と WF4 の表の各行が、少なくとも 1 件のテストになる（BR9.5）。カバレッジの下限はない。

## モックとスタブ

- モックのライブラリは使わない。
- 本物の基盤と、JUnit の一時ディレクトリ（`@TempDir`）を使う。
- 機能ID の束縛は、既存のテストと同じく `ScopedValue.where(ExecutionContext.FUNCTION_ID, ...)` で行う。

## テストのデータ

- 基盤：機能ID `a`・`b`・`c`、一時領域、共用領域 `s1`（`a`・`b` に許可）・`s2`（`a` に許可）、ルール `a → c`（テストごとに差し替えられる）。
- 実パスの重なりの検査には、シンボリックリンクを作る（作れない環境では、そのテストだけを前提の確認で飛ばす）。
- 事例：既存の接頭辞 `ingest`（`func-ingest`）と `report`（`func-report`）、共用領域 `exchange`（`func-ingest` だけに許可）。基底ディレクトリは `@TempDir` を `@DynamicPropertySource` で渡す。
- 本文は小さなバイト列にする。
