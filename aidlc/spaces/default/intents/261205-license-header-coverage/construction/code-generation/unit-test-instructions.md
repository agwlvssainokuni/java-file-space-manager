# テストの手順：ライセンスヘッダの追加と確認、カバレッジの計測

## テストの仕組みと設定

- 既存の JUnit 5（`org.junit:junit-bom:5.13.4`）と、`build.gradle.kts` の `tasks.test` の設定をそのまま使う。
- この作業が加えるのは、テストではなくビルドの道具である。
  - Spotless：`spotlessCheck` は `check` に含まれる。
  - JaCoCo：`test` に付くエージェントと、`test` のあとに動く `jacocoTestReport`。
- 新しいテストのファイルは作らない。要件の確認は、次の「この作業の確認の動かし方」で行う。

## この作業の確認の動かし方

ワークスペースのルートで、そのまま実行する。

```bash
./gradlew spotlessCheck jacocoTestReport --offline
```

- `spotlessCheck`：すべての対象にヘッダがあり、文面が正しいことを確かめる（FR1、FR2）。失敗すると、ファイル名が出る。
- `jacocoTestReport`：`test` を動かし（203 件）、そのあとカバレッジの報告を作る（FR3）。
- 確認すること：
  - コマンドが成功する。
  - `build/reports/jacoco/test/html/index.html` と `build/reports/jacoco/test/jacocoTestReport.xml` がある。
  - 報告のパッケージが `cherry.filespace` と `cherry.filespace.config` だけである。

ヘッダの確認の効き目（FR2.2）は、手で 1 回ずつ確かめる。手順は、計画の Step 4 と functional-spec.md の WF3 のとおり。

## 期待する網羅の目安

- カバレッジの下限は設けない（要件 FR3.4）。今回測った値（行・分岐）は、design-notes に基準値として記録する。
- 要件ごとの確認：
  - FR1・FR2：`spotlessCheck` と、手での確認 4 点
  - FR3：報告ができること
  - NFR1：既存の 203 件の合格

## モックとスタブ

- 使わない。

## テストのデータ

- なし。手での確認では、ソースを一時的に書き換え、確認のあとで必ず元に戻す（`git status` で差分がないことを確かめる）。
