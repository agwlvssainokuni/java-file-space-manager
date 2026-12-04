# 要件の追跡（全体の最終確認）

`aidlc engine sensor-traceability --stage build-and-test` の出力から作成した。この作業は Unit に分かれていないため、すべての要件を Code Generation（作業全体で 1 つ）が作っている。

**判定：合格**。要件定義の FR / NFR 51 件すべてに、実装またはテストのファイルが対応している。未対応（uncovered）は 0 件、別の Unit への引き渡し（handed_off）も 0 件。

| ID | 対応 | 担当ステージ | 対象ファイル |
|---|---|---|---|
| FR1.1 | あり | code-generation | src/main/java/com/example/filespace/SpacePathSupport.java |
| FR1.2 | あり | code-generation | src/test/java/com/example/filespace/ForgedSpacePathTest.java |
| FR1.3 | あり | code-generation | src/test/java/com/example/filespace/SpacePathTest.java |
| FR1.4 | あり | code-generation | src/test/java/com/example/filespace/SpacePathTest.java |
| FR1.5 | あり | code-generation | src/test/java/com/example/filespace/SpacePathTest.java |
| FR2.1 | あり | code-generation | src/main/java/com/example/filespace/ExecutionContext.java |
| FR2.2 | あり | code-generation | src/test/java/com/example/filespace/ExecutionContextTest.java |
| FR2.3 | あり | code-generation | src/test/java/com/example/filespace/ExecutionContextTest.java |
| FR2.4 | あり | code-generation | src/test/java/com/example/filespace/TempSpaceLifecycleTest.java |
| FR2.5 | あり | code-generation | src/test/java/com/example/filespace/TempSpaceLifecycleTest.java |
| FR2.6 | あり | code-generation | src/test/java/com/example/filespace/ExecutionContextTest.java |
| FR3.1 | あり | code-generation | src/test/java/com/example/filespace/AccessControlTest.java |
| FR3.2 | あり | code-generation | src/test/java/com/example/filespace/AccessControlTest.java |
| FR3.3 | あり | code-generation | src/test/java/com/example/filespace/AccessControlTest.java |
| FR3.4 | あり | code-generation | src/main/java/com/example/filespace/TransferPolicy.java |
| FR3.5 | あり | code-generation | src/test/java/com/example/filespace/TransferPolicyTest.java |
| FR4.1 | あり | code-generation | src/test/java/com/example/filespace/FileOperationsTest.java |
| FR4.2 | あり | code-generation | src/test/java/com/example/filespace/SpecialFileTest.java |
| FR4.3 | あり | code-generation | src/test/java/com/example/filespace/FileOperationsTest.java |
| FR4.4 | あり | code-generation | src/test/java/com/example/filespace/FileOperationsTest.java |
| FR4.5 | あり | code-generation | src/test/java/com/example/filespace/FileOperationsTest.java |
| FR5.1 | あり | code-generation | src/test/java/com/example/filespace/CopyMoveTest.java |
| FR5.2 | あり | code-generation | src/test/java/com/example/filespace/CopyMoveTest.java |
| FR5.3 | あり | code-generation | src/test/java/com/example/filespace/CopyMoveTest.java |
| FR5.4 | あり | code-generation | src/main/java/com/example/filespace/AtomicMover.java |
| FR5.5 | あり | code-generation | src/test/java/com/example/filespace/CopyMoveTest.java |
| FR5.6 | あり | code-generation | src/test/java/com/example/filespace/CopyMoveTest.java |
| FR5.7 | あり | code-generation | src/test/java/com/example/filespace/CopyMoveTest.java |
| FR6.1 | あり | code-generation | src/main/java/com/example/filespace/config/FileSpacesConfig.java |
| FR6.2 | あり | code-generation | src/test/java/com/example/filespace/config/FileSpacesConfigTest.java |
| FR6.3 | あり | code-generation | src/test/java/com/example/filespace/config/FileSpacesConfigTest.java |
| FR6.4 | あり | code-generation | src/test/java/com/example/filespace/config/FileSpacesConfigTest.java |
| FR6.5 | あり | code-generation | src/test/java/com/example/filespace/TransferPolicyTest.java |
| FR6.6 | あり | code-generation | src/test/java/com/example/filespace/FileSpacesInitTest.java |
| FR7.1 | あり | code-generation | src/main/java/com/example/filespace/SpaceException.java |
| FR7.2 | あり | code-generation | src/main/java/com/example/filespace/InvalidSpacePathException.java |
| FR7.3 | あり | code-generation | src/main/java/com/example/filespace/SpaceAccessDeniedException.java |
| FR7.4 | あり | code-generation | src/main/java/com/example/filespace/SpaceIoException.java |
| FR7.5 | あり | code-generation | src/test/java/com/example/filespace/FileSpacesInitTest.java |
| FR8.1 | あり | code-generation | src/main/java/com/example/filespace/PathGuard.java |
| FR8.2 | あり | code-generation | src/main/java/com/example/filespace/PathGuard.java |
| FR8.3 | あり | code-generation | src/test/java/com/example/filespace/TraversalAttackTest.java |
| FR9.1 | あり | code-generation | src/test/java/com/example/filespace/WebPropagationTest.java |
| FR9.2 | あり | code-generation | src/test/java/com/example/filespace/BatchPropagationTest.java |
| FR9.3 | あり | code-generation | src/test/java/com/example/filespace/PropagationWorkload.java |
| FR10.1 | あり | code-generation | README.md |
| FR10.2 | あり | code-generation | docs/design-notes.md |
| NFR1 | あり | code-generation | src/test/java/com/example/filespace/TraversalAttackTest.java |
| NFR2 | あり | code-generation | src/test/java/com/example/filespace/OverheadBenchmark.java |
| NFR3 | あり | code-generation | build.gradle.kts |
| NFR4 | あり | code-generation | build.gradle.kts |

## 未対応の要件

なし。
