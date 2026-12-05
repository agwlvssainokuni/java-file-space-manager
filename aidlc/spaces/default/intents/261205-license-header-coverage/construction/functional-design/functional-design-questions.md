# Functional Design — 確認事項

要件定義（`requirements.md`）でほとんどが決まっています。ほかの技術的な点は、設計の中で理由を添えて決めます。
- `package-info.java` を壊さない区切りの設定
- 年の照合（Spotless の `$YEAR`）
- ヘッダの文面を 1 か所で定義すること

本人の判断が要る点だけを確認します。推奨（Recommended）と理由を付けています。

## Q1. [開発者] カバレッジの計測の対象（JaCoCo のエージェント）

JaCoCo は、テストの JVM が読み込むクラスに計測の仕掛けを入れます。`NullAwayProbeTest` はテストの中で javac・Error Prone・NullAway を動かします。そのため、何も絞らないと、これらの大きなライブラリにも仕掛けが入り、テストが遅くなる見込みです（コード知識ベースの所見 C-1）。報告に載るのは main だけなので、どちらでも数値は変わりません。

A. 最初から、計測の対象を `cherry.filespace` のパッケージ（サブパッケージを含む）に絞る。 — (Recommended) 報告に要るのは main のクラスだけで、ほかに仕掛けを入れても得るものがないため。テストの遅れと、ライブラリの中での思わぬ不具合を避けられるため。設定は 1 行で済む。
B. 既定のまま（すべてのクラスに仕掛けを入れる）にする。所要時間が 2 倍を超えたときだけ絞る（NFR4）。
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- 計測の対象（Q1）：JaCoCo のエージェントが仕掛けを入れるクラスを、最初から `cherry.filespace` のパッケージ（サブパッケージを含む）に絞る。報告は main だけ（要件 FR3.2）なので、数値には影響しない。
- 設計で決める技術的な点（本人の判断は不要）：
  - `package-info.java` の Javadoc と `@NullMarked` を残すように、ヘッダの区切りを設定する。
  - 年は Spotless の `$YEAR` で照合し、どの 4 桁の年でも受け入れる。
  - ヘッダの文面は `build.gradle.kts` の 1 か所で定義し、Java と Kotlin スクリプトで共有する。

- Looks correct
- Request changes

[Answer]: Looks correct
