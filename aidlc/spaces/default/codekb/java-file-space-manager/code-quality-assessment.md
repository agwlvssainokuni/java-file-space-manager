# Code Quality Assessment — java-file-space-manager

## テスト

- テストクラス 18 個（`NullAwayProbeTest`、`archunit/FileSpaceArchRulesTest` を含む）。テストのアノテーションは 141 個（`@Test` 130、`@ParameterizedTest` 11）、展開後のテスト数は 203。構成は `code-structure.md` を参照。
- 対象：要件 FR1〜FR9、NFR1（トラバーサル攻撃パターン）、レビュー指摘 R-01〜R-07 の回帰、NullAway の効き目、配布用 ArchUnit ルールの検出。
- 実ファイルシステムを使う（`@TempDir`、シンボリックリンク、POSIX 権限、`mkfifo`）。前提がない環境では `assumeTrue` でスキップされる。
- カバレッジ計測：なし。数値の下限もない。

## リンター・静的解析

- `-Xlint:all -Werror`（全 `JavaCompile`）。Error Prone の標準チェックは全ソースセット、NullAway は main だけ。
- ライセンスヘッダの検査、フォーマッター（Spotless、Checkstyle など）、`.editorconfig`：なし。
- `@SuppressWarnings`、TODO / FIXME / HACK：なし。

## CI/CD

パイプラインの定義はない。ビルドとテストは手元の `./gradlew build` で行う（`README.md`）。

## ドキュメント

良い。`README.md` と `docs/design-notes.md`（設計判断、計測結果、既知の限界）があり、公開型・公開メソッドのすべてに日本語の Javadoc がある。`README.md` にライセンスの節はない。`NOTICE` ファイルもない。

## 品質の簡易評価

| 観点 | 評価 | 根拠 |
|------|------|------|
| 命名 | good | 役割どおりの名前（`resolveFollowing`、`copyAtomically`、`ensureTransferable`） |
| 関数の大きさ | fair | `DefaultFileSpaceManager#checkTransfer`（約 45 行）、`#listFiles`（約 40 行）、`#move`（約 35 行）は長め |
| エラー処理 | good | `IOException` は必ず `SpaceIoException` に包み原因を保持。握りつぶしはない |
| テストの有無 | good | 主要な経路と攻撃パターンにテストがある。ただし計測値はない |
| 重複 | fair | ツリー削除（`DefaultFileSpaceManager#deleteTree` と `OverheadBenchmark`） |
| 未使用のコード | fair | `TransferPolicy#allows` / `#hasAnyRule` の引数 `currentFunctionId` は判定に使わない（互換のため） |

## 技術的負債

1. `DefaultFileSpaceManager`（620 行）に責務が集まっている。
2. `DefaultFileSpaceManager` 115・124 行（`child.getFileName()`）と 449 行（`dst.getParent()`）は null 確認なしで使う。
3. `cherry.filespace` と `cherry.filespace.config` が相互に参照している。
4. 既知の限界：TOCTOU、ディレクトリ付け替えの競合、残骸の掃除なし（`docs/design-notes.md` 3 章・7 章・10 章）。
5. ライセンスヘッダがなく、カバレッジの計測も CI もない（下の所見を参照）。

## このワークフローに関わる所見

このワークフロー（`license-header-coverage`）の後続ステージのために、現状を記録する。行番号はコミット `efc780f` 時点のもの。

### A. ソースの先頭（ライセンスヘッダ）

人が書いたソースのどれにも、ライセンスヘッダ（`Copyright`、`Licensed under`、`SPDX-License-Identifier`）はない。

