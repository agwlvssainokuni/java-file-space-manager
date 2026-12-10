/*
 * Copyright 2026 agwlvssainokuni
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package cherry.filespace;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

/**
 * 領域ベースのファイル操作の入口。
 *
 * <p>処理単位（1 リクエスト、1 バッチ処理）ごとに {@link FileSpaces#openManager()} で作り、
 * 処理の終わりに {@link #close()} する。1 つのインスタンスは 1 スレッドから使う前提で、スレッドセーフではない。
 *
 * <p>「自領域」とは、現在の機能ID（{@link ExecutionContext#FUNCTION_ID}）の機能ID領域と、
 * このインスタンスが払い出した一時領域と、現在の機能ID に使用を許可した共用領域と、現在の機能ID の実行領域のうち
 * 現在の実行のもの（実行識別名 {@link ExecutionContext#RUN_NAME} を束縛していればその実行領域だけ、束縛していなければ
 * 現在の機能ID のすべての実行領域）である。直接操作は自領域に対してのみ許可する。
 * すべての操作で、対象の実パスが領域ルートの実パス配下にあることを検証する。
 */
public interface FileSpaceManager extends AutoCloseable {

    /**
     * 自分専用の一時領域を新たに払い出す（複数回呼び出し可）。
     *
     * @return 新しい一時領域
     * @throws SpaceAccessDeniedException 一時領域が設定されていない場合、または閉じた後の場合
     * @throws SpaceIoException ディレクトリを作れなかった場合
     */
    TempSpace createTempSpace();

    /**
     * 現在の実行コンテキスト（ScopedValue）に紐づく自分の機能ID領域を取得する。
     *
     * @return 自分の機能ID領域
     * @throws SpaceAccessDeniedException 機能IDが束縛されていない、または設定にない場合
     */
    FunctionSpace currentSpace();

    /**
     * 指定した機能IDの領域ハンドルを取得する。ハンドルの取得自体は権限を与えない。
     *
     * @param functionId 機能ID
     * @return 機能ID領域のハンドル
     * @throws SpaceAccessDeniedException 設定にない機能IDの場合
     */
    FunctionSpace space(String functionId);

    /**
     * 指定した ID の共用領域のハンドルを取得する。ハンドルの取得自体は権限を与えない。
     *
     * <p>設定にない ID（機能ID・{@code @temp} を含む）だけを拒否する。現在の機能ID がその共用領域の使用を
     * 許可されているかは、ここでは見ず、操作のときに判定する（{@link #space(String)} と同じ考え方）。
     * 許可された機能ID は、共用領域を自分の機能ID領域と同じように操作でき、copy / move の判定でも共用領域を
     * 現在の機能ID の領域として扱う。
     *
     * @param id 共用領域の ID
     * @return 共用領域のハンドル
     * @throws SpaceAccessDeniedException 設定にない共用領域の ID の場合、または閉じた後の場合
     */
    SharedSpace sharedSpace(String id);

    /**
     * 現在の実行コンテキスト（ScopedValue）に紐づく自分の実行領域を取得する。
     *
     * <p>機能ID（{@link ExecutionContext#FUNCTION_ID}）と実行識別名（{@link ExecutionContext#RUN_NAME}）がどちらも
     * 束縛されていて、その組が設定にあれば、その実行領域のハンドルを返す。
     *
     * @return 自分の実行領域
     * @throws SpaceAccessDeniedException 機能ID が束縛されていない・設定にない場合、実行識別名が束縛されていない場合、
     *     組が設定にない場合、または閉じた後の場合
     */
    RunSpace currentRunSpace();

    /**
     * 指定した機能ID と実行識別名の実行領域のハンドルを取得する。ハンドルの取得自体は権限を与えない。
     *
     * <p>設定にない組だけを拒否する。束縛（機能ID・実行識別名）によらずハンドルを返し、使えるかどうかは操作のときに
     * 判定する（{@link #space(String)} と同じ考え方）。実行識別名を束縛しない処理（振り分け・準備）が、自分の機能ID の
     * 実行領域を使うときや、ほかの機能ID の実行領域と copy / move するときに使う。
     *
     * @param functionId 持ち主の機能ID
     * @param runName 実行識別名
     * @return 実行領域のハンドル
     * @throws SpaceAccessDeniedException 引数が null の場合、組が設定にない場合、または閉じた後の場合
     */
    RunSpace runSpace(String functionId, String runName);

