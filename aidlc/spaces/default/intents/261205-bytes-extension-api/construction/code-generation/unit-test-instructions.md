# テストの手順：SpacePath の拡張子メソッドと、FileSpaceManager の全部読む・全部書くメソッド

## テストの仕組みと設定

- 既存の JUnit 5（`org.junit:junit-bom:5.13.4`）と、`build.gradle.kts` の `tasks.test` の設定をそのまま使う。新しい依存は加えない。
- テストのあとには、カバレッジの報告（JaCoCo）が自動で作られる。下限はない。
- 新しいテストのファイルにも、Spotless のライセンスヘッダが要る（`./gradlew spotlessApply` で付けられる）。

## この作業のテストの動かし方

ワークスペースのルートで、そのまま実行する。

```bash
./gradlew test --offline --tests 'cherry.filespace.SpacePathTest' --tests 'cherry.filespace.BytesOperationsTest'
```

- `SpacePathTest`：既存のテストと、この作業で足す 2 件（拡張子の表、領域ルート）
- `BytesOperationsTest`：この作業で作る 14 件（全部読む 7 件、全部書く 7 件）

既存の 203 件がすべて合格のままであることは、Build and Test が `./gradlew clean build` で全体を動かして確かめる。

## 期待する網羅の目安

- テスト戦略は Minimal。要件ごとに 1 件以上のテストを置く。

| 要件 | テスト |
|---|---|
| FR1・FR2 | 値の表の `@ParameterizedTest`、領域ルートのテスト |
| FR3 | 正常 2 件、例外 4 件、上限 1 件 |
| FR4 | 正常 3 件、上書き 1 件、例外 2 件、確定の失敗 1 件 |

- カバレッジの下限はない（今の値は行 92.1%）。

## モックとスタブ

- モックのライブラリは使わない。
- 付け替えの失敗は、パッケージ内の `FileSpaces#openManager(AtomicMover, LinkCreator)` に、例外を投げる `AtomicMover` を渡して起こす（既存の `AtomicCopyTest` と同じ方法）。
- 上限の超過は、`DefaultFileSpaceManager` のパッケージ内のメソッドに小さな上限を渡して確かめる。2GB のファイルは作らない。

## テストのデータ

- JUnit の `@TempDir` に、テスト用の基底ディレクトリを作る（既存の `TestConfigs` と `SpaceTestSupport` を使う）。
- バイナリの内容には、0〜255 のすべてのバイト値を含む配列を使う。
- シンボリックリンクのテストは、既存のテストと同じく、作れない環境では飛ばす。
