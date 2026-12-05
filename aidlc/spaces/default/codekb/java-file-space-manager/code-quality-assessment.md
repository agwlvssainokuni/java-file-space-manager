# Code Quality Assessment — java-file-space-manager

## 全体の評価

| 観点 | 評価 | 根拠 |
|------|------|------|
| 名前の分かりやすさ | good | 型・メソッドの名前が役割を表し、Javadoc が日本語で厚い |
| メソッドの大きさ | good | `DefaultFileSpaceManager` は 772 行だが、メソッドは短く分かれている。最長の `checkTransfer` も 47 行で、手順に番号のコメントがある（L494-540） |
| エラー処理 | good | 実行時は `SpaceException` の系統、設定は `IllegalArgumentException` に統一。後始末の失敗は suppressed に加える（L599-608） |
| テストの有無 | good | 本体のテストの注釈 158 個。権限・境界・アトミック性・伝播・設定にそれぞれ専用のテストクラスがある |
| 重複 | fair | `newOutputStream` と `write` の前半（L251-256、L276-281）、`copyTree` と `ensureTransferable` の検査（L688-743）が似ている。後者は意図して分けている（`docs/design-notes.md` 10.4） |
| 使われていないコード | fair | `TransferPolicy` の `currentFunctionId` 引数は使われていない（L75-76、L93） |

## 品質の仕組み

- `-Xlint:all -Werror`：javac の警告と Error Prone の警告は、すべてのソースセットでビルドの失敗になる（`build.gradle.kts` L140-143）。
- NullAway：`compileJava` だけで `ERROR`。`OnlyNullMarked=true`、`JSpecifyMode=true`（L62-66、L202-204）。testFixtures と test では NullAway だけを切る（L207-211）。
- Spotless：Java（`package-info.java` を別の format で含む）、NullAway の確認用のソース、`*.gradle.kts` のライセンスヘッダを確認する（L172-196）。整形はしない。
- ArchUnit：本体のクラスの場所を取り込んで違反 0 件を確かめる（`FileSpaceArchRulesTest` L110-117）。
- JaCoCo：報告だけで下限はない（L114-122）。
- CI のパイプラインはない。

## 技術的負債

- `SpaceDefinition` の種類が `boolean ephemeral`（`SpaceDefinition.java` L30）で、2 種類しか表せない。
- `cherry.filespace` と `cherry.filespace.config` の間のパッケージの循環（`SpaceDefinition.java` L19-20）。
- TOCTOU（`docs/design-notes.md` 3 章）、ディレクトリの付け替えの競合（10.2）、一時領域と一時名の残骸（7 章、10.5）は既知の限界として記録されている。
- `TODO` / `FIXME` / `@SuppressWarnings` はない。

## このワークフローに関わる所見

依頼は、機能IDの間で共用できる領域（共用領域）を足すことである。共用領域は ID で区別して複数を定義でき、設定で許可した機能IDだけが、自分の機能ID領域と同じように読み書きできる。共用領域と他の領域の間の copy / move は、自分の機能ID領域と同じ判定にする（いまの一時領域と同じく、現在の機能IDの領域として扱う）。以下は、その変更が触れる箇所と、守るべき制約である。

### 1. `Space` の sealed な階層と、領域の識別

