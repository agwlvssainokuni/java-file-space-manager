# Reverse Engineering Timestamp

## Run Record

- Date: 2026-12-07
- Commit: f85f2a5195b3b89bbc3d8a2bd4a59d7698bc1c1f
- 種類：全体の再スキャン（以前のストアの 9 つの成果物を置き換える）。深さ Minimal
- 実施：developer エージェントが単独で、スキャンと 9 つの成果物の作成の両方を行った（Collaborators は off）
- 深く読んだもの：`src/main/java/`（全ファイル）、`src/testFixtures/java/`、テストの共通部分（`SpaceTestSupport`・`TestConfigs`・`SharedSpaceTestConfigs`・`PropagationWorkload`）と `ExecutionContextTest`・`BatchPropagationTest`、`build.gradle.kts`、`settings.gradle.kts`、`gradle/wrapper/gradle-wrapper.properties`、`.gitattributes`、`.gitignore`（プロジェクト自身の部分）、`.github/`（全ファイル）、`examples/spring-boot-sample/` のビルドの設定・`src/main/` の全ファイル・`application.yml`、`README.md`・`docs/specification.md`・`docs/design-notes.md` の意図に関わる章
- 確認だけのもの：ほかのテストクラス（テストメソッドの一覧と件数）、`src/test/java/cherry/filespace/archunit/`、`src/test/resources/nullaway-probe/`、`examples/spring-boot-sample/src/test/`、`examples/spring-boot-sample/README.md`、`docs/guide/`、`docs/pcl/`、`docs/pcl-prompt.md`、`gradlew`・`gradlew.bat`・Wrapper の jar（ルートと事例）、`LICENSE`
- 開いていないもの：`build/`・`.gradle/`（ルートと事例の両方）、`.idea/`、`.git/`、AI-DLC 自身のインストール（`.claude/`、`aidlc/`、`aidlc.settings.local.json`、`.gitignore` の AI-DLC ブロック）
- ビルド・テスト・プログラムは実行していない

## Scope of Analysis

```yaml
scope_version: 1
kind: full
intent: run-space
fingerprint: aeb1345ba6a3df2f9846374d2e50bf72c7eadf90
analyzed:
  paths:
    - ./
  components:
    - FileSpaces
    - FileSpaceManager
    - DefaultFileSpaceManager
    - PathGuard
    - SpacePathSupport
    - SpacePath
    - Space
    - FunctionSpace
    - TempSpace
    - SharedSpace
    - SpaceEntry
    - ExecutionContext
    - TransferPolicy
    - AtomicMover
    - LinkCreator
    - SpaceException
    - InvalidSpacePathException
    - SpaceAccessDeniedException
    - SpaceIoException
    - package-info（cherry.filespace）
    - FileSpacesConfig
    - BaseDirectory
    - SpaceDefinition
    - SharedSpaceDefinition
    - TransferRule
    - TransferAction
    - package-info（cherry.filespace.config）
    - FileSpaceArchRules
    - SpaceTestSupport
    - TestConfigs
    - SharedSpaceTestConfigs
    - PropagationWorkload
    - OverheadBenchmark
    - NullAwayProbeTest
    - FileSpaceArchRulesTest
    - ArchUnit samples
    - NullAway probe sources
    - Test classes
    - SampleApplication
    - SampleProperties
    - FileSpacesConfiguration
    - BaseDirectoryInitializer
    - FunctionIdFilter
    - FileController
    - ApiExceptionHandler
    - Sample test classes
    - GitHub Actions workflows
shallow:
  paths:
    - src/test/java/cherry/filespace/archunit/
    - src/test/resources/nullaway-probe/
    - examples/spring-boot-sample/src/test/
    - examples/spring-boot-sample/README.md
    - docs/guide/
    - docs/pcl/
    - docs/pcl-prompt.md
    - gradlew
    - gradlew.bat
    - gradle/wrapper/gradle-wrapper.jar
    - LICENSE
```
