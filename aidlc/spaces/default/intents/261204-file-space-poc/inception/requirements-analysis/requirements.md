# 要件定義：領域ベース・ファイル操作基盤 PoC

## 出典

- 意図ステートメント（intent-statement）：`aidlc/spaces/default/intents/261204-file-space-poc/ideation/intent-capture/intent-statement.md`
- 仕様書（初期説明文）：`aidlc/spaces/default/intents/261204-file-space-poc/project-description.json`。以下「仕様書 n.n」はこの文書の節番号を指す。
- 本ステージの確認事項：`requirements-analysis-questions.md`（以下 RA-Q1〜Q6）

## 1. 意図の分析

- 既存アプリのディレクトリトラバーサル脆弱性（またはその指摘）に対応するため、領域外へのアクセスを構造的に排除するファイル操作基盤が成り立つかを確かめる（intent-statement の Problem Statement / Initiative Trigger）。
- 利用者も採否の判断者も本人のみ。PoC の成果は、採否を判断する材料（自動テストの結果、設計判断の結論、オーバーヘッドの計測値）である（intent-statement の Target Customer / Success Metrics）。
- 成功基準は intent-statement の Success Metrics 1〜3 をそのまま引き継ぐ。それぞれ FR10・NFR1・NFR2 に対応する。

## 2. 機能要件

### FR1 領域内パス（`SpacePath`）の検証と正規化（仕様書 2.2 / 6.1、RA-Q1）

- **FR1.1** 相対パスは `/` 区切りの要素列として扱う。空文字は領域ルートを表す。
- **FR1.2** 次のいずれかに当たる相対パスは `InvalidSpacePathException` で拒否する。
  - `..` の要素を含む
  - 先頭が `/`
  - `.` だけの要素を含む
  - 空要素を含む（`a//b`、末尾の `/`）
  - バックスラッシュ（`\`）または NUL 文字を含む（RA-Q1 の厳格な方針から導出。OS によって区切り文字や終端として解釈されうるため）
- **FR1.3** `SpacePath#resolve(child)` は child に FR1.2 と同じ検証を適用し、結合した `SpacePath` を返す。
- **FR1.4** `SpacePath#parent()` は領域ルートでは空を返し、それ以外では 1 つ上の `SpacePath` を返す。`fileName()` は末尾の要素名を返し、領域ルートでは空文字を返す。
- **FR1.5** `SpacePath` は値オブジェクトであり、同じ `Space` と同じ相対パスを持つものは等しい（`equals` / `hashCode`）。
- **受け入れ条件**：`../a`、`a/../b`、`/a`、`./a`、`a//b`、`a/`、`a\b` がそれぞれ拒否され、`a/b/c` は受理されて `parent()` が `a/b`、`fileName()` が `c` になる。

### FR2 領域と実行コンテキスト（仕様書 2.1 / 3）

- **FR2.1** 機能IDは `ExecutionContext.FUNCTION_ID`（`ScopedValue<String>`）から取得する。
- **FR2.2** `currentSpace()` は現在の機能IDの `FunctionSpace` を返す。機能IDが束縛されていない場合、または設定に存在しない機能IDの場合は `SpaceAccessDeniedException` を投げる。
- **FR2.3** `space(functionId)` は設定に存在する機能IDの `FunctionSpace` ハンドルを返す。存在しない場合は `SpaceAccessDeniedException` を投げる。ハンドルの取得自体は権限を与えない（操作時に FR3 で判定する）。
- **FR2.4** `createTempSpace()` は呼ぶたびに新しい一時領域を払い出す。実体は `@temp` 領域のルート配下に一意な名前のディレクトリとして作成する。1 つの `FileSpaceManager` で複数作成できる。
- **FR2.5** `FileSpaceManager#close()` は、そのインスタンスが払い出した一時領域をすべて配下ごと削除する。機能ID領域は削除しない。2 回目以降の `close()` は何もしない。一部の削除に失敗しても残りの削除を試み、最後に `SpaceIoException` を投げる。
- **FR2.6** `close()` 後の操作は `SpaceAccessDeniedException` で拒否する。

### FR3 アクセス制御（仕様書 5.1）

「自領域」とは、現在の機能IDの機能ID領域と、この `FileSpaceManager` が払い出した一時領域を指す。別のインスタンスが払い出した一時領域、または同じ ID を手で組み立てた `TempSpace` は自領域ではない。

- **FR3.1** 直接操作（`newInputStream`、`newOutputStream`、`createDirectories`、`delete`）は自領域に対してのみ許可し、それ以外は `SpaceAccessDeniedException` で拒否する。
- **FR3.2** `listFiles` は自領域に対して許可する。他の機能ID領域 X に対しては、自領域と X の間に（向きを問わず）`copy` または `move` の有効な許可ルールがある場合にだけ許可する。それ以外は拒否する。
- **FR3.3** `copy` / `move` は、送信元または送信先の少なくとも一方が自領域であり、かつ FR3.4 のとおり許可される場合にだけ実行する。どちらも自領域でない場合（無関係な第3領域同士）は拒否する。
- **FR3.4** 許可の判定は `(送信元領域ID, 送信先領域ID, 操作)` が許可テーブルに含まれるかで行う。一時領域の領域IDは `@temp` とみなす。同じ自領域の中での `copy` / `move` は常に許可する。
- **FR3.5** 自動生成された `@temp` ⇔ 機能ID領域 のルールは、その機能ID領域が現在の機能IDと一致するときだけ有効とする（仕様書 5.2-2）。