    /**
     * ディレクトリ直下の一覧を名前の昇順で取得する。シンボリックリンクは含めない。
     *
     * <p>自領域に加え、現在の機能IDとの間に（向きを問わず）copy / move の許可ルールがある他の機能ID領域と、
     * その機能ID の実行領域も一覧できる。一時領域を払い出しているかどうかは条件にしない。機能IDが束縛されていなければ、
     * 他の機能ID領域は一覧できない。現在の機能ID の実行領域のうち自領域でないもの（実行識別名を束縛した処理から見た、
     * 同じ機能ID の別の実行の実行領域）は一覧できない。
     * {@link SpacePath} で表せない名前（バックスラッシュを含む名前、copy の作業中の一時名に使う予約接頭辞
     * {@code .filespace-tmp-} で始まる名前など）の要素は一覧に含めない。
     *
     * @param directory 対象ディレクトリ
     * @return 直下の要素
     * @throws SpaceAccessDeniedException 権限がない、または領域外に到達する場合
     * @throws SpaceIoException ディレクトリが存在しない・ディレクトリでない・読めない場合
     */
    List<SpaceEntry> listFiles(SpacePath directory);

    /**
     * 領域内ファイルの読み込み。
     * 対象は自領域（自機能ID領域・このインスタンスが払い出した一時領域・使ってよい共用領域・自分の実行領域）のみ。
     *
     * @param file 対象ファイル
     * @return 読み込みストリーム（呼び出し側が閉じる）
     * @throws SpaceAccessDeniedException 権限がない、または領域外に到達する場合
     * @throws SpaceIoException 開けなかった場合
     */
    InputStream newInputStream(SpacePath file);

    /**
     * 領域内ファイルの内容をすべて読み込む。
     * 対象は自領域（自機能ID領域・このインスタンスが払い出した一時領域・使ってよい共用領域・自分の実行領域）のみ。
     *
     * <p>権限と検査は {@link #newInputStream(SpacePath)} と同じ。対象の実パスが領域内にあり、通常のファイルで
     * あることを確かめてから読む。空のファイルでは長さ 0 の配列を返す。
     *
     * <p>読み込める大きさには上限（{@code Integer.MAX_VALUE - 8} バイト。JDK の配列の実質の上限）がある。
     * 読む前に大きさを見て、上限を超えていれば読まずに {@link SpaceIoException} にする。読む途中でファイルが
     * 伸びて上限を超えた場合も、そこで打ち切って {@link SpaceIoException} にする（{@link OutOfMemoryError} にはしない）。
     *
     * @param file 対象ファイル
     * @return ファイルの内容（新しい配列）
     * @throws SpaceAccessDeniedException 権限がない、領域外に到達する、または通常のファイルでない場合
     * @throws SpaceIoException ファイルが存在しない・読めない、または大きさが上限を超える場合
     */
    byte[] readAllBytes(SpacePath file);

    /**
     * 領域内ファイルの書き込み・作成。親ディレクトリがなければ作る。
     * 対象は自領域（自機能ID領域・このインスタンスが払い出した一時領域・使ってよい共用領域・自分の実行領域）のみ。
     *
     * @param file 対象ファイル
     * @param overwrite true なら既存ファイルを上書きする。false で既にファイルがあれば失敗する
     * @return 書き込みストリーム（呼び出し側が閉じる）
     * @throws SpaceAccessDeniedException 権限がない、または領域外に到達する場合
     * @throws SpaceIoException 既にファイルがある（overwrite が false）、または開けなかった場合
     */
    OutputStream newOutputStream(SpacePath file, boolean overwrite);

