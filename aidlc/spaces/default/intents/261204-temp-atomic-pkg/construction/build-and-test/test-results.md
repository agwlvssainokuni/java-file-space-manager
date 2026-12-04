# テスト結果

- 実行日時：2026-12-04（UTC）
- 環境：macOS 27.2（Apple M2、aarch64、8 CPU）、APFS、Java 25.0.5（Temurin）、Gradle 9.9.0（Wrapper）

## ビルド

- コマンド：`./gradlew clean build --warning-mode all`
- 結果：`BUILD SUCCESSFUL`（終了コード 0）。警告はない（`-Xlint:all -Werror`）。

## 単体テスト

単体テストの手順書（unit-test-instructions）のコマンドを、それぞれ 1 回ずつ実行した。

1. 全体：`./gradlew test --tests 'cherry.filespace.*'`
   - 結果：`BUILD SUCCESSFUL`（終了コード 0）
   - 集計（`build/test-results/test/*.xml`）：合計 190 件、合格 190 件、失敗 0 件、エラー 0 件、スキップ 0 件
2. 回帰テストのみ：`./gradlew test --tests 'cherry.filespace.TempSpacePermissionTest' --tests 'cherry.filespace.AtomicCopyTest'`
   - 結果：`BUILD SUCCESSFUL`（終了コード 0）

| テストクラス | 件数 | 失敗 | エラー | スキップ |
|---|---:|---:|---:|---:|
| AccessControlTest | 8 | 0 | 0 | 0 |
| AtomicCopyTest（新規） | 15 | 0 | 0 | 0 |
| BatchPropagationTest | 2 | 0 | 0 | 0 |
| CopyMoveTest | 14 | 0 | 0 | 0 |
| ExecutionContextTest | 7 | 0 | 0 | 0 |
| FileOperationsTest | 9 | 0 | 0 | 0 |
| FileSpacesInitTest | 6 | 0 | 0 | 0 |
| ForgedSpacePathTest | 20 | 0 | 0 | 0 |
| SpacePathTest | 38 | 0 | 0 | 0 |
| SpecialFileTest | 4 | 0 | 0 | 0 |
| TempSpaceLifecycleTest | 5 | 0 | 0 | 0 |
| TempSpacePermissionTest（新規） | 8 | 0 | 0 | 0 |
| TransferPolicyTest | 6 | 0 | 0 | 0 |
| TraversalAttackTest | 25 | 0 | 0 | 0 |
| WebPropagationTest | 1 | 0 | 0 | 0 |
| config.FileSpacesConfigTest | 22 | 0 | 0 | 0 |

- 失敗したテストはない。
- 作業前のテスト 155 件は、すべて合格のまま残っている。そのうち旧仕様を前提にしていた一部は、期待値を新仕様に合わせて直した。直した内容はコード作成の要約にある。
- ブラウザを使う検証はない。

## カバレッジ

- カバレッジは計測していない。カバレッジ計測ツールが設定されておらず、`bugfix` プランと Testing Contract にもカバレッジの下限がないためである。

## オーバーヘッドの計測（参考）

- コマンド：`./gradlew benchmark`（終了コード 0）
- 条件：1 KiB のファイル。ウォームアップ 2,000 回の後に、2,000 回 × 5 ラウンドを計測した。

| 操作 | 基盤経由 (µs/op) | 素の Files (µs/op) | 比率 |
|---|---:|---:|---:|
| write | 189.32 | 158.97 | 1.19 |
| read | 42.91 | 19.39 | 2.21 |
| list（20 件） | 125.01 | 101.46 | 1.23 |
| copy | 975.83 | 214.35 | 4.55 |

- copy は、Code Generation での計測（約 4.4 倍）とほぼ同じである。アトミックなコピーにしたこと（一時名でのコピー、ハードリンクの作成、一時名の削除）で増えたと推定している。設計メモ 6.2 に記録済み。許容値はない（PoC 要件 NFR2）。

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| TC-STRATEGY | code-generation-plan.md > Testing Contract（strategy: minimal） | 要件ごとに 1 件以上の検証可能なテスト | FR / NFR 24 件すべてに、実装またはテストが対応している | cross-unit-traceability.md、`./gradlew test --tests 'cherry.filespace.*'` | build-and-test | Met |
| TC-REGRESSION | code-generation-plan.md > Testing Contract（scope: bugfix） | 変更点ごとに回帰テストがあること | 一時領域の権限は `TempSpacePermissionTest` 8 件、アトミックなコピーは `AtomicCopyTest` 15 件、予約名は `SpacePathTest` に追加、設定の拒否は `FileSpacesConfigTest` に 2 件追加。すべて合格 | 回帰テストのコマンド（上記 2.） | build-and-test | Met |
| TC-SUITE-GREEN | code-generation-plan.md > Testing Contract（scope: bugfix） | 既存のテストが合格したままであること | 190 件すべて合格、失敗 0 | `./gradlew test --tests 'cherry.filespace.*'` | build-and-test | Met |
| NFR1 | requirements.md > NFR1 | 受け入れ条件ごとにテストがあり、全テストで失敗 0 | 受け入れ条件はすべてテスト済み（cross-unit-traceability.md）。失敗 0 | 同上 | build-and-test | Met |
| NFR2 | requirements.md > NFR2 | 警告なしでビルド成功。Java 25、Gradle Wrapper、バージョン 0.0.0 | 警告なしで成功し、`java-file-space-manager-0.0.0.jar` ができた。ツールチェーンは Java 25 | `./gradlew clean build --warning-mode all`、`build.gradle.kts` | build-and-test | Met |
| NFR3 | requirements.md > NFR3 | 本体は JDK 以外に依存しない | `dependencies` はテスト用の JUnit だけ | `build.gradle.kts` | build-and-test | Met |
| FR3.3-GREP | requirements.md > FR3.3 の受け入れ条件 | `com.example` が、許したパスの外に残っていない | `git grep -n 'com\.example' -- . ':!aidlc'` は 0 件 | 同コマンド | build-and-test | Met |
