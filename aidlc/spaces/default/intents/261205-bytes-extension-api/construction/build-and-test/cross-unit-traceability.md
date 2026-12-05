# 要件の網羅の確認

`aidlc engine sensor-traceability --stage build-and-test` の結果から作成した。この作業はユニットに分けていないので、すべて Code Generation の段階で作っている。

**判定：合格**

- 網羅されていない ID：0 件（24 件すべて網羅）
- 引き渡したまま作られていない ID：なし

| ID | 網羅 | 作った段階 | 主なファイル |
|---|---|---|---|
| FR1.1〜FR1.3 | 済 | code-generation | `src/main/java/cherry/filespace/SpacePath.java` |
| FR2.1 | 済 | code-generation | `src/main/java/cherry/filespace/SpacePath.java` |
| FR2.2 | 済 | code-generation | `src/test/java/cherry/filespace/SpacePathTest.java` |
| FR3.1 | 済 | code-generation | `src/main/java/cherry/filespace/FileSpaceManager.java` |
| FR3.2、FR3.3 | 済 | code-generation | `src/main/java/cherry/filespace/DefaultFileSpaceManager.java` |
| FR3.4 | 済 | code-generation | `src/test/java/cherry/filespace/BytesOperationsTest.java` |
| FR4.1 | 済 | code-generation | `src/main/java/cherry/filespace/FileSpaceManager.java` |
| FR4.2〜FR4.6 | 済 | code-generation | `src/main/java/cherry/filespace/DefaultFileSpaceManager.java` |
| FR4.7 | 済 | code-generation | `src/test/java/cherry/filespace/BytesOperationsTest.java` |
| FR5.1 | 済 | code-generation | `src/main/java/cherry/filespace/FileSpaceManager.java` |
| FR5.2 | 済 | code-generation | `README.md` |
| FR5.3 | 済 | code-generation | `docs/design-notes.md` |
| NFR1 | 済 | code-generation | `src/test/java/cherry/filespace/BytesOperationsTest.java` |
| NFR2 | 済 | code-generation | `src/main/java/cherry/filespace/FileSpaceManager.java` |
| NFR3、NFR5 | 済 | code-generation | `build.gradle.kts` |
| NFR4 | 済 | code-generation | `src/main/java/cherry/filespace/DefaultFileSpaceManager.java` |

網羅されていない要素はない。
