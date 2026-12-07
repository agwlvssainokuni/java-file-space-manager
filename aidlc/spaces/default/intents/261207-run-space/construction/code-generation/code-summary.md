# コードの要約：実行識別名と実行領域

この作業は Units を分けないので、計画（`code-generation-plan.md`）の Step 1〜12 を 1 回で作った。テストの進め方は test-after（層ごとに作ってから、その層のテストを書いて走らせる）。

## 作った・変えたファイル

### ライブラリ（`src/main/java/cherry/filespace/`）

| ファイル | 区分 | 内容 |
|---|---|---|
| `ExecutionContext.java` | 変更 | 実行識別名の `RUN_NAME`（`ScopedValue<String>`）を足し、束縛の仕方と伝わり方を Javadoc に書いた |
| `RunSpace.java` | 新規 | 実行領域のハンドル（record：`functionId`・`runName`）。null は `NullPointerException`、空文字と `/` を含む実行識別名は `IllegalArgumentException`。`id()` は `機能ID/実行識別名` |
| `Space.java` | 変更 | `permits` に `RunSpace` を足した（4 種類） |
| `FileSpaces.java` | 変更 | 共用領域の後に実行領域のルートを作り、実パスで基底外と重なりを拒否し、組 → 実パスの対応表（`runRoots`）を持つ。パッケージ内の `runRoot(RunSpace)`・`isRunDefined(機能ID, 実行識別名)` を足した |
| `FileSpaceManager.java` | 変更 | `currentRunSpace()`・`runSpace(functionId, runName)` を足し、自領域・一覧・copy / move の Javadoc に実行領域を書いた |
| `DefaultFileSpaceManager.java` | 変更 | ハンドルの取得、`isOwn` の実行領域（`isOwnRun`）、`rootOf` の実行領域、`requireDirect`・`listFiles` の拒否、`isListableOther` の拡張、`checkTransfer` の手順 ①'' と判定用の ID（`judgementId`） |
| `config/RunSpaceDefinition.java` | 新規 | 実行領域の定義（record：`functionId`・`runName`・`baseDirectory`・`subPath`）と `id()` |
| `config/FileSpacesConfig.java` | 変更 | 5 つ目の一覧 `runSpaces` と正準の 5 引数コンストラクタ。4 引数（`runSpaces` を空）と 3 引数（共用領域・実行領域を空）のコンストラクタ。機能ID・組の重複・基底ディレクトリ・重なり（既存の `Placement` に実行領域を加えた）の検証 |

### ライブラリのテスト（`src/test/java/cherry/filespace/`）

| ファイル | 区分 | 件数 |
|---|---|---:|
| `config/RunSpaceConfigTest.java` | 新規 | 26 |
| `RunSpaceTestConfigs.java` | 新規（テストの補助。テストではない） | ― |
| `RunSpaceInitTest.java` | 新規 | 12 |
| `RunSpaceAccessTest.java` | 新規 | 16 |
| `RunSpaceTransferTest.java` | 新規 | 13 |
| `RunSpaceIsolationTest.java` | 新規 | 2 |

### 事例（`examples/spring-boot-sample/`）

| ファイル | 区分 | 内容 |
|---|---|---|
| `src/main/java/cherry/filespace/example/SampleProperties.java` | 変更 | `run-spaces`（`RunSpaceProperties`：機能ID・実行識別名・サブパス）と `transfers`（`TransferProperties`：送信元・送信先・操作）を足した。どちらも既定は空 |
| `src/main/java/cherry/filespace/example/FileSpacesConfiguration.java` | 変更 | 実行領域の定義と許可ルールを基盤の設定に渡す |
| `src/main/java/cherry/filespace/example/FileController.java` | 変更 | 送る `POST /{p}/runs/{functionId}/{runName}/send/{*path}` と受け取る `POST /{p}/runs/{functionId}/{runName}/receive/{*path}`。`runSpace(...)` の拒否は 404 |
| `src/main/resources/application.yml` | 変更 | 機能ID `func-batch`、実行領域 `run-1`・`run-2`、許可ルール `func-ingest → func-batch`・`func-batch → func-report`（どちらも `copy`） |
| `src/test/java/cherry/filespace/example/RunSpaceApiIntegrationTest.java` | 新規 | 7 件 |
| `src/test/java/cherry/filespace/example/StartupValidationTest.java` | 変更 | 実行領域の機能ID が未定義の場合の起動の失敗を 1 件足した（既存の 10 件は変えていない） |
| `README.md` | 変更 | 設定・エンドポイント・`curl` の例・404 と 403・テストの表 |