    /**
     * 領域内ファイルに、バイト列をすべて書き込む。親ディレクトリがなければ作る。
     * 対象は自領域（自機能ID領域・このインスタンスが払い出した一時領域・使ってよい共用領域・自分の実行領域）のみ。
     *
     * <p>権限と検査は {@link #newOutputStream(SpacePath, boolean)} と同じ。ただし、{@code data} が null かどうかを
     * 権限の検査より先に確かめる。長さ 0 の配列を書くと空のファイルになる。
     *
     * <p>書き込みはアトミックに確定する。対象と同じディレクトリに予約接頭辞 {@code .filespace-tmp-} で始まる一時名で
     * 書き終えてから、対象の名前に付け替える。読む側は、対象の名前で書きかけの内容を見ない。失敗した場合は一時名の
     * ファイルを削除する。ディスクへの書き出し（{@code fsync}）は保証しない。
     *
     * <ul>
     *   <li>{@code overwrite} が false：{@link #copy} と同じ付け替えで確定する。対象が既にあれば失敗し、既存の内容は
     *       変えない。
     *   <li>{@code overwrite} が true：対象を一度の操作（アトミックな移動）で置き換える。対象がなければ作る。
     *       アトミックに置き換えられない場合は失敗し、既存の内容は変えない（アトミックでない書き方には切り替えない）。
     *       置き換えではファイルの実体が新しくなるため、既存のファイルの権限・所有者・ほかのハードリンクは引き継がない
     *       （{@link #newOutputStream(SpacePath, boolean)} の上書きは、その場で切り詰めるため引き継ぐ）。
     * </ul>
     *
     * <p>同じ対象に同時に書き込んだ場合は、最後に確定したものが残る。途中の内容は見えない。
     *
     * @param file 対象ファイル
     * @param data 書き込む内容（null 不可）
     * @param overwrite true なら既存ファイルを置き換える。false で既にファイルがあれば失敗する
     * @throws NullPointerException {@code data} が null の場合
     * @throws SpaceAccessDeniedException 権限がない、領域外に到達する、または既にある対象が通常のファイルでない場合
     * @throws SpaceIoException 既にファイルがある（overwrite が false）、書き込めなかった、または確定（付け替え）に
     *     失敗した場合
     */
    void write(SpacePath file, byte[] data, boolean overwrite);

    /**
     * ディレクトリ作成。途中のディレクトリも作る。
     * 対象は自領域（自機能ID領域・このインスタンスが払い出した一時領域・使ってよい共用領域・自分の実行領域）のみ。
     *
     * @param directory 対象ディレクトリ
     * @throws SpaceAccessDeniedException 権限がない、または領域外に到達する場合
     * @throws SpaceIoException 作れなかった場合
     */
    void createDirectories(SpacePath directory);

    /**
     * ファイルまたはディレクトリの削除。ディレクトリは配下ごと削除する。
     * 対象は自領域（自機能ID領域・このインスタンスが払い出した一時領域・使ってよい共用領域・自分の実行領域）のみ。
     *
     * <p>対象がシンボリックリンクの場合はリンク自体だけを削除し、リンク先はたどらない。
     * 領域ルート自体は削除できない。
     *
     * @param target 対象
     * @throws SpaceAccessDeniedException 権限がない、領域ルートを指す、または領域外に到達する場合
     * @throws SpaceIoException 存在しない、または削除できなかった場合
     */
    void delete(SpacePath target);

    /**
     * 領域間コピー（自領域どうしの暗黙の許可 + 設定された許可ルールに基づく）。
     *
     * <p>自分の一時領域は、許可判定では現在の機能IDの領域として扱う。一時領域どうし、一時領域と自機能ID領域の
     * 間はルールなしで許可し、一時領域と他の機能ID領域の間は現在の機能IDのルールで判定する。
     * 現在の機能ID に使用を許可した共用領域も同じく現在の機能IDの領域として扱う。許可されていない共用領域が
     * 絡む場合は、ルールを見る前に拒否する。
     *
     * <p>実行領域は、持ち主の機能ID の領域として扱う。自領域の実行領域と自機能ID領域・一時領域・使ってよい共用領域の
     * 間はルールなしで許可し、ほかの機能ID の実行領域とは、その機能ID とのルールで判定する。現在の機能ID の実行領域の
     * うち自領域でないもの（同じ機能ID の別の実行の実行領域）が絡む場合は、ルールを見る前に拒否する。
     *
     * <p>コピー先と同じディレクトリに予約接頭辞 {@code .filespace-tmp-} で始まる一時名でコピーし、完成してから
     * コピー先の名前に付け替える。コピー中、コピー先の名前には何も現れない。失敗した場合は自分が作った一時名の
     * ものだけを削除し、コピー先の名前にあるものには触れない。
     *
     * @param source コピー元（ファイル、またはディレクトリなら配下ごと）
     * @param target コピー先（存在してはならない。親ディレクトリがなければ作る）
     * @throws SpaceAccessDeniedException 許可されない、シンボリックリンクまたは予約接頭辞で始まる名前を含む、
     *     または領域外に到達する場合
     * @throws InvalidSpacePathException 自分自身の配下へコピーしようとした場合
     * @throws SpaceIoException コピー先が既にある（付け替えの直前に作られた場合を含む）、またはコピーに失敗した場合
     */
    void copy(SpacePath source, SpacePath target);

