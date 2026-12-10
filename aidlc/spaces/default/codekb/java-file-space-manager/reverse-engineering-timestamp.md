# Reverse Engineering Timestamp

## Run Record

- Date: 2026-12-10
- Commit: 44ab9116e87e774095d05c746b634f0e35d5c112
- 種類：全体の再スキャン（以前のストアの 9 つの成果物を置き換える）。深さ Minimal
- 実施：developer エージェントが単独で、スキャンと 9 つの成果物の作成の両方を行った（Collaborators は off）
- 深く読んだもの：`src/main/java/`（全ファイル）、`src/testFixtures/java/`、テストの共通部分（`SpaceTestSupport`・`TestConfigs`・`RunSpaceTestConfigs`）、`build.gradle.kts`、`settings.gradle.kts`、`gradle/wrapper/gradle-wrapper.properties`、`.gitattributes`、`.gitignore`（プロジェクト自身の部分）、`.github/`（全ファイル）、`examples/spring-boot-sample/` のビルドの設定・`src/main/` の全ファイル・`application.yml`、`docs/specification.md` の 7.8〜7.10・9.1・11 章、`docs/guide/operations.md`、`docs/guide/recipes/tree-and-mount.md`
- 確認だけのもの：ほかのテストクラス（クラス名・行数・テスト注釈の数）、`src/test/java/cherry/filespace/archunit/samples/`、`src/test/resources/nullaway-probe/`、`examples/spring-boot-sample/src/test/`、`examples/spring-boot-sample/README.md`、`README.md`、`docs/specification.md`・`docs/design-notes.md` のほかの章（見出し・版・9.8・10 章）、`docs/guide/` のほかのファイル、`docs/pcl/`、`docs/pcl-prompt.md`、`gradlew`・`gradlew.bat`・Wrapper の jar（ルートと事例）、`LICENSE`、`.idea/`（名前だけ）
- 開いていないもの：`build/`・`.gradle/`（ルートと事例の両方）、`.git/`、AI-DLC 自身のインストール（`.claude/`、`aidlc/`、`aidlc.settings.local.json`、`.gitignore` の AI-DLC の区画）
- ビルド・テスト・プログラムは実行していない
- スキャンの詳細：`aidlc/spaces/default/intents/261210-space-backup/inception/reverse-engineering/developer-scan.md`

## Scope of Analysis

```yaml
scope_version: 1
kind: full
intent: space-backup
fingerprint: 2c0b312a731aa6e303861980a533082f20e67d4e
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
    - RunSpace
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
    - RunSpaceDefinition
    - TransferRule
    - TransferAction
    - package-info（cherry.filespace.config）
    - FileSpaceArchRules
    - SpaceTestSupport
    - TestConfigs
    - SharedSpaceTestConfigs
    - RunSpaceTestConfigs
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
    - src/test/java/cherry/filespace/archunit/samples/
    - src/test/resources/nullaway-probe/
    - examples/spring-boot-sample/src/test/
    - examples/spring-boot-sample/README.md
    - README.md
    - docs/design-notes.md
    - docs/guide/
    - docs/pcl/
    - docs/pcl-prompt.md
    - gradlew
    - gradlew.bat
    - gradle/wrapper/gradle-wrapper.jar
    - LICENSE
    - .idea/
```
