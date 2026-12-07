# テスト結果：実行識別名と実行領域

## ビルド

| 対象 | コマンド | 終了コード | 結果 |
|---|---|---:|---|
| ライブラリ（macOS、ローカル） | `./gradlew clean build` | 0 | 成功。`-Xlint:all -Werror`、Error Prone、NullAway、Spotless のライセンスヘッダの確認、JaCoCo、jar の作成を含む |
| 事例（macOS、ローカル） | `examples/spring-boot-sample/gradlew -p examples/spring-boot-sample clean build` | 0 | 成功 |
| CI（GitHub Actions、run 47845946135、コミット 8b37081） | `.github/workflows/ci.yml` → `build.yml`（ライブラリと事例の `./gradlew build`） | ― | ubuntu-latest・macos-latest・windows-latest の 3 つとも成功 |

## テスト

### ローカル（macOS）

| 対象 | 件数 | 成功 | 失敗 | スキップ |
|---|---:|---:|---:|---:|
| ライブラリ（全体） | 387 | 387 | 0 | 0 |
| 事例（全体） | 49 | 49 | 0 | 0 |

この作業のテストだけを指定した実行（`unit-test-instructions.md` のコマンド。重複はなく、各 1 回）：

| コマンド | 終了コード |
|---|---:|
| `./gradlew test --tests 'cherry.filespace.config.RunSpaceConfigTest' --tests 'cherry.filespace.RunSpaceInitTest' --tests 'cherry.filespace.RunSpaceAccessTest' --tests 'cherry.filespace.RunSpaceTransferTest' --tests 'cherry.filespace.RunSpaceIsolationTest'` | 0 |
| `examples/spring-boot-sample/gradlew -p examples/spring-boot-sample test --tests 'cherry.filespace.example.RunSpaceApiIntegrationTest' --tests 'cherry.filespace.example.StartupValidationTest'` | 0 |

### CI（run 47845946135、各 OS のテストの報告から）

| OS | ライブラリ（件数 / 失敗 / スキップ） | 事例（件数 / 失敗 / スキップ） |
|---|---|---|
| ubuntu-latest | 387 / 0 / 0 | 49 / 0 / 0 |
| macos-latest | 387 / 0 / 0 | 49 / 0 / 0 |
| windows-latest | 387 / 0 / 14 | 49 / 0 / 0 |

Windows の 14 件のスキップは、POSIX のファイルシステムでだけ意味を持つテスト（FIFO、POSIX の権限で失敗を模擬するもの）と、Windows のアトミックな移動の既知の限界に当たるテストで、`assumeTrue` または `@DisabledOnOs` による意図したスキップである。この作業で足したテストはどれもスキップされていない（`RunSpaceInitTest` のリンクを使うテストも Windows の CI で走っている）。

## 失敗の詳細

なし。

## カバレッジ

- 報告：`build/reports/jacoco/test/html/index.html`（`./gradlew clean build` で作成）。
- 本体（`src/main`）の行カバレッジ 95.4%、分岐カバレッジ 94.8%（コード生成の要約の値。同じコミットの報告）。
- 下限はプロジェクトに定めていない。閾値は変えていない。

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| TC-SCOPE-FLOOR | code-generation-plan.md > Testing Contract（refactor の範囲の下限） | 既存のテストがすべて通る | ライブラリ 387 件・事例 49 件、失敗 0 | 上の「テスト」の表、CI run 47845946135 | build-and-test | Met |
| TC-STRATEGY | code-generation-plan.md > Testing Contract（Minimal） | 要件ごとに少なくとも 1 つの確かめ、コンポーネントごとに正常系 1 つ以上 | 要件 40 項目すべてに実装またはテストが対応 | cross-unit-traceability.md（`sensor-traceability --stage build-and-test` が pass、未対応 0） | build-and-test | Met |
| NFR1 | requirements.md > NFR1 | 既存のテストを変えずにすべて通す | 変更前の 318 件を含む 387 件が通る。既存のテストは変えていない（事例の `StartupValidationTest` には 1 件を足しただけ） | ローカルと CI の実行、code-summary.md | build-and-test | Met |
| NFR2 | requirements.md > NFR2 | 同じ機能ID の 2 つの実行の並行の分離を、プラットフォームスレッドと仮想スレッドで確かめる | `RunSpaceIsolationTest` が両方のスレッドで通る | `src/test/java/cherry/filespace/RunSpaceIsolationTest.java`、テストの実行 | build-and-test | Met |
| NFR3 | requirements.md > NFR3 | 権限と転送の判定を、許可と拒否の両方で確かめる。同じ機能ID の別の実行領域への転送の拒否（①''）を確かめる | `RunSpaceAccessTest`・`RunSpaceTransferTest` が通る | `src/test/java/cherry/filespace/RunSpaceAccessTest.java`、`RunSpaceTransferTest.java` | build-and-test | Met |
| NFR4 | requirements.md > NFR4 | 本体の依存は JDK と JSpecify だけ。`-Xlint:all -Werror`・Error Prone・NullAway・Spotless を通る | 依存の追加なし。`./gradlew clean build` が終了コード 0 | `build.gradle.kts`、ビルドの実行 | build-and-test | Met |
| NFR5 | requirements.md > NFR5 | ubuntu・macOS・Windows でビルドとテストが通る | 3 つの OS とも成功 | GitHub Actions run 47845946135（コミット 8b37081） | build-and-test | Met |
| NFR6 | requirements.md > NFR6 | 拒否は `SpaceAccessDeniedException` で、文に実パスや設定の中身を書かない | 拒否の文に実パスが出ないことをテストで確かめている | `src/test/java/cherry/filespace/RunSpaceAccessTest.java` | build-and-test | Met |