- `Space` は `sealed interface Space permits TempSpace, FunctionSpace`（`Space.java` L25）。メソッドは `id()`、`rootPath()`、`path(String)` の 3 つ（L32-48）。
- `FunctionSpace(String functionId)` は record で、`id()` は機能IDそのもの（`FunctionSpace.java` L26、L40-43）。null と空文字だけを拒否し、設定にあるかは見ない（L33-38）。設定にあるかは、操作のとき（`rootOf` L471-472）か、ハンドルの取得のとき（`space` L109）に確かめる。
- `TempSpace(String id)` の ID は `createTempSpace()` が作る UUID で、`@temp` のルートの直下のディレクトリ名である（`TempSpace.java` L24-26、`DefaultFileSpaceManager.java` L82-90）。自領域かどうかは、マネージャの表 `issuedTemps`（L66）にあるかで決まり、同じ ID で手作りした `TempSpace` は自領域にならない。
- 特別な ID `@temp` は `SpaceDefinition.TEMP_ID`（`SpaceDefinition.java` L33）。設定の上では一時領域の「ルート」の ID で、`TempSpace#id()`（UUID）とは別物である。`@temp` は `ephemeral` の定義だけに使え（L59-64）、許可ルールには書けない（`FileSpacesConfig.java` L99-103）。`space("@temp")` は `functionRoots` にないので拒否される（`ExecutionContextTest` L71）。
- `SpacePath` は `Space` の値を持つ（`SpacePathSupport.DefaultSpacePath(Space space, String relativePath)`、`SpacePathSupport.java` L118）。領域の等価は record の等価（型と ID）で決まる。`toString` は `space.id() + ":/" + relativePath`（L154-156）で、種類を出さない。
- **共用領域への影響**：`SharedSpace`（仮称）を permits に足すのが自然である。`FunctionSpace` と同じく ID だけを持つ record にすれば、手作りしたハンドルでも権限は操作時に判定される（ハンドルは権限を与えない。`FileSpaceManager.java` L52-53 と同じ考え方）。`toString` が種類を出さないので、共用領域の ID と機能IDが同じ文字列だと、例外のメッセージで区別できない（2 を参照）。

### 2. 設定：`FileSpacesConfig`、`SpaceDefinition`、`BaseDirectory`、`TransferRule`

- `SpaceDefinition(String id, String baseDirectory, String subPath, boolean ephemeral)`（`SpaceDefinition.java` L30）。種類は `ephemeral` の 2 値だけで、共用領域の「許可する機能IDの集合」を持つ場所がない。ファクトリは `temp`（L77-79）と `function`（L89-91）。
- ID の規則（L44-68）：空不可。`ephemeral` なら `@temp` に限る。`@temp` は `ephemeral` に限る。`ephemeral` でない ID に `/` は使えない（L65-67）。サブパスは `SpacePathSupport.validate` と同じ規則（L54-58）。
- 正準コンストラクタは公開で、テストが直接呼んでいる（`FileSpacesConfigTest.java` L169、L171）。コンポーネントを足すとこの 2 か所が壊れる。事例はファクトリだけを使う（`FileSpacesConfiguration.java` L91、L93）。
- `FileSpacesConfig` の検証（`FileSpacesConfig.java` L65-111）：
  - 領域ID の重複は不可（L80-88）。機能IDと `@temp` は同じ名前空間にある。
  - 未定義の基底ディレクトリを参照する領域は不可（L89-92）。
  - 同じ基底ディレクトリの中で、サブパスが要素単位で重なる定義は不可（`checkNoOverlap` L132-144、`isPrefix` L147-154）。種類を問わずすべての領域が対象なので、共用領域も自動的に対象になる。
  - 許可ルールの送信元・送信先に `@temp` は不可（L99-103）。未定義の領域ID は不可（L104-109）。ここは「定義済みの領域ID」を見るだけなので、共用領域を `SpaceDefinition` として定義すると、**共用領域の ID を許可ルールに書けてしまう**。
