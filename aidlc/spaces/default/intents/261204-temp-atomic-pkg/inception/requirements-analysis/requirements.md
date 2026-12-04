# 要件定義：一時領域の権限判定・アトミックなコピー・パッケージ名の変更

## 出典

- 本人の依頼（決定済みの 3 点）：`aidlc/spaces/default/intents/261204-temp-atomic-pkg/project-description.json`
- 既存コードの解析結果（コード知識ベース）：
  - 業務概要（business-overview）：`aidlc/spaces/default/codekb/java-file-space-manager/business-overview.md`
  - アーキテクチャ（architecture）：`aidlc/spaces/default/codekb/java-file-space-manager/architecture.md`
  - コード構成（code-structure）：`aidlc/spaces/default/codekb/java-file-space-manager/code-structure.md`
- 本ステージの確認事項：`requirements-analysis-questions.md`（以下 Q1〜Q3）
- 前回の PoC の要件：`aidlc/spaces/default/intents/261204-file-space-poc/inception/requirements-analysis/requirements.md`（以下「PoC 要件」）。ここに書かない振る舞いは、PoC 要件のとおり変えない。
  - この要件定義で置き換える PoC 要件は次のとおり。
    - FR3.2（他機能ID領域の `listFiles` の条件）：FR1.5 で置き換える。
    - FR3.4（許可判定で一時領域を `@temp` とみなす）：FR1.1〜FR1.4 で置き換える。
    - FR3.5（自動の `@temp` ⇔ 機能ID領域 ルールの有効条件）：FR1.6 で廃止する。
    - FR6.5（自動生成ルール）：`@temp` ⇔ `@temp` を含めて、FR1.2・FR1.6 で置き換える。
    - FR5.1 と FR5.2 のコピーの方法：FR2 で置き換える。
  - 次の PoC 要件には追加がある。
    - FR1.2（相対パスの拒否規則）：FR2.7 を追加する。
    - FR4.1（`listFiles`）：FR2.6 を追加する。
    - FR5.5（再帰中の拒否）：FR2.8 を追加する。

## 1. 意図の分析

- **一時領域の権限**：今は、許可テーブルの上で一時領域を独立した主体 `@temp` として扱っている（architecture の Key Design Decisions、`DefaultFileSpaceManager#policyId`）。そのため、自機能IDに許可ルールがあっても、自分の一時領域からは他の機能ID領域へ転送できない。一方で `@temp → X` を明示すると、どの機能IDの処理からでも X に書けてしまう。これを、一時領域は「自機能ID領域の作業場」として自機能IDの権限を引き継ぐ形に改める（本人の依頼 1）。
- **アトミックなコピー**：今の copy は送信先の最終名へ直接書くため、書きかけの状態が送信先の名前で見える（architecture の Interaction Diagrams 2）。また、失敗時の後始末で、他のプロセスが同じ名前で作ったものを消してしまうおそれがある。完成したものだけが送信先の名前で現れるようにする（本人の依頼 2）。
- **パッケージ名**：`com.example.filespace` を `cherry.filespace` に変える（本人の依頼 3、code-structure の「パッケージ名変更で動くもの」）。

## 2. 機能要件

### FR1 一時領域を自機能IDとして扱う権限判定（本人の依頼 1）

「自分の一時領域」とは、この `FileSpaceManager` が払い出した一時領域を指す（PoC 要件 FR3 の定義のまま）。

- **FR1.1** 領域間の `copy` / `move` の許可判定では、自分の一時領域を「現在の機能ID」の領域として扱う。
- **FR1.2** 次の転送は、許可テーブルを見ずに常に許可する（機能IDが束縛されている場合）：
  - 自分の一時領域どうし
  - 自分の一時領域 ⇔ 自機能ID領域
- **FR1.3** 自分の一時領域 ⇔ 他の機能ID領域 X の転送は、次のルールが許可テーブルにある場合だけ許可する。
  - 一時領域が送信元なら `(現在の機能ID, X, 操作)`
  - 一時領域が送信先なら `(X, 現在の機能ID, 操作)`
  - **受け入れ条件**：許可ルール `FUNC_INGEST → FUNC_SFTP_A_ROOT : copy` があるとき：
    - FUNC_INGEST の処理で、自分の一時領域から FUNC_SFTP_A_ROOT への copy は成功する。
    - 同じ転送の move は拒否される。
    - 同じルールのもとで、別の機能ID（FUNC_SFTP_B_OUT）の処理による同じ copy は拒否される。
- **FR1.4** 機能IDが束縛されていない場合は、自分の一時領域どうしの転送だけを許可する。一時領域と機能ID領域の間の転送は拒否する（`SpaceAccessDeniedException`）。
  - **受け入れ条件**：機能IDなしで、自分の一時領域から FUNC_INGEST への copy は拒否され、一時領域どうしの copy は成功する。
