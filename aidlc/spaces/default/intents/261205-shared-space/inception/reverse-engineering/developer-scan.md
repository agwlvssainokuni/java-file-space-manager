# Developer Code Scan — java-file-space-manager（意図：shared-space）

- 実施日：2026-12-05
- コミット：`0b444fef1073d59b9572501b8aee4e448e028ead`
- 種類：リポジトリ全体の再スキャン（`./`）。深さ Standard。権限と転送の部分は行単位で読んだ
- ビルド・テストは実行していない（ブリーフの指示どおり）

## Developer Code Scan Results

### Scan Coverage
- **Analyzed deeply**:
  - `src/main/java/cherry/filespace/`（全 19 ファイル。`DefaultFileSpaceManager.java` は全 772 行）
  - `src/main/java/cherry/filespace/config/`（全 6 ファイル）
  - `src/testFixtures/java/cherry/filespace/archunit/FileSpaceArchRules.java`
  - `src/test/java/cherry/filespace/`（`AccessControlTest`、`TempSpacePermissionTest`、`ForgedSpacePathTest`、`TestConfigs`、`SpaceTestSupport` は本文。ほかのテストクラスはテストメソッドの一覧と注釈まで）
  - `src/test/java/cherry/filespace/config/FileSpacesConfigTest.java`（テストメソッドの一覧と、`new SpaceDefinition` を使う箇所）
  - `build.gradle.kts`、`settings.gradle.kts`、`gradle/wrapper/gradle-wrapper.properties`、`.gitignore`（プロジェクト自身の部分）
  - `README.md`（設定の組み立て方、操作の許可の表、注意）
  - `docs/design-notes.md`（1〜5 章、7〜10 章、12.5 章、14.7 章は本文。ほかは見出しまで）
  - `examples/spring-boot-sample/`（`build.gradle.kts`、`settings.gradle.kts`、`application.yml`、`src/main/java/` の全 8 ファイル。`src/test/java/` の 4 クラスはテストメソッドの一覧と ArchUnit の取り込みの設定）
- **Skimmed only**:
  - `src/test/java/cherry/filespace/archunit/samples/`（違反用のサンプル 9 つ。ファイル名と行数まで）
  - `src/test/resources/nullaway-probe/`（NullAway の効き目の確認用のソース）
  - `src/test/java/cherry/filespace/OverheadBenchmark.java`、`PropagationWorkload.java`（メソッドの一覧まで）
  - `examples/spring-boot-sample/README.md`（見出しと「機能ID の決め方」「同期の処理に限る理由」）
  - `gradlew`、`gradlew.bat`、`gradle/wrapper/gradle-wrapper.jar`、`examples/spring-boot-sample/gradle/`、`examples/spring-boot-sample/gradlew*`、`LICENSE`
- **Left out**:
  - `build/`、`.gradle/`（ルートと `examples/spring-boot-sample/` の両方）
  - `.idea/`（存在だけ記録。中身は分析していない）
  - `.git/`
  - AI-DLC 自身のインストール（`.claude/`、`aidlc/`、`.gitignore` の AI-DLC ブロック）

### Packages Found
- `cherry.filespace` — ライブラリ本体 — Java 25 — 領域・パス・マネージャ・境界検証・許可テーブル・例外
- `cherry.filespace.config` — ライブラリ本体 — Java 25 — 設定の record（`FileSpacesConfig`、`SpaceDefinition`、`BaseDirectory`、`TransferRule`）と `TransferAction`
- `cherry.filespace.archunit` — testFixtures — Java 25 — 利用側に配る ArchUnit ルール `FileSpaceArchRules`
- `cherry.filespace.example` — 別ビルドの事例アプリ（`examples/spring-boot-sample/`） — Java 25 / Spring Boot 4.2.0 — 基盤を Spring MVC に組み込む例

