# コード品質の評価

## 総評

| 観点 | 評価 | 根拠 |
|------|:---:|------|
| 命名の明確さ | good | 型・メソッド名が役割を表す。日本語 Javadoc が全公開型にある |
| 関数の大きさ | fair | ほとんどは短いが、`DefaultFileSpaceManager`（494 行）に判定・解決・ツリー操作が集まっている |
| エラー処理 | good | 境界で `IOException` を `SpaceIoException` に包む。失敗時の後始末（`copyTree`、`close()`）で抑制例外も保持 |
| テストの有無 | good | 主要経路・攻撃パターン・失敗模擬・伝播にテストがある |
| 重複 | fair | `deleteTree` が本体と `OverheadBenchmark` に、`assertOnlyOwnResults` が Web / バッチの両テストにある |
| 死んだコード | good | 目立つものはない |

## テスト

- 枠組み：JUnit 5。`@TempDir` と実際のシンボリックリンク・FIFO・POSIX 権限を使う結合寄りの単体テスト。POSIX 以外や root 実行では `assumeTrue` でスキップするテストがある
- カバレッジ計測の設定はない（JaCoCo なし）。カバレッジの数値は不明

| テストクラス | 対象 |
|------|------|
| `SpacePathTest` | FR1：パスの検証と操作 |
| `ExecutionContextTest` | FR2：機能IDと領域ハンドル、閉じた後の拒否 |
| `TempSpaceLifecycleTest` | FR2.4/2.5：一時領域の払い出しと削除 |
| `AccessControlTest` | FR3：直接操作・一覧・転送の権限 |
| `TransferPolicyTest` | FR6.5/FR3.4/3.5：許可テーブル |
| `FileOperationsTest` | FR4：一覧・読み書き・作成・削除 |
| `CopyMoveTest` | FR5：copy / move、別 FS のフォールバック、失敗時の後始末 |
| `FileSpacesInitTest` | FR6.6：初期化 |
| `config/FileSpacesConfigTest` | FR6.1〜6.4：設定の検証 |
| `TraversalAttackTest` | NFR1/FR8：トラバーサル攻撃パターン |
| `ForgedSpacePathTest` | R-01：偽造 `SpacePath` の拒否 |
| `SpecialFileTest` | R-02：FIFO・ディレクトリの読み書き拒否 |
| `WebPropagationTest` | FR9.1/9.3：仮想スレッドの Web での伝播 |
| `BatchPropagationTest` | FR9.2/9.3：プラットフォームスレッドのバッチでの伝播 |

補助クラスは [component-inventory.md](component-inventory.md) を参照。

## リンタ・CI・文書

- リンタ：独立したもの（Checkstyle、SpotBugs など）はない。`javac -Xlint:all -Werror` で警告ゼロを強制
- フォーマッタ：設定なし
- CI/CD：パイプライン定義なし
- 文書：`README.md`（使い方・権限表・ビルド手順）、`docs/design-notes.md`（設計判断・計測・レビュー指摘の対処）。充実している

## 技術的負債

- `filespace` ⇔ `filespace.config` のパッケージ循環（[dependencies.md](dependencies.md)）
- TOCTOU（検証から操作までの差し替え）と一時領域の残骸の掃除は未対応（`docs/design-notes.md` 3 章・7 章で既知の限界として記録）
- `DefaultFileSpaceManager` への責務の集中

## 今回の意図に関わる所見

### (1) 一時領域を自機能IDとみなす権限判定

- `DefaultFileSpaceManager#checkTransfer`（362-387 行）は `policyId(space)`（389-391 行）で一時領域を常に `@temp` に置き換えて `TransferPolicy#allows` を引く。`@temp ⇔ 機能ID` の標準ルールは相手が現在の機能IDのときだけ有効なので、自分の一時領域 → 他の機能ID領域は、`現在の機能ID → 他領域` の明示ルールがあっても拒否される
- `#isListableOther`（324-334 行）も、一時領域経由では `@temp` との明示ルールしか見ない
- 影響するテスト：`AccessControlTest#tempAndCurrentFunctionSpaceAreAutoAllowed`（113-114 行で `temp → FUNC_SFTP_A_ROOT` の copy が拒否されることを期待。仕様書 4.2 の構成には `FUNC_INGEST → FUNC_SFTP_A_ROOT` の COPY ルールがあるので、変更後は許可されることになる）、`#listFilesOnOtherSpaceViaTempRequiresExplicitRule`（機能ID未束縛）、`TransferPolicyTest` の `@temp` 関連
- 決めること：機能ID未束縛時の扱い、一時領域どうし（`@temp ⇔ @temp`）の扱い、`@temp` を明示したルールとの優先順位、README の権限表と `docs/design-notes.md` 4 章の記述の更新

### (2) 領域間 copy のアトミック化

- `copy`（216-225 行）は `resolveTarget`（406-420 行）で宛先の不在を確認して親を作り、`copyTree`（428-460 行）で宛先の最終名へ直接コピーする。コピー中のファイル・ディレクトリが最終名で見え、失敗時は宛先を削除する
- 一時名は宛先と同じディレクトリに置くので、`ATOMIC_MOVE` は同一ファイルシステムで成立する。既存の `AtomicMover` を使えば、テストで最終段の失敗を模擬できる
- 注意：POSIX の `rename(2)` は既存のファイルを黙って置き換える（`Files.move` の `ATOMIC_MOVE` は既存時の動作が実装依存）。宛先の不在確認と最終段の間に宛先が作られた場合に「既にあれば失敗」（`CopyMoveTest#copyAndMoveToExistingTargetFail`）を保てるかを設計で扱う必要がある
- 決めること：一時名の命名（衝突回避、`SpacePath` で表せる名前か）、失敗時の一時名の削除、コピー中に一時名が `listFiles` に見えることの扱い、move の別 FS フォールバック（248-259 行）にも同じ方式を適用するか、`docs/design-notes.md` 1.3 節・4 章の更新

### (3) パッケージ名の変更

- Java 40 ファイル（main 22、test 18）の `package` / `import` 文とディレクトリ
- `build.gradle.kts:5`（`group = "com.example"`）と `:35`（`mainClass` の文字列。コンパイルでは検出されない）
- `README.md` 9 行目（見出し）、26-27 行目（`import static`）、124 行目（`--tests` の例）
- `docs/design-notes.md` 94 行目（計測プログラムのパス）
- `ForgedSpacePathTest` のリフレクションはクラスリテラルなので影響しない
- スキャン対象外の `.idea/` に旧パッケージ名が残る可能性がある