- **FR1.5** 他の機能ID領域 X に対する `listFiles` は、現在の機能IDと X の間に（向きを問わず）`copy` または `move` の許可ルールがある場合だけ許可する。一時領域を払い出しているかどうかは条件にしない。機能IDが束縛されていなければ、他の機能ID領域の `listFiles` は拒否する。
  - **受け入れ条件**：仕様書 4.2 の許可ルールのもとで、次のとおりになる。
    - FUNC_INGEST の処理では、FUNC_SFTP_A_ROOT（`FUNC_INGEST → FUNC_SFTP_A_ROOT` がある）と FUNC_SFTP_B_OUT（`FUNC_INGEST → FUNC_SFTP_B_OUT` がある）の一覧は成功する。
    - FUNC_SFTP_B_OUT の処理では、FUNC_SFTP_A_ROOT（両者の間にルールがない）の一覧は `SpaceAccessDeniedException` になる。一時領域を払い出した後でも結果は変わらない。
    - 機能IDが束縛されていなければ、どの機能ID領域の一覧も `SpaceAccessDeniedException` になる。一時領域を払い出していても変わらない。
- **FR1.6** 自動生成ルール「`@temp` ⇔ 各機能ID領域」は廃止する。許可テーブルは、明示ルール（機能ID領域どうし）だけを持つ。一時領域どうし・一時領域と自機能ID領域の扱いは FR1.2 で決まる。
- **FR1.7** 許可ルールの送信元または送信先に `@temp` を書いた設定は、設定の構築時に `IllegalArgumentException` とする。以前は有効だった設定を拒否するようになる、互換性のない変更である（FR4.1 で記録する）。
  - **受け入れ条件**：送信元に `@temp` を書いたルール（`@temp → FUNC_INGEST`）、送信先に `@temp` を書いたルール（`FUNC_INGEST → @temp`）のそれぞれで、`FileSpacesConfig` の構築が `IllegalArgumentException` になる。
- **FR1.8** 他インスタンスの一時領域が絡む転送は、これまでどおり許可テーブルを見る前に拒否する（PoC 要件 FR3.3 のまま）。

### FR2 アトミックなコピー（本人の依頼 2、Q2、Q3）

- **FR2.1** `copy` は、送信先と同じディレクトリに予約接頭辞 `.filespace-tmp-` で始まる一意な名前（例：`.filespace-tmp-<UUID>`）でコピーし、完成してから最終名に付け替える。コピー中は、送信先の最終名には何も現れない。コピーを始める前に送信先が既にあれば失敗する事前の存在確認（現行の `resolveTarget`）は、そのまま残す。
- **FR2.2** ファイルの付け替え（Q2 の A）：
  - 最終名を「無ければ作る」ハードリンク（`Files.createLink`）で作ってから、一時名を削除する。
  - `createLink` が `FileAlreadyExistsException` を投げた場合（最終名が既にある）は、方法を切り替えず必ず失敗とする。一時名を削除して `SpaceIoException` を投げる。
  - `createLink` が `UnsupportedOperationException`、または `FileAlreadyExistsException` 以外の `FileSystemException`（ファイルシステムがハードリンクを拒否した）を投げた場合だけ、FR2.3 と同じ方法に切り替える。切り替えた後は FR2.3 と同じ競合が残る（FR4.1 で記録する）。
  - **受け入れ条件**：差し替え口でハードリンクの作成に `UnsupportedOperationException` を投げさせると、FR2.3 の方法でコピーが成功する。`FileAlreadyExistsException` を投げさせると、コピーは失敗し、一時名のものは残らない。
- **FR2.3** ディレクトリの付け替え（Q2 の A）：付け替えの直前に最終名が存在しないことを確かめてから、`ATOMIC_MOVE` で付け替える。確認と付け替えの間に別のプロセスが同じ名前を作った場合に上書きしうる、極めて短い競合が残る。これは設計メモに限界として記録する。
- **FR2.4** 失敗時の後始末では、自分が作った一時名のものだけを削除する。送信先の最終名にあるもの（別のプロセスが作ったものを含む）は削除しない。
  - **受け入れ条件**：送信先の存在確認の後、付け替えの前に、別の主体が同じ名前のファイルを作ると、copy は `SpaceIoException` で失敗する。そのファイルの内容は変わらず、一時名のものは残らない（テストでは差し替え口を使ってこの割り込みを模擬する）。
  - **受け入れ条件**：ディレクトリの copy がコピーの途中で失敗すると（例：配下の読み取りに失敗する）、`SpaceIoException` になり、送信先の最終名は作られず、一時名のものも残らない。
