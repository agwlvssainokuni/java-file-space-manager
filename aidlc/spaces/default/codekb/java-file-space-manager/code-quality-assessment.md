# Code Quality Assessment — java-file-space-manager

## テスト

- テストクラス 16 個、テストメソッド 135 個（`@Test` と `@ParameterizedTest` の数。パラメータの展開前）。テストの構成は `code-structure.md` を参照。
- 対象：要件 FR1〜FR9、NFR1（トラバーサル攻撃パターン）、レビュー指摘 R-01〜R-07 の回帰。Web（仮想スレッドの `HttpServer`）とバッチ（プラットフォームスレッド）での機能IDの伝播も実際に動かして確かめる。
- 実ファイルシステムを使う：`@TempDir`、実際のシンボリックリンク、POSIX 権限（`chmod`）、`mkfifo` の FIFO。POSIX・root 以外・`mkfifo` が前提のテストは `assumeTrue` でスキップされる。
- 差し替え口（`AtomicMover`、`LinkCreator`）で、別ファイルシステムや付け替え直前の割り込みを模擬する。
- カバレッジ計測：なし（JaCoCo などの設定がない）。数値の下限もない。

## リンター・静的解析

- `-Xlint:all -Werror`（main と test の全 `JavaCompile`）。警告が 1 つでもあればビルドが失敗する。
- Error Prone、NullAway、SpotBugs、Checkstyle、Spotless、`.editorconfig`：なし。
- `@SuppressWarnings`、TODO / FIXME / HACK：なし。

## CI/CD

パイプラインの定義はない（`.github/workflows` などなし）。ビルドとテストは手元の `./gradlew build` で行う（`README.md`）。

## ドキュメント

- 良い。`README.md`（型の一覧、設定例、Web / バッチの使い方、注意点、ビルド手順）と `docs/design-notes.md`（設計判断と理由、計測結果、既知の限界、レビュー指摘への対処）がある。
- 公開型・公開メソッドのすべてに日本語の Javadoc がある。例外の条件（`@throws`）も書かれている。コメントは要件ID とレビュー指摘ID を参照する。

## 品質の簡易評価

| 観点 | 評価 | 根拠 |
|------|------|------|
| 命名 | good | 役割どおりの名前（`resolveFollowing`、`copyAtomically`、`ensureTransferable`） |
| 関数の大きさ | fair | ほとんどは短いが、`DefaultFileSpaceManager#checkTransfer`（約 40 行）、`#listFiles`（約 40 行）、`#move`（約 35 行）は長め |
| エラー処理 | good | `IOException` は必ず `SpaceIoException` に包み原因を保持。後始末の失敗は suppressed に加える。握りつぶしはない |
| テストの有無 | good | 主要な経路と攻撃パターンにテストがある |
| 重複 | fair | ツリー削除（`DefaultFileSpaceManager#deleteTree` と `OverheadBenchmark#deleteTree`）、`assertOnlyOwnResults`（`WebPropagationTest` と `BatchPropagationTest`） |
| 未使用のコード | fair | `TransferPolicy#allows` / `#hasAnyRule` の引数 `currentFunctionId` は判定に使わない（互換のために残している） |

## 技術的負債

1. `DefaultFileSpaceManager`（612 行）に、権限判定・境界の解決・ツリー操作・アトミックなコピーが集まっている。
2. `DefaultFileSpaceManager#resolveTarget`（441 行）が `dst.getParent()` を null 確認なしに使う（`newOutputStream` の 174-176 行では確認している）。
3. `cherry.filespace` と `cherry.filespace.config` が相互に参照している（`dependencies.md`）。
4. 既知の限界：TOCTOU（`docs/design-notes.md` 3 章・8.2）、ディレクトリ付け替えの競合（10.2）、一時領域と一時名の残骸の掃除なし（7 章・10.5）。
5. カバレッジ計測と CI がない。
6. ファイル API を使ってよいクラスと、null の契約が、コードとレビューの規約でしか守られていない（下の所見を参照）。

## このワークフローに関わる所見

このワークフロー（`nullaway-archunit`）の後続ステージのために、現状を正確に記録する。行番号はコミット `82dd02e` 時点のもの。

### A. ファイル API の利用箇所

調べた対象：`java.nio.file.Files` の全メソッド、`java.io.File`、`FileInputStream`、`FileOutputStream`、`FileReader`、`FileWriter`、`RandomAccessFile`、`FileChannel`、`AsynchronousFileChannel`、`Path#toFile`、`Paths.get`、`FileSystems`、`Path#toRealPath`、`@TempDir`、`ProcessBuilder`。