| 対象 | ファイル数 | 現在の先頭 |
|------|-----------|-----------|
| `src/main/java/**/*.java`（`package-info.java` を除く） | 23 | 1 行目が `package cherry.filespace;` または `package cherry.filespace.config;` |
| `src/main/java/**/package-info.java` | 2 | 1〜6 行目が日本語の Javadoc（`/** ... */`）、7 行目が `@NullMarked`、8 行目が `package ...;`、10 行目が `import org.jspecify.annotations.NullMarked;` |
| `src/testFixtures/java/**/*.java` | 1 | 1 行目が `package cherry.filespace.archunit;` |
| `src/test/java/**/*.java`（`archunit/samples/` の 9 を含む） | 31 | 1 行目が `package ...;` |
| `src/test/resources/nullaway-probe/*/probe/Probe.java` | 2 | 1 行目が `package probe;` |
| `src/test/resources/nullaway-probe/*/probe/package-info.java` | 2 | 1 行目が 1 行の Javadoc、2 行目が `@NullMarked`、3 行目が `package probe;`、5 行目が `import` |
| `build.gradle.kts` | 1 | 1 行目が `import net.ltgt.gradle.errorprone.errorprone` |
| `settings.gradle.kts` | 1 | 1 行目が `rootProject.name = "java-file-space-manager"` |

ヘッダを持たない、または対象外とすべきもの：

| ファイル | 状態 |
|---------|------|
| `gradlew`、`gradlew.bat` | Gradle 自身の Apache-2.0 ヘッダ（`Copyright © 2015 the original authors` ／ `Copyright 2015 the original author or authors`、`SPDX-License-Identifier: Apache-2.0`）がある。第三者のファイルなので書き換えない |
| `gradle/wrapper/gradle-wrapper.jar`、`gradle-wrapper.properties` | Gradle が生成するファイル |
| `LICENSE` | Apache License 2.0 の全文。付録（178〜202 行）に、各ファイルに付ける定型文（`Copyright [yyyy] [name of copyright owner]` と `Licensed under the Apache License, Version 2.0 ...`）がある |
| `README.md`、`docs/design-notes.md`、`.gitignore` | ヘッダなし。Markdown などに付けるかは要件で決める |
| `.idea/` | IDE の設定。中身は見ていない。一覧上、著作権のプロファイル（`.idea/copyright/`）はない |

ヘッダの検査ツールを入れるときの注意：

1. **`package-info.java` の消失の恐れ**：4 ファイルは `package` の前に Javadoc と `@NullMarked` がある。ヘッダ検査ツールの多くは「区切り（`package` など）より前をヘッダとみなして置き換える」動きをするため、設定によっては Javadoc と `@NullMarked` を消してしまう。`@NullMarked` が消えると、NullAway の `OnlyNullMarked=true`（`build.gradle.kts:44`）の下では main の null 検査が効かなくなり、`NullAwayProbeTest` の比較用・違反用の区別も崩れる。区切りの設定と結果の確認が必要である。
2. **リソースの Java ソース**：`src/test/resources/nullaway-probe/` は Gradle の Java ソースセットに入らないため、ソースセットを既定の対象にするツールからは外れる。含めるなら対象を明示する。ヘッダ（コメント）を足しても、`NullAwayProbeTest` はエラーの有無と `[NullAway]` の文字列だけを見ており、行番号に依存しないので影響はない。
3. **Kotlin スクリプト**：`build.gradle.kts` は `import` で、`settings.gradle.kts` は `rootProject.name` で始まる。両方に合う区切りの設定が要る。
4. **ArchUnit のサンプル**：`archunit/samples/` の 9 ファイルは普通のテストのソースなので、既定で対象に入る。ヘッダ（コメント）はクラスファイルに影響しないため、`FileSpaceArchRulesTest` の結果は変わらない。
5. **`-Xlint:all -Werror` と Error Prone**：ヘッダはコメントなので、コンパイルの警告にはならない。
6. **著作者と年**：著作者は agwlvssainokuni（ブリーフ）。年の書き方（作成年か、範囲か）はリポジトリからは決まらない。

### B. ビルド設定（新しいプラグインが触れる箇所）

`build.gradle.kts`（117 行）に、ライセンスヘッダの検査とカバレッジの設定はない。`settings.gradle.kts` は 1 行で、`pluginManagement` もない。触れる箇所：

