# Reverse Engineering Timestamp

## Run Record

- Date: 2026-12-05
- Commit: 0b444fef1073d59b9572501b8aee4e448e028ead
- 種類：全体の再スキャン（以前のストアは置き換える）。深さ Standard。権限と転送の部分は行単位で読んだ
- 実施：developer エージェントが単独で、スキャンと 9 つの成果物の作成の両方を行った（Collaborators は off）
- 深く読んだもの：`src/main/java/`（全ファイル）、`src/testFixtures/java/`、`build.gradle.kts`、`settings.gradle.kts`、`gradle/wrapper/gradle-wrapper.properties`、`.gitignore`（プロジェクト自身の部分）、`README.md`（意図に関わる章）、`docs/design-notes.md`（1〜5 章、7〜10 章、12.5 章、14.7 章）、`src/test/java/cherry/filespace/` の `AccessControlTest`・`TempSpacePermissionTest`・`ForgedSpacePathTest`・`TestConfigs`・`SpaceTestSupport`、`examples/spring-boot-sample/` の設定と `src/main/` の全ファイル
- 確認だけのもの：ほかのテストクラス（テストメソッドの一覧まで）、`src/test/java/cherry/filespace/archunit/samples/`、`src/test/resources/nullaway-probe/`、`examples/spring-boot-sample/src/test/`（テストメソッドの一覧と ArchUnit の設定）、`examples/spring-boot-sample/README.md`、`gradlew`、`gradlew.bat`、`gradle/wrapper/gradle-wrapper.jar`、`LICENSE`
- 開いていないもの：`build/`、`.gradle/`（ルートと事例の両方）、`.idea/`、`.git/`、AI-DLC 自身のインストール（`.claude/`、`aidlc/`、`.gitignore` の AI-DLC ブロック）
- ビルド・テスト・プログラムは実行していない

## Scope of Analysis

```yaml
scope_version: 1
kind: full
intent: shared-space
fingerprint: a4d0302e73700f976cef4526ee78c57b2e70428c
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
    - TransferRule
    - TransferAction
    - package-info（cherry.filespace.config）
    - FileSpaceArchRules
    - SpaceTestSupport
    - TestConfigs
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
shallow:
  paths:
    - src/test/java/cherry/filespace/archunit/samples/
    - src/test/resources/nullaway-probe/
    - examples/spring-boot-sample/src/test/
    - examples/spring-boot-sample/README.md
    - gradlew
    - gradlew.bat
    - gradle/wrapper/gradle-wrapper.jar
    - LICENSE
```