### Build System
- **Type**: Gradle 9.9.0（Wrapper）、Kotlin DSL。事例は別の Gradle ビルドで、`includeBuild("../..")` によって本体を複合ビルドで取り込む
- **Config Files**: `build.gradle.kts`、`settings.gradle.kts`、`gradle/wrapper/gradle-wrapper.properties`、`examples/spring-boot-sample/build.gradle.kts`、`examples/spring-boot-sample/settings.gradle.kts`、`examples/spring-boot-sample/src/main/resources/application.yml`
- **Build Dependencies**: `spring-boot-sample` → `cherry.filespace:java-file-space-manager`（main と testFixtures。`settings.gradle.kts` L20 の `includeBuild`）。本体の main → `org.jspecify:jspecify:1.0.0`（`api`）だけ

### APIs Discovered
- Java ライブラリ API — `src/main/java/cherry/filespace/FileSpaceManager.java` — 13 メソッド（`createTempSpace`、`currentSpace`、`space`、`listFiles`、`newInputStream`、`readAllBytes`、`newOutputStream`、`write`、`createDirectories`、`delete`、`copy`、`move`、`close`）
- Java ライブラリ API — `FileSpaces`（`initialize`、`openManager`、`config`、`policy`）、`TransferPolicy`（`from`、`allows`、`hasAnyRule`）、`SpacePath`、`Space` と 2 つの実装、`config.*` の record
- ArchUnit ルール — `FileSpaceArchRules.NO_DIRECT_FILE_ACCESS`（testFixtures）
- HTTP（事例のみ） — `examples/spring-boot-sample/.../FileController.java` — 4 エンドポイント（`PUT /{p}/files/{*path}`、`GET /{p}/files/{*path}`、`GET /{p}/files`、`POST /{p}/imports/{name}`）

### Frameworks & Libraries
- JDK 25（`ScopedValue`、sealed interface、record、パターンマッチの switch） — 本体の実行時
- JSpecify 1.0.0 — null 注釈（`api`）
- Error Prone 2.53.0 / NullAway 0.14.4 — コンパイル時の検査（NullAway は main だけ）
- ArchUnit（archunit-junit5）1.5.1 — testFixtures の `api`
- JUnit 5.13.4（BOM） — テスト
- JaCoCo 0.8.16 — カバレッジ（下限なし）
- Spotless 8.12.0 — ライセンスヘッダだけ
- Spring Boot 4.2.0（webmvc、test） — 事例のみ

### Test Coverage
- **Test Directories**: `src/test/java/cherry/filespace/`（テストクラス 18 と共通部分 2。テストの注釈 158 個）、`src/test/java/cherry/filespace/config/`、`src/test/java/cherry/filespace/archunit/`、`examples/spring-boot-sample/src/test/java/cherry/filespace/example/`（4 クラス。注釈 34 個）
- **Test Frameworks**: JUnit 5（`@Test`、`@ParameterizedTest`、`@TempDir`）、ArchUnit、Spring Boot Test（MockMvc、`ApplicationContextRunner`）
- **Coverage Config**: present（`build.gradle.kts` L101-122。JaCoCo の報告だけで、下限の検査はない）

### Code Quality Indicators
- **Linting**: `-Xlint:all -Werror`（`build.gradle.kts` L140-143）、Error Prone の標準チェック（全ソースセット）、NullAway（`compileJava` だけ。L202-211）、Spotless のライセンスヘッダ（L172-196）
- **CI/CD**: パイプラインのファイルはない（`.github/` などは存在しない）
- **Documentation**: `README.md`（247 行）、`docs/design-notes.md`（546 行。設計判断と理由）、事例の `README.md`（167 行）。Javadoc は公開型・非公開メソッドとも厚い（日本語）

