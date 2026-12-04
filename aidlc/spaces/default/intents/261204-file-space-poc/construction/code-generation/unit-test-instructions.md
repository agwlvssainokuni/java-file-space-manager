# 単体テストの手順

## テスト環境

- フレームワーク：JUnit 5（`org.junit:junit-bom:5.13.4` の `junit-jupiter`）。テスト依存としてのみ使う。本体（main）は JDK 以外に依存しない。
- 実行環境：Java 25（Gradle のツールチェーンで指定）、Gradle Wrapper（Gradle 9.9.0）。
- 設定：`build.gradle.kts` の `tasks.test { useJUnitPlatform() }`。

## 実行方法

この作業は Unit に分かれていない（作業全体が 1 つ）。そのため、このプロジェクトのテストすべてが対象になる。コマンドはリポジトリのルートで、書かれたとおりに実行する。

```bash
./gradlew test --tests 'com.example.filespace.*'
```

特定のテストクラスだけを実行する場合：

```bash
./gradlew test --tests 'com.example.filespace.TraversalAttackTest'
```

オーバーヘッドの計測（テストではない。結果を設計メモに記録する）：

```bash
./gradlew benchmark
```

## 期待するカバレッジ

- `poc` プランにはカバレッジの下限がない。テスト量の目安は Minimal で、要件（FR1〜FR9、NFR1）ごとに 1 件以上、各コンポーネントに正常系 1 件以上とする。
- 要件 NFR1 のトラバーサル攻撃パターンは、1 パターンにつき 1 件以上のテストで確かめる。

## モック・スタブの方針

- ファイルシステムはモックせず、JUnit の `@TempDir` で作る実際のディレクトリを使う。シンボリックリンクも実際に作る。
- 別ファイルシステム間の move（FR5.2〜FR5.4）は、PoC 環境では異なるマウントポイントを用意できない。パッケージ内の差し替え口 `AtomicMover` に、`AtomicMoveNotSupportedException` を投げる実装を渡して模擬する。
- 「元の削除の失敗」と「コピーの失敗」も、同じ差し替え口や読み取り専用の属性で模擬する。
- 検証を経ない不正な `SpacePath`（レビュー指摘 R-01 の回帰テスト）は、`SpacePath` が sealed で外から実装できない。そのため、テストと同じパッケージから、検証を省いた生成口を使って作る。この生成口はパッケージ内に限り、公開 API には出さない。
- FIFO（R-02 の回帰テスト）は、POSIX 環境で `mkfifo` コマンドが使えるときだけ作り、使えなければ `assumeTrue` でスキップする。

## テストデータ

- 各テストは `@TempDir` の下に `app`、`sftp-partner-a`、`sftp-partner-b` の 3 つの基底ディレクトリを作る。仕様書 4.2 と同じ構成（`@temp`、`FUNC_INGEST`、`FUNC_SFTP_A_ROOT`（基底ディレクトリ直下）、`FUNC_SFTP_B_OUT`、同じ許可ルール）を組み立てる。
- テスト同士でディレクトリを共有しない。後片付けは `@TempDir` に任せる。
