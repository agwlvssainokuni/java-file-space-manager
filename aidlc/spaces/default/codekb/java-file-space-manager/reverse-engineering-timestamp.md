# Reverse Engineering Timestamp

## Run Record

- Date: 2026-12-05
- Commit: efc780f90623a7b3bccd2418aba47ed1c7072b82
- 種類：全体の再スキャン（以前のストアは置き換える）。深さ Minimal
- 実施：developer エージェントが単独で、スキャンと 9 つの成果物の作成の両方を行った
- 深く読んだもの：`build.gradle.kts`、`settings.gradle.kts`、`gradle/wrapper/gradle-wrapper.properties`、`src/main/java/`、`src/testFixtures/java/`、`src/test/java/`、`src/test/resources/nullaway-probe/`、`README.md`、`docs/design-notes.md`、`.gitignore`（プロジェクト自身の部分）
- 確認だけのもの：`gradlew`、`gradlew.bat`、`gradle/wrapper/gradle-wrapper.jar`、`LICENSE`
- 開いていないもの：`build/`、`.gradle/`、`.idea/`、AI-DLC 自身のインストール（`.claude/`、`aidlc/`、`aidlc.settings.local.json`、`.gitignore` の AI-DLC ブロック）
- ビルド・テスト・プログラムは実行していない

## Scope of Analysis

```yaml
scope_version: 1
kind: full
intent: license-header-coverage
fingerprint: 3dccd33ae4fd0d5561be4fa9235af2081f7e449d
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
shallow:
  paths:
    - gradlew
    - gradlew.bat
    - gradle/wrapper/gradle-wrapper.jar
    - LICENSE
```
