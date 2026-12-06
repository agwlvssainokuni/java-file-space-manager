# マトリクス型 PCL：`CopyMoveTest`（copy / move）

対象：`src/test/java/cherry/filespace/CopyMoveTest.java`
仕様：`docs/specification.md` 3.5（`copy`・`move`）、6.3、6.7、7.7、7.8

機能ID は `FUNC_INGEST` に束縛します。送信先の他の機能ID領域 `FUNC_SFTP_A_ROOT` は、`FUNC_INGEST` との間に両方向の `COPY`・`MOVE` のルールがあります。転送の許可の判定（仕様 5.5）は `AccessControlTest` の範囲なので、ここでは許可される組み合わせだけを使います。行は大項目（太字）と詳細項目（└）の階層に分け、◯ は詳細項目にだけ付けます。

別ファイルシステムの move は、`SpaceTestSupport.CROSS_FS`（親ディレクトリの違う移動で `AtomicMoveNotSupportedException` を投げる差し替え）で模擬します。copy の内部の付け替えの手順は `AtomicCopyTest` の範囲です。

## 1. マトリクス型PCL

| 区分 | パターンID | 条件(IN) / 確認事項(OU) | C01 | C02 | C03 | C04 | C05 | C06 | C07 | C08 | C09 | C10 | C11 | C12 | C13 | C14 | C15 | C16 | C17 | C18 | C19 | C20 | C21 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| IN | IN-1 | **[操作]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-1.1 | └ `copy` | ◯ | ◯ | ◯ |   | ◯ |   |   |   |   |   |   |   | ◯ |   |   | ◯ |   |   | ◯ |   | ◯ |
| IN | IN-1.2 | └ `move` |   |   |   | ◯ |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   | ◯ | ◯ |   | ◯ | ◯ |   | ◯ |   |
| IN | IN-2 | **[送信元]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-2.1 | └ 自分の機能ID領域 | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |
| IN | IN-2.2 | └ 自分が払い出した一時領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3 | **[送信先]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-3.1 | └ 自分の機能ID領域 |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |
| IN | IN-3.2 | └ 他の機能ID領域（ルールあり） | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |
| IN | IN-3.3 | └ 自分が払い出した一時領域 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4 | **[送信元の状態]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.1 | └ ファイル | ◯ |   | ◯ | ◯ |   |   | ◯ |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |
| IN | IN-4.2 | └ ディレクトリ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.2.1 | 　└ 配下にファイル・サブディレクトリがある |   | ◯ |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |
| IN | IN-4.2.2 | 　└ 配下に空のディレクトリがある |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.3 | └ 存在しない |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.4 | └ シンボリックリンク |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |   |   |   |
| IN | IN-4.5 | └ 配下にシンボリックリンクがあるディレクトリ |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |
| IN | IN-4.6 | └ 配下に予約接頭辞 `.filespace-tmp-` で始まる名前があるディレクトリ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.7 | └ 配下に通常のファイルでないもの（FIFO など）があるディレクトリ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.8 | └ 配下に読めないファイルがあるディレクトリ |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.9 | └ 配下を削除できないディレクトリ |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |
| IN | IN-4.10 | └ 領域ルート |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |
| IN | IN-5 | **[送信先の状態]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1 | └ 存在しない |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1.1 | 　└ 親ディレクトリもない | ◯ |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.1.2 | 　└ 親ディレクトリはある |   | ◯ |   |   | ◯ | ◯ |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |
| IN | IN-5.2 | └ 既にファイルがある |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-5.3 | └ 送信元自身 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ |
| IN | IN-5.4 | └ 送信元の配下 |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ |   |
| IN | IN-5.5 | └ 領域ルート |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6 | **[移動の方法（`move`）]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| IN | IN-6.1 | └ アトミックな移動ができる |   |   |   | ◯ |   |   | ◯ | ◯ |   |   |   |   |   | ◯ |   |   | ◯ | ◯ |   | ◯ |   |
| IN | IN-6.2 | └ アトミックな移動ができない（別ファイルシステム） |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   | ◯ |   |   |   |   |   |   |
| IN | IN-6.3 | └ アトミックな移動が、そのほかの `IOException` で失敗する |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |
| OU | OU-1 | **[転送の結果]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.1 | └ 送信先にファイルができる（内容が同じ） | ◯ |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.2 | └ 送信先にディレクトリが配下ごとできる |   | ◯ |   |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.3 | └ 送信先の親ディレクトリが作られる | ◯ |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-1.4 | └ 送信元が残る | ◯ | ◯ | ◯ | ◯ |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   | ◯ |   |   |   |
| OU | OU-1.5 | └ `move` で送信元が消える |   |   |   |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2 | **[拒否]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-2.1 | └ `SpaceAccessDeniedException` になる |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |   |   |
| OU | OU-2.2 | └ `InvalidSpacePathException` になる |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ |
| OU | OU-2.3 | └ 送信先に新しいもの（ファイル・ディレクトリ）ができない |   |   |   |   |   |   |   |   |   |   |   |   | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ | ◯ |   |
| OU | OU-3 | **[入出力の失敗]** |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3.1 | └ `SpaceIoException` になる |   |   | ◯ | ◯ | ◯ | ◯ |   |   |   | ◯ | ◯ | ◯ |   |   |   |   |   |   |   |   |   |
| OU | OU-3.2 | └ 原因が `NoSuchFileException` |   |   |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3.3 | └ 原因が `FileAlreadyExistsException` |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3.4 | └ 原因が、読めなかったときの `AccessDeniedException` |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3.5 | └ 既にある送信先が変わらない |   |   | ◯ | ◯ |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3.6 | └ 送信先の最終名ができない |   |   |   |   | ◯ | ◯ |   |   |   | ◯ |   | ◯ |   |   |   |   |   |   |   |   |   |
| OU | OU-3.7 | └ 一時名のもの（予約接頭辞で始まるもの）が残らない |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3.8 | └ 送信先は完成したまま残る |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |   |
| OU | OU-3.9 | └ アトミックな移動を 1 回だけ試み、コピーに切り替えない |   |   |   |   |   |   |   |   |   |   |   | ◯ |   |   |   |   |   |   |   |   |   |

