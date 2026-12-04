# ビルドとテストのまとめ

入力は次の 3 つで、いずれも `aidlc/spaces/default/intents/261204-temp-atomic-pkg/construction/code-generation/` にある。
- コード作成計画（code-generation-plan）
- 単体テストの手順（unit-test-instructions）
- コード作成の要約（code-summary）

## 全体の状態

- **ビルド**：成功（警告なし）。手順は build-instructions.md。
- **テスト**：190 件すべて合格（失敗 0、エラー 0、スキップ 0）。詳細は test-results.md。
- **要件の追跡**：FR / NFR 24 件すべてに実装またはテストが対応している（cross-unit-traceability.md）。
- **前提**：Java 25 と、リポジトリ内の Gradle Wrapper。

## 作成したテスト手順の種類

- 単体テストは、Code Generation の単体テストの手順書（unit-test-instructions）のとおりに実行した。テスト戦略が Minimal なので、結合・性能・セキュリティのテスト手順書は追加で作っていない。
- 今回の変更の回帰テスト：
  - 一時領域の権限：`TempSpacePermissionTest`
  - アトミックなコピー：`AtomicCopyTest`
  - 予約名の拒否：`SpacePathTest`
  - `@temp` を含む設定の拒否：`FileSpacesConfigTest`

## カバレッジの期待値

- カバレッジの下限はない（`bugfix` プランで、Testing Contract にも下限がない）。
- この作業は Unit に分かれていないので、Unit ごとの目標もない。

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| TC-STRATEGY | code-generation-plan.md > Testing Contract（strategy: minimal） | 要件ごとに 1 件以上の検証可能なテスト | 24 件すべてに対応がある | cross-unit-traceability.md | build-and-test | Met |
| TC-REGRESSION | code-generation-plan.md > Testing Contract（scope: bugfix） | 変更点ごとに回帰テストがある | 変更点ごとに回帰テストを追加し、すべて合格 | test-results.md | build-and-test | Met |
| TC-SUITE-GREEN | code-generation-plan.md > Testing Contract（scope: bugfix） | 既存のテストが合格したまま | 190 件すべて合格 | test-results.md | build-and-test | Met |
| NFR1 | requirements.md > NFR1 | 受け入れ条件ごとにテストがあり、失敗 0 | 受け入れ条件はすべてテスト済みで、失敗 0 | test-results.md、cross-unit-traceability.md | build-and-test | Met |
| NFR2 | requirements.md > NFR2 | 警告なしでビルド成功。Java 25、Gradle Wrapper、バージョン 0.0.0 | すべて満たす | test-results.md、`build.gradle.kts` | build-and-test | Met |
| NFR3 | requirements.md > NFR3 | 本体は JDK 以外に依存しない | 依存はテスト用の JUnit だけ | `build.gradle.kts` | build-and-test | Met |
| FR3.3-GREP | requirements.md > FR3.3 の受け入れ条件 | `com.example` が許したパスの外に残っていない | 0 件 | `git grep -n 'com\.example' -- . ':!aidlc'` | build-and-test | Met |

CI については、この Testing Contract（`bugfix`）に「CI で実行する」義務がないため、行を設けていない。

## 準備の状態

- **ビルド**：可能
- **テスト**：可能。全件合格
- **デプロイ**：このライブラリにはデプロイ先がない。成果物は jar（`build/libs/java-file-space-manager-0.0.0.jar`）である。

## 既知の限界・残っている事項

詳細は `docs/design-notes.md` の 10 章にある。
- **互換性のない変更**：`@temp` を書いた許可ルールは、設定エラーになるようになった（FR1.7）。
- **ディレクトリの付け替え**と、ハードリンクを使えないときのファイルの付け替えには、直前の確認と付け替えの間に、極めて短い競合が残る。
- **一時名の残骸**：異常終了や一時名の削除失敗のとき、一時名のものが残る。残骸があるディレクトリとその祖先は、以後 copy / move できなくなる。掃除の仕組みは対象外。
- **copy の性能**：copy は素の `Files` の約 4.5 倍になった（設計メモ 6.2）。PoC 要件どおり、計測と記録のみで、合否の基準はない。
- コードレビューで、ハードリンクの作成が `FileAlreadyExistsException` 以外の `FileSystemException` で失敗したとき、競合の残る方法に切り替わる点が指摘された（要件 FR2.2 どおりの動作）。承認時にリスクとして受け入れ済み。
