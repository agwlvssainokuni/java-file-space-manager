# 要件の網羅の確認

`aidlc engine sensor-traceability --stage build-and-test` の結果から作成した。この作業はユニットに分けていないので、作ったのはすべて Code Generation の段階である。

**判定：合格**。網羅されていない ID は 0 件で、ほかの段階に引き渡したまま作られていない ID もない。

| ID | 網羅 | 作った段階 | 主なファイル |
|---|---|---|---|
| FR1.1 | 済 | code-generation | `build.gradle.kts` |
| FR1.2 | 済 | code-generation | `src/main/java/cherry/filespace/package-info.java` |
| FR1.3 | 済 | code-generation | `src/main/java/cherry/filespace/DefaultFileSpaceManager.java` |
| FR1.4 | 済 | code-generation | `src/main/java/cherry/filespace/DefaultFileSpaceManager.java` |
| FR2.1 | 済 | code-generation | `build.gradle.kts` |
| FR2.2 | 済 | code-generation | `build.gradle.kts` |
| FR2.3 | 済 | code-generation | `src/main/java/cherry/filespace/FileSpaces.java` |
| FR2.4 | 済 | code-generation | `src/test/java/cherry/filespace/NullAwayProbeTest.java` |
| FR3.1 | 済 | code-generation | `build.gradle.kts` |
| FR3.2 | 済 | code-generation | `docs/design-notes.md` |
| FR4.1 | 済 | code-generation | `src/testFixtures/java/cherry/filespace/archunit/FileSpaceArchRules.java` |
| FR4.2 | 済 | code-generation | `src/testFixtures/java/cherry/filespace/archunit/FileSpaceArchRules.java` |
| FR4.3 | 済 | code-generation | `src/testFixtures/java/cherry/filespace/archunit/FileSpaceArchRules.java` |
| FR4.4 | 済 | code-generation | `src/test/java/cherry/filespace/archunit/FileSpaceArchRulesTest.java` |
| FR4.5 | 済 | code-generation | `src/test/java/cherry/filespace/archunit/FileSpaceArchRulesTest.java` |
| FR5.1 | 済 | code-generation | `README.md` |
| FR5.2 | 済 | code-generation | `docs/design-notes.md` |
| NFR1 | 済 | code-generation | `build.gradle.kts` |
| NFR2 | 済 | code-generation | `build.gradle.kts` |
| NFR3 | 済 | code-generation | `build.gradle.kts` |

網羅されていない要素：なし。
