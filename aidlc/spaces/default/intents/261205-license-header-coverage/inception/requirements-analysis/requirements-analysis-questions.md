# Requirements Analysis — 確認事項

依頼は 2 点です。チャットで次のとおり合意しています。
- ライセンスヘッダ（Apache License 2.0、著作者 agwlvssainokuni）をソースに付け、ツールで確かめる。ツールは Spotless の `licenseHeader` を使い、コードの整形はしない。
- テストのカバレッジを測る（JaCoCo を想定）。
- ソースの静的解析ツールは追加しない。

コード知識ベース（`code-quality-assessment.md` の「このワークフローに関わる所見」）でわかった決めどころだけを確認します。各問には私の推奨（Recommended）と理由を付けています。

## Q1. [プロダクト] ヘッダの年の書き方

Apache License の定型文は `Copyright [yyyy] [name of copyright owner]` です。

A. 作った年で固定する：`Copyright 2026 agwlvssainokuni`。新しいファイルには、その年を入れる。既存のヘッダの年は書き換えない。 — (Recommended) Apache の定型文どおりで、最も一般的なため。年をまたいでも、全ファイルの差分が出ないため。
B. 範囲で書き、毎年更新する：`Copyright 2026-2027 agwlvssainokuni` のように、変更した年まで広げる。
C. 年を書かない：`Copyright agwlvssainokuni`。
X. Other (please specify)

[Answer]: A

## Q2. [アーキテクト] ヘッダを付けるファイルの範囲

A. 人が書いた Java のすべてと、Gradle のスクリプトに付ける。
   - Java：main、testFixtures、test、テストのリソースにある確認用の Java ソース（`src/test/resources/nullaway-probe/`）
   - Gradle のスクリプト：`build.gradle.kts`、`settings.gradle.kts`
   - Gradle 自身のファイル（`gradlew`、`gradlew.bat`、`gradle/wrapper/`）は対象外。

   — (Recommended) 人が書いたコードがすべて揃い、確かめる範囲に抜けがないため。確認用の Java ソースはコメントが増えても結果に影響しないため。
B. Gradle が認識する Java のソース（main、testFixtures、test）だけに付ける。リソースの Java ソースと Gradle のスクリプトには付けない。
C. A に加えて、Markdown（`README.md`、`docs/design-notes.md`）にも付ける。
X. Other (please specify)

[Answer]: A

## Q3. [開発者] カバレッジの報告に含める範囲

A. 本体（main）だけ。 — (Recommended) 利用者に届くコードの品質を測るのが目的であり、JaCoCo の既定でもあるため。testFixtures は定数の初期化だけで、数値の意味が薄いため。
B. 本体（main）と testFixtures。
X. Other (please specify)

[Answer]: A

## Q4. [品質] カバレッジの下限

今の scope（refactor）には、カバレッジの下限の決まりはありません。下限を設けると、下回ったときにビルドが失敗します。

A. 下限は設けず、測って報告するだけにする。 — (Recommended) まず現状の数値を知るのが先で、根拠のない下限はビルドを不安定にするため。POSIX や root の前提で環境によって飛ばされるテストがあり、数値が環境で揺れるため。下限は、数値を見てから別の作業で決められる。
B. 行のカバレッジ 80% を下限にし、`./gradlew check` で確かめる（組織の既定の、feature などでの下限と同じ値）。
C. 今回測った値から少し下げた値を下限にする（たとえば実測が 92% なら 90%）。
X. Other (please specify)

[Answer]: A

## Q5. [開発者] カバレッジの報告を作るタイミング

A. `./gradlew test`（`build`）のあとに、自動で報告（HTML と XML）を作る。 — (Recommended) 毎回最新の数値が手に入り、手順を覚えなくてよいため。報告の作成は数秒で終わるため。
B. `./gradlew jacocoTestReport` を手で実行したときだけ作る。
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- 依頼の範囲（チャットで合意済み）：Spotless の `licenseHeader` でライセンスヘッダ（Apache License 2.0、著作者 agwlvssainokuni）を付けて確かめる（整形はしない）。JaCoCo でカバレッジを測る。静的解析ツールは追加しない。
- ヘッダの年（Q1）：作った年で固定する（`Copyright 2026 agwlvssainokuni`）。既存のヘッダの年は書き換えない。
- ヘッダの範囲（Q2）：人が書いた Java のすべて（main、testFixtures、test、テストのリソースの確認用 Java ソース）と、`build.gradle.kts`・`settings.gradle.kts`。Gradle 自身のファイル（`gradlew`、`gradlew.bat`、`gradle/wrapper/`）は対象外。
- カバレッジの範囲（Q3）：本体（main）だけを報告する。
- カバレッジの下限（Q4）：設けない。測って報告するだけ。
- 報告のタイミング（Q5）：`./gradlew test`（`build`）のあとに、自動で HTML と XML の報告を作る。

- Looks correct
- Request changes

[Answer]: Looks correct