**main・test のどちらにも存在しないもの**：`java.io.File`、`FileInputStream`、`FileOutputStream`、`FileReader`、`FileWriter`、`RandomAccessFile`、`FileChannel`、`AsynchronousFileChannel`、`Path#toFile`、`Paths.get`、`FileSystems`。ファイル操作はすべて `java.nio.file.Files` 経由である。

#### main（`src/main/java/cherry/filespace/`）

| クラス | 使うファイル API（行） |
|--------|----------------------|
| `DefaultFileSpaceManager` | `Files.createDirectory`（64, 535）、`Files.exists`（105, 166, 206, 283, 422, 437, 478, 516）、`Files.isDirectory`（108, 210, 471）、`Files.newDirectoryStream`（112）、`Files.readAttributes`（117, 147）、`Files.newInputStream`（155）、`Files.isRegularFile`（166）、`Files.createDirectories`（176, 189, 441）、`Files.newOutputStream`（178）、`Files.delete`（211, 505, 598, 607）、`Files.walkFileTree`（529, 563, 595）、`Files.copy`（551）。型：`DirectoryStream`、`SimpleFileVisitor`、`FileVisitResult`、`BasicFileAttributes`、`LinkOption`、`StandardOpenOption`、`OpenOption`。例外型：`AtomicMoveNotSupportedException`、`FileAlreadyExistsException`、`FileSystemException`、`NoSuchFileException`、`NotDirectoryException` |
| `PathGuard` | `Files.exists(…, NOFOLLOW_LINKS)`（39）、`Files.isSymbolicLink`（102）、`Path#toRealPath`（51） |
| `FileSpaces` | `Files.isDirectory`（59）、`Files.createDirectories`（73）、`Path#toRealPath`（147。63 行と 77 行から呼ぶ） |
| `AtomicMover` | `Files.move(…, ATOMIC_MOVE)`（20。定数 `DEFAULT` のラムダの中） |
| `LinkCreator` | `Files::createLink`（18。定数 `DEFAULT` のメソッド参照） |
| `config.BaseDirectory` | `java.nio.file.Path` を型として保持するだけ。ファイルシステムには触れない |

上記以外の main のクラス（`FileSpaceManager`、`SpacePath`、`SpacePathSupport`、`Space`、`FunctionSpace`、`TempSpace`、`SpaceEntry`、`ExecutionContext`、`TransferPolicy`、例外 4 種、`config` の残り 4 つ）はファイル API を使わない。`FileSpaceManager` は `InputStream` / `OutputStream` を戻り値の型として使うだけである。

#### test（`src/test/java/cherry/filespace/`）

テストは本体と同じパッケージ（`cherry.filespace`、`cherry.filespace.config`）にある。

| クラス | 使うファイル API |
|--------|-----------------|
| `SpaceTestSupport` | `@TempDir`、`Files.createDirectories`、`Files.writeString`、`Files.setPosixFilePermissions`、`Files.list`、`PosixFilePermissions.fromString`、`Path#getFileSystem().supportedFileAttributeViews()`、`AtomicMover.DEFAULT.move`（`CROSS_FS` の中） |
| `OverheadBenchmark` | `Path.of`、`Path#toAbsolutePath`、`Path#toRealPath`、`Files.createDirectories`、`Files.copy`、`Files.newOutputStream`、`Files.newInputStream`、`Files.newDirectoryStream`、`Files.readAttributes`、`Files.exists`、`Files.walkFileTree`、`Files.delete`（素の `Files` との比較のため、意図的に使う） |
| `AtomicCopyTest` | `Files.exists`、`Files.isRegularFile`、`Files.readString`、`Files.writeString`（差し替え口のラムダの中でも使う）、`Files.isReadable`、`Files.createSymbolicLink`、`LinkCreator.DEFAULT`、`AtomicMover.DEFAULT` |
| `CopyMoveTest` | `Files.readString`、`Files.exists`、`Files.createDirectories`、`Files.isDirectory`、`Files.isReadable`、`Files.isWritable`、`Files.createSymbolicLink` |
| `TraversalAttackTest` | `Files.readString`、`Files.list`、`Files.createSymbolicLink`、`Files.exists`（`NOFOLLOW_LINKS` を含む）、`Files.isDirectory`、`Path.of("..")` |
| `FileSpacesInitTest` | `@TempDir`、`Files.createDirectories`、`Files.isDirectory`、`Files.writeString`、`Files.exists`、`Files.delete`、`Files.createSymbolicLink` |
| `FileOperationsTest` | `Files.createDirectories`、`Files.createSymbolicLink`、`Files.isRegularFile`、`Files.isDirectory`、`Files.exists` |
| `SpecialFileTest` | `Files.createDirectories`、`Files.isDirectory`、`Files.readAttributes`、`Files.exists`、`Files.createSymbolicLink`、`ProcessBuilder("mkfifo", …)` |
| `ForgedSpacePathTest` | `Files.isDirectory`、`Files.exists`、`Files.readString`、`Path#toRealPath`、`PathGuard.resolveEntry`（直接呼ぶ） |
| `TempSpaceLifecycleTest` | `Files.isDirectory`、`Files.exists`、`Files.isWritable` |
| `WebPropagationTest` | `Files.list`、`Files.readString` |
| `BatchPropagationTest` | `Files.list`、`Files.readString` |
| `TempSpacePermissionTest` | `Files.exists` |
| `AccessControlTest` | `Files.exists` |
| `TransferPolicyTest`、`config/FileSpacesConfigTest` | `Path.of("/data")` だけ（ファイルシステムには触れない） |
| `TestConfigs` | `Path#resolve` だけ |
| `ExecutionContextTest`、`SpacePathTest`、`PropagationWorkload` | なし |

