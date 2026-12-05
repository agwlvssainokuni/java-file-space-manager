# 要件の網羅の確認

`aidlc engine sensor-traceability --stage build-and-test` の結果から作成した。この作業はユニットに分けていないので、作ったのはすべて Code Generation の段階である。

**判定：合格**。網羅されていない ID は 0 件で、ほかの段階に引き渡したまま作られていない ID もない。

| ID | 網羅 | 作った段階 | 主なファイル |
|---|---|---|---|
| FR1.1 | 済 | code-generation | `build.gradle.kts` |
| FR1.2 | 済 | code-generation | `build.gradle.kts` |
| FR1.3 | 済 | code-generation | `build.gradle.kts` |
| FR1.4 | 済 | code-generation | `build.gradle.kts` |
| FR1.5 | 済 | code-generation | `src/main/java/cherry/filespace/package-info.java` |
| FR2.1 | 済 | code-generation | `build.gradle.kts` |
| FR2.2 | 済 | code-generation | `build.gradle.kts` |
| FR2.3 | 済 | code-generation | `settings.gradle.kts` |
| FR3.1 | 済 | code-generation | `build.gradle.kts` |
| FR3.2 | 済 | code-generation | `build.gradle.kts` |
| FR3.3 | 済 | code-generation | `build.gradle.kts` |
| FR3.4 | 済 | code-generation | `build.gradle.kts` |
| FR3.5 | 済 | code-generation | `build.gradle.kts` |
| FR4.1 | 済 | code-generation | `README.md` |
| FR4.2 | 済 | code-generation | `docs/design-notes.md` |
| NFR1 | 済 | code-generation | `build.gradle.kts` |
| NFR2 | 済 | code-generation | `build.gradle.kts` |
| NFR3 | 済 | code-generation | `build.gradle.kts` |
| NFR4 | 済 | code-generation | `docs/design-notes.md` |

網羅されていない要素：なし。
