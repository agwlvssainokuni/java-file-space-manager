# Code Quality Assessment — java-file-space-manager

## 全体の評価

| 観点 | 評価 | 根拠 |
|------|------|------|
| 名前の分かりやすさ | good | 型・メソッドの名前が役割どおり。Javadoc が要件の ID を引用する |
| 関数の大きさ | fair | `DefaultFileSpaceManager`（772 行）は責務が 1 つ（操作の実装）だが大きい |
| エラー処理 | good | I/O は必ず `SpaceIoException` に包み、原因を保持。`close()` は失敗を集めてから投げる |
| テストの有無 | good | 主要な経路ごとにテストクラスがある（ブリーフの記載で 229 件） |
| 重複 | good | 読み込み・書き込みの共通の検査はまとめてある（`resolveReadable` など） |
| 不要なコード | good | TODO / FIXME / HACK / `@SuppressWarnings` は 0 件。`TransferPolicy` の未使用引数は互換のために残す（`TransferPolicy.java` L72-102） |

## 品質の仕組み

- コンパイル：`-Xlint:all -Werror`、Error Prone（全ソースセット）、NullAway（main だけ）（`build.gradle.kts` L142-147、L203-213）。
- ライセンスヘッダ：Spotless の `licenseHeader`（L180-201）。
- カバレッジ：JaCoCo の報告だけ（下限なし。L106-128）。
- CI：なし。
- 文書：README と `docs/design-notes.md`。

## 技術的負債

- 一時領域と copy の一時名の残骸の掃除がない（`docs/design-notes.md` 7 章、10.5）。
- 例外の原因に実パス（絶対パス）が入る（`DefaultFileSpaceManager.java` L127、L190、L323、L546、`PathGuard.java` L59-60）。

## このワークフローに関わる所見

Spring Boot（MVC）のサンプルを `examples/` に作るときに必要な事実を、ファイルと行で示す。

### 1. 公開 API の面

- **入口**：`FileSpaces.initialize(FileSpacesConfig)`（`FileSpaces.java` L73）は起動時に 1 回。基底ディレクトリが存在しないと `IllegalArgumentException`（L77-80）。領域ルートはなければ作る（L92）。`FileSpaces` は不変でスレッド間で共有できる（L38）ので、Spring のシングルトン bean にできる。`openManager()`（L122）は呼ぶたびに新しいマネージャを返す。
- **`FileSpaceManager`**（`FileSpaceManager.java`）：`createTempSpace` L42、`currentSpace` L50、`space` L59、`listFiles` L75、`newInputStream` L85、`readAllBytes` L102、`newOutputStream` L113、`write` L144、`createDirectories` L153、`delete` L165、`copy` L184、`move` L199、`close` L207。
  - `readAllBytes`：自領域だけ。上限 `Integer.MAX_VALUE - 8` バイト（`DefaultFileSpaceManager.java` L61）で、超えれば読まずに `SpaceIoException`（L188-191）。通常のファイルでなければ `SpaceAccessDeniedException`（L243-245）。小さなファイルのダウンロードに向く。
  - `write`：`data` の null を権限より先に確かめる（L275）。一時名に書いてから付け替える。`overwrite=false` で既にあれば `SpaceIoException`（原因 `FileAlreadyExistsException`、L293-294）。領域ルートには書けない（L283-285）。`MultipartFile#getBytes()` の結果をそのまま渡せる。
