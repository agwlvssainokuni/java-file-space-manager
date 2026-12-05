# コード作成のまとめ：SpacePath の拡張子メソッドと、FileSpaceManager の全部読む・全部書くメソッド

承認された計画（`code-generation-plan.md`）の Step 1〜8 を、すべて実行しました。変更のあったステップごとにコミットしています（`86fe041`〜`f33df82`、7 件）。

## 作成・変更したファイル

- 作成：`src/test/java/cherry/filespace/BytesOperationsTest.java`（14 件。ライセンスヘッダ付き）
- 変更：
  - `src/main/java/cherry/filespace/SpacePath.java`：default メソッド `extension()` / `baseName()` を追加
  - `src/main/java/cherry/filespace/FileSpaceManager.java`：抽象メソッド `readAllBytes` / `write` を追加
  - `src/main/java/cherry/filespace/DefaultFileSpaceManager.java`：2 つのメソッドを実装し、検査の共通化と上限まで読む処理を追加
  - `src/test/java/cherry/filespace/SpacePathTest.java`：テストを 2 つ追加（既存のテストは変えていない）
  - `README.md`：新しい節「全部読む・全部書く・拡張子の取り出し」（FR5.2）
  - `docs/design-notes.md`：新しい 14 章（14.1〜14.7）（FR5.3）

## 主な実装の判断

- **`extension()` / `baseName()`（FR1、FR2）**：
  - `SpacePath` の default メソッドにした。`SpacePath` は sealed なので、利用側への影響はない。
  - `fileName()` の `lastIndexOf('.')` が 0 以下か末尾なら、拡張子は空文字とする。
  - `baseName()` は、拡張子が空なら `fileName()` を、そうでなければ最後のドットより前を返す。
- **`readAllBytes` の検査（FR3.2）**：`newInputStream` と共通の private メソッド 2 つにまとめた。外から見た振る舞いとメッセージは変えていない（要件 §4）。
  - `resolveReadable`：自領域で、実パスが領域内であることを確かめる。
  - `requireRegularFile`：属性を読み、通常のファイルであることを確かめる。
- **上限（FR3.3、計画で決めること 4）**：
  - 定数は `MAX_READ_BYTES = Integer.MAX_VALUE - 8`。
  - 公開の `readAllBytes(file)` は、パッケージ内の `readAllBytesUpTo(file, limit)` に定数を渡す。
  - 属性の大きさが上限を超えていれば、読まずに `SpaceIoException` にする。原因には、理由を書いた `IOException` を付ける。
- **上限まで読む処理**：パッケージ内の `static byte[] readUpTo(InputStream, int limit)`。
  - `readNBytes(limit)` で読み、そのあとさらに 1 バイト読めれば `IOException` にする。呼び出し側で `SpaceIoException` に包む。
  - 上限 + 1 バイトまでしか読まず、`limit + 1` の計算の桁あふれも起きない。
- **`write`（FR4、計画で決めること 1・3）**：
  - 最初に `Objects.requireNonNull(data)` を行い、そのあと `newOutputStream` と同じ検査を行う。
  - 新しい private メソッド `writeAtomically` で書く。
    - 同じディレクトリに一時名（`RESERVED_PREFIX + UUID`）を `CREATE_NEW`・`WRITE`・`NOFOLLOW` で作って書く。
    - `overwrite=false`：既存の `installFile` で確定する。最終名があれば `SpaceIoException`（「既にファイルがあります」）。
    - `overwrite=true`：`AtomicMover` の移動で置き換える。標準の `ATOMIC_MOVE` は既存のファイルを置き換える。失敗したら `SpaceIoException` にし、アトミックでない書き方には切り替えない。
    - 失敗したら一時名を消す（`deleteIfExists`）。消すのに失敗した例外は、元の例外の suppressed に足す（コピーと同じ形）。
    - `fsync` はしない。
- **新しい型**：作っていない（計画にない要素を足さないため）。

## 無効にしたチェックと `@SuppressWarnings`

- 無効にした Error Prone のチェック：なし
- `@SuppressWarnings`：なし
- 検査の設定（`-Werror`、NullAway、Spotless、ArchUnit）は変えていない。

## テストの結果

ワークスペースのルートで実行した（依存はローカルのキャッシュにあるので `--offline`）。

| コマンド | 結果 |
|---|---|
| `./gradlew test --offline`（Step 1、変更前） | 203 件合格 |
| `./gradlew test --offline --tests 'cherry.filespace.SpacePathTest'` | 49 件合格（新規 11 件を含む） |
| `./gradlew test --offline --tests 'cherry.filespace.BytesOperationsTest'` | 14 件合格 |
| `./gradlew clean build --offline --warning-mode all`（Step 8） | 成功。警告なし。228 件合格、スキップ 0。Spotless と ArchUnit も合格 |
| `./gradlew test --offline --tests 'cherry.filespace.SpacePathTest' --tests 'cherry.filespace.BytesOperationsTest'`（テスト手順書のコマンド） | 成功（作成者と、この段階のまとめのときの 2 回） |
| `./gradlew dependencies --offline --configuration runtimeClasspath -q` | `org.jspecify:jspecify:1.0.0` だけ（NFR3） |

- 互換性（NFR2）：`git diff 9804759 HEAD -- src/main` で消えた行は、`newInputStream` の中身を共通のメソッドにまとめ直した部分だけ。既存の公開メソッドのシグネチャは変わっていない。
- 書いたが実行していないテスト：なし。

## 計画との違い

1. **テストの件数**：計画では新規 16 件（合計 219 件）としていたが、実際は新規 25 件（合計 228 件）になった。計画は値の表の `@ParameterizedTest` を 1 件と数えていたが、実行時には表の 10 行が 10 件に展開されるためである。テストの中身は計画どおり。
2. **一時名の削除に失敗したときの文言**：`overwrite=false` で、ハードリンクで確定したあとに一時名を消せなかった場合の話である。このとき既存の `installFile` が投げる `SpaceIoException` には、コピーと同じ「コピー先は完成しましたが…」という文言が出る。既存の付け替えをそのまま使うと計画で決めたことによる。design-notes の 14.6 に既知の限界として書いた。