### 文書

| ファイル | 区分 | 内容 |
|---|---|---|
| `docs/specification.md` | 変更 | 第 1・2・3・4・5・7・8・9・10・11 章を実行領域を含めた今の状態に書き直した。2.6（実行識別名）と 5.9（実行領域の拒否の文）を足し、旧 2.6 を 2.7 にした。4.2 に「許可ルールに実行領域の ID は書けない」、5.5 に手順 ①'' と実行領域の結果の表。9.1 の版（`0.1.2`、JSpecify `1.0.1`、JUnit BOM `6.1.3`）を今の実体に合わせた |
| `docs/design-notes.md` | 変更 | 2.9（実行領域の設計判断）を足し、2.1・2.4・2.5・4・6.1・7.1・7.2・10 を直した。9.8 のテスト件数とカバレッジを今の実体（387 件、計測日 2026-12-07）に合わせた |
| `README.md` | 変更 | 主な型、「実行領域」の節（設定・ハンドル・転送の判定）、操作の許可の表、注意 |
| `docs/guide/README.md`・`concepts.md`・`setup.md`・`operations.md`・`troubleshooting.md`・`recipes/list-other.md` | 変更 | 4 種類の領域、実行識別名の束縛、ハンドルの取り方、実行領域の片付け、拒否のメッセージの対応表 |
| `docs/guide/recipes/run-space.md` | 新規 | 同じ機能のバッチを並行に動かすレシピ |
| `docs/pcl/RunSpaceConfigTest.md`・`RunSpaceInitTest.md`・`RunSpaceAccessTest.md`・`RunSpaceTransferTest.md`・`RunSpaceIsolationTest.md`・`spring-boot-sample/RunSpaceApiIntegrationTest.md` | 新規 | 足したテストクラスの PCL |
| `docs/pcl/spring-boot-sample/StartupValidationTest.md` | 変更 | C11 と、`run-spaces`・`transfers` の行を足した |
| `docs/pcl/README.md` | 変更 | 一覧に 6 つの PCL を足し、`StartupValidationTest` の列と行の数を直した |

## 主な判断

- **判定用の ID**：実行領域の copy / move の判定用の ID は `RunSpace.functionId()` から取り、`id()`（`F/R`）は使わない（`DefaultFileSpaceManager#judgementId`）。自領域の `RunSpace(F, R)` と `FunctionSpace(F)` の間は、許可ルールが 1 つもなくても許可される（`RunSpaceTransferTest.boundRunAndOwnFunctionAllowedWithoutAnyRule`）。
- **手順 ①'' の位置**：①' の後・② の前に置いた。持ち主が現在の有効な機能ID で、自領域でない実行領域が送信元・送信先のどちらかにあれば拒否する（`isSameFunctionOtherRun`）。一覧（`listFiles`）と直接操作（`requireDirect`）でも、同じ条件で専用の拒否の文にした。
- **自領域の判定**：`isOwnRun` は「F が有効 ∧ G = F ∧ 組が設定にある ∧（実行識別名が束縛されていない ∨ 束縛値 = R'）」。束縛した実行識別名が無効（空文字、`/` を含む、宣言していない）なら、宣言済みの実行識別名と等しくならないので、別に検査しなくても、どの実行領域も自領域にならない。
- **拒否の文**：`実行領域 <ID> は自分の実行の領域ではないため使えません: <対象>`（copy / move は `<送信元> -> <送信先>`）と `設定にない実行領域です: <機能ID>/<実行識別名>`。実パスと宣言済みのほかの実行識別名は書かない。ほかの機能ID の実行領域への直接操作は、機能ID領域と同じ `自領域ではないため操作できません: <対象>`。
- **許可ルールに実行領域の ID を書けないこと**：専用の検査は足さず、既存の「未定義の領域ID」の拒否で足りることを回帰テストで確かめた（`RunSpaceConfigTest.rejectsRuleWithRunSpaceId`）。
- **`isListableOther` の拡張**：`FunctionSpace` に加え、持ち主が現在の機能ID と異なり、組が設定にある `RunSpace` を対象にした。条件（向きを問わないルール）は機能ID領域と同じ。
- **`FileSpaces` の対応表のキー**：組を表す値として `RunSpace` の record をそのまま使った（新しい型は作っていない）。`isRunDefined` は、`RunSpace` のコンストラクタが拒否する値（空文字・`/` を含む実行識別名）を先に `false` にしてから引く。
- **事例の URL**：既存の `/{p}/files/{*path}` と `/{p}/shared/{sharedId}/files/{*path}` にそろえ、`/{p}/runs/{functionId}/{runName}/send/{*path}` と `.../receive/{*path}` にした。両方の領域で同じ相対パスを使う。
- **事例の許可ルール**：`SampleProperties` に `transfers` を足した。事例は今まで許可ルールを設定していなかったが、送る・受け取るには機能ID どうしのルールがいるため（計画の BR10.1 のとおり）。