- **`SpacePath`**（`SpacePath.java` L31）：sealed。`Space#path(String)` か `SpacePath.of` で作り、規則違反は `InvalidSpacePathException`（`SpacePathSupport.java` L63-94）。URL のパス変数やクエリから受け取った相対パスは、そのまま `own.path(...)` に渡せば検証される（README L140 の注意：URL の値はデコードしてから渡す）。
- **`FunctionSpace` / `TempSpace`**：`TempSpace` はそのマネージャが払い出したものだけが自領域（`DefaultFileSpaceManager.java` L444、L464-469）。ID は UUID（L82）。**リクエストをまたいで一時領域を使い回すことはできない**ので、一時領域の例は 1 リクエストの中で完結させる（作る → 書く → 自領域へ move）。
- **`ExecutionContext.FUNCTION_ID`**（`ExecutionContext.java` L29）：`ScopedValue<String>`。束縛は `ScopedValue.where(ExecutionContext.FUNCTION_ID, id).run(...)` / `.call(...)`。同じスレッド内の呼び出しにだけ伝わる（`docs/design-notes.md` 5 章）。
  - **束縛がないとき**：`currentSpace()` は `SpaceAccessDeniedException("機能ID が束縛されていません")`（`DefaultFileSpaceManager.java` L96-98）。設定にない機能IDなら同じ例外（L100-102）。ほかの操作では、機能ID領域は自領域にならず（`ownFunctionId()` が null、L434-440）、直接操作は `SpaceAccessDeniedException`（L480-482）。一時領域どうしの操作だけは束縛なしで動く（L512-515）。一時領域と機能ID領域の間の転送は拒否（L520-524）。
  - **Servlet Filter での束縛**：Java 25 の `ScopedValue.Carrier#call` は 1 つのチェック例外の型しか通さない。`FilterChain#doFilter` は `IOException` と `ServletException` を投げるので、包んで外で戻すなどの工夫が要る。`run(Runnable)` はチェック例外を通さない。
  - **Spring MVC の非同期処理**（`StreamingResponseBody`、`Callable`、`DeferredResult` など）は別のスレッドで動くため、束縛は引き継がれない。サンプルは同期の処理に限るのがよい。ダウンロードを `InputStreamResource` で返す場合、本文の書き出しは同じスレッドで、フィルタの `doFilter` の中で終わる。

### 2. 設定の record と Spring のプロパティ

| 型 | 構築時の検証 | 行 |
|----|------------|----|
| `FileSpacesConfig` | 3 つのリストが null、または null の要素を含めば `IllegalArgumentException`。基底ディレクトリ名の重複、`app` がない、領域ID の重複（`@temp` の 2 つ目を含む）、未定義の基底ディレクトリの参照、同じ基底ディレクトリでの領域の重なり、許可ルールの `@temp`、未定義の領域ID の参照を拒否。リストは `List.copyOf` で不変にする | `FileSpacesConfig.java` L65-111、L122-130、L132-154 |
| `BaseDirectory` | `name` が null・空、`path` が null を拒否 | `BaseDirectory.java` L36-43 |
| `SpaceDefinition` | `id`・`baseDirectory` が null・空、`subPath` が null、`subPath` がパスの規則に違反、`ephemeral` と `@temp` の不一致、機能ID に `/` を拒否 | `SpaceDefinition.java` L44-68 |
| `TransferRule` | `from`・`to` が null・空、`actions` が null・空・null を含むを拒否。`EnumSet` を経て不変にする | `TransferRule.java` L42-56 |
| `TransferAction` | `COPY`、`MOVE` | `TransferAction.java` L20-25 |

Spring Boot の `@ConfigurationProperties` への適合：

- どれもコンストラクタが 1 つの `record` なので、Spring Boot のコンストラクタによるバインドの形には合う。構築時の `IllegalArgumentException` は、バインドの失敗として起動を止める（早く失敗する）。
- ただし、直接バインドするには難点がある。
  - プロパティを省略したリスト（たとえば許可ルールがない `transfers`）は null で渡り、`IllegalArgumentException`（「許可ルールのリストが null です」、L123-124）になる。空のリストの既定値が要る。
  - `subPath` を省略すると null で拒否される（`SpaceDefinition.java` L51-53）。基底ディレクトリ自体を領域にするには空文字を明示する必要がある。
  - 一時領域は `id: "@temp"`（YAML では `@` で始まる値に引用が要る）と `ephemeral: true` の組で書く必要があり、ファクトリ `SpaceDefinition.temp(...)` / `function(...)` はバインドでは使われない。
  - `BaseDirectory.path` は `java.nio.file.Path`。Spring の既定の変換（`PathEditor`）で文字列から変換できる見込みだが、Construction で確かめる。