### FR4 ファイル操作（仕様書 3）

- **FR4.1** `listFiles(dir)` は dir の直下の要素を、名前の昇順で `SpaceEntry`（`SpacePath`、種別 `FILE` / `DIRECTORY`、ファイルはバイト数・ディレクトリは 0）のリストとして返す。dir が存在しない場合、またはディレクトリでない場合は `SpaceIoException` を投げる。
- **FR4.2** `newInputStream(file)` はファイルの読み込みストリームを返す。
- **FR4.3** `newOutputStream(file, overwrite)` はファイルの書き込みストリームを返す。`overwrite` が false で既にファイルがある場合は `SpaceIoException` を投げる。親ディレクトリが存在しない場合は作成する。
- **FR4.4** `createDirectories(dir)` は途中のディレクトリを含めて作成する。
- **FR4.5** `delete(target)` はファイルを削除し、ディレクトリは配下ごと削除する。領域ルート自体の削除は、基底ディレクトリ直下の領域を含め、`SpaceAccessDeniedException` で拒否する（仕様書 6.3）。

### FR5 領域間の copy / move（仕様書 3 / 5、RA-Q3）

- **FR5.1** `copy(src, dst)` は src（ファイル、またはディレクトリなら配下ごと）を dst にコピーする。dst が既に存在する場合は `SpaceIoException` を投げる。dst の親ディレクトリが存在しない場合は作成する。
- **FR5.2** `move(src, dst)` は src を dst に移動する。まずアトミックな移動を試す。別ファイルシステムのためにアトミックな移動ができない場合は「コピー → 元を削除」に切り替える。
- **FR5.3** フォールバック中にコピーが失敗した場合は、宛先に作られた途中のファイル・ディレクトリを削除してから `SpaceIoException` を投げる。元の削除が失敗した場合は、宛先を残したまま `SpaceIoException` を投げる（データを失わない）。
- **FR5.4** 別ファイルシステムのフォールバックは、PoC 環境で異なるマウントポイントを用意できなくても検証できるよう、アトミックな移動の失敗を模擬して確かめる。

### FR6 設定と許可ルールの自動展開（仕様書 4 / 5.2、RA-Q5）

- **FR6.1** 設定は Java コードで組み立て、`record` で表す（設定全体・基底ディレクトリ・領域・許可ルールをそれぞれ `record` とし、入力の検証はコンパクトコンストラクタで行う。本人の指示による）。設定は次の 3 つからなる。
  - 基底ディレクトリ：名前と実パス
  - 領域：ID、基底ディレクトリ名、サブパス、一時領域かどうか
  - 許可ルール：送信元ID、送信先ID、操作の集合
- **FR6.2** アプリ単独用の基底ディレクトリ `app` を必須とする。なければ設定の構築時にエラーとする。連携用の基底ディレクトリは任意個とする。
- **FR6.3** サブパスに空文字を指定した領域は、基底ディレクトリ自体を領域ルートとする。空文字以外のサブパスは FR1.2 と同じ規則で検証する。
- **FR6.4** 一時領域（ID `@temp`）は 1 つだけ定義できる。存在しない基底ディレクトリを参照する領域、重複した領域ID、未定義の領域IDを参照する許可ルールは、設定の構築時にエラーとする。
- **FR6.5** 設定の構築時に、次の標準ルールを自動生成して、明示ルールと 1 つの許可テーブルにまとめる。同じ `(送信元, 送信先)` に明示ルールがある場合は明示ルールを優先する。
  - `@temp` ⇔ `@temp` の `copy` / `move`
  - `@temp` ⇔ 各機能ID領域 の `copy` / `move`
- **FR6.6** 各領域のルートディレクトリは、存在しなければ初期化時に作成する。基底ディレクトリ自体は存在していなければならない。

### FR7 例外の分類（仕様書 7.2、RA-Q2）

- **FR7.1** 非チェック例外の共通基底 `SpaceException` を設ける。
- **FR7.2** `InvalidSpacePathException`：相対パスが FR1.2 の規則に違反した。
- **FR7.3** `SpaceAccessDeniedException`：FR3 の権限違反、領域外への到達（FR8）、領域ルートの削除、閉じたインスタンスの操作、未定義の機能ID。
- **FR7.4** `SpaceIoException`：I/O エラー。原因の `IOException` を保持する。

### FR8 実パスによる境界検証（仕様書 6.2 / 6.3）

