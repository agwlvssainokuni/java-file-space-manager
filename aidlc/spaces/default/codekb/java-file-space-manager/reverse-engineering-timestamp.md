# Reverse Engineering Timestamp

## Run Record

- Date: 2026-12-05
- Commit: 0ffda01ca280cac3b38cd066f8f97e87c2767752

リポジトリ全体（`./`）のフルスキャン（初回、既存ストアなし）。深さは Minimal。ビルド出力（`build/`）、Gradle キャッシュ（`.gradle/`）、IDE 設定（`.idea/`）、AI-DLC 自身のインストールは開いていない。Gradle Wrapper のスクリプトと jar、`LICENSE` は存在と種類の確認にとどめた。

## Scope of Analysis

```yaml
scope_version: 1
kind: full
intent: temp-atomic-pkg
fingerprint: 826e2daf48c3636955431998456167f0bd1376a5
analyzed:
  paths:
    - ./
  components:
    - FileSpaces
    - FileSpaceManager
    - DefaultFileSpaceManager
    - TransferPolicy
    - PathGuard
    - AtomicMover
    - SpacePath
    - SpacePathSupport
    - Space
    - FunctionSpace
    - TempSpace
    - SpaceEntry
    - ExecutionContext
    - SpaceException
    - SpaceAccessDeniedException
    - InvalidSpacePathException
    - SpaceIoException
    - FileSpacesConfig
    - BaseDirectory
    - SpaceDefinition
    - TransferRule
    - TransferAction
    - SpaceTestSupport
    - TestConfigs
    - PropagationWorkload
    - OverheadBenchmark
shallow:
  paths:
    - gradlew
    - gradlew.bat
    - gradle/wrapper/gradle-wrapper.jar
    - LICENSE
```