## 2. 列（チェック項目）とJUnitテストの対応表

- C01: `copiesFileAndCreatesParents` — ファイルを送信先の親ディレクトリごと作って copy し、送信元は残る
- C02: `copiesDirectoryRecursively` — ディレクトリを空のディレクトリも含めて配下ごと copy し、送信元は残る
- C03: `copyAndMoveToExistingTargetFail`（copy） — 既にある送信先へは `SpaceIoException`（原因 `FileAlreadyExistsException`）で、送信先・送信元とも変わらない
- C04: `copyAndMoveToExistingTargetFail`（move） — 既にある送信先へは `SpaceIoException`（原因 `FileAlreadyExistsException`）で、送信先・送信元とも変わらない
- C05: `copyOrMoveOfMissingSourceFails`（copy） — 存在しない送信元は `SpaceIoException`（原因 `NoSuchFileException`）で、送信先 `x` はできない
- C06: `copyOrMoveOfMissingSourceFails`（move） — 存在しない送信元は `SpaceIoException`（原因 `NoSuchFileException`）で、送信先 `y` はできない
- C07: `movesFileAndDirectoryAtomically`（同じ領域の中でファイルを `renamed/a.txt` へ） — 移り、送信元は消える
- C08: `movesFileAndDirectoryAtomically`（ディレクトリを他の機能ID領域へ） — 移り、送信元は消える
- C09: `moveFallsBackToCopyAndDeleteAcrossFileSystems` — 別ファイルシステムでも、コピーと削除で同じ結果になる
- C10: `fallbackCopyFailureRemovesPartialTarget` — コピーの段階で失敗すると、送信先に何も残らず送信元は残る（POSIX・root 以外のときだけ）
- C11: `fallbackDeleteFailureKeepsTarget` — 元の削除の段階で失敗すると、送信先は完成したまま残る（POSIX・root 以外のときだけ）
- C12: `otherAtomicMoveFailureIsReportedWithoutFallback` — そのほかの I/O エラーでは切り替えずに失敗し、送信先はなく送信元は残る
- C13: `symbolicLinkInTreeIsDeniedAndPartialCopyRemoved`（copy） — 配下にリンクがあれば拒否し、送信先に何もできない
- C14: `symbolicLinkInTreeIsDeniedAndPartialCopyRemoved`（move） — 配下にリンクがあれば拒否し、送信先に何もできない
- C15: `symbolicLinkInTreeIsDeniedInFallbackToo` — 別ファイルシステムの move でも、配下のリンクで拒否する
- C16: `sourceThatIsSymbolicLinkIsDenied`（copy） — 送信元自体がリンクなら拒否する
- C17: `sourceThatIsSymbolicLinkIsDenied`（move） — 送信元自体がリンクなら拒否する
- C18: `moveOfSpaceRootIsDenied` — 領域ルートは move できず、中身は残る
- C19: `copyOrMoveIntoOwnSubtreeIsInvalid`（copy で `a` → `a/b`） — `InvalidSpacePathException`
- C20: `copyOrMoveIntoOwnSubtreeIsInvalid`（move で `a` → `a/b`） — `InvalidSpacePathException`
- C21: `copyOrMoveIntoOwnSubtreeIsInvalid`（copy で `a` → `a`） — `InvalidSpacePathException`

## 3. 変換メモ・抜け漏れ/要確認事項