- **扱いやすい形**：アプリ側に Spring 向けのプロパティの `record`（既定値つき）を置き、`@Bean` のメソッドでライブラリの `FileSpacesConfig` を組み立ててから `FileSpaces.initialize` を呼ぶ。`docs/design-notes.md` 7 章の「読み込んだ値から `record` を組み立てる層を足す」に合う。ライブラリの型を Spring に依存させずに済む。
- 起動とテスト：基底ディレクトリは存在していなければならない（`FileSpaces.java` L77-80）。テストでは `@TempDir` などで作ったディレクトリをプロパティに渡す必要がある。

### 3. 例外の階層と HTTP への対応づけ

| 例外 | 投げる場面 | HTTP の候補 |
|------|-----------|------------|
| `InvalidSpacePathException`（`InvalidSpacePathException.java` L24） | パスの規則違反、自分の配下への copy / move | 400 |
| `SpaceAccessDeniedException`（`SpaceAccessDeniedException.java` L25） | 権限違反、領域外、領域ルートの削除・移動、通常のファイルでない、閉じた後、機能ID未束縛・未定義 | 403（未束縛・閉じた後はサーバ側の誤り） |
| `SpaceIoException`（`SpaceIoException.java` L25） | I/O エラー。`getCause()` は必ず `IOException`（L45-48） | 原因で分ける：`NoSuchFileException` → 404、`FileAlreadyExistsException` → 409、`NotDirectoryException` → 400 か 409、そのほか → 500 |
| `SpaceException`（`SpaceException.java` L25） | 上の共通基底 | 500 |
| `NullPointerException` | `write` の `data` が null など | 400 か 500 |
| `IllegalArgumentException` | 設定の誤り（起動時） | 起動の失敗 |

- 原因の型の例：一覧のディレクトリがない → `NoSuchFileException`（`DefaultFileSpaceManager.java` L126-127）、削除対象がない（L322-323）、送信元がない（L545-546）、読み込み対象がない（`Files.readAttributes` の例外、L238-241）。既にある → `FileAlreadyExistsException`（`write` L293-294、`newOutputStream` の `CREATE_NEW`）。`readAllBytes` の上限超えは原因が素の `IOException`（L189-190）で、型では区別できない。
- 例外のメッセージは `SpacePath#toString`（`<領域ID>:/<相対パス>`）を使うので相対だが、**原因のメッセージには絶対パスが入る**（L127、L190、L323、L546、`PathGuard.java` L59-60）。応答の本文に原因のメッセージを出さない。

### 4. `FileSpaceManager` の寿命とスレッド

- スレッドセーフではない（`FileSpaceManager.java` L27）。状態は `LinkedHashMap` の `issuedTemps` と `boolean closed`（`DefaultFileSpaceManager.java` L66-67）。1 リクエスト 1 スレッドで使う。
- `close()`（L391-413）：2 回目以降は何もしない。払い出した一時領域をすべて削除し、失敗したものを集めて最後に `SpaceIoException` を投げる（残りは試す）。機能ID領域は消さない。閉じた後の操作は `SpaceAccessDeniedException`（L417-421）。
- `close()` は機能IDを読まないので、束縛の外で呼んでもよい。応答を書き終えた後に `close()` が失敗すると HTTP の応答には反映できないので、ログに残すのがよい。消せなかった一時領域は `@temp` 配下に残る（`docs/design-notes.md` 7 章）。
- 開き方の候補：(a) コントローラの中で `try (FileSpaceManager m = spaces.openManager())`、(b) フィルタで開いてリクエスト属性などで渡す、(c) リクエストスコープの bean で破棄時に `close()`。どれもライブラリ側の変更は要らない。

### 5. Gradle のビルドが `includeBuild` の利用側にどう見えるか