- **FR8.1** 各領域ルートの実パス（`toRealPath()`）を基準にする。操作対象を解決したパスは、必ず領域ルートの実パス配下になければならない。
- **FR8.2** 操作対象がまだ存在しない場合は、存在する最も近い親ディレクトリまでを実パスに解決し、残りのパスを結合してから境界を検証する。
- **FR8.3** シンボリックリンクをたどって領域外（親ディレクトリ、別の基底ディレクトリ、OS のシステム領域）に出る操作は、`SpaceAccessDeniedException` で拒否する。

### FR9 Web / バッチでの機能ID伝播の検証（仕様書 7.1、intent-statement の Initial Scope Signal）

- **FR9.1** Web：フレームワークを使わず、JDK 標準の HTTP サーバを仮想スレッドで動かす。リクエストごとに機能IDを `ScopedValue` に束縛して基盤を呼び、複数リクエストを同時に送っても各リクエストが自分の機能ID領域だけを操作することを確かめる。
- **FR9.2** バッチ：通常のスレッドで機能IDを束縛して基盤を呼び、同じ結果になることを確かめる。
- **FR9.3** どちらの場合も、1 回の処理で複数の一時領域を作り、`close()` ですべて消えることを確かめる。

### FR10 成果の文書化（intent-statement の Success Metrics 2 / 3、RA-Q4）

- **FR10.1** README に、使い方（設定の組み立て方、Web / バッチでの使い方）と、ビルド・テストの手順を書く。
- **FR10.2** 設計メモに、仕様書 7.2 の 3 つの設計判断（RA-Q1〜Q3 の結論）とその理由、FR11 / NFR2 の計測結果を書く。

## 3. 非機能要件

- **NFR1 トラバーサル耐性**（仕様書 7.1）：次の攻撃パターンがすべて拒否されることを自動テストで確かめる。
  - `../`
  - URL デコード後の `..`（`%2e%2e%2f` を呼び出し側でデコードして渡したもの）
  - 先頭 `/`
  - 領域外を指すシンボリックリンク（ファイル・ディレクトリの両方）
  - 他の機能ID領域への直接書き込み・削除
  - 無関係な第3領域間の転送
  - 他のインスタンスの一時領域への操作
  - 基底ディレクトリ直下の領域ルートの削除

  intent-statement の Success Metrics 1 の判定どおり、全テストで失敗 0 件を合格とする。
- **NFR2 オーバーヘッドの計測**（RA-Q4）：代表的な操作（小さなファイルの書き込み・読み込み・一覧・コピー）について、基盤経由と素の `java.nio.file.Files` の処理時間を同じ条件で計測し、計測条件（回数・ファイルサイズ・環境）と結果を設計メモに記録する。許容値は設けない。
- **NFR3 実行環境**（RA-Q6、プロジェクトのルール）：Java 25 のみを対象にする。ビルドには Gradle Wrapper を使い、プロジェクトのバージョンは 0.0.0 とする。
- **NFR4 依存**（RA-Q5）：本体（main）は JDK 以外のライブラリに依存しない。

## 4. 制約

- コア API は HTTP やバッチフレームワークに依存しない（仕様書 1）。
- 仕様書 3 のインターフェース定義（`Space`、`TempSpace`、`FunctionSpace`、`SpacePath`、`SpaceEntry`、`FileSpaceManager`、`ExecutionContext`）を基本とする。パッケージは `com.example.filespace`。
- 実際の SFTP サーバには接続しない。連携用の基底ディレクトリはローカルディレクトリで代用する（intent-statement の Initial Scope Signal）。

## 5. 前提

- テスト用のライブラリ（JUnit 等）はテストでのみ使う。NFR4 はこれを妨げない。理由：NFR4 の「外部ライブラリなし」は設定読み込み方法の回答（RA-Q5）に由来し、本体の依存を対象としているため。
- `ScopedValue` の束縛は、同じスレッド内の呼び出しにだけ伝わる。子スレッドへの引き継ぎ（`StructuredTaskScope`）は Java 25 でもプレビュー機能なので、PoC では扱わない。
- `FileSpaceManager` は処理単位（1 リクエスト、1 バッチ処理）ごとに作り、処理の終わりに `close()` する。設定はアプリ全体で共有する。
- シンボリックリンクの扱い：領域内を指すリンクは通常どおり操作できる。`delete` の対象がシンボリックリンクの場合は、リンク自体を削除し、リンク先はたどらない。

## 6. 対象外

- Spring Boot などのフレームワーク統合（DI・自動設定・Web フィルタ等）（intent-statement の Initial Scope Signal）
- 実際の SFTP サーバとの接続（intent-statement の Initial Scope Signal）
- YAML などの設定ファイルの読み込み（RA-Q5）
- Java 21 への対応（RA-Q6）
- 子スレッドへの機能IDの引き継ぎ（前提を参照）
- 性能の合否判定（NFR2 は計測と記録のみ）

## 7. 未解決事項

- PoC 成功後に何を判断するか（既存アプリへの適用可否など）は、PoC の結果を見て本人が決める。設計メモに、判断に使える材料をまとめる（前ステージのレビュー指摘 R-04 を受けたもの）。
