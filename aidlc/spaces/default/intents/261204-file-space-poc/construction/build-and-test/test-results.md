# テスト結果

実行日時：2026-12-04（UTC）／環境：macOS 27.2（Apple M2、aarch64、8 CPU）、APFS、Java 25.0.5（Temurin）、Gradle 9.9.0（Wrapper）

## ビルド

- コマンド：`./gradlew clean build --warning-mode all`
- 結果：`BUILD SUCCESSFUL`（終了コード 0）。5 タスクをすべて実行した。コンパイル警告はない（`-Xlint:all -Werror`）。

## 単体テスト

単体テストの手順（unit-test-instructions）にあるコマンドは 1 つだけ（この作業は Unit に分かれていない）なので、1 回だけ実行した。

- コマンド：`./gradlew test --tests 'com.example.filespace.*'`
- 結果：`BUILD SUCCESSFUL`（終了コード 0）
- 集計（`build/test-results/test/*.xml`）：合計 155 件、合格 155 件、失敗 0 件、エラー 0 件、スキップ 0 件

| テストクラス | 件数 | 失敗 | エラー | スキップ |
|---|---:|---:|---:|---:|
| SpacePathTest | 28 | 0 | 0 | 0 |
| config.FileSpacesConfigTest | 20 | 0 | 0 | 0 |
| TransferPolicyTest | 6 | 0 | 0 | 0 |
| FileSpacesInitTest | 6 | 0 | 0 | 0 |
| ExecutionContextTest | 7 | 0 | 0 | 0 |
| TempSpaceLifecycleTest | 5 | 0 | 0 | 0 |
| AccessControlTest | 8 | 0 | 0 | 0 |
| FileOperationsTest | 9 | 0 | 0 | 0 |
| CopyMoveTest | 14 | 0 | 0 | 0 |
| TraversalAttackTest | 25 | 0 | 0 | 0 |
| ForgedSpacePathTest | 20 | 0 | 0 | 0 |
| SpecialFileTest | 4 | 0 | 0 | 0 |
| WebPropagationTest | 1 | 0 | 0 | 0 |
| BatchPropagationTest | 2 | 0 | 0 | 0 |

- 失敗したテストはない。
- `WebPropagationTest`（JDK 標準の HTTP サーバを仮想スレッドで動かし、2 つの機能IDにまたがる 30 件を同時に送る）と `BatchPropagationTest` は、テストの中で本当にスレッドとサーバを動かす結合寄りのテストである。ブラウザを使う検証はこの作業にない。

## カバレッジ

- カバレッジは計測していない。このプロジェクトにはカバレッジ計測ツールが設定されておらず、`poc` プランと Testing Contract にカバレッジの下限もない。

## オーバーヘッドの計測（NFR2）

- コマンド：`./gradlew benchmark`（終了コード 0）
- 条件：1 KiB のファイル。ウォームアップ 2,000 回の後、2,000 回 × 5 ラウンドを計測した。
- 今回の結果（基盤経由 / 素の `Files`、µs/op、比率）：

| 操作 | 基盤経由 | 素の Files | 比率 |
|---|---:|---:|---:|
| write（1 KiB、上書き） | 191.22 | 159.47 | 1.20 |
| read（1 KiB） | 40.35 | 19.24 | 2.10 |
| list（20 件のディレクトリ） | 127.75 | 103.68 | 1.23 |
| copy（1 KiB、新規の宛先） | 293.63 | 211.67 | 1.39 |

- Code Generation で記録した値（`docs/design-notes.md` 6 章）とほぼ同じ傾向である。許容値は設けていない（要件 NFR2）。

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| TC-STRATEGY | code-generation-plan.md > Testing Contract（strategy: minimal） | 要件ごとに 1 件以上の検証可能なテスト、コンポーネントごとに正常系 1 件以上 | FR1.1〜FR10.2、NFR1〜NFR4 のすべてに実装またはテストが対応（cross-unit-traceability.md）。テスト 155 件 | `./gradlew test --tests 'com.example.filespace.*'`（155 件合格）、cross-unit-traceability.md | build-and-test | Met |
| TC-SCOPE-FLOOR | code-generation-plan.md > Testing Contract（scope: poc） | 既存のテストが合格したままであること（追加の下限なし） | 155 件すべて合格、失敗 0 | 同上 | build-and-test | Met |
| NFR1 | requirements.md > NFR1 | NFR1 のトラバーサル攻撃パターンがすべて拒否され、全テストで失敗 0 件 | `TraversalAttackTest` 25 件、`ForgedSpacePathTest` 20 件を含む 155 件がすべて合格 | 同上 | build-and-test | Met |
| NFR2 | requirements.md > NFR2 | 代表操作のオーバーヘッドを、計測条件とともに記録する（許容値なし） | write 1.20、read 2.10、list 1.23、copy 1.39 倍。条件とともに記録済み | `./gradlew benchmark`（終了コード 0）、`docs/design-notes.md` 6 章 | build-and-test | Met |
| NFR3 | requirements.md > NFR3 | Java 25 のみ、Gradle Wrapper、プロジェクトのバージョン 0.0.0 | ツールチェーン Java 25、Wrapper は Gradle 9.9.0、`version = "0.0.0"`、成果物は `java-file-space-manager-0.0.0.jar` | `build.gradle.kts`、`gradle/wrapper/gradle-wrapper.properties`、`./gradlew clean build` | build-and-test | Met |
| NFR4 | requirements.md > NFR4 | 本体（main）は JDK 以外のライブラリに依存しない | `dependencies` はテスト用の JUnit だけ（`testImplementation` / `testRuntimeOnly`） | `build.gradle.kts` の `dependencies` ブロック | build-and-test | Met |
| BUILD-WARN | code-generation-plan.md > Step 1 / Step 14 | 警告なしでビルドが成功する（`-Xlint:all -Werror`） | 警告なしで成功 | `./gradlew clean build --warning-mode all`（終了コード 0） | build-and-test | Met |