- **group と version**：`group = "cherry.filespace"`（`build.gradle.kts` L28）、`version = "0.0.0"`（L29）。
- **名前**：`rootProject.name = "java-file-space-manager"`（`settings.gradle.kts` L17）。置き換えの座標は `cherry.filespace:java-file-space-manager`。
- **`api` の依存**：`org.jspecify:jspecify:1.0.0`（L47）。利用側のコンパイルクラスパスに載る。
- **testFixtures と ArchUnit**：`java-test-fixtures`（L22）と `testFixturesApi("com.tngtech.archunit:archunit-junit5:1.5.1")`（L52）。利用側は `testImplementation(testFixtures("cherry.filespace:java-file-space-manager:0.0.0"))` で、ルールと ArchUnit を一緒に得る。Spring Boot の依存管理が JUnit の版をそろえるので、ArchUnit の JUnit 5 エンジンとの組み合わせは Construction で確かめる。
- **ツールチェーン**：Java 25 固定（L31-35）。利用側も Java 25 で動かす必要がある。
- **`examples/` を拾うか**：
  - Spotless の `java` と `javaPackageInfo` はルートのプロジェクトのソースセットだけが対象（L182-191）。`javaProbe` は `src/test/resources/nullaway-probe/**/*.java` だけ（L193-196）。
  - `kotlinGradle` は Spotless の既定の対象（ルートのディレクトリの `*.gradle.kts`、L197-200 のコメント）で、サブディレクトリには及ばない。
  - よって、**ライブラリのビルドは `examples/` の Java も `*.gradle.kts` も拾わない**。逆に言えば、`examples/` のライセンスヘッダはルートの `spotlessCheck` では確かめられない。
  - JaCoCo（L106-128）、`benchmark`（L131-140）、NullAway・Error Prone の設定もルートのプロジェクトのタスクだけに効く。
  - `settings.gradle.kts` に `include` はないので、ルートの `./gradlew build` は `examples/` をビルドしない。
  - `.gitignore` の `build/`・`.gradle/`（L30-31）は先頭に `/` がないので、`examples/` の下の出力も無視される。
- **`examples/` 側に要るもの**：自前の `settings.gradle.kts`（ないと Gradle は親のディレクトリのルートの設定を見つけてしまう）と `includeBuild("..")` などの相対パス。Wrapper はルートのものを `./gradlew -p examples/<dir>` で使うか、`examples/` に別に置く。

### 6. README の ArchUnit / includeBuild の章

- `README.md` L152-212：ルールの内容（L156-163）、取り込み方（`includeBuild("../java-file-space-manager")` と座標、L165-181）、サブプロジェクトとして置く場合（L183-190）、テストの例（`@AnalyzeClasses(packages = "com.example.app", importOptions = ImportOption.DoNotIncludeTests.class)`、L192-209）、網羅しないこと（L211）、公開はしていないこと（L212）。
- サンプルを足すと、`examples/` への案内と、同じリポジトリの中からの相対パス（`includeBuild("..")` など）の例を README に加える余地がある。
- ArchUnit のルールの許可パッケージは `cherry.filespace` と `cherry.filespace.config` の**完全一致**（`FileSpaceArchRules.java` L36）。サンプルのパッケージを `cherry.filespace.example` のようなサブパッケージにしても検査の対象になる。
- ルールが検出しない経路（`FileSpaceArchRules.java` L39-50 の禁止の型に入っていない）：Spring の `MultipartFile#transferTo(Path)`、`FileSystemResource`、`Resource` の `getFile()` 以外の経路など。`MultipartFile#transferTo(File)` と `Resource#getFile()` は `java.io.File` への依存として検出される。サンプルではアップロードを `getInputStream()` か `getBytes()` で受け、基盤の `newOutputStream` / `write` に渡す。
- 利用側のテストでは `ImportOption.DoNotIncludeTests` を付ける（README L194）。サンプルのテストが `@TempDir` で `Files` を使っても違反にならない。
