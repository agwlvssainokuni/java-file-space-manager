# 要件の対応の最終確認：実行識別名と実行領域

## 判定

**合格（pass）**。`aidlc engine sensor-traceability --stage build-and-test` の結果は `pass: true`、未対応（uncovered）は 0 件、他へ引き渡したまま誰も作っていないもの（handed_off）も 0 件。

この作業は Units を分けていない（refactor の計画）ので、すべての要件の持ち主はコード生成の 1 回の作業である。

## 要件ごとの対応

| ID | 対応 | 作ったファイル（代表） |
|---|---|---|
| FR1.1 | あり | `src/main/java/cherry/filespace/ExecutionContext.java` |
| FR1.2 | あり | `src/test/java/cherry/filespace/RunSpaceIsolationTest.java` |
| FR2.1 | あり | `src/main/java/cherry/filespace/config/RunSpaceDefinition.java` |
| FR2.2 | あり | `src/main/java/cherry/filespace/FileSpaces.java` |
| FR2.3 | あり | `src/main/java/cherry/filespace/config/RunSpaceDefinition.java` |
| FR2.4 | あり | `src/main/java/cherry/filespace/config/FileSpacesConfig.java` |
| FR2.5 | あり | `src/main/java/cherry/filespace/config/FileSpacesConfig.java` |
| FR3.1 | あり | `src/main/java/cherry/filespace/FileSpaces.java` |
| FR3.2 | あり | `src/test/java/cherry/filespace/RunSpaceInitTest.java` |
| FR4.1 | あり | `src/main/java/cherry/filespace/RunSpace.java` |
| FR4.2 | あり | `src/main/java/cherry/filespace/RunSpace.java` |
| FR4.3 | あり | `src/main/java/cherry/filespace/DefaultFileSpaceManager.java` |
| FR4.4 | あり | `src/main/java/cherry/filespace/DefaultFileSpaceManager.java` |
| FR4.5 | あり | `src/test/java/cherry/filespace/RunSpaceAccessTest.java` |
| FR4.6 | あり | `src/test/java/cherry/filespace/RunSpaceAccessTest.java` |
| FR5.1 | あり | `src/main/java/cherry/filespace/DefaultFileSpaceManager.java` |
| FR5.2 | あり | `src/test/java/cherry/filespace/RunSpaceAccessTest.java` |
| FR5.3 | あり | `src/test/java/cherry/filespace/RunSpaceAccessTest.java` |
| FR5.4 | あり | `src/test/java/cherry/filespace/RunSpaceAccessTest.java` |
| FR5.5 | あり | `src/test/java/cherry/filespace/RunSpaceAccessTest.java` |
| FR5.6 | あり | `src/test/java/cherry/filespace/RunSpaceAccessTest.java` |
| FR6.1 | あり | `src/test/java/cherry/filespace/RunSpaceTransferTest.java` |
| FR6.2 | あり | `src/test/java/cherry/filespace/RunSpaceTransferTest.java` |
| FR6.3 | あり | `src/test/java/cherry/filespace/RunSpaceAccessTest.java` |
| FR6.4 | あり | `src/main/java/cherry/filespace/DefaultFileSpaceManager.java` |
| FR6.5 | あり | `src/test/java/cherry/filespace/RunSpaceTransferTest.java` |
| FR7.1 | あり | `src/test/java/cherry/filespace/RunSpaceAccessTest.java` |
| FR7.2 | あり | `src/test/java/cherry/filespace/RunSpaceAccessTest.java` |
| FR8.1 | あり | `examples/spring-boot-sample/src/main/java/cherry/filespace/example/SampleProperties.java` |
| FR8.2 | あり | `examples/spring-boot-sample/src/main/java/cherry/filespace/example/FileController.java` |
| FR8.3 | あり | `examples/spring-boot-sample/src/test/java/cherry/filespace/example/RunSpaceApiIntegrationTest.java` |
| FR9.1 | あり | `docs/guide/recipes/run-space.md` |
| FR9.2 | あり | `docs/pcl/README.md` |
| FR9.3 | あり | `docs/specification.md` |
| NFR1 | あり | `build.gradle.kts` |
| NFR2 | あり | `src/test/java/cherry/filespace/RunSpaceIsolationTest.java` |
| NFR3 | あり | `src/test/java/cherry/filespace/RunSpaceTransferTest.java` |
| NFR4 | あり | `build.gradle.kts` |
| NFR5 | あり | `.github/workflows/build.yml`（3 つの OS の CI。run 47845946135 で成功） |
| NFR6 | あり | `src/test/java/cherry/filespace/RunSpaceAccessTest.java` |

## 未対応

なし。
