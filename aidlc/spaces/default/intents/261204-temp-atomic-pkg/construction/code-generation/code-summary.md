# コード作成の要約：一時領域の権限判定・アトミックなコピー・パッケージ名の変更

承認済みの計画の Step 1〜8 を順に実装し、ステップごとにコミットした（`974307b`〜`2136de9`、main ブランチ）。

## 作成・変更・移動したファイル

- **移動**（Step 1、`git mv`）：`src/{main,test}/java/com/example/filespace/**` → `src/{main,test}/java/cherry/filespace/**`。すべてのファイルの `package` 文と `import` 文を書き換えた。
- **新規（本体）**：`src/main/java/cherry/filespace/LinkCreator.java`。ハードリンク作成の差し替え口で、パッケージ内に限る。
- **新規（テスト）**：`TempSpacePermissionTest.java`、`AtomicCopyTest.java`
- **変更（本体）**：`DefaultFileSpaceManager.java`、`TransferPolicy.java`、`FileSpaces.java`、`SpacePathSupport.java`、`config/FileSpacesConfig.java`、`AtomicMover.java` と `FileSpaceManager.java`（どちらも Javadoc のみ）
- **変更（テスト）**：`AccessControlTest.java`、`TransferPolicyTest.java`、`CopyMoveTest.java`、`SpaceTestSupport.java`、`SpacePathTest.java`、`config/FileSpacesConfigTest.java`
- **その他**：`build.gradle.kts`（`group = "cherry.filespace"`、`benchmark` の `mainClass`）、`README.md`、`docs/design-notes.md`（9〜11 章を追加し、旧仕様の記述を修正）
- `.idea/` には旧パッケージ名がなかったため、変更していない。

## 実装上の主な判断

1. **`TransferPolicy#allows` / `#hasAnyRule` の `currentFunctionId` 引数**：判定には使わなくなった。公開 API のシグネチャを変えない制約を守るため、引数は残し、その旨を Javadoc に書いた。
2. **予約接頭辞**：`RESERVED_PREFIX`（`.filespace-tmp-`）と `isReservedName` は、パッケージ内だけで見える形にした（公開 API を増やさない）。
3. **ファイルの付け替え**：
   - `createLink` が `FileAlreadyExistsException` を投げたら、方法を切り替えずに失敗する。
   - `UnsupportedOperationException`、またはそれ以外の `FileSystemException` のときだけ、直前の存在確認と `AtomicMover` による付け替えに切り替える。
   - 上のどれにも当たらない `IOException` は、切り替えずに失敗とする。
   - リンクの作成に成功した後に一時名を削除できなかった場合は、「コピー先は完成済み」と明記した `SpaceIoException` を投げる。
4. **別ファイルシステムの模擬**：最終段の付け替えに `AtomicMover` を使う。そのため、テストの別ファイルシステムの模擬（`SpaceTestSupport.CROSS_FS`）は、「移動元と移動先の親ディレクトリが異なるときだけ失敗させる」形に直した。同じディレクトリの中の付け替えは、実際の別ファイルシステムでも成功するためである（設計メモ 1.3）。
5. **事前検査**：copy / move の対象の配下にシンボリックリンクや予約接頭辞の名前がないかを、コピー（または移動）を始める前に調べる（`ensureTransferable`）。
6. **`listFiles`**：予約接頭辞の名前は、属性を読む前に除外する。

## 期待値を直した既存テスト

- **`AccessControlTest#tempAndCurrentFunctionSpaceAreAutoAllowed`**：旧仕様では「一時領域から FUNC_SFTP_A_ROOT への copy は拒否」が前提だった。FR1.3 ではこれが許可される。そのため、拒否の確認を「一時領域から FUNC_SFTP_B_OUT への move（ルールは copy のみ）」に変えた。
- **`AccessControlTest#listFilesOnOtherSpaceViaTempRequiresExplicitRule`**：中身は変えず、FR1.5 に合わせて `listFilesOnOtherSpaceWithoutFunctionIdIsDeniedEvenWithTemp` に改名した。
- **`TransferPolicyTest`**：自動ルールの生成を前提にした 3 件を削除し、代わりの 3 件を追加した（件数は 6 件のまま）。
  - 削除：`tempToTempIsGenerated`、`tempToFunctionIsValidOnlyForCurrentFunction`、`explicitRuleTakesPrecedenceOverGenerated`
  - 追加：`noTempRulesAreGenerated`、`currentFunctionIdDoesNotAffectExplicitRules`、`duplicateRulesAreMerged`
- **`CopyMoveTest`**：別ファイルシステムの模擬を判断 4 のとおり直した。`fallbackCopyFailureRemovesPartialTarget` には「一時名のものが残らない」確認を足した。

## テストの結果

- `./gradlew clean build`：警告なし（`-Xlint:all -Werror`）で成功。テストは 182 件すべて合格（失敗 0、スキップ 0）。
- 追加したテスト（155 件 → 182 件）：