| 行 | 現在の内容 | 触れる理由 |
|----|-----------|-----------|
| 1 | `import net.ltgt.gradle.errorprone.errorprone` | ヘッダを `*.gradle.kts` にも付けるなら、この行の前に入る |
| 3-7 | `plugins { java-library; java-test-fixtures; id("net.ltgt.errorprone") version "5.2.0" }` | ヘッダ検査（Spotless など）とカバレッジ（`jacoco`）のプラグインを足す場所 |
| 18-20 | `repositories { mavenCentral() }` | Spotless・JaCoCo のツール本体の取得先。変更は不要の見込み |
| 70-86 | `tasks.test { useJUnitPlatform(); inputs.files(...); systemProperty(...); jvmArgumentProviders.add(...); jvmArgs(javacInternalAccess) }` | JaCoCo はこのタスクにエージェントを付ける。既存の `jvmArgumentProviders`・`jvmArgs` と共存させる |
| 89-98 | `benchmark`（`JavaExec`、`classpath = sourceSets["test"].runtimeClasspath`） | `jacoco` プラグインが既定で計測するのは `Test` タスクだけなので、`benchmark` は計測されない |
| 102-117 | `JavaCompile` の設定 | ヘッダ・カバレッジとは関係しない |

### C. カバレッジの対象（テストの構成）

| ソースセット | 中身 | 計測の扱い |
|-------------|------|-----------|
| main | `cherry.filespace`（18 型＋`package-info`）、`cherry.filespace.config`（5 型＋`package-info`） | 計測の主な対象。`jacocoTestReport` の既定は main のクラスだけ |
| testFixtures | `FileSpaceArchRules`（定数の初期化だけ） | 既定では報告に入らない。`FileSpaceArchRulesTest` が使うので、含めれば計測できる。含めるかは要件で決める |
| test | テスト 18 クラス、`SpaceTestSupport`、`TestConfigs`、`PropagationWorkload`、`OverheadBenchmark`、`archunit/samples/`（9） | 計測の対象にしない（テストのコード） |
| test のリソース | `nullaway-probe` | 対象外（実行時にコンパイルされるだけ） |

計測で注意すること：

1. **`NullAwayProbeTest`**：テストの JVM の中で javac と Error Prone を動かし、`nullawayProbe` のクラスパスからクラスを読み込む。JaCoCo のエージェントは既定でこれらのクラスも計測の仕掛けを入れるため、テストが遅くなりうる。報告の対象は main のクラスに絞られるので数値には影響しないが、エージェントの `includes`／`excludes` で対象を `cherry.filespace.*` に絞る選択肢がある。
2. **`FileSpaceArchRulesTest`**：ArchUnit はクラスファイルをディスクから読む（`importLocations`）。JaCoCo の既定（実行時の計測）はディスク上のクラスファイルを書き換えないので、ルールの検査結果は変わらない見込み。
3. **POSIX・root・`mkfifo` 前提のテスト**：環境によってスキップされるため、カバレッジの数値は実行環境で変わりうる。下限を設けるなら、この揺れを考慮する。
4. **生成されるコード**：record の `equals`／`hashCode`／`toString`、enum の `values`／`valueOf`、`AtomicMover.DEFAULT`・`LinkCreator.DEFAULT` のラムダとメソッド参照は計測の数値に影響する。JaCoCo は一部の生成コードを自動で除外するが、どこまで除外されるかは導入時に確かめる。
5. **版の対応**：Java 25 のクラスファイル（ツールチェーン 25）を読める JaCoCo の版と、Gradle 9.9 で動く Spotless の版を、導入時に確かめる。Gradle の `jacoco` プラグインの既定の版が Java 25 に対応しているかも確かめる。
6. **下限**：org の既定では、`refactor` のスコープに新しいテストの下限はなく、既存のテストが通ることだけを求める。カバレッジの下限（たとえば行 80%）を設けるかは、このワークフローの要件で決める。
