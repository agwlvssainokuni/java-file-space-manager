# テスト結果：領域の退避

## ビルド

| 対象 | コマンド | 終了コード | 結果 |
|---|---|---:|---|
| ライブラリ（macOS、ローカル） | `./gradlew clean build` | 0 | 成功。`-Xlint:all -Werror`、Error Prone、NullAway、Spotless のライセンスヘッダの確認、Javadoc、JaCoCo、jar の作成を含む |
| 事例（macOS、ローカル） | `examples/spring-boot-sample/gradlew -p examples/spring-boot-sample clean build` | 0 | 成功 |
| CI（GitHub Actions、run 48663593385、コミット 5db9e3e） | `.github/workflows/ci.yml` → `build.yml`（ライブラリと事例の `./gradlew build`） | ― | ubuntu-latest・macos-latest・windows-latest の 3 つとも成功 |

## テスト

### ローカル（macOS）

| 対象 | 件数 | 成功 | 失敗 | スキップ |
|---|---:|---:|---:|---:|
| ライブラリ（全体） | 421 | 421 | 0 | 0 |
| 事例（全体） | 55 | 55 | 0 | 0 |

変更前はライブラリ 387 件、事例 49 件で、いずれも変えずに通っている（既存のテストは変えていない）。

この作業のテストだけを指定した実行（`unit-test-instructions.md` のコマンド。重複はなく、各 1 回）：

| コマンド | 終了コード |
|---|---:|
| `./gradlew test --tests 'cherry.filespace.BackupStructureTest' --tests 'cherry.filespace.BackupAccessTest' --tests 'cherry.filespace.BackupFailureTest'` | 0 |
| `examples/spring-boot-sample/gradlew -p examples/spring-boot-sample test --tests 'cherry.filespace.example.BackupApiIntegrationTest'` | 0 |

### CI（run 48663593385、各 OS のテストの報告から）

| OS | ライブラリ（件数 / 失敗 / スキップ） | 事例（件数 / 失敗 / スキップ） |
|---|---|---|
| ubuntu-latest | 421 / 0 / 0 | 55 / 0 / 0 |
| macos-latest | 421 / 0 / 0 | 55 / 0 / 0 |
| windows-latest | 421 / 0 / 19 | 55 / 0 / 0 |

Windows のスキップ 19 件の内訳：

- 既存の 14 件：POSIX のファイルシステムでだけ意味を持つテスト（FIFO、POSIX の権限で失敗を模擬するもの）と、Windows のアトミックな移動の既知の限界に当たるテスト。
- この作業で足した 5 件：`BackupStructureTest` の 2 件、`BackupFailureTest` の 3 件。シンボリックリンク・FIFO・`\` を含む名前・POSIX の権限を作れない環境で、`assumeTrue` で飛ばしたもの（unit-test-instructions.md の「環境によって飛ばすテスト」のとおり）。

## 失敗の詳細

なし。

## カバレッジ

- 報告：`build/reports/jacoco/test/html/index.html`（`./gradlew test jacocoTestReport` で作成。ローカルの macOS）。
- 本体（`src/main`）：命令 94.9%（4,739 中 239 未実行）、分岐 93.6%（564 中 36 未実行）、行 94.7%（930 中 49 未実行）。
- 下限はプロジェクトに定めていない。閾値は変えていない。

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| TC-SCOPE-FLOOR | code-generation-plan.md > Testing Contract（refactor の範囲の下限） | 既存のテストがすべて通る | ライブラリ 421 件・事例 55 件、失敗 0（変更前の 387 件・49 件を含む） | 上の「テスト」の表、CI run 48663593385 | build-and-test | Met |
| TC-STRATEGY | code-generation-plan.md > Testing Contract（Minimal） | 要件ごとに少なくとも 1 つの確かめ、部品ごとに正常系 1 つ以上 | 機能要件 31 項目と業務規則すべてに、実装またはテストが対応。新しいテスト 40 件（ライブラリ 34・事例 6） | cross-unit-traceability.md | build-and-test | Met |
| NFR1 | requirements.md > NFR1 | 既存のテストが変えずにすべて通る。既存の操作の振る舞いを変えない | 変更前の 387 件・49 件を含め、すべて通る。既存のテストファイルは変えていない | ローカルと CI の実行、`git diff 47ab3eb 5db9e3e --stat -- src/test examples/spring-boot-sample/src/test`（足したファイルだけ） | build-and-test | Met |
| NFR2 | requirements.md > NFR2 | 構造と除外の確かめ（作れない環境では飛ばす） | `BackupStructureTest` が通る。Windows では作れないものを使う 2 件を飛ばし、ほかは通る | test-results（この文書）、CI run 48663593385 | build-and-test | Met |
| NFR3 | requirements.md > NFR3 | 権限と失敗の許可・拒否、時計の固定 | `BackupAccessTest`・`BackupFailureTest` が通る | 同上 | build-and-test | Met |
| NFR4 | requirements.md > NFR4 | 依存は JDK と JSpecify だけ。静的検査を通る | 依存の追加なし。`clean build` が終了コード 0 | `build.gradle.kts`、ビルドの実行 | build-and-test | Met |
| NFR5 | requirements.md > NFR5 | 3 つの OS でビルドとテストが通る | ubuntu・macOS・Windows とも成功 | GitHub Actions run 48663593385（コミット 5db9e3e） | build-and-test | Met |
| NFR6 | requirements.md > NFR6 | 例外の文に実パスや設定の中身を書かない | テストで確かめている（拒否の文） | `src/test/java/cherry/filespace/BackupAccessTest.java` | build-and-test | Met |