    /**
     * 領域間移動（自領域どうしの暗黙の許可 + 設定された許可ルールに基づく。判定は {@link #copy} と同じ）。
     *
     * <p>まずアトミックな移動を試し、別ファイルシステムのためにできなければ「コピー → 元を削除」に切り替える。
     * このコピーは {@link #copy} と同じく一時名を経由し、完成してから元を削除する。
     *
     * @param source 移動元（領域ルートは不可）
     * @param target 移動先（存在してはならない。親ディレクトリがなければ作る）
     * @throws SpaceAccessDeniedException 許可されない、領域ルートを移動しようとした、シンボリックリンクまたは
     *     予約接頭辞で始まる名前を含む、または領域外に到達する場合
     * @throws InvalidSpacePathException 自分自身の配下へ移動しようとした場合
     * @throws SpaceIoException 移動先が既にある、または移動に失敗した場合
     */
    void move(SpacePath source, SpacePath target);

    /**
     * 領域の中身を、領域ルートの直下の {@code backup/<日時>} へ退避する（履歴バックアップ）。
     *
     * <p>対象は自領域（自機能ID領域・使ってよい共用領域・自分の実行領域）のみ。判定は直接操作と同じで、許可ルールは
     * 見ない。自領域でない領域は、許可ルールがあっても拒否する。一時領域は、払い出したものでも拒否する。
     * 拒否した場合は、何も作らず何も移さない。
     *
     * <p>退避先は {@code backup/<日時>} で、{@code <日時>} は退避を始めたときの時刻をサーバーの既定のタイムゾーンで
     * {@code yyyy-MM-dd_HHmmssSSS} の形（例 {@code 2026-12-10_153012345}）にしたもの。{@code backup} がなければ
     * ディレクトリとして作る。
     *
     * <p>領域ルートの配下を、シンボリックリンクをたどらずに歩き、各項目を退避先の同じ相対パスへ移す。
     * <ul>
     *   <li>ディレクトリは元の場所に残し、退避先の同じ相対パスに（既定の属性で）作ってから中に入る。中が空の
     *       ディレクトリも作る。元のディレクトリの権限・更新時刻は引き継がない。</li>
     *   <li>それ以外の項目（通常のファイル・シンボリックリンク・特殊ファイル・{@link SpacePath} で表せない名前の
     *       もの）は、その項目そのものを移す。シンボリックリンクはリンクそのものを移し、リンク先には触れない。
     *       名前が {@code .} で始まる項目も同じに扱う。</li>
     *   <li>移すときはまずアトミックな移動（名前の付け替え）を使う。別のファイルシステムのためにできなければ、
     *       通常のファイルは一時名を経由してコピーしてから元を消し、シンボリックリンクは同じリンク先のリンクを
     *       作ってから元を消す。特殊ファイルと、{@link SpacePath} で表せない名前の項目は、この場合は失敗にする。</li>
     *   <li>領域ルートの直下の {@code backup} とその配下、作業中の一時名（予約接頭辞 {@code .filespace-tmp-} で
     *       始まる名前。大文字小文字は区別しない）の項目は退避せず、元の場所に残す。ルートより下の階層にある
     *       {@code backup} という名前のディレクトリは、普通のディレクトリとして退避する。</li>
     * </ul>
     * 退避の後、元の場所にはディレクトリ（空になったもの）と、{@code backup}、作業中の一時名の項目だけが残る。
     * 退避の対象が 1 つもない領域でも、空の退避先を作って返す。
     *
     * <p>{@code backup} とその配下は普通のディレクトリとファイルで、一覧・読み取り・削除・copy・move などの
     * ほかの操作をそのまま使える。
     *
     * <p>途中で失敗した場合は、そこで止めて例外を投げる。それまでに移した項目は元に戻さない。例外の文には退避先の
     * {@link SpacePath} を載せる。排他は取らない。退避の最中に別の主体が領域に書き込んだものが退避されるか、元に残るかは
     * タイミングによる。
     *
     * @param space 対象の領域
     * @return 退避先（{@code backup/<日時>}）を指す {@link SpacePath}
     * @throws NullPointerException {@code space} が null の場合
     * @throws SpaceAccessDeniedException 閉じた後の場合、一時領域の場合、自領域でない場合、または設定にない領域の場合
     * @throws SpaceIoException 領域ルートの直下の {@code backup} がディレクトリでない（原因
     *     {@link java.nio.file.NotDirectoryException}）、退避先が既にある（原因
     *     {@link java.nio.file.FileAlreadyExistsException}）、{@code backup} や退避先を作れない、または移している
     *     途中で失敗した場合
     */
    SpacePath backup(Space space);

    /**
     * このインスタンスで払い出した一時領域をすべて削除する。2 回目以降は何もしない。
     *
     * @throws SpaceIoException 一部の一時領域を削除できなかった場合（残りの削除は試みたうえで投げる）
     */
    @Override
    void close();
}
