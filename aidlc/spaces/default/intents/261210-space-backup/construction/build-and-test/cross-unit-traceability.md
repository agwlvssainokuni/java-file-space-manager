# 要件の対応の最終確認：領域の退避

## 判定

**合格（pass）**。ただし、追跡の検査（`aidlc engine sensor-traceability --stage build-and-test`）は、NFR1 と NFR5 を未対応と出す（`pass: false`、`uncovered: ["NFR1", "NFR5"]`）。この 2 つは、コード生成の追跡表で Build and Test に回したもの（`Deferred`）で、この段階で確かめた。

- NFR1（既存のテストを変えずに通す）：ローカルと CI の 3 つの OS で、変更前の 387 件・49 件を含む全体が通った（test-results.md）。
- NFR5（3 つの OS）：GitHub Actions run 48663593385 で、ubuntu・macOS・Windows とも成功した（test-results.md）。

ほかに未対応はない。他へ引き渡したまま誰も作っていないもの（handed_off）もない。この作業は Units を分けていない（refactor の計画）ので、すべての要件の持ち主はコード生成の 1 回の作業である。

## 要件ごとの対応

| ID | 対応 | 作ったファイル（代表） |
|---|---|---|
| FR1.1 | あり | `src/main/java/cherry/filespace/FileSpaceManager.java` |
| FR1.2〜FR1.4 | あり | `src/main/java/cherry/filespace/DefaultFileSpaceManager.java` |
| FR2.1〜FR2.4、FR2.6 | あり | `src/main/java/cherry/filespace/DefaultFileSpaceManager.java` |
| FR2.5 | あり | `src/test/java/cherry/filespace/BackupStructureTest.java` |
| FR3.1・FR3.2 | あり | `src/main/java/cherry/filespace/DefaultFileSpaceManager.java` |
| FR4.1 | あり | `src/main/java/cherry/filespace/DefaultFileSpaceManager.java` |
| FR4.2〜FR4.5 | あり | `src/test/java/cherry/filespace/BackupAccessTest.java` |
| FR5.1・FR5.2 | あり | `src/main/java/cherry/filespace/FileSpaces.java` |
| FR6.1・FR6.2 | あり | `src/test/java/cherry/filespace/BackupFailureTest.java` |
| FR6.3 | あり | `src/main/java/cherry/filespace/DefaultFileSpaceManager.java` |
| FR6.4 | あり | `src/test/java/cherry/filespace/BackupStructureTest.java` |
| FR7.1 | あり | `src/test/java/cherry/filespace/BackupStructureTest.java` |
| FR7.2 | あり | `src/main/java/cherry/filespace/DefaultFileSpaceManager.java` |
| FR8.1・FR8.2 | あり | `examples/spring-boot-sample/src/main/java/cherry/filespace/example/FileController.java` |
| FR8.3 | あり | `examples/spring-boot-sample/src/test/java/cherry/filespace/example/BackupApiIntegrationTest.java` |
| FR9.1 | あり | `docs/guide/recipes/backup.md` |
| FR9.2 | あり | `docs/guide/operations.md` |
| FR9.3 | あり | `docs/pcl/README.md` |
| NFR1 | この段階で確認 | ローカルと CI の全体のテスト（test-results.md） |
| NFR2 | あり | `src/test/java/cherry/filespace/BackupStructureTest.java` |
| NFR3 | あり | `src/test/java/cherry/filespace/BackupFailureTest.java` |
| NFR4 | あり | `build.gradle.kts` |
| NFR5 | この段階で確認 | GitHub Actions run 48663593385（3 つの OS） |
| NFR6 | あり | `src/test/java/cherry/filespace/BackupAccessTest.java` |
| BR1.1〜BR8.6 | あり | 実装は `DefaultFileSpaceManager.java`・`FileSpaces.java`・`FileController.java`・`application.yml`、テストは `Backup*Test.java`・`BackupApiIntegrationTest.java`（コード生成の traceability.json） |

## 未対応

なし（NFR1・NFR5 は、上の判定のとおりこの段階で確かめた）。
