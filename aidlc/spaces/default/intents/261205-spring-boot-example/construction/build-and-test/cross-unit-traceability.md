# 要件の網羅の確認

`aidlc engine sensor-traceability --stage build-and-test` の結果から作成した。この作業はユニットに分けていない。そのため、すべて Code Generation の段階で作られている。

**判定：合格**

- 26 件すべてが網羅されている。網羅されていない ID は 0 件である。
- 引き渡したまま作られていない ID もない。

| ID | 網羅 | 作った段階 | 主なファイル |
|---|---|---|---|
| FR1.1 | 済 | code-generation | `examples/spring-boot-sample/settings.gradle.kts` |
| FR1.2、FR1.3 | 済 | code-generation | `examples/spring-boot-sample/build.gradle.kts` |
| FR2.1 | 済 | code-generation | `examples/spring-boot-sample/src/main/resources/application.yml` |
| FR2.2、FR2.5 | 済 | code-generation | `.../example/FileSpacesConfiguration.java` |
| FR2.3 | 済 | code-generation | `.../example/BaseDirectoryInitializer.java` |
| FR2.4 | 済 | code-generation | `.../example/FileApiIntegrationTest.java` |
| FR3.1〜FR3.4 | 済 | code-generation | `.../example/FunctionIdFilter.java` |
| FR4.1〜FR4.4 | 済 | code-generation | `.../example/FileController.java` |
| FR5.1、FR5.2 | 済 | code-generation | `.../example/ApiExceptionHandler.java` |
| FR6.1 | 済 | code-generation | `.../example/FileApiIntegrationTest.java` |
| FR6.2 | 済 | code-generation | `.../example/FileAccessArchTest.java` |
| FR7.1 | 済 | code-generation | `examples/spring-boot-sample/README.md` |
| FR7.2 | 済 | code-generation | `README.md` |
| NFR1、NFR3 | 済 | code-generation | `examples/spring-boot-sample/build.gradle.kts` |
| NFR2 | 済 | code-generation | `README.md` |
| NFR4 | 済 | code-generation | `.../example/ApiExceptionHandler.java` |

`.../example/` は、`examples/spring-boot-sample/src/{main,test}/java/cherry/filespace/example/` を表す。

網羅されていない要素：なし。