- `BaseDirectory(String name, Path path)`（`BaseDirectory.java` L27）は種類に依存しない。共用領域も、どの基底ディレクトリにも置ける（別の基底ディレクトリ＝別のマウントにも置ける）。
- `TransferRule(String from, String to, Set<TransferAction> actions)`（`TransferRule.java` L32）は ID の文字列だけを持ち、種類を知らない。
- **共用領域で決めること**：
  - (a) 種類の表し方：`ephemeral` を残して共用領域用のコンポーネントを足すか、種類を列挙型（`FUNCTION` / `TEMP` / `SHARED` など）にするか。公開の正準コンストラクタの互換性に関わる。
  - (b) 許可する機能IDの集合：空を許すか。未定義の機能ID・`@temp`・他の共用領域の ID を書いたら拒否するか（`@temp` と同じく構築時の `IllegalArgumentException` が既存の流儀）。
  - (c) ID の名前空間：機能IDと共用領域の ID を同じ名前空間に置く（いまの重複検査をそのまま使える）か、別にするか。同じにすると `SpacePath#toString` やメッセージで混同しない。`/` の禁止は共用領域の ID にも必要（ディレクトリ名に使わないとしても、メッセージ・将来の拡張のため）。特別な接頭辞（`@` など）を予約するかも決める。
  - (d) 許可ルールに共用領域の ID を書けるか：依頼の「自機能ID領域と同じ判定」に従えば、共用領域は現在の機能IDに写して判定するので、共用領域の ID を書いたルールは意味を持たない。`@temp` と同じく構築時に拒否するのが一貫する。

### 3. `FileSpaces` の初期化：領域ルートの解決・作成・実パスの検査

- 基底ディレクトリが存在してディレクトリであることを確かめ、実パスに解決する（`FileSpaces.java` L75-82）。
- 領域ごとに、`baseReal.resolve(subPath)`（空なら基底ディレクトリ自体）を `Files.createDirectories` で作り（L89-95）、実パスに解決し（L96）、基底ディレクトリの実パスの配下か（L97-100）、ほかの領域ルートと（どちらの向きでも）重ならないか（L101-106）を確かめる。この重なりの検査は基底ディレクトリをまたいで実パスで行う（設定の検査は同じ基底ディレクトリの中の文字列の比較だけ）。
- 種類による振り分けは L108-112 の 1 か所だけ：`ephemeral` なら `tempRoot`、それ以外は `functionRoots`。
- 保持する状態は `functionRoots`（`Map<String, Path>`、L53）と `tempRoot`（`@Nullable Path`、L55）。パッケージ内の取得口は `functionRoot(String)`（L155-157）と `tempRoot()`（L160-162）。
- **共用領域への影響**：L108-112 の振り分けに共用領域を足し、`sharedRoots`（ID → 実パス）と、共用領域ごとの許可された機能IDの集合を持つ。どちらも `Map.copyOf` / `Set.copyOf` で不変にして、`FileSpaces` の不変性（L38）を保つ。作成と実パスの検査（L89-106）は種類に依存しないので、そのまま共用領域にも効く。

### 4. `FileSpaceManager` / `DefaultFileSpaceManager` の権限の判定

判定の部品（`DefaultFileSpaceManager.java`）：

| 部品 | 行 | 内容 |
|------|----|------|
| `ensureOpen` | L417-421 | 閉じた後は `SpaceAccessDeniedException` |
| `revalidate` | L427-431 | 受け取った `SpacePath` の相対パスを再検証（偽造への多重の防御） |
| `ownFunctionId` | L434-440 | 束縛されていて、かつ `functionRoots` にある機能ID。どちらかでなければ null |
| `isOwn` | L442-447 | 網羅の switch。`TempSpace` は `issuedTemps` にあるか、`FunctionSpace` は `ownFunctionId` と等しいか |
| `isListableOther` | L453-459 | `FunctionSpace` で、設定にあり、現在の機能IDとの間に（向きを問わず）ルールがあるか。`instanceof FunctionSpace` で判定 |
| `rootOf` | L462-474 | 網羅の switch。払い出していない一時領域・設定にない機能IDは `SpaceAccessDeniedException` |
| `requireDirect` | L477-484 | `ensureOpen` → `revalidate` → `isOwn` でなければ拒否 → `rootOf` |
| `checkTransfer` | L494-540 | copy / move の判定（5 を参照） |

操作ごとの判定：

