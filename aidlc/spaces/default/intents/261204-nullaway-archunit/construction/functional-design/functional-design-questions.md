# Functional Design — 確認事項

要件定義（`requirements.md`）でほとんどが決まっています。そこで、設計で決めきれない点と、要件定義のレビューで「設計で決める」とした 2 点（R-08、R-09）のうち、本人の判断が要る点だけを確認します。各問には私の推奨（Recommended）と理由を付けています。

## Q1. [アーキテクト] ルールの置き場所と名前

利用側のアプリが参照するルールの、クラスと定数の名前です。名前は公開 API になります。

A. `cherry.filespace.archunit.FileSpaceArchRules` クラスの定数 `NO_DIRECT_FILE_ACCESS` — (Recommended) 基盤のパッケージの下にまとまり、ArchUnit 用だと名前から分かるため。`cherry.filespace.archunit` は、ルールが許可する本体の 2 パッケージ（`cherry.filespace`、`cherry.filespace.config`）には含まれない。そのため、ルールのクラス自身もルールの対象になり、例外扱いが要らない。
B. `cherry.filespace.FileSpaceRules` クラスの定数 `FILE_ACCESS_ONLY_VIA_FILE_SPACE`（本体と同じパッケージ名を testFixtures で使う）
C. 名前を指定する（Other に書いてください）
X. Other (please specify)

[Answer]: A

補足（本人の確認への回答）：ルールのクラスは `src/test/java` ではなく `src/testFixtures/java` に置く（利用側に配るため。FR4.1）。このリポジトリに当てるテストと違反用のサンプルは `src/test/java` に置く。

## Q2. [開発者] NullAway が効いていることを自動で確かめる方法（FR2.4、レビュー指摘 R-09）

違反を含むソースをわざとコンパイルし、「NullAway のエラーで失敗する」ことを確かめます。Gradle の普通のコンパイルタスクは失敗するとビルドが止まるので、「失敗を期待する」仕組みが要ります。あわせて、本体と同じ NullAway の設定を使うことを保証する必要があります（R-09）。

A. JUnit のテストの中で、JDK のコンパイラ API（`javax.tools.JavaCompiler`）に Error Prone と NullAway を組み込んで、違反用のソース（テストのリソース）をコンパイルする。NullAway のエラーが報告されることを確かめる。NullAway の設定値は `build.gradle.kts` の 1 か所で定義し、本体のコンパイルとこのテストの両方に同じ値を渡す（テストにはシステムプロパティで渡す）。 — (Recommended) 普段の `./gradlew test`（`check`）でそのまま動き、失敗を期待する特殊な Gradle タスクが要らないため。設定を 1 か所に集めることで、本体とテストで設定がずれる心配（R-09）もなくなるため。
B. Gradle に専用のソースセットとタスクを作る。違反用のソースを本体と同じ設定でコンパイルし、その失敗をタスクの中で捕まえて「成功」に読み替える。
C. Gradle TestKit で小さな別プロジェクトをビルドし、その失敗を確かめる。
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- ルールの置き場所と名前（Q1）：`src/testFixtures/java` の `cherry.filespace.archunit.FileSpaceArchRules` クラスに、定数 `NO_DIRECT_FILE_ACCESS` を 1 つ置く。このパッケージは許可する 2 パッケージの外なので、ルールのクラス自身もルールの対象になる。このリポジトリに当てるテストと違反用のサンプルは `src/test/java` に置く。
- NullAway の効き目の確認（Q2）：JUnit のテストで JDK のコンパイラ API に Error Prone と NullAway を組み込み、違反用のソース（テストのリソース。テストとしてはコンパイルしない）をコンパイルして、NullAway のエラーが出ることを確かめる。NullAway の設定値は `build.gradle.kts` の 1 か所で定義し、本体のコンパイルとこのテストに同じ値を渡す。`./gradlew check`（test）で毎回動く。FR2.4 の「Gradle のタスク」は、この JUnit のテストで満たす。
- 要件定義のレビューで残った 2 点の扱い（本人の判断は不要なため、設計で次のとおり決める）：
  - R-08：README の使い方の例では、`ImportOption.DoNotIncludeTests` で利用側のテストのクラスを除外して取り込む。
  - R-09：上の Q2 のとおり、設定を 1 か所に集めて共有する。

- Looks correct
- Request changes

[Answer]: Looks correct