### Technical Debt Signals
- `TransferPolicy#allows` / `#hasAnyRule` の引数 `currentFunctionId` は使われていない（`TransferPolicy.java` L75-76、L93。公開 API の互換のために残している）
- `SpaceDefinition` は種類を `boolean ephemeral` で表す（`SpaceDefinition.java` L30）。3 つ目の種類（共用領域）を足すと、この形では表せない
- `cherry.filespace.config` → `cherry.filespace`（`SpaceDefinition.java` L19-20 が `SpacePathSupport` と `InvalidSpacePathException` を使う）と、`cherry.filespace` → `cherry.filespace.config`（`FileSpaces`、`TransferPolicy`、`DefaultFileSpaceManager`）の、パッケージ間の循環がある
- TOCTOU（`docs/design-notes.md` L69、L192-194）とディレクトリの付け替えの競合（L240-244）は既知の限界として記録済み
- `TODO` / `FIXME` / `@SuppressWarnings` は本体・事例ともに 0 件

## Handoff Summary
- **Intent-relevant finding**: 領域の種類による分岐は `DefaultFileSpaceManager` の 4 か所に集まっている。網羅の switch が 2 つ（`isOwn` L442-447、`rootOf` L462-474）と、`instanceof` の判定が 2 つ（`isListableOther` L454、`checkTransfer` L501 と L510-511）である。`Space` は `sealed ... permits TempSpace, FunctionSpace`（`Space.java` L25）なので、`SharedSpace` を permits に足すと、2 つの switch はコンパイルの段階で更新を求められる。一方、`instanceof` の 2 か所は黙って「機能ID領域でも一時領域でもない」と扱うので、手で直す必要がある。共用領域を一時領域と同じく「現在の機能IDに置き換えて判定する」には、`checkTransfer` の手順④（L516-530）の `fromTemp` / `toTemp` を「現在の機能IDに写す領域」に一般化するのが最小の変更になる。設定の側は、`SpaceDefinition` が `boolean ephemeral` で 2 種類しか表せず（L30）、許可する機能IDの集合を持つ場所もない。`FileSpaces` も、機能ID領域の表（L53）と一時領域のルート 1 つ（L55）しか持たない
- **Risks / follow-up**:
  - 許可されていない共用領域が絡む転送は、①（L501）のような明示の拒否がないと、手順⑥で共用領域の ID をそのまま許可テーブルで引く。`FileSpacesConfig` は許可ルールに `@temp` を書くことを拒否している（L99-103）が、共用領域の ID を拒否する仕組みはない。共用領域の ID を許可ルールに書けるかどうかを決め、書けないなら `@temp` と同じく構築時に拒否する必要がある
  - 領域ID の名前空間は、機能IDと一時領域で共有されている（`FileSpacesConfig` L80-88 の重複検査）。共用領域の ID を同じ名前空間に入れるか、別にするかを決める必要がある（`SpacePath#toString` は `space.id()` だけを出す。`SpacePathSupport.java` L155）
  - `FileSpaceManager` に共用領域のハンドルを返すメソッドを足すと、抽象メソッドの追加になり、利用者が独自に実装したクラスはコンパイルできなくなる（`docs/design-notes.md` 14.7 の前例）
  - `SpaceDefinition` の正準コンストラクタ（4 引数、公開）の形を変えると、`FileSpacesConfigTest` L169、L171 の直接の呼び出しが壊れる。ファクトリ（`temp`、`function`）を使う事例は影響を受けない
  - 機能IDが束縛されていないときの共用領域の扱い（`ownFunctionId` L434-440 は null を返す）を決める必要がある
  - 共用領域は複数の機能IDの処理から同時に書かれる前提になる。`write` と `copy` はアトミックだが、ディレクトリの付け替えの競合（`docs/design-notes.md` L240-244）と TOCTOU の限界は、自領域より起きやすくなる
  - 事例アプリは共用領域を使わないので、ライブラリの変更だけでは更新は要らない（`FileSpacesConfiguration.java` L87-98 はファクトリだけを使う）。事例で共用領域を見せるかは別の判断になる