| 操作 | 判定 | 行 |
|------|------|----|
| `createTempSpace` | `ensureOpen`、`tempRoot` がなければ拒否 | L77-91 |
| `currentSpace` | 束縛されていなければ拒否、`functionRoots` になければ拒否。戻り値の型は `FunctionSpace` | L93-104 |
| `space(functionId)` | null または `functionRoots` になければ拒否。戻り値の型は `FunctionSpace` | L106-113 |
| `listFiles` | `isOwn` または `isListableOther`。その後 `PathGuard.resolveFollowing(rootOf(space), ...)` | L117-157 |
| `newInputStream` / `readAllBytes` | `resolveReadable`（`requireDirect` → `resolveFollowing`）→ `requireRegularFile` | L161-247 |
| `newOutputStream` / `write` | `requireDirect` → `resolveFollowing`。既にある対象が通常のファイルでなければ拒否 | L249-298 |
| `createDirectories` | `requireDirect` → `resolveFollowing` | L300-309 |
| `delete` | `requireDirect` → 領域ルートを拒否 → `resolveEntry` | L311-334 |
| `copy` / `move` | `checkTransfer` → `resolveSource`（`resolveEntry`）→ `resolveTarget`（`resolveFollowing`） | L338-386、L543-569 |

- 直接操作（読み書き・ディレクトリ作成・削除）はすべて `requireDirect` を通る。**`isOwn` に共用領域の分岐（「現在の機能IDが、その共用領域で許可されているか」）を足すだけで、直接操作は自分の機能ID領域と同じ扱いになる。** `rootOf` には共用領域のルートを返す分岐を足す。
- `isOwn` と `rootOf` は網羅の switch なので、`Space` の permits に型を足すとコンパイルが通らなくなり、更新が強制される（`-Werror` もある）。一方、`isListableOther` の `instanceof FunctionSpace`（L454）と `checkTransfer` の `instanceof TempSpace`（L501、L510-511）は、新しい型を黙って「機能ID領域でも一時領域でもない」と扱うので、**手で確かめる必要がある**。
- `listFiles`：許可された共用領域は `isOwn` が true になるので一覧できる。許可されていない共用領域は `isListableOther` が false（`FunctionSpace` でない）なので拒否される。依頼の「他の機能IDは拒否」と合う。ただし、許可されていない共用領域を、自分の機能IDとの間に許可ルールがあることを理由に一覧させる設計にはしない（2(d) でルールに書けないなら、そもそも起きない）。
- 機能IDが束縛されていないとき、`ownFunctionId` は null なので、共用領域は自領域にならない（機能ID領域と同じ）。この扱いでよいか確かめる（一時領域は束縛なしでも使える。`TempSpaceLifecycleTest#tempSpaceWorksWithoutFunctionId`）。
- `currentSpace()` と `space(functionId)` は `FunctionSpace` を返す。共用領域のハンドルを返すメソッド（`sharedSpace(String id)` など）を足すなら、`FileSpaceManager` の抽象メソッドの追加になる。利用者が独自に実装したクラスはコンパイルできなくなる（`docs/design-notes.md` 14.7 で同じ判断を「互換性のない変更として受け入れた」前例がある）。ハンドルの取得では、設定にない ID だけを拒否し、許可の判定は操作時に行う（`space(functionId)` と同じ考え方）のが一貫する。手作りの `new SharedSpace(id)` でも操作できるかどうかは、`FunctionSpace` と同じく「できる（判定は操作時）」にすれば一貫する。
- `createTempSpace()` と `close()` は一時領域だけを扱う。共用領域は `close()` で消してはならない（機能ID領域と同じく永続）。

### 5. 転送の判定：`checkTransfer`、一時領域の写し替え、`TransferPolicy`

- 手順（`DefaultFileSpaceManager.java` L494-540。`docs/design-notes.md` 9.1 と同じ）：
  1. 自分のものでない一時領域が絡めば拒否（L500-503）。
  2. どちらも自領域でなければ拒否（L504-507）。
  3. `rootOf(from)`、`rootOf(to)`（L508-509。設定にない機能IDはここで拒否）。
  4. 両方が自分の一時領域なら許可（L512-515。機能IDの束縛を問わない）。
  5. 一時領域が絡み、機能IDが未束縛なら拒否。束縛されていれば一時領域を現在の機能IDに置き換える（L516-530）。
  6. 置き換えた ID が同じなら許可（L531-534）。
  7. 許可テーブル `allows(fromId, toId, action, current)` で判定（L535-539）。
