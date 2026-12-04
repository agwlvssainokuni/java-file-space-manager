# エンティティ：JSpecify・NullAway の導入と、ファイル操作を基盤に限る ArchUnit ルール

この作業は、業務データを扱わない refactor です。ここでの「エンティティ」は、ビルドとテストの構成要素（ソースセット、ルール、設定、検証用のサンプル）を指します。既存の基盤の型（`Space`、`SpacePath` など）は変えません。注釈が付くだけです（要件 §4）。

## Sources

- `inception/requirements-analysis/requirements.md`（FR1〜FR5、NFR1〜NFR3）
- `construction/functional-design/functional-design-questions.md`（Q1、Q2、まとめの確認）
- コード知識ベース：`aidlc/spaces/default/codekb/java-file-space-manager/code-structure.md`、`code-quality-assessment.md`
- 既存の `build.gradle.kts`

```yaml
entities:
  - name: SourceSet
    description: Gradle のソースセット。この作業で testFixtures が加わる。
    attributes:
      - name: name
        type: enum
        required: true
        unique: true
        allowed: [main, testFixtures, test]
      - name: nullAwayEnabled
        type: boolean
        required: true
        constraints: "main のときだけ true（BR2.1）"
      - name: errorProneEnabled
        type: boolean
        required: true
        default: true
        constraints: "すべてのソースセットで true（BR3.1）"
      - name: compilerArgs
        type: list<string>
        required: true
        constraints: "-Xlint:all と -Werror を含む（BR3.1）"
    relationships:
      - target: SourceSet
        cardinality: "testFixtures → main（N:1）、test → main・testFixtures（N:1）"
        direction: "利用する側から利用される側へ"

  - name: NullnessScope
    description: JSpecify の @NullMarked を付けるパッケージ。注釈のない型は非 null の扱いになる。
    attributes:
      - name: packageName
        type: string
        required: true
        unique: true
        allowed: [cherry.filespace, cherry.filespace.config]
      - name: declaredBy
        type: string
        required: true
        default: package-info.java
    relationships:
      - target: SourceSet
        cardinality: "N:1（main）"
        direction: "NullnessScope → SourceSet"

  - name: NullableSite
    description: 値として null を取りうるため @Nullable を付ける箇所。
    attributes:
      - name: location
        type: string
        required: true
        unique: true
        constraints: "FR1.3 に挙げた 4 箇所と、NullAway が指摘し実際に null を取りうる箇所"
      - name: kind
        type: enum
        required: true
        allowed: [return, field, parameter]
    relationships:
      - target: NullnessScope
        cardinality: "N:1"
        direction: "NullableSite → NullnessScope"

  - name: NullAwaySettings
    description: NullAway の設定値。build.gradle.kts の 1 か所で定義し、本体のコンパイルと効き目の確認テストが同じ値を使う（R-09）。
    attributes:
      - name: severity
        type: enum
        required: true
        allowed: [ERROR]
      - name: scopeSource
        type: enum
        required: true
        allowed: [NullMarked]
        constraints: "対象範囲は @NullMarked で決める（BR2.2）"
      - name: jspecifyMode
        type: boolean
        required: true
        default: true
    relationships:
      - target: SourceSet
        cardinality: "1:1（main）"
        direction: "NullAwaySettings → SourceSet"
      - target: NullAwayProbe
        cardinality: "1:1"
        direction: "NullAwaySettings → NullAwayProbe（同じ値を渡す）"

  - name: DisabledCheck
    description: 直すのが妥当でないため、個別に無効にした Error Prone のチェック。
    attributes:
      - name: checkName
        type: string
        required: true
        unique: true
      - name: reason
        type: string
        required: true
      - name: recordedIn
        type: list<string>
        required: true
        allowed: [build.gradle.kts, docs/design-notes.md]
        constraints: "両方に記録する（BR3.2）"
    constraints: "0 件でもよい"

  - name: NullAwayProbe
    description: NullAway が効いていることを確かめる仕組み。違反用ソースと、比較用の正しいソースを、本体と同じ設定でコンパイルする JUnit のテスト。
    attributes:
      - name: violationSource
        type: string
        required: true
        constraints: "テストのリソースに置く。package-info.java（@NullMarked）とクラス 1 つで構成し、そのクラスのメソッド 1 つが非 null の戻り値に null を返す。テストとしてはコンパイルしない（BR2.4）"
      - name: controlSource
        type: string
        required: true
        constraints: "violationSource と同じ構成（package-info.java の @NullMarked、同じ名前のクラス）で、違いは同じメソッドが非 null の値を返すことだけ。テストの仕組みそのものが正しく動くことを確かめる（BR2.4）"
      - name: systemProperties
        type: list<string>
        required: true
        allowed: [filespace.nullaway.args, filespace.errorprone.path, filespace.probe.classpath]
        constraints: "どれかがなければテストを失敗させる"
      - name: expectedOutcome
        type: enum
        required: true
        allowed: [violation-reports-NullAway-error, control-compiles-cleanly]
    relationships:
      - target: SourceSet
        cardinality: "N:1（test）"
        direction: "NullAwayProbe → SourceSet"

  - name: FileAccessRule
    description: 利用側のアプリに配る ArchUnit ルール。基盤の外のクラスがファイル API に依存することを禁じる。
    attributes:
      - name: holderClass
        type: string
        required: true
        unique: true
        allowed: [cherry.filespace.archunit.FileSpaceArchRules]
      - name: constantName
        type: string
        required: true
        unique: true
        allowed: [NO_DIRECT_FILE_ACCESS]
      - name: modifiers
        type: string
        required: true
        allowed: [public static final]
      - name: description
        type: string
        required: true
        constraints: "違反メッセージに出る、ルールの説明文（BR4.5）"
      - name: allowEmptyShould
        type: boolean
        required: true
        default: true
        constraints: "検査対象が 0 件でも失敗しない（BR4.6）"
    relationships:
      - target: SourceSet
        cardinality: "1:1（testFixtures）"
        direction: "FileAccessRule → SourceSet"
      - target: AllowedPackage
        cardinality: "1:N（2 件）"
        direction: "FileAccessRule → AllowedPackage"
      - target: ForbiddenApi
        cardinality: "1:N"
        direction: "FileAccessRule → ForbiddenApi"

  - name: AllowedPackage
    description: ファイル API を使ってよい、基盤の本体のパッケージ。サブパッケージは含まない。
    attributes:
      - name: packageName
        type: string
        required: true
        unique: true
        allowed: [cherry.filespace, cherry.filespace.config]
      - name: matchMode
        type: enum
        required: true
        allowed: [exact]
        constraints: "完全一致。cherry.filespace.archunit などのサブパッケージは許可しない（BR4.2）"

  - name: ForbiddenApi
    description: 基盤の外で依存してはならないファイル API。
    attributes:
      - name: category
        type: enum
        required: true
        allowed: [files, java-io-file, channel, path-escape, file-system]
      - name: target
        type: string
        required: true
        unique: true
      - name: targetKind
        type: enum
        required: true
        allowed: [type, method]
        constraints: "type は型への依存すべて、method はそのメソッドの呼び出し（BR4.3）"
    values:
      - { category: files,        target: java.nio.file.Files,                          targetKind: type }
      - { category: java-io-file, target: java.io.File,                                 targetKind: type }
      - { category: java-io-file, target: java.io.FileInputStream,                      targetKind: type }
      - { category: java-io-file, target: java.io.FileOutputStream,                     targetKind: type }
      - { category: java-io-file, target: java.io.FileReader,                           targetKind: type }
      - { category: java-io-file, target: java.io.FileWriter,                           targetKind: type }
      - { category: java-io-file, target: java.io.RandomAccessFile,                     targetKind: type }
      - { category: channel,      target: java.nio.channels.FileChannel,                targetKind: type }
      - { category: channel,      target: java.nio.channels.AsynchronousFileChannel,    targetKind: type }
      - { category: path-escape,  target: "java.nio.file.Path#toFile()",                targetKind: method }
      - { category: path-escape,  target: "java.nio.file.Path#toRealPath(LinkOption...)", targetKind: method }
      - { category: file-system,  target: java.nio.file.FileSystems,                    targetKind: type }
      - { category: file-system,  target: java.nio.file.spi.FileSystemProvider,         targetKind: type }

  - name: ViolationSample
    description: ルールが違反を検出することを確かめるための、テスト専用のサンプルクラス。基盤のパッケージの外に置く。
    attributes:
      - name: packageName
        type: string
        required: true
        allowed: [cherry.filespace.archunit.samples]
      - name: coversCategory
        type: enum
        required: true
        allowed: [files, java-io-file, java-io-file-param-only, channel, path-escape, file-system, allowed-path-only]
      - name: expectViolation
        type: boolean
        required: true
        constraints: "allowed-path-only だけ false、ほかは true"
    relationships:
      - target: SourceSet
        cardinality: "N:1（test）"
        direction: "ViolationSample → SourceSet"
      - target: ForbiddenApi
        cardinality: "N:0..1（分類）"
        direction: "ViolationSample → ForbiddenApi"
        constraints: "allowed-path-only だけは対応する ForbiddenApi を持たない"
```

## まとめ

- ソースセットは 3 つ（main、testFixtures、test）です。Error Prone はすべてに掛け、NullAway は main だけに掛けます。
- null の契約は、2 つのパッケージ（NullnessScope）の `@NullMarked` と、null を取りうる箇所（NullableSite）の `@Nullable` で表します。
- NullAway の設定（NullAwaySettings）は 1 か所で定義し、本体のコンパイルと効き目の確認（NullAwayProbe）で共有します。
- 配るルール（FileAccessRule）は定数 1 つです。許可するパッケージ（AllowedPackage）は完全一致の 2 つで、禁止する API（ForbiddenApi）は 5 分類 13 件です。
- 検出の確認には、分類ごとの違反用サンプル（ViolationSample）と、違反しないサンプル 1 つを使います。