- **FR2.5** 別ファイルシステム間の `move` のフォールバック（PoC 要件 FR5.2）も、FR2.1〜FR2.4 の方法でコピーしてから、元を削除する。元の削除に失敗したときは、宛先を残して `SpaceIoException` とする（PoC 要件 FR5.3 のまま）。
- **FR2.6** `listFiles` は、予約接頭辞 `.filespace-tmp-` で始まる名前を一覧に含めない（Q3 の A）。
- **FR2.7** 相対パスのいずれかの要素が予約接頭辞 `.filespace-tmp-` で始まる場合は、`InvalidSpacePathException` で拒否する（Q3 の A。PoC 要件 FR1.2 の拒否規則への追加）。設定のサブパスも同じ規則で検証する。
  - **受け入れ条件**：`a/.filespace-tmp-x` を `SpacePath` にしようとすると拒否される。一時名のものがあるディレクトリを `listFiles` すると、それが含まれない。
- **FR2.8** `copy` / `move` の対象（ディレクトリならその配下）に予約接頭辞 `.filespace-tmp-` で始まる名前があれば、シンボリックリンクと同じく `SpaceAccessDeniedException` で拒否する（PoC 要件 FR5.5 と同じ扱い）。異常終了で残った作業中のものを運ばないためである。
  - **受け入れ条件**：配下に `.filespace-tmp-old` を含むディレクトリを copy / move すると拒否され、送信先には何も残らない。

### FR3 パッケージ名の変更（本人の依頼 3、Q1）

- **FR3.1** すべての Java ソースのパッケージを `com.example.filespace` → `cherry.filespace`、`com.example.filespace.config` → `cherry.filespace.config` に変える。ディレクトリも `src/main/java/cherry/filespace/`、`src/test/java/cherry/filespace/` に移す。
- **FR3.2** `build.gradle.kts` の `group` を `cherry.filespace` にする（Q1）。`benchmark` タスクの `mainClass` も新しいパッケージ名にする。
- **FR3.3** 次のファイルのパッケージ名・パス表記を新しいものにする。
  - `build.gradle.kts`（FR3.2）
  - `README.md`
  - `docs/design-notes.md`
  - `.idea/` 配下で旧パッケージ名を含むファイル（あれば）
  - 今回の作業の記録 `aidlc/spaces/default/intents/261204-temp-atomic-pkg/` のうち、これから書く文書（コード作成計画・単体テスト手順など）
  - コード知識ベース `aidlc/spaces/default/codekb/java-file-space-manager/` は直さない。次にコードを解析し直したときに更新される。
  - **受け入れ条件**：`git grep -n 'com\.example'` の結果が、次のパスの中にしか現れない。
    - 前回の作業の記録：`aidlc/spaces/default/intents/261204-file-space-poc/`
    - 今回の作業の記録のうち、変更前の状態を説明する文書：`aidlc/spaces/default/intents/261204-temp-atomic-pkg/`
    - コード知識ベース：`aidlc/spaces/default/codekb/`
    - `build/` と `.gradle/` は Git の管理外なので対象外。

### FR4 文書（決定の記録）

- **FR4.1** `docs/design-notes.md` に、次のことを書く。旧仕様に依存する記述（`@temp` の自動ルール、`@temp` の明示ルールなど）は直す。
  - FR1：一時領域の権限の考え方と、旧仕様からの変更点。`@temp` を書いた設定が拒否されるようになる、互換性のない変更であること（FR1.7）も書く。
  - FR2：アトミックなコピーの方法。ディレクトリの付け替えと、ハードリンクを使えないときに残る競合（FR2.2、FR2.3）。異常終了時に一時名のものが残ること。
- **FR4.2** `README.md` の許可ルールの説明と使用例を、FR1 に合わせて直す。

## 3. 非機能要件

- **NFR1 テスト**：FR1〜FR3 の受け入れ条件をそれぞれ 1 件以上の自動テストで確かめる。旧仕様を前提にした既存テスト（`AccessControlTest`、`TransferPolicyTest` など）は、新仕様に合わせて期待値を直す。全テストで失敗 0 件を合格とする。
- **NFR2 ビルド**：`./gradlew build` が警告なし（`-Xlint:all -Werror`）で成功する。Java 25 のみ、Gradle Wrapper、プロジェクトのバージョン 0.0.0（プロジェクトのルール）は変えない。
- **NFR3 依存**：本体（main）は JDK 以外のライブラリに依存しない（PoC 要件 NFR4 のまま）。

## 4. 制約

- PoC 要件の制約のまま（フレームワーク非依存、実際の SFTP サーバには接続しない）。
- 公開 API のメソッドのシグネチャは変えない（パッケージ名だけが変わる）。

## 5. 前提

- 予約接頭辞は `.filespace-tmp-` とする（Q3 の回答の例をそのまま採用）。
- FR2.2・FR2.4 のテストのために、パッケージ内の差し替え口（既存の `AtomicMover` と同様の、公開 API に出さないもの）を設けてよい。

## 6. 対象外

- 検証してから操作するまでの差し替え（TOCTOU）一般への対策（PoC 要件のとおり既知の限界）。
- 異常終了で残った一時名のものを掃除する仕組み。設計メモに記録するにとどめる。
- 公開 API の追加・削除。

## 7. 未解決事項

なし。