- 階層ごとに見た偏り：
  - [送信元]・[送信先]：すべての列が、自分の機能ID領域から自分の機能ID領域または他の機能ID領域への転送です。一時領域（IN-2.2・IN-3.3）には列がありません。
  - [送信元の状態]：IN-4.6（予約接頭辞の名前）・IN-4.7（FIFO など）に列がありません。IN-4.10（領域ルート）は move の C18 だけで、仕様で許されている「領域ルートの copy（中身全体のコピー）」はありません。
  - [送信先の状態]：IN-5.5（領域ルート）に列がありません。IN-5.3（送信元自身）は copy の C21 だけです。
  - [移動の方法]：存在しない送信元の move（C06）には、[移動の方法] の ◯ がありません。移動を試みる前に失敗するか、移動の中で失敗するかは区別していません。
- 1 つの `@Test` に入っている独立した検証（copy と move、ファイルとディレクトリなど）を、列に分けました。14 メソッドで 21 列です。
- C10・C11 は、POSIX の権限で失敗を模擬するので、POSIX でないファイルシステム（Windows など）と root 権限では `assumeTrue` で飛ばします（`@DisabledOnOs` ではありません）。
- アサーションの弱い列：
  - C08 は、移したディレクトリの配下のうち `tree/b.txt` だけを見ています。
  - C11 は例外の型だけで、文（「宛先は残しています」）は見ていません。
  - C13（メソッド名は「部分的なコピーを消す」）は、送信先の最終名 `c` がないことだけを見ていて、一時名のものが残らないこと（`reservedEntries`）は見ていません。C14・C15 も同じです。
  - C15 は、移動の前の検査（仕様 7.8 の 5）で拒否されます。フォールバックのコピーの走査の中で拒否されたかは区別していません。走査の中での拒否は `AtomicCopyTest.rejectionDuringCopyWalkRemovesOnlyOwnTemp` で確かめています（範囲：移動の前の検査の後に、予約接頭辞の名前を足した場合）。走査の中でリンクに当たって拒否する場合は、`AtomicCopyTest.symlinkFoundDuringMoveFallbackIsDenied` で確かめています（範囲：移動の前の検査の後に、配下にリンクを足した場合）。
  - C19・C20 の OU-2.3 は、送信先 `a/b` がないことをまとめて見ています。C21 は例外の型だけです。
- このクラスでは ◯ が付かない行：
  - IN-2.2・IN-3.3（一時領域が絡む copy / move）：成功は、`TempSpacePermissionTest.tempAndOwnFunctionNeedNoRule`（一時領域どうし・一時領域 ⇔ 自分の機能ID領域の copy と move）、`TempSpacePermissionTest.otherFunctionToTempUsesReverseRule`（他の機能ID領域 → 一時領域の copy）、`AccessControlTest.tempAndCurrentFunctionSpaceAreAutoAllowed`、`BatchPropagationTest`・`WebPropagationTest`（`PropagationWorkload` の、一時領域どうしの copy と一時領域 → 自分の機能ID領域の move）、事例の `FileApiIntegrationTest.importsThroughTempSpace`（一時領域 → 機能ID領域の move）で確かめています。ここまではファイル 1 つだけです。ディレクトリは、`TempSpacePermissionTest.directoriesMoveBetweenTempAndOwnFunctionWithoutRule` で確かめています（範囲：自分の機能ID領域 ⇔ 一時領域の copy と move。配下ごとできること、copy の送信元が残り、move の送信元が消えることも）。一時領域どうしのディレクトリの転送は、どのテストクラスにも列がありません。失敗は、既にある送信先への move（事例の `FileApiIntegrationTest.importToExistingTargetIs409`。状態コードだけ）のほかにありません。
  - IN-4.6（予約接頭辞の名前）：`AtomicCopyTest.sourceContainingReservedNameIsDenied` で確かめています（範囲：直下に予約名があるディレクトリの copy・同じファイルシステムの move・別ファイルシステムの move と、深い位置に予約名のディレクトリがあるディレクトリの copy。送信先に何も残らず、送信元が変わらないことも）。大文字・混在の予約名は `AtomicCopyTest.reservedNamesInOtherCaseAreHiddenAndDenied` で確かめています。
  - IN-4.7（配下の FIFO など。`SpaceIoException`、原因 `FileSystemException`、仕様 6.4）：`SpecialFileTest.copyOfDirectoryContainingFifoFails`（copy。原因も）と `SpecialFileTest.moveAcrossFileSystemsOfDirectoryContainingFifoFails`（別ファイルシステムへの move。`SpaceIoException` の型だけ）で確かめています。どちらも、送信先に何も残らず、送信元が残ることも確かめています（POSIX で `mkfifo` が使える環境だけ）。
  - IN-5.5（領域ルートへの copy は `SpaceIoException`、仕様 6.7）：`FileOperationsTest.transferToSpaceRootFails` で確かめています（範囲：copy と move。自分の機能ID領域のルートと、サブパスが空の他の機能ID領域のルート。原因 `FileAlreadyExistsException` と、送信先・送信元が変わらないことも）。
