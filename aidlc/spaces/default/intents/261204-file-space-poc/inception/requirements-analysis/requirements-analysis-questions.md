# Requirements Analysis — 確認事項

このプランでは要件定義の次がすぐ実装（Code Generation）なので、実装前に決めておくべき点だけを確認します。仕様書 7.2 で「PoC を通じて確定させる」とされた設計判断も、方針をここで仮決めします。PoC の結果を見て変える可能性は残ります。各問には私の推奨（Recommended）と理由を付けています。

## Q1. [開発者] `..` と先頭 `/` の扱い

仕様書 6.1 と 7.2 で未決の点です。`a/../b` のように領域内に収まる `..` を許すかどうかで、`SpacePath` の正規化ロジックとテストケースが変わります。

A. 領域内に収まる `.` / `..` は正規化して許可し、先頭 `/` は取り除いて領域ルートからの相対パスとして扱う
B. `..` を 1 つでも含めば拒否し、先頭 `/` も拒否する。`.` だけの要素と空要素（`a//b`）も拒否する — (Recommended) 判定が単純で抜け道が生まれにくく、`..` を使う正当な必要はファイル操作基盤ではまれなため
C. 領域内に収まる `.` / `..` は正規化して許可し、先頭 `/` は拒否する
D. PoC で A と B の両方を実装し、比較してから決める
X. Other (please specify)

[Answer]: B

## Q2. [開発者] 例外の分類

仕様書 7.2 で未決の点です。呼び出し側（Web・バッチ）がどの粒度で例外を捕まえるかに影響します。

A. 共通の基底 `SpaceException`（非チェック例外）の下に、`InvalidSpacePathException`（パス不正）、`SpaceAccessDeniedException`（権限違反・領域外）、`SpaceIoException`（I/O エラー、原因の `IOException` を保持）を置く — (Recommended) まとめて捕まえることも種類別に捕まえることもでき、仕様書の例とも一致するため
B. 共通の基底を持たない 3 つの独立した非チェック例外にする
C. 独自例外を作らず、標準の `IllegalArgumentException` / `SecurityException` / `UncheckedIOException` を使う
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q3. [開発者] 別ファイルシステム間の `move`

仕様書 7.2 で未決の点です。マウントポイントが異なる基底ディレクトリ間の移動は、OS の rename が使えず失敗します。

A. まずアトミックな移動を試し、別ファイルシステムで失敗したら「コピー → 元を削除」に切り替える。コピー途中で失敗したら宛先の作りかけを削除する。元の削除に失敗したら宛先は残したまま例外を出す — (Recommended) 実運用の SFTP 連携で起こりうる構成に対応でき、失敗時にデータを失わないため
B. 別ファイルシステム間の `move` は例外で拒否し、`copy` と `delete` の組み合わせを呼び出し側に任せる
C. アトミックな移動を試さず、常に「コピー → 元を削除」で行う
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [プロダクト] オーバーヘッド計測の合否基準

成功基準 3（境界検証のオーバーヘッドを計測・記録する）には許容値がありません（前ステージのレビュー指摘）。

A. 計測・記録のみで、許容値は設けない（結果を見て採否を判断する材料にする） — (Recommended) PoC の目的は判断材料を得ることで、根拠のない閾値を先に決めるよりよいため
B. 素の `java.nio.file.Files` での同じ操作と比べ、一定の倍率以内であることを合格条件にする（倍率を指定してください）
C. 1 操作あたりの絶対時間を合格条件にする（時間を指定してください）
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q5. [開発者] 設定の読み込み

仕様書 4.2 の例は YAML ですが、Spring Boot 統合は対象外です。設定をどう与えるかで、外部ライブラリの要否が変わります。

A. YAML ファイルを YAML ライブラリ（SnakeYAML 等）で読み込む — (Recommended) 仕様書の設定例をそのまま検証でき、許可ルールの自動展開も「設定ロード時」に確かめられるため
B. YAML は読まず、Java コードで設定オブジェクトを組み立てる（外部ライブラリなし）
C. A と B の両方に対応する（設定オブジェクトを Java で組み立てられ、YAML からも生成できる）
D. Not yet defined
X. Other (please specify)

[Answer]: B

## Q6. [開発者] 対象の Java バージョン

仕様書は「Java 21+ / 25 想定」です。`ScopedValue` は Java 21 ではプレビュー機能で、Java 25 で正式機能になりました。この環境には Java 25 が入っています。

A. Java 25 のみを対象にする — (Recommended) `ScopedValue` を正式機能として使え、プレビュー用のコンパイル・実行オプションが不要なため
B. Java 21 でも動くようにする（プレビュー機能を有効にしてビルドする）
C. Java 21 と 25 の両方でビルド・テストする
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- パスの扱い（Q1）：`..` を 1 つでも含む、先頭が `/`、`.` だけの要素、空要素（`a//b`）のいずれかに当たる相対パスは拒否する
- 例外の分類（Q2）：非チェック例外の共通基底 `SpaceException` の下に、`InvalidSpacePathException`（パス不正）、`SpaceAccessDeniedException`（権限違反・領域外）、`SpaceIoException`（I/O エラー）を置く
- 別ファイルシステム間の move（Q3）：アトミックな移動を試し、失敗したら「コピー → 元を削除」に切り替える。コピー失敗時は宛先の作りかけを削除し、元の削除失敗時は宛先を残して例外を出す
- オーバーヘッド計測（Q4）：計測・記録のみで、許容値は設けない
- 設定（Q5）：YAML は読まず、Java コードで設定オブジェクト（baseDir・領域・許可ルール）を組み立てる。許可ルールの自動展開は設定オブジェクトの構築時に行う。外部ライブラリは使わない
- Java バージョン（Q6）：Java 25 のみを対象にする

- Looks correct
- Request changes

[Answer]: Looks correct