| テスト | 件数 | 確かめる要件 |
|---|---:|---|
| `TempSpacePermissionTest`（新規） | 8 | FR1.2、FR1.3（受け入れ条件と逆向き）、FR1.4、FR1.5 の受け入れ条件 3 つ、FR1.8 |
| `AtomicCopyTest`（新規） | 12 | FR2.1〜FR2.8（下記） |
| `FileSpacesConfigTest`（追加） | 2 | FR1.7（`@temp` が送信元の場合と送信先の場合） |
| `SpacePathTest`（追加） | 5 | FR2.7（拒否パターン 4、似た名前の受理 1） |

`AtomicCopyTest` で確かめる主な内容：
- 付け替えの直前に最終名がないこと（差し替え口で観測する）
- ハードリンク非対応のとき、別の方法で成功すること
- `FileAlreadyExistsException` のとき、方法を切り替えずに失敗すること
- 割り込みを模擬したとき、相手のファイルが変わらないこと（ファイル、ハードリンク非対応時の確認、ディレクトリのそれぞれ）
- 途中の失敗を POSIX の権限で模擬すること
- 別ファイルシステムの move
- 一覧から一時名が除かれること、予約名のパスと、予約名を含む送信元が拒否されること

- 進め方の注記：test-after の手順どおり、Step 3 と Step 5 のコミット時点では一部の既存テストが失敗した状態だった。これらは直後の Step 4 と Step 6 で直した。

## 書いたが実行していないテスト

- なし。POSIX の権限を使うテストも、この環境ではスキップされずに実行された。

## 旧パッケージ名の残存（FR3.3）

- `git grep -n 'com\.example'` の結果は、次の 3 か所の中だけだった。いずれも要件 FR3.3 が許すパスである。
  - `aidlc/spaces/default/codekb/`
  - `aidlc/spaces/default/intents/261204-file-space-poc/`
  - `aidlc/spaces/default/intents/261204-temp-atomic-pkg/`
- それ以外の場所では 0 件。

## オーバーヘッドの計測（参考、`./gradlew benchmark`）

| 操作 | 基盤経由 (µs/op) | 素の Files (µs/op) | 比率 |
|------|------:|------:|-----:|
| write | 183.38 | 155.19 | 1.18 |
| read | 41.32 | 23.88 | 1.73 |
| list | 132.89 | 106.73 | 1.25 |
| copy | 923.42 | 211.77 | 4.36 |

- copy の追加時間が、変更前の約 75 µs から約 710 µs に増えた。一時名を作ってからハードリンクで付け替え、一時名を削除する手順と、事前検査が加わったためと考えられる。
- 設計メモ 6.2 の表は変更前の数値のままで、「copy は増える見込み。再計測はしていない」と注記している。新しい数値を設計メモに反映するかは未決で、今回の計画には含めていない。

## コードレビュー指摘の反映（Step 9、本人の Request Changes による、`380c2d4`）

- **R-01（copy のオーバーヘッド）**：
  - 予約名とシンボリックリンクの検査を `copyTree` の走査の中に入れ、`copy` はツリーを 1 回だけ歩くようにした。拒否したときの後始末は、自分の一時名のものだけである。
  - `move` のアトミックな移動の前の検査は残した。そのため `move` のフォールバックでは、移動前の検査とコピーの 2 回の走査が残る（以前と同じ回数）。
  - 計測し直した結果、copy は素の `Files` の約 4.4 倍だった（追加の時間は約 715 µs）。計測のファイルは 1 つだけなので、走査の統合の効果はほとんど表れない。増えた原因は、一時名でのコピー、ハードリンクの作成、一時名の削除という、アトミックなコピーで加わった操作と推定している（操作ごとの内訳は計測していない）。設計メモ 6.2、6.3 と 7 章の表を更新した。
- **R-02**：設計メモ 10.5 の「限界」に、次の 2 点を追記した。
  - 一時名の削除に失敗すると、宛先は完成した状態で例外になる。
  - 一時名の残骸があるディレクトリとその祖先は、以後 copy / move できなくなる。
- **R-03**：予約接頭辞の判定を、大文字小文字を区別しないようにした。相対パスの検証、`listFiles` の除外、送信元の検査は、どれもこの判定を通る（設計メモ 10.4）。
- **例外の種類について**：検査を走査の中で行うようになったため、配下の不正なものの順序によっては、例外の種類が `SpaceAccessDeniedException` ではなく `SpaceIoException` になることがある。FIFO などの特殊ファイルが、リンクより先に見つかった場合である。どちらの場合も拒否され、何も残らない。
- テストは 8 件増えて 190 件になり、すべて合格した。`./gradlew clean build` は警告なしで成功した。
  - `SpacePathTest`：大文字小文字が違う予約名の拒否と判定
  - `AtomicCopyTest`：走査中の拒否のときの後始末、深い位置のリンク、大文字小文字が違う予約名の非表示と拒否

## 計画との違い

- Step 1〜8：実装上の違いはない。
- Step 9：上の「コードレビュー指摘の反映」に書いた 2 点（`move` のフォールバックの走査回数、例外の種類）。
