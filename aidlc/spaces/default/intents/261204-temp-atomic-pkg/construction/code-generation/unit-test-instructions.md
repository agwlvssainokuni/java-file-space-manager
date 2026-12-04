# 単体テストの手順

## テスト環境

- フレームワーク：JUnit 5（`org.junit:junit-bom:5.13.4` の `junit-jupiter`）。テスト依存としてのみ使う（既存のまま）。
- 実行環境：Java 25（Gradle のツールチェーン）、Gradle Wrapper（Gradle 9.9.0）。
- 設定：`build.gradle.kts` の `tasks.test { useJUnitPlatform() }`（既存のまま）。

## 実行方法

この作業は Unit に分かれていない（作業全体が 1 つ）。そのため、このプロジェクトのテストすべてが対象になる。パッケージ名の変更後のパッケージで絞り込む。コマンドはリポジトリのルートで、書かれたとおりに実行する。

```bash
./gradlew test --tests 'cherry.filespace.*'
```

今回の変更の回帰テストだけを実行する場合：

```bash
./gradlew test --tests 'cherry.filespace.TempSpacePermissionTest' --tests 'cherry.filespace.AtomicCopyTest'
```

## 期待するカバレッジ

- `bugfix` プランにはカバレッジの下限がない。要件ごとに 1 件以上のテストを付ける（Minimal）。bugfix の下限として、変更点ごとの回帰テストを付け、既存のテストをすべて合格のまま保つ。
- 要件の受け入れ条件（FR1.3、FR1.4、FR1.5、FR1.7、FR2.2、FR2.4、FR2.7、FR2.8）は、それぞれ 1 件以上のテストで確かめる。

## モック・スタブの方針

- ファイルシステムはモックせず、JUnit の `@TempDir` で作る実際のディレクトリを使う（既存のまま）。
- ハードリンクの作成は、パッケージ内の差し替え口 `LinkCreator` で例外（`UnsupportedOperationException` / `FileAlreadyExistsException`）を投げさせて模擬する。
- 付け替え直前の割り込みは、`AtomicMover`（またはハードリンクの差し替え口）の中で、最終名に別のファイルを作ってから本来の処理を呼ぶ形で模擬する。
- 別ファイルシステムの move は、既存のテストと同じく `AtomicMover` に `AtomicMoveNotSupportedException` を投げさせて模擬する。
- コピーの途中の失敗は、配下のファイルを読み取り不可にして模擬する。POSIX でない環境や root で実行した場合は、`assumeTrue` でスキップする（既存の方針と同じ）。

## テストデータ

- 既存の `TestConfigs` / `SpaceTestSupport` の構成（`app`、`sftp-partner-a`、`sftp-partner-b` の 3 つの基底ディレクトリと、仕様書 4.2 の領域・許可ルール）を使う。
- 許可ルールから `@temp` のルールを取り除く必要があれば、テスト用の設定を直す（FR1.7 で、その設定は構築できなくなるため）。