- `TransferPolicy`（`TransferPolicy.java` L40-103）は `(from, to)` → 操作の集合の表で、設定の明示ルールだけを持つ（L57-64）。`@temp` を含む自動のルールはない。`currentFunctionId` は使わない。
- **共用領域を「現在の機能IDの領域として扱う」最小の変更**：手順 5 の `fromTemp` / `toTemp`（L510-511）を「現在の機能IDに写す領域か」（自分の一時領域、または許可された共用領域）に一般化する。そうすると次のようになる。
  - 許可された共用領域 ⇔ 自分の機能ID領域：ID が同じになり許可（手順 6）。
  - 許可された共用領域 ⇔ 自分の一時領域：同じく許可。
  - 許可された共用領域 S1 ⇔ 許可された共用領域 S2：同じく許可。
  - 許可された共用領域 → 他の機能ID領域 X：`(現在の機能ID, X)` のルールで判定。X → 共用領域は `(X, 現在の機能ID)`。
  - 機能IDが未束縛：共用領域は自領域にならない（4）ので、手順 2 で拒否されるか、相手が自分の一時領域なら手順 5 で拒否される。
- **注意すべき穴**：許可されていない共用領域 S と自分の機能ID領域の間の転送は、手順 2 を通ってしまう（自分の機能ID領域が自領域なので）。その後、手順 5 で S は写し替えられず、手順 7 で `S` の ID をそのまま許可テーブルで引く。2(d) で共用領域の ID をルールに書けないようにすれば拒否されるが、手順 1 と同じく「許可されていない共用領域が絡めば、許可テーブルを見る前に拒否する」明示の検査を足すほうが、意図がはっきりし、設定の検証に頼らずに済む（一時領域の手順 1 と同じ多重の防御）。
- **依頼の解釈で確かめること**：「共用領域と他領域の間のコピー、移動は自機能ID領域と同じ判定」は、上の写し替え（共用領域 ⇔ 自分の機能ID領域はルール不要、共用領域 ⇔ 他の機能ID領域は現在の機能IDのルール）と読める。共用領域の中身を、許可ルールを持つ他の機能IDへ渡す経路が増える（例：機能 A が共用領域 S から自分のルールで外部連携の領域へ送れる）ので、要件で明示しておく。
- `TransferPolicy#hasAnyRule`（L100-102）は `listFiles` の他の機能ID領域の判定だけに使う。共用領域には関係しない（許可されていれば自領域、されていなければ拒否）。

### 6. 別ファイルシステム・アトミックな経路

- move は `ATOMIC_MOVE` を試し（`AtomicMover.DEFAULT`、`AtomicMover.java` L36）、`AtomicMoveNotSupportedException` のときだけ「アトミックなコピー → 元の削除」に切り替える（`DefaultFileSpaceManager.java` L363-385）。アトミックに移動する前に、配下のリンクと予約名を検査する（`ensureTransferable` L722-743）。
- copy は送信先と同じディレクトリの一時名 `.filespace-tmp-<UUID>` にコピーし、ファイルはハードリンク（`LinkCreator`）、ディレクトリは存在確認 + `ATOMIC_MOVE` で付け替える（L590-609、L655-680）。
- `write` は一時名に書いてから、`overwrite` が false なら `installFile`、true なら `mover.move` で置き換える（L629-646）。
- これらは種類に依存しないので、共用領域が別の基底ディレクトリ（別のマウント）にあっても、そのまま動く。
- **共用領域で増えるリスク**：共用領域は複数の機能IDの処理から同時に書かれる。ファイルの copy（ハードリンク）と `write` はアトミックで、最後に確定したものが残る（`FileSpaceManager.java` L119-134）。ディレクトリの付け替えの競合（`docs/design-notes.md` L240-244）と、属性の確認から開くまでの TOCTOU（L69、L192-194）は、自分の機能ID領域より起きやすくなる。脅威モデル「領域内に書き込むのはこのアプリだけ」は共用領域でも保たれるが、同じアプリの別の処理が同時に書く前提を要件に書いておく。

