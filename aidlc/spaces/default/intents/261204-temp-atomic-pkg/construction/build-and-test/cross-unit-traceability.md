# 要件の追跡（全体の最終確認）

`aidlc engine sensor-traceability --stage build-and-test` の出力から作成した。この作業は Unit に分かれていないため、すべての要件を Code Generation が作っている（作業全体で 1 つ）。

**判定：合格**。要件定義の FR / NFR 24 件すべてに、実装またはテストのファイルが対応している。未対応（uncovered）は 0 件、別の Unit への引き渡し（handed_off）も 0 件。

| ID | 対応 | 担当ステージ | 対象ファイル |
|---|---|---|---|
| FR1.1 | あり | code-generation | src/main/java/cherry/filespace/DefaultFileSpaceManager.java |
| FR1.2 | あり | code-generation | src/test/java/cherry/filespace/TempSpacePermissionTest.java |
| FR1.3 | あり | code-generation | src/test/java/cherry/filespace/TempSpacePermissionTest.java |
| FR1.4 | あり | code-generation | src/test/java/cherry/filespace/TempSpacePermissionTest.java |
| FR1.5 | あり | code-generation | src/test/java/cherry/filespace/TempSpacePermissionTest.java |
| FR1.6 | あり | code-generation | src/test/java/cherry/filespace/TransferPolicyTest.java |
| FR1.7 | あり | code-generation | src/test/java/cherry/filespace/config/FileSpacesConfigTest.java |
| FR1.8 | あり | code-generation | src/test/java/cherry/filespace/TempSpacePermissionTest.java |
| FR2.1 | あり | code-generation | src/test/java/cherry/filespace/AtomicCopyTest.java |
| FR2.2 | あり | code-generation | src/test/java/cherry/filespace/AtomicCopyTest.java |
| FR2.3 | あり | code-generation | src/main/java/cherry/filespace/DefaultFileSpaceManager.java |
| FR2.4 | あり | code-generation | src/test/java/cherry/filespace/AtomicCopyTest.java |
| FR2.5 | あり | code-generation | src/test/java/cherry/filespace/AtomicCopyTest.java |
| FR2.6 | あり | code-generation | src/test/java/cherry/filespace/AtomicCopyTest.java |
| FR2.7 | あり | code-generation | src/test/java/cherry/filespace/SpacePathTest.java |
| FR2.8 | あり | code-generation | src/test/java/cherry/filespace/AtomicCopyTest.java |
| FR3.1 | あり | code-generation | src/main/java/cherry/filespace/FileSpaceManager.java |
| FR3.2 | あり | code-generation | build.gradle.kts |
| FR3.3 | あり | code-generation | README.md |
| FR4.1 | あり | code-generation | docs/design-notes.md |
| FR4.2 | あり | code-generation | README.md |
| NFR1 | あり | code-generation | src/test/java/cherry/filespace/AtomicCopyTest.java |
| NFR2 | あり | code-generation | build.gradle.kts |
| NFR3 | あり | code-generation | build.gradle.kts |

## 未対応の要件

なし。