#### ArchUnit の規則を設計するときの注意

- テストは本体と同じパッケージにあり、14 ファイルが `Files` を直接使う。パッケージ名だけではテストと本体を区別できない。テストのクラスを取り込まない（`ImportOption.DoNotIncludeTests`）か、許可するクラスを名前で列挙する必要がある。
- 許可が要る本体のクラスは `DefaultFileSpaceManager`、`PathGuard`、`FileSpaces`、`AtomicMover`、`LinkCreator` の 5 つ。`AtomicMover` と `LinkCreator` は、interface の定数のラムダ（合成メソッド）とメソッド参照から `Files` を呼ぶ。
- `Path#toRealPath`、`Path#getFileSystem` のように、`Files` 以外でファイルシステムに触れる `Path` のメソッドを禁止の対象に含めるかは、要件で決める必要がある。`BaseDirectory` のように `Path` を型として持つだけの使い方は、禁止の対象にしない前提でよいかも決める必要がある。
- この基盤そのものがライブラリなので、規則の目的が「このリポジトリの中で実装クラスを限る」のか、「利用側のアプリに配る規則（再利用できる `ArchRule`）」なのかも、要件で決める必要がある。

### B. null の扱いの現状

null 注釈（`@Nullable`、`@NonNull`、JSR-305、JSpecify）と `package-info.java` はない。null の扱いは次の 4 つの方法を併用している。

| 方法 | 箇所 |
|------|------|
| `Objects.requireNonNull`（`NullPointerException`） | `DefaultFileSpaceManager` のコンストラクタ（49-51）と `revalidate`（312-313）、`FileSpaces.initialize`（56）、`SpacePathSupport.create`（32）と `DefaultSpacePath` のコンストラクタ（105-106）、`FunctionSpace`（18）、`TempSpace`（22）、`SpaceEntry`（26-27）、`SpaceIoException`（20）、`TransferPolicy.from`（41）と `allows`（68） |
| 明示の null 確認で `IllegalArgumentException` | `config.BaseDirectory`（21, 24）、`config.SpaceDefinition`（29, 32, 35）、`config.TransferRule`（27, 30, 33, 36 の要素の null）、`config.FileSpacesConfig#copy`（107 のリスト、110 の要素） |
| 明示の null 確認で基盤の例外 | `SpacePathSupport.validate`（48、`InvalidSpacePathException`）、`DefaultFileSpaceManager#space`（88、`SpaceAccessDeniedException`） |
| `Optional`（戻り値だけ。引数・フィールドには使わない） | `FileSpaces#functionRoot`（137）・`#tempRoot`（142）は `Optional.ofNullable` で包む、`SpacePath#parent`、`FileSpacesConfig#tempSpace` |

null を値として扱う箇所（NullAway を入れると注釈か修正が要る候補）：

