# エンティティ：ライセンスヘッダの追加と確認、カバレッジの計測

この作業は、業務データを扱わない refactor です。ここでの「エンティティ」は、ビルドの構成要素（ヘッダの定義、確認の対象、計測と報告）を指します。基盤の型は変えません。

## Sources

- `inception/requirements-analysis/requirements.md`（FR1〜FR4、NFR1〜NFR4）
- `construction/functional-design/functional-design-questions.md`（Q1 とまとめの確認）
- コード知識ベース：`aidlc/spaces/default/codekb/java-file-space-manager/code-quality-assessment.md`（「このワークフローに関わる所見」A〜C）
- `LICENSE` の付録、既存の `build.gradle.kts`

```yaml
entities:
  - name: LicenseHeader
    description: ファイルの先頭に置くライセンスヘッダ。build.gradle.kts の 1 か所で定義し、Java と Kotlin スクリプトで共有する。
    attributes:
      - name: copyrightLine
        type: string
        required: true
        constraints: "Copyright $YEAR agwlvssainokuni。$YEAR は Spotless が年に置き換える"
      - name: licenseText
        type: string
        required: true
        constraints: "LICENSE の付録の許諾文（Licensed under the Apache License, Version 2.0 ... limitations under the License.）と一字一句同じ"
      - name: commentStyle
        type: enum
        required: true
        allowed: [block]
        constraints: "/* で始まり */ で終わるブロックコメント。各行は ' * ' で始める。/** は使わない（Javadoc と区別するため）。定数は */ の行のあとに空行 1 行を含めて終わる（BR1.4）"
      - name: defaultYear
        type: integer
        required: true
        default: 2026
        constraints: "ヘッダのないファイルに付けるときの年。spotlessApply を実行した年になる"
    relationships:
      - target: HeaderTarget
        cardinality: "1:N"
        direction: "LicenseHeader → HeaderTarget"

  - name: HeaderTarget
    description: ヘッダを付けて確かめる対象のファイルの集まり。Spotless の format ごとに分ける。
    attributes:
      - name: name
        type: enum
        required: true
        unique: true
        allowed: [java, javaProbe, kotlinGradle]
      - name: files
        type: string
        required: true
        constraints: "java は Gradle のすべての Java のソースセット、javaProbe は src/test/resources/nullaway-probe/**/*.java、kotlinGradle はルートの *.gradle.kts"
      - name: delimiter
        type: string
        required: true
        constraints: "ヘッダの後ろに残す最初の行を決める正規表現。ヘッダより前にある行はヘッダとして置き換わる（BR1.3）"
    relationships:
      - target: ExcludedFile
        cardinality: "0:N"
        direction: "HeaderTarget は ExcludedFile を含まない"

  - name: ExcludedFile
    description: ヘッダを付けない、変更しないファイル。
    attributes:
      - name: pattern
        type: string
        required: true
    values:
      - gradlew
      - gradlew.bat
      - gradle/wrapper/**
      - "**/*.md"
      - LICENSE
      - .gitignore
      - .idea/**
      - .claude/**
      - aidlc/**

  - name: CoverageAgent
    description: test タスクに付く JaCoCo のエージェントの設定。
    attributes:
      - name: toolVersion
        type: string
        required: true
        constraints: "Java 25 のクラスファイルを扱える固定の版（実装の時点で決めて固定する）"
      - name: includes
        type: list<string>
        required: true
        default: ["cherry.filespace.*"]
        constraints: "計測の仕掛けを入れるクラス。cherry.filespace と、そのサブパッケージに限る（Q1）"
    relationships:
      - target: CoverageReport
        cardinality: "1:1"
        direction: "CoverageAgent → CoverageReport（実行データを渡す）"

  - name: CoverageReport
    description: jacocoTestReport が作る報告。
    attributes:
      - name: classes
        type: string
        required: true
        constraints: "main のソースセットのクラスだけ（cherry.filespace、cherry.filespace.config）"
      - name: formats
        type: list<enum>
        required: true
        allowed: [html, xml]
        constraints: "html と xml の両方。csv は作らない"
      - name: htmlPath
        type: string
        required: true
        default: build/reports/jacoco/test/html/index.html
      - name: xmlPath
        type: string
        required: true
        default: build/reports/jacoco/test/jacocoTestReport.xml
      - name: trigger
        type: enum
        required: true
        allowed: [after-test]
        constraints: "test タスクの finalizedBy で、test のあとに必ず作る"
      - name: floor
        type: string
        required: false
        constraints: "なし（FR3.4）。カバレッジの下限の検査は作らない"
```

## まとめ

- ヘッダ（LicenseHeader）は、`build.gradle.kts` の 1 か所で定義します。対象（HeaderTarget）は 3 つで、それぞれに区切りを設定します。
  - `java`：Gradle のすべての Java のソースセット
  - `javaProbe`：NullAway の確認用の Java ソース
  - `kotlinGradle`：ルートの `*.gradle.kts`
- 対象外（ExcludedFile）は、Gradle 自身のファイル、Markdown、IDE と AI-DLC のファイルです。
- カバレッジは、`cherry.filespace` に絞ったエージェント（CoverageAgent）で測ります。報告（CoverageReport）は main だけで、HTML と XML を `test` のあとに作ります。下限はありません。