### 7. `PathGuard` と、偽造した `SpacePath` の拒否

- `PathGuard.resolveFollowing(rootReal, relativePath)`（`PathGuard.java` L51-79）：存在する最も近い祖先（リンク自体も「存在する」）まで実パスに解決し、残りを結合して `startsWith(rootReal)` を確かめる。リンク先のないリンクは拒否する。
- `PathGuard.resolveEntry`（L96-109）：末尾の要素はリンクをたどらない。末尾の `.` / `..` は `InvalidSpacePathException`（R-01 の多重の防御）。
- 偽造への防御は 3 段（`docs/design-notes.md` 8.1）：`SpacePath` が sealed（`SpacePath.java` L31）、マネージャの `revalidate`（`DefaultFileSpaceManager.java` L427-431）、`resolveEntry` の末尾の検査。`ForgedSpacePathTest` が、検証を経ない `DefaultSpacePath` を同じパッケージから作って、`delete` / `move` / `copy` / `newOutputStream` / `listFiles` が拒否されることを確かめている（L61-121）。
- `PathGuard` は領域ルートの実パスだけを受け取り、種類を知らない。共用領域でも変更は要らない。共用領域についても、偽造したパスが拒否されることをテストで確かめるとよい。

### 8. 既存のテストと、共用領域で広げるテスト

| 領域 | 既存のテスト | 共用領域で足すこと |
|------|------------|------------------|
| 直接操作の権限 | `AccessControlTest`（8。自領域の操作、他の機能ID領域の拒否、一覧、転送のルール、他インスタンスの一時領域） | 許可された機能IDの読み書き・作成・削除・一覧、許可されていない機能IDの拒否、未束縛の拒否 |
| 一時領域の写し替え | `TempSpacePermissionTest`（8。`spacesWith(rules)` でルールを差し替えて検証） | 同じ形の新しいテストクラス（例：`SharedSpacePermissionTest`）。共用領域 ⇔ 自分の機能ID領域・一時領域・別の共用領域、共用領域 ⇔ 他の機能ID領域のルールの向き、許可されていない共用領域が絡む転送の拒否 |
| 許可テーブル | `TransferPolicyTest`（6） | 共用領域の ID を含むルールが作られない（拒否される）こと |
| ハンドルの取得 | `ExecutionContextTest`（7。`space` の未定義 ID・`@temp`・null の拒否） | 共用領域のハンドルの取得、`space(共用領域の ID)` の拒否 |
| 設定の検証 | `config/FileSpacesConfigTest`（16。重複、`@temp` のルール、重なり、サブパス） | 共用領域の定義、許可する機能IDの検証、ID の重複、ルールへの記載の拒否、重なり |
| 初期化 | `FileSpacesInitTest`（6。ルートの作成、既存の再利用、リンクで外に出る、重なり） | 共用領域のルートの作成と、別の基底ディレクトリをまたぐ重なり |
| 境界 | `TraversalAttackTest`（15）、`ForgedSpacePathTest`（7） | 共用領域での `..`・リンク・偽造の拒否 |
| copy / move の動き | `CopyMoveTest`（14）、`AtomicCopyTest`（15） | 別ファイルシステムの共用領域への move（`CROSS_FS`） |
| 一時領域の寿命 | `TempSpaceLifecycleTest`（5） | `close()` が共用領域を消さないこと |

- 共通部分：`TestConfigs.specSpaces()`（L40-46）と `SpaceTestSupport.functionDir`（L72-79、機能IDを switch で列挙）は、ほぼすべてのテストクラスの土台である。共用領域を `specConfig` に足すと全テストの初期化が変わるので、共用領域を含む構成は別のファクトリ（例：`TestConfigs.sharedConfig(...)`）にするか、足しても既存の期待（ディレクトリの数など）が変わらないことを確かめる。

