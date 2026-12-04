# ビルドとテストのまとめ

入力：コード作成計画（code-generation-plan）、単体テストの手順（unit-test-instructions）、コード作成の要約（code-summary）。いずれも `aidlc/spaces/default/intents/261204-file-space-poc/construction/code-generation/` にある。

## 全体の状態

- **ビルド**：成功（`./gradlew clean build --warning-mode all`、警告なし）。手順は build-instructions.md。
- **テスト**：155 件すべて合格（失敗 0、エラー 0、スキップ 0）。詳細は test-results.md。
- **要件の追跡**：FR / NFR 51 件すべてに実装またはテストが対応（cross-unit-traceability.md）。
- **前提**：Java 25 と、リポジトリ内の Gradle Wrapper。

## 作成したテスト手順の種類

- 単体テスト：Code Generation の単体テスト手順（unit-test-instructions）のとおり。
- テスト戦略が Minimal のため、結合・性能・セキュリティの追加の手順書は作っていない。
  - トラバーサル攻撃の遮断（NFR1）は、単体テストの `TraversalAttackTest` / `ForgedSpacePathTest` で確かめている。
  - Web / バッチの伝播（FR9）も、単体テストの中で HTTP サーバとスレッドを実際に動かして確かめている。
- オーバーヘッドの計測（NFR2）は `./gradlew benchmark` で行う。

## カバレッジの期待値

- プロジェクト全体：カバレッジの下限なし（`poc` プラン、Testing Contract に下限なし）。カバレッジ計測ツールも設定していない。
- この作業は Unit に分かれていないため、Unit ごとの目標もない。

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| TC-STRATEGY | code-generation-plan.md > Testing Contract（strategy: minimal） | 要件ごとに 1 件以上の検証可能なテスト、コンポーネントごとに正常系 1 件以上 | 全要件に対応あり、テスト 155 件 | test-results.md、cross-unit-traceability.md | build-and-test | Met |
| TC-SCOPE-FLOOR | code-generation-plan.md > Testing Contract（scope: poc） | 既存のテストが合格したままであること | 155 件すべて合格 | test-results.md | build-and-test | Met |
| NFR1 | requirements.md > NFR1 | 攻撃パターンがすべて拒否され、全テストで失敗 0 件 | 155 件すべて合格（`TraversalAttackTest` 25 件、`ForgedSpacePathTest` 20 件を含む） | test-results.md | build-and-test | Met |
| NFR2 | requirements.md > NFR2 | 代表操作のオーバーヘッドを計測条件とともに記録（許容値なし） | 比率 1.20〜2.10 倍を記録 | `./gradlew benchmark`、`docs/design-notes.md` 6 章、test-results.md | build-and-test | Met |
| NFR3 | requirements.md > NFR3 | Java 25 のみ、Gradle Wrapper、バージョン 0.0.0 | Java 25 ツールチェーン、Gradle 9.9.0 Wrapper、0.0.0 | `build.gradle.kts`、`gradle/wrapper/gradle-wrapper.properties` | build-and-test | Met |
| NFR4 | requirements.md > NFR4 | 本体は JDK 以外に依存しない | 依存はテスト用の JUnit のみ | `build.gradle.kts` | build-and-test | Met |
| BUILD-WARN | code-generation-plan.md > Step 1 / Step 14 | 警告なしでビルド成功（`-Xlint:all -Werror`） | 警告なしで成功 | test-results.md | build-and-test | Met |

CI の義務：この Testing Contract（`poc`）には「CI で実行する」の義務がない。このプランに CI Pipeline のステージもないため、行は設けていない。

## 準備の状態

- **ビルド**：可能。
- **テスト**：可能。全件合格。
- **デプロイ**：対象外。このプランは PoC で、デプロイのステージを含まない。成果物はライブラリの jar（`build/libs/java-file-space-manager-0.0.0.jar`）。

## 既知の限界・残っている事項

- 検証してから操作するまでの差し替え（TOCTOU）は扱っていない（`docs/design-notes.md` 3 章・8.2 節）。PoC の想定する脅威の外としている。
- `close()` で削除に失敗した一時領域は `@temp` 配下に残る。本番化するときの掃除方法の候補は `docs/design-notes.md` 7 章にある。
- `ScopedValue` の機能IDは同じスレッド内にだけ伝わる。子スレッドへの引き継ぎは扱っていない（`docs/design-notes.md` 5 章）。
- 実際の SFTP サーバ、Spring Boot 統合、YAML の設定ファイル、Java 21 は対象外（要件定義の「対象外」）。
- シンボリックリンクや FIFO を使うテストは、macOS / Linux での実行を前提とする。