## テストの結果

| 対象 | 変更前 | 変更後 | 結果 |
|---|---:|---:|---|
| ライブラリ（`./gradlew build`） | 318 | 387（+69） | すべて成功。スキップ 0 |
| 事例（`examples/spring-boot-sample/gradlew -p examples/spring-boot-sample build`） | 41 | 49（+8） | すべて成功 |

- `./gradlew clean build`（`-Xlint:all -Werror`、Error Prone、NullAway、Spotless のライセンスヘッダ、JaCoCo）と、事例の `clean build` が通った。本体の依存は JSpecify だけのまま（NFR4）。
- 既存のテストは 1 件も変えていない（NFR1）。事例の `StartupValidationTest` には 1 件を足しただけで、既存の 10 件はそのまま。
- カバレッジ（JaCoCo、main）：行 95.4%（796 / 834）、分岐 94.8%（489 / 516）。下限は設けていない。
- 要件ごとの確かめ（Minimal の戦略）：FR1〜FR8 と NFR2・NFR3・NFR6 は、それぞれ少なくとも 1 つのテストで確かめた。機能設計の WF6 の結果表は、全行を `RunSpaceTransferTest` で確かめた。

## 書いたが走らせていないテスト

- なし。ただし、次は環境によって何も確かめずに終わる。
  - `RunSpaceInitTest` のリンクを使う 3 件（`rejectsRunRootEscapingBaseDirectoryThroughSymlink`・`rejectsRunRootOverlappingAnotherRootThroughSymlink`・`rejectsRunRootOverlappingAnotherRunRootThroughSymlink`）は、シンボリックリンクを作れない環境（Windows の既定など）では `assumeTrue` で飛ばされる。macOS では走った。
  - NFR5（3 つの OS の CI）は、この作業の中では走らせていない。push の後の GitHub Actions で確かめる。

## 計画との違い

- **既存のテストの件数**：計画と指示はライブラリの既存のテストを 320 件としていたが、変更前の `./gradlew build` の結果は 318 件（スキップ 0）だった。数え方の違いと思われる。件数の差は、既存のテストを変えたことによるものではない。
- **Step 4 の一時的な状態**：`Space` に `RunSpace` を足すと、`DefaultFileSpaceManager` の `switch`（`isOwn`・`rootOf`）がコンパイルできなくなる。そのため Step 4 で `rootOf` の実行領域と、`isOwn` の実行領域（Step 6 まではどれも自領域にしない）を足し、Step 6 で `isOwn` の本来の判定に置き換えた。Step 4〜5 のコミットでは、実行領域への操作はすべて拒否される（安全側）。
- **データモデルの要素**：計画にない要素は足していない。`RunSpaceDefinition#id()` は、組から導く値（フィールドではない）で、メッセージと重複の検査に使う。
- **仕様書の節番号**：仕様書に 2.6（実行識別名）を足したため、旧 2.6（`FileSpaces` と `FileSpaceManager`）は 2.7 になった（仕様書の中に旧 2.6 を参照する箇所はなかった）。

## 気づいたこと

- `docs/specification.md` の 9.1 にあった `0.0.0`・JSpecify `1.0.0`・JUnit BOM `5.13.4` を今の実体に直した。README の「取り込み方」の例（`cherry.filespace:java-file-space-manager:0.0.0`）と「ビルド・テスト・計測」の「テストは JUnit 5 を使います」は、計画の範囲（実行領域の説明）の外なので変えていない。
- `aidlc/spaces/default/memory/project.md` の「プロジェクトのバージョンは 0.0.0」は、今の `build.gradle.kts`（`0.1.2`）と食い違っている。