### 9. 新しいコードが守る制約

- **NullAway**（main だけ。`build.gradle.kts` L202-204）：`@NullMarked` のパッケージ（`package-info.java`）で、null を取りうる箇所に `@Nullable` を付ける。マップの `get` の結果は null になりうる（`rootOf` L465-468、`FileSpaces` L89 の `Objects.requireNonNull` の書き方に合わせる）。
- **Error Prone + `-Xlint:all -Werror`**（L140-143）：switch の網羅、未使用の変数、`serialVersionUID`（例外を足す場合）などの警告もビルドの失敗になる。新しい `Space` の型を足すと、`isOwn` と `rootOf` の switch はエラーになるので、必ず分岐を足す。
- **Spotless**（L172-196）：新しい Java ファイル（`package-info.java` を含む）とテストの先頭に、Apache License 2.0 のヘッダ（`Copyright 2026 agwlvssainokuni`）が必要。`spotlessCheck` は `check` に含まれる。
- **ArchUnit**：本体のクラスは `cherry.filespace` か `cherry.filespace.config` に置く（新しいサブパッケージにファイル API を使うクラスを置くと、`FileSpaceArchRulesTest#mainClassesHaveNoViolation` が失敗する）。testFixtures のルールはファイル API を使わない。
- **本体の依存**：JDK と JSpecify だけ（NFR4。`build.gradle.kts` L41-45）。
- **例外の流儀**：設定の不正は `IllegalArgumentException`、実行時の権限違反は `SpaceAccessDeniedException`（`docs/design-notes.md` 1.1）。
- **プロジェクトのルール**：ビルドは Gradle Wrapper、バージョンは `0.0.0`。

### 10. 事例アプリ（`examples/spring-boot-sample/`）

- 事例は `currentSpace()` の機能ID領域と、一時領域だけを使う（`FileController.java` L80-152）。許可ルールは空（`FileSpacesConfiguration.java` L94-97）。共用領域は使わない。
- 設定の組み立ては `SpaceDefinition.function` / `temp` のファクトリと、`FileSpacesConfig` の 3 引数の正準コンストラクタだけを使う（L87-98）。これらの形を保てば、事例は変更なしでコンパイルでき、動く。
- 例外の変換（`ApiExceptionHandler.java` L62-107）は例外の型だけを見るので、共用領域の拒否も 403 になる。
- **事例を更新するかは別の判断**：共用領域の使い方を見せるなら、`SampleProperties` に共用領域の定義（ID、サブパス、許可する機能ID）を足し、`FileController` に共用領域を読み書きするエンドポイントを足すことになる。その場合、`FileApiIntegrationTest`（18）と `StartupValidationTest`（10）を広げる。

### 11. `docs/design-notes.md` と README の関係する章

- 1.1 例外体系（L8-20）：`SpaceAccessDeniedException` を投げる場面の表に、共用領域の拒否を足す。
- 4 章 計画の範囲外で決めたこと（L71-82）：領域の重なりの禁止（L76）、機能IDが束縛されていない場合（L79）、他の機能ID領域の `listFiles`（L80）。共用領域の未束縛時の扱いを足す。
- 5 章 `ScopedValue` の伝播（L84-90）：共用領域も機能IDの束縛に依存する。
- 9 章 一時領域の権限（L196-225）：判定の順序（L208-215）と「現在の機能IDとして扱う」考え方（L200-206、L217）。共用領域は同じ考え方の拡張なので、この章を一般化するか、新しい章で手順を書き直す。
- 10 章 アトミックなコピー（L227-268）：競合の限界（10.2）は共用領域で起きやすくなる。
- 14.7 抽象メソッドの追加の影響（L540-546）：`FileSpaceManager` にメソッドを足す場合の前例。
- README の「操作の許可」の表（`README.md` L63-71）と「設定の組み立て方」（L21-59）に共用領域の列・例を足す。