| 箇所 | 内容 |
|------|------|
| `DefaultFileSpaceManager#ownFunctionId`（318-324） | 束縛されていない・設定にない場合に `null` を返す（Javadoc に明記）。342 行・402 行で null 確認。406-409 行の `fromId` / `toId` は `current` を代入しうるため、`fromId.equals(toId)` が null の参照外しとして指摘されうる（実際には ④ の確認で null にならない） |
| `TransferPolicy#allows` / `#hasAnyRule` の `currentFunctionId` | 判定に使わない引数。`TransferPolicyTest` は `null` を渡す（40, 50, 52 行）。`DefaultFileSpaceManager` 413 行は `ownFunctionId()` の結果を渡す |
| `FileSpaces` のフィールド `tempRoot`（37） | `@temp` がなければ `null`。`initialize` の 67 行でも `Path tempRoot = null` |
| `DefaultFileSpaceManager#rootOf`（349） | `issuedTemps.get` の結果を null 確認してから使う |
| `TransferPolicy#allows`（69-70） | `table.get` の結果を null 確認してから使う |
| `FileSpaces.initialize`（70-71） | `baseReals.get(...)` の結果を null 確認なしに `resolve`（設定の検証で存在は保証されるが、`Map#get` の戻り値として指摘されうる） |
| `Path#getFileName` / `#getParent` の戻り値 | 確認なし：`DefaultFileSpaceManager` 114・123 行（`child.getFileName().toString()`）、441 行（`dst.getParent()`）、テストの `SpaceTestSupport#writeRaw`・`CROSS_FS`、`AtomicCopyTest#observe`。確認あり：`DefaultFileSpaceManager` 174-175 行・586-587 行、`PathGuard` 40-42 行。NullAway の JDK のモデルでこれらが nullable 扱いになるかは、導入時に確かめる |
| `SimpleFileVisitor#postVisitDirectory` の引数 `exc` | 正常時は `null`。`DefaultFileSpaceManager` 603 行、`OverheadBenchmark` 247 行で null 確認している。オーバーライドの引数に注釈が要るかは導入時に確かめる |
| `SpaceIoException#getCause`（29-31） | `super.getCause()` を `IOException` にキャストして返す。コンストラクタで非 null を保証しているが、`Throwable#getCause` は nullable の扱いになりうる |
| `SpacePathSupport.validate(String)` | `null` を受け取って `InvalidSpacePathException` を投げる（`SpacePathTest#rejectsNull` が確かめる）。引数は実質 nullable |
| 設定の `record` のコンストラクタ | `null` を受け取って `IllegalArgumentException` を投げる（テストで確かめている）。引数は実質 nullable |

### C. ビルド設定（新しいプラグインが触れる箇所）

`build.gradle.kts` の全体（46 行）のうち、Error Prone・NullAway・JSpecify・ArchUnit が触れる箇所：

| 行 | 現在の内容 | 触れる理由 |
|----|-----------|-----------|
| 1-3 | `plugins { java }` | Error Prone の Gradle プラグイン（`net.ltgt.errorprone`）を足す場所 |
| 14-16 | `repositories { mavenCentral() }` | Error Prone、NullAway、JSpecify、ArchUnit はすべて Maven Central にある。変更は不要の見込み |
| 18-24 | `dependencies`（テストの JUnit だけ）。コメント「本体（main）は JDK 以外のライブラリに依存しない（NFR4）」 | `errorprone(...)` の構成に Error Prone 本体と NullAway、`testImplementation` に ArchUnit（JUnit 5 用）を足す。JSpecify を main に足すと、NFR4 とコメントの見直しが要る（`compileOnly` にするか、`api` で公開するか） |
| 26-28 | `tasks.test { useJUnitPlatform() }` | ArchUnit の JUnit 5 対応はこのまま動く見込み |
| 31-40 | `benchmark` タスク（`classpath = sourceSets["test"].runtimeClasspath`） | test の依存に ArchUnit が加わると、このクラスパスにも入る（害はない） |
| 42-45 | `tasks.withType<JavaCompile>().configureEach { options.encoding = "UTF-8"; options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror")) }` | main と test の両方の `JavaCompile` に掛かる。Error Prone の設定（`options.errorprone`）を足す場所。`-Werror` は Error Prone の警告もエラーにするため、既存のコードで警告が出ればビルドが失敗する。NullAway を test にも掛けるか（`compileTestJava` では無効にするか）を決める必要がある |
| 8-12 | Java ツールチェーン 25 | Error Prone は JDK 16 以降で javac の内部 API へのアクセス（`--add-exports` など）が要る。プラグインとツールチェーンの組み合わせで設定されるかを導入時に確かめる |

そのほか：`gradle/libs.versions.toml`（バージョンカタログ）はなく、バージョンは `build.gradle.kts` に直接書く方式である。`settings.gradle.kts` はプロジェクト名だけで、プラグインの管理（`pluginManagement`）はない。
