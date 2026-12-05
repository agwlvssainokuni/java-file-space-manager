# 要件の網羅の確認

`aidlc engine sensor-traceability --stage build-and-test` の結果から作成した。この作業はユニットに分けていないので、すべて Code Generation の段階で作られている。

**判定：合格**

- 36 件（FR 31 件、NFR 5 件）すべてが網羅されている。
- 網羅されていない ID は 0 件である。

| ID | 網羅 | 作った段階 | 主なファイル |
|---|---|---|---|
| FR1.1 | 済 | code-generation | `src/main/java/cherry/filespace/config/SharedSpaceDefinition.java` |
| FR1.2、FR1.4〜FR1.6 | 済 | code-generation | `src/main/java/cherry/filespace/config/FileSpacesConfig.java` |
| FR1.3、FR1.7 | 済 | code-generation | `src/main/java/cherry/filespace/FileSpaces.java` |
| FR2.1 | 済 | code-generation | `src/main/java/cherry/filespace/SharedSpace.java` |
| FR2.2〜FR2.4 | 済 | code-generation | `src/main/java/cherry/filespace/DefaultFileSpaceManager.java` |
| FR3.1〜FR3.5 | 済 | code-generation | `src/main/java/cherry/filespace/DefaultFileSpaceManager.java` |
| FR4.1、FR4.2、FR4.4〜FR4.6 | 済 | code-generation | `src/main/java/cherry/filespace/DefaultFileSpaceManager.java` |
| FR4.3、FR5.1、FR5.2、FR7.2 | 済 | code-generation | `docs/design-notes.md` |
| FR6.1 | 済 | code-generation | `examples/spring-boot-sample/.../FileSpacesConfiguration.java` |
| FR6.2、FR6.3 | 済 | code-generation | `examples/spring-boot-sample/.../FileController.java` |
| FR6.4 | 済 | code-generation | `examples/spring-boot-sample/.../SharedSpaceApiIntegrationTest.java` |
| FR6.5 | 済 | code-generation | `examples/spring-boot-sample/README.md` |
| FR7.1 | 済 | code-generation | `README.md` |
| NFR1 | 済 | code-generation | `build.gradle.kts`（既存の検査。抑止なしで合格） |
| NFR2 | 済 | code-generation | `src/main/java/cherry/filespace/config/FileSpacesConfig.java`（3 引数のコンストラクタ） |
| NFR3 | 済 | code-generation | `src/main/java/cherry/filespace/FileSpaceManager.java` |
| NFR4 | 済 | code-generation | `src/main/java/cherry/filespace/DefaultFileSpaceManager.java` |
| NFR5 | 済 | code-generation | `src/test/java/cherry/filespace/SharedSpaceTransferTest.java` ほか |

`examples/spring-boot-sample/.../` は、`examples/spring-boot-sample/src/{main,test}/java/cherry/filespace/example/` を表す。

網羅されていない要素：なし。
