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

import cherry.filespace.config.TransferAction;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileSystemException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * {@link FileSpaceManager} の実装。スレッドセーフではない。
 *
 * <p>自領域は「現在の機能IDの機能ID領域」と「このインスタンスが払い出した一時領域」と「現在の機能ID に使用を
 * 許可した共用領域」。一時領域は、払い出した ID からルートの実パスへの対応表で管理する。一時領域が自領域か
 * どうかは ID がこの表にあるかで決まるので、同じ ID で作った {@code TempSpace} も自領域として扱い、表にない ID の
 * {@code TempSpace} は自領域とみなさない。共用領域は、機能ID が束縛され、設定にあり、その共用領域の使ってよい
 * 機能ID に含まれるときだけ自領域とみなす。実行領域は、持ち主が現在の機能ID で、組が設定にあり、実行識別名を
 * 束縛していないか、束縛した実行識別名と等しいときだけ自領域とみなす。
 *
 * <p>copy（と move の別ファイルシステム用フォールバック）は、送信先と同じディレクトリに予約接頭辞
 * {@code .filespace-tmp-} で始まる一時名でコピーし、完成してから最終名に付け替える。
 * {@link #write} も同じ一時名に書き終えてから、最終名に付け替える。
 */
final class DefaultFileSpaceManager implements FileSpaceManager {

    private static final LinkOption NOFOLLOW = LinkOption.NOFOLLOW_LINKS;

    /** {@link #readAllBytes} で読み込める大きさの上限（バイト）。JDK の配列の実質の上限に合わせる。 */
    static final int MAX_READ_BYTES = Integer.MAX_VALUE - 8;

    /** 退避先をまとめる、領域ルートの直下のディレクトリの名前。 */
    static final String BACKUP_DIR = "backup";

    /** 退避先の名前の形（{@code yyyy-MM-dd_HHmmssSSS}。0 埋め）。 */
    private static final DateTimeFormatter BACKUP_NAME_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd_HHmmssSSS", Locale.ROOT);

    private final FileSpaces spaces;
    private final AtomicMover mover;
    private final LinkCreator linkCreator;
    /** 退避の時刻を取る時計。 */
    private final Clock clock;
    private final Map<String, Path> issuedTemps = new LinkedHashMap<>();
    private boolean closed;

    DefaultFileSpaceManager(FileSpaces spaces, AtomicMover mover, LinkCreator linkCreator, Clock clock) {
        this.spaces = Objects.requireNonNull(spaces, "spaces");
        this.mover = Objects.requireNonNull(mover, "mover");
        this.linkCreator = Objects.requireNonNull(linkCreator, "linkCreator");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    // ---- 領域 ----

    @Override
    public TempSpace createTempSpace() {
        ensureOpen();
        Path tempRoot = spaces.tempRoot()
                .orElseThrow(() -> new SpaceAccessDeniedException("一時領域（@temp）が設定されていません"));
        String id = UUID.randomUUID().toString();
        Path dir = tempRoot.resolve(id);
        try {
            Files.createDirectory(dir);
        } catch (IOException e) {
            throw new SpaceIoException("一時領域を作れません: " + id, e);
        }
        issuedTemps.put(id, dir);
        return new TempSpace(id);
    }

    @Override
    public FunctionSpace currentSpace() {
        ensureOpen();
        if (!ExecutionContext.FUNCTION_ID.isBound()) {
            throw new SpaceAccessDeniedException("機能ID が束縛されていません");
        }
        String functionId = ExecutionContext.FUNCTION_ID.get();
        if (spaces.functionRoot(functionId).isEmpty()) {
            throw new SpaceAccessDeniedException("設定にない機能ID です: " + functionId);
        }
        return new FunctionSpace(functionId);
    }

    @Override
    public FunctionSpace space(String functionId) {
        ensureOpen();
        if (functionId == null || spaces.functionRoot(functionId).isEmpty()) {
            throw new SpaceAccessDeniedException("設定にない機能ID です: " + functionId);
        }
        return new FunctionSpace(functionId);
    }

    @Override
    public SharedSpace sharedSpace(String id) {
        ensureOpen();
        // 設定にない ID だけを拒否する。許可は操作のときに判定する
        if (id == null || spaces.sharedRoot(id).isEmpty()) {
            throw new SpaceAccessDeniedException("設定にない共用領域です: " + id);
        }
        return new SharedSpace(id);
    }

    @Override
    public RunSpace currentRunSpace() {
        ensureOpen();
        if (!ExecutionContext.FUNCTION_ID.isBound()) {
            throw new SpaceAccessDeniedException("機能ID が束縛されていません");
        }
        String functionId = ExecutionContext.FUNCTION_ID.get();
        if (spaces.functionRoot(functionId).isEmpty()) {
            throw new SpaceAccessDeniedException("設定にない機能ID です: " + functionId);
        }
        if (!ExecutionContext.RUN_NAME.isBound()) {
            throw new SpaceAccessDeniedException("実行識別名が束縛されていません（機能ID: " + functionId + "）");
        }
        String runName = ExecutionContext.RUN_NAME.get();
        if (!spaces.isRunDefined(functionId, runName)) {
            throw new SpaceAccessDeniedException("設定にない実行領域です: " + functionId + "/" + runName);
        }
        return new RunSpace(functionId, runName);
    }

    @Override
    public RunSpace runSpace(String functionId, String runName) {
        ensureOpen();
        // 設定にない組だけを拒否する。許可は操作のときに判定する
        if (functionId == null || runName == null || !spaces.isRunDefined(functionId, runName)) {
            throw new SpaceAccessDeniedException("設定にない実行領域です: " + functionId + "/" + runName);
        }
        return new RunSpace(functionId, runName);
    }

    // ---- 一覧 ----

    @Override
    public List<SpaceEntry> listFiles(SpacePath directory) {
        ensureOpen();
        revalidate(directory, "directory");
        Space space = directory.space();
        if (!isOwn(space)) {
            // 許可されていない共用領域には、一覧の例外もない
            if (space instanceof SharedSpace shared) {
                throw new SpaceAccessDeniedException(deniedShared(shared));
            }
            // 現在の機能ID の実行領域で自領域でないもの（同じ機能ID の別の実行）は、一覧も拒否する
            if (space instanceof RunSpace run && isSameFunctionOtherRun(run)) {
                throw new SpaceAccessDeniedException(deniedRun(run) + ": " + directory);
            }
            if (!isListableOther(space)) {
                throw new SpaceAccessDeniedException("一覧する権限がありません: " + directory);
            }
        }
        Path dir = PathGuard.resolveFollowing(rootOf(space), directory.relativePath());
        if (!Files.exists(dir)) {
            throw new SpaceIoException("ディレクトリが存在しません: " + directory, new NoSuchFileException(dir.toString()));
        }
        if (!Files.isDirectory(dir)) {
            throw new SpaceIoException("ディレクトリではありません: " + directory, new NotDirectoryException(dir.toString()));
        }
        List<SpaceEntry> entries = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            for (Path child : stream) {
                if (SpacePathSupport.isReservedName(child.getFileName().toString())) {
                    continue; // copy の作業中の一時名は一覧に含めない
                }
                BasicFileAttributes attrs = Files.readAttributes(child, BasicFileAttributes.class, NOFOLLOW);
                if (!attrs.isRegularFile() && !attrs.isDirectory()) {
                    continue; // シンボリックリンクと特殊ファイルは一覧に含めない
                }
                SpacePath childPath;
                try {
                    childPath = directory.resolve(child.getFileName().toString());
                } catch (InvalidSpacePathException e) {
                    continue; // SpacePath で表せない名前は一覧に含めない
                }
                entries.add(attrs.isDirectory()
                        ? new SpaceEntry(childPath, SpaceEntry.EntryType.DIRECTORY, 0)
                        : new SpaceEntry(childPath, SpaceEntry.EntryType.FILE, attrs.size()));
            }
        } catch (IOException e) {
            throw new SpaceIoException("一覧を取得できません: " + directory, e);
        }
        entries.sort(Comparator.comparing(e -> e.path().fileName()));
        return List.copyOf(entries);
    }

    // ---- 直接操作 ----

    @Override
    public InputStream newInputStream(SpacePath file) {
        Path real = resolveReadable(file);
        requireRegularFile(file, real);
        try {
            return Files.newInputStream(real, NOFOLLOW);
        } catch (IOException e) {
            throw new SpaceIoException("ファイルを開けません: " + file, e);
        }
    }

    @Override
    public byte[] readAllBytes(SpacePath file) {
        return readAllBytesUpTo(file, MAX_READ_BYTES);
    }

    /**
     * {@link #readAllBytes(SpacePath)} の本体。上限を引数で受け取る（テストで小さな上限を渡すため。公開しない）。
     *
     * @param file 対象ファイル
     * @param limit 読み込める大きさの上限（バイト）
     * @return ファイルの内容
     */
    byte[] readAllBytesUpTo(SpacePath file, int limit) {
        Path real = resolveReadable(file);
        long size = requireRegularFile(file, real).size();
        // 読む前に大きさを見る。上限を超えていれば読まない
        if (size > limit) {
            throw new SpaceIoException("ファイルが大きすぎるため読み込めません（上限 " + limit + " バイト）: " + file,
                    new IOException("ファイルの大きさ " + size + " バイトが上限 " + limit + " バイトを超えています: " + real));
        }
        try (InputStream in = Files.newInputStream(real, NOFOLLOW)) {
            return readUpTo(in, limit);
        } catch (IOException e) {
            throw new SpaceIoException("ファイルを読み込めません: " + file, e);
        }
    }

    /**
     * ストリームを最後まで読む。ただし、上限 + 1 バイトまでしか読まず、上限を超えたら打ち切って失敗する
     * （大きさを見てから読み終わるまでにファイルが伸びた場合に、{@link OutOfMemoryError} を避けるため）。
     *
     * @param in 読み込むストリーム（閉じない）
     * @param limit 読み込める大きさの上限（バイト。0 以上）
     * @return 読み込んだ内容（上限以下の長さ）
     * @throws IOException 読み込みに失敗した、または上限を超えた場合
     */
    static byte[] readUpTo(InputStream in, int limit) throws IOException {
        if (limit < 0) {
            throw new IllegalArgumentException("上限は 0 以上にしてください: " + limit);
        }
        byte[] data = in.readNBytes(limit);
        if (in.read() != -1) {
            throw new IOException("読み込みの途中で大きさが上限 " + limit + " バイトを超えました");
        }
        return data;
    }

    /**
     * 読み込みの共通の検査（{@link #newInputStream} と {@link #readAllBytes}）の前半。自領域か、実パスで領域内かを
     * 確かめ、対象の実パスを返す。
     */
    private Path resolveReadable(SpacePath file) {
        Path root = requireDirect(file);
        return PathGuard.resolveFollowing(root, file.relativePath());
    }

    /**
     * 読み込みの共通の検査の後半。対象の属性を（リンクをたどらずに）読み、通常のファイルであることを確かめる。
     *
     * @param file 対象ファイル（メッセージ用）
     * @param real {@link #resolveReadable} で解決した実パス
     * @return 対象の属性
     */
    private static BasicFileAttributes requireRegularFile(SpacePath file, Path real) {
        // 通常のファイル以外（ディレクトリ・FIFO・デバイスなど）は開かない。FIFO は開くとブロックしうる
        BasicFileAttributes attrs;
        try {
            attrs = Files.readAttributes(real, BasicFileAttributes.class, NOFOLLOW);
        } catch (IOException e) {
            throw new SpaceIoException("ファイルを開けません: " + file, e);
        }
        if (!attrs.isRegularFile()) {
            throw new SpaceAccessDeniedException("通常のファイルではないため読み込めません: " + file);
        }
        return attrs;
    }

    @Override
    public OutputStream newOutputStream(SpacePath file, boolean overwrite) {
        Path root = requireDirect(file);
        Path real = PathGuard.resolveFollowing(root, file.relativePath());
        // 既にある対象が通常のファイルでなければ（ディレクトリ・FIFO・デバイスなど）開かない
        if (Files.exists(real, NOFOLLOW) && !Files.isRegularFile(real, NOFOLLOW)) {
            throw new SpaceAccessDeniedException("通常のファイルではないため書き込めません: " + file);
        }
        OpenOption[] options = overwrite
                ? new OpenOption[] {StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING,
                        StandardOpenOption.WRITE, NOFOLLOW}
                : new OpenOption[] {StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE, NOFOLLOW};
        try {
            Path parent = real.getParent();
            if (parent != null && real.startsWith(root) && !real.equals(root)) {
                Files.createDirectories(parent);
            }
            return Files.newOutputStream(real, options);
        } catch (IOException e) {
            throw new SpaceIoException("ファイルに書き込めません: " + file, e);
        }
    }

    @Override
    public void write(SpacePath file, byte[] data, boolean overwrite) {
        // data の検査を権限の検査より先に行う（引数の誤りは、どの領域を指していても同じ例外にするため）
        Objects.requireNonNull(data, "data");
        Path root = requireDirect(file);
        Path real = PathGuard.resolveFollowing(root, file.relativePath());
        // newOutputStream と同じく、既にある対象が通常のファイルでなければ書き込まない
        if (Files.exists(real, NOFOLLOW) && !Files.isRegularFile(real, NOFOLLOW)) {
            throw new SpaceAccessDeniedException("通常のファイルではないため書き込めません: " + file);
        }
        Path parent = real.getParent();
        if (parent == null || !real.startsWith(root) || real.equals(root)) {
            throw new SpaceAccessDeniedException("領域ルートには書き込めません: " + file);
        }
        try {
            Files.createDirectories(parent);
        } catch (IOException e) {
            throw new SpaceIoException("ファイルに書き込めません: " + file, e);
        }
        try {
            writeAtomically(real, data, overwrite);
        } catch (FileAlreadyExistsException e) {
            throw new SpaceIoException("既にファイルがあります: " + file, e);
        } catch (IOException e) {
            throw new SpaceIoException("ファイルに書き込めません: " + file, e);
        }
    }

    @Override
    public void createDirectories(SpacePath directory) {
        Path root = requireDirect(directory);
        Path real = PathGuard.resolveFollowing(root, directory.relativePath());
        try {
            Files.createDirectories(real);
        } catch (IOException e) {
            throw new SpaceIoException("ディレクトリを作れません: " + directory, e);
        }
    }

    @Override
    public void delete(SpacePath target) {
        Path root = requireDirect(target);
        if (target.relativePath().isEmpty()) {
            throw new SpaceAccessDeniedException("領域ルートは削除できません: " + target);
        }
        // 対象自体（リンクならリンク自体）を、親ディレクトリの実パスで検証して解決する
        Path entry = PathGuard.resolveEntry(root, target.relativePath());
        if (entry.equals(root)) {
            throw new SpaceAccessDeniedException("領域ルートは削除できません: " + target);
        }
        if (!Files.exists(entry, NOFOLLOW)) {
            throw new SpaceIoException("削除対象が存在しません: " + target, new NoSuchFileException(entry.toString()));
        }
        try {
            if (PathGuard.isSymbolicLink(entry) || !Files.isDirectory(entry, NOFOLLOW)) {
                Files.delete(entry);
            } else {
                deleteTree(entry);
            }
        } catch (IOException e) {
            throw new SpaceIoException("削除できません: " + target, e);
        }
    }

    // ---- copy / move ----

    @Override
    public void copy(SpacePath source, SpacePath target) {
        checkTransfer(source, target, TransferAction.COPY);
        Path src = resolveSource(source);
        Path dst = resolveTarget(source, src, target);
        try {
            // 配下のシンボリックリンク・予約接頭辞の名前は、コピーの走査の中で見つけ次第拒否する。
            // ツリーを 2 回歩かないため。拒否したときは自分の一時名のものだけを消す
            copyAtomically(src, dst);
        } catch (IOException e) {
            throw new SpaceIoException("コピーに失敗しました: " + source + " -> " + target, e);
        }
    }

    @Override
    public void move(SpacePath source, SpacePath target) {
        checkTransfer(source, target, TransferAction.MOVE);
        if (source.relativePath().isEmpty()) {
            throw new SpaceAccessDeniedException("領域ルートは移動できません: " + source);
        }
        Path src = resolveSource(source);
        if (src.equals(rootOf(source.space()))) {
            throw new SpaceAccessDeniedException("領域ルートは移動できません: " + source);
        }
        Path dst = resolveTarget(source, src, target);
        try {
            // アトミックな移動にはコピーの走査がなく、リンクや作業中の一時名がそのまま運ばれるため、
            // 移動の前に配下を調べる。フォールバックのコピーでも、走査の中で同じ検査をする
            ensureTransferable(src);
            mover.move(src, dst);
            return;
        } catch (AtomicMoveNotSupportedException e) {
            // 別ファイルシステム：アトミックなコピー → 元を削除 に切り替える
        } catch (IOException e) {
            throw new SpaceIoException("移動に失敗しました: " + source + " -> " + target, e);
        }
        try {
            copyAtomically(src, dst);
        } catch (IOException e) {
            throw new SpaceIoException("移動（コピー段階）に失敗しました。宛先には何も作っていません: "
                    + source + " -> " + target, e);
        }
        try {
            deleteTree(src);
        } catch (IOException e) {
            throw new SpaceIoException("移動（元の削除段階）に失敗しました。宛先は残しています: "
                    + source + " -> " + target, e);
        }
    }

    // ---- 退避 ----

    /**
     * {@inheritDoc}
     *
     * <p>判定（閉じたか → null → 一時領域 → 自領域か → 領域ルート）は、ファイルシステムに触れる前に済ませる。
     * 自領域の判定と拒否の文は、直接操作（{@link #requireDirect}）と同じものを使い、許可ルールは見ない。
     *
     * <p>既存の {@link #move} は使わない。{@code move} は領域ルートを送信元にできず、ディレクトリを配下ごと移し、
     * 配下のリンクと予約名を拒否するため、退避の決まりと合わない。
     */
    @Override
    public SpacePath backup(Space space) {
        ensureOpen();
        Objects.requireNonNull(space, "space");
        if (space instanceof TempSpace temp) {
            throw new SpaceAccessDeniedException("一時領域は退避できません: " + temp.id());
        }
        if (!isOwn(space)) {
            if (space instanceof SharedSpace shared) {
                throw new SpaceAccessDeniedException(deniedShared(shared));
            }
            if (space instanceof RunSpace run && isSameFunctionOtherRun(run)) {
                throw new SpaceAccessDeniedException(deniedRun(run));
            }
            throw new SpaceAccessDeniedException("自領域ではないため退避できません: " + space.id());
        }
        Path root = rootOf(space);

        // 退避先の準備。ここで失敗した場合は、項目を 1 つも移していない
        Path backupRoot = root.resolve(BACKUP_DIR);
        prepareBackupRoot(backupRoot, space.path(BACKUP_DIR));
        // 時刻は 1 回だけ取る
        String name = BACKUP_NAME_FORMAT.format(LocalDateTime.now(clock));
        SpacePath destination = space.path(BACKUP_DIR + "/" + name);
        Path dest = backupRoot.resolve(name);
        try {
            // 「なければ作る」1 回の操作で作る（確認と作成を分けない）
            Files.createDirectory(dest);
        } catch (FileAlreadyExistsException e) {
            throw new SpaceIoException("退避先が既にあります: " + destination, e);
        } catch (IOException e) {
            throw new SpaceIoException("退避先を作れません: " + destination, e);
        }

        // 移す。途中で失敗したら止めて、移した分は戻さない
        try {
            moveTree(root, backupRoot, dest);
        } catch (IOException e) {
            throw new SpaceIoException(failedMidway(destination), e);
        } catch (SpaceIoException e) {
            // コピーのフォールバックの後始末の失敗など。文を退避の失敗にそろえ、原因の I/O 例外を引き継ぐ
            throw new SpaceIoException(failedMidway(destination), e.getCause());
        }
        return destination;
    }

    /** 途中の失敗の文。実パスは書かず、退避先を {@link SpacePath} の形で示す。 */
    private static String failedMidway(SpacePath destination) {
        return "退避の途中で失敗しました。移した分は元に戻していません。退避先: " + destination;
    }

    /**
     * 領域ルートの直下の {@code backup} を用意する。リンクをたどらずに調べ、ディレクトリでなければ失敗する。
     * なければディレクトリとして作る。作ろうとしたときに別の主体が先に作っていた場合は、調べ直してディレクトリなら使う。
     *
     * @param backupRoot {@code backup} の実パス
     * @param backupRootPath {@code backup} の {@link SpacePath}（メッセージ用）
     */
    private static void prepareBackupRoot(Path backupRoot, SpacePath backupRootPath) {
        if (isExistingBackupRoot(backupRoot, backupRootPath)) {
            return;
        }
        try {
            Files.createDirectory(backupRoot);
        } catch (FileAlreadyExistsException e) {
            if (!isExistingBackupRoot(backupRoot, backupRootPath)) {
                throw new SpaceIoException("backup ディレクトリを作れません: " + backupRootPath, e);
            }
        } catch (IOException e) {
            throw new SpaceIoException("backup ディレクトリを作れません: " + backupRootPath, e);
        }
    }

    /**
     * 領域ルートの直下の {@code backup} が、ディレクトリとしてあれば true、なければ false を返す。リンクはたどらない。
     *
     * @throws SpaceIoException ディレクトリでないもの（ファイル・シンボリックリンク・特殊ファイル）がある場合
     *     （原因 {@link NotDirectoryException}）、または調べられない場合
     */
    private static boolean isExistingBackupRoot(Path backupRoot, SpacePath backupRootPath) {
        BasicFileAttributes attrs;
        try {
            attrs = Files.readAttributes(backupRoot, BasicFileAttributes.class, NOFOLLOW);
        } catch (NoSuchFileException e) {
            return false;
        } catch (IOException e) {
            throw new SpaceIoException("backup ディレクトリを調べられません: " + backupRootPath, e);
        }
        if (!attrs.isDirectory()) {
            throw new SpaceIoException("領域ルートの直下の backup がディレクトリではないため退避できません: " + backupRootPath,
                    new NotDirectoryException(backupRoot.toString()));
        }
        return true;
    }

    /**
     * 退避の本体。root の配下を、シンボリックリンクをたどらずに深さ優先で歩き、各項目を dest の同じ相対パスへ写す。
     *
     * <p>ディレクトリは、dest に同じ相対パスのディレクトリを（既定の属性で）作ってから中に入り、元は残す。中に入る前に
     * 作るので、移す先の親ディレクトリは必ずある。それ以外の項目は {@link #moveItem} で移す。領域ルートの直下の
     * {@code backup} と、予約接頭辞で始まる名前の項目は、移さず、中にも入らない。名前の検査（{@link SpacePath} への
     * 変換）はしない。歩く順番は決めない。
     *
     * @param root 領域ルートの実パス
     * @param backupRoot 領域ルートの直下の {@code backup} の実パス
     * @param dest 退避先の実パス（作成済み）
     * @throws IOException 歩けない、ディレクトリを作れない、または移せない場合（そこで止める）
     */
    private void moveTree(Path root, Path backupRoot, Path dest) throws IOException {
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                if (dir.equals(root)) {
                    return FileVisitResult.CONTINUE;
                }
                if (isBackupRoot(root, backupRoot, dir) || isReservedEntry(dir)) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                Files.createDirectory(dest.resolve(root.relativize(dir)));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                if (file.equals(backupRoot) || isReservedEntry(file)) {
                    return FileVisitResult.CONTINUE;
                }
                moveItem(file, dest.resolve(root.relativize(file)), attrs);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    /**
     * dir が領域ルートの直下の {@code backup} か。大文字小文字を区別しないファイルシステム（macOS・Windows）では、
     * {@code Backup} のような名前で同じディレクトリが見えるので、領域ルートの直下の要素に限って実体が同じかも確かめる。
     */
    private static boolean isBackupRoot(Path root, Path backupRoot, Path dir) throws IOException {
        if (dir.equals(backupRoot)) {
            return true;
        }
        Path name = dir.getFileName();
        return root.equals(dir.getParent()) && name != null && name.toString().equalsIgnoreCase(BACKUP_DIR)
                && Files.isSameFile(dir, backupRoot);
    }

    /** 名前が予約接頭辞で始まるか（大文字小文字は区別しない）。 */
    private static boolean isReservedEntry(Path path) {
        Path name = path.getFileName();
        return name != null && SpacePathSupport.isReservedName(name.toString());
    }

    /**
     * 退避で、ディレクトリ以外の項目そのものを target へ移す。
     *
     * <p>まず {@link AtomicMover} で移す。アトミックに移動できない（{@link AtomicMoveNotSupportedException}）場合だけ、
     * 次のとおり切り替える。
     * <ul>
     *   <li>{@link SpacePath} で表せない名前の項目：失敗</li>
     *   <li>通常のファイル：一時名を経由してコピーし（{@link #copyAtomically}。書きかけを見せない）、元を消す</li>
     *   <li>シンボリックリンク：同じリンク先を指すリンクを作り、元のリンクを消す。リンク先には触れない</li>
     *   <li>それ以外（特殊ファイル）：失敗</li>
     * </ul>
     * コピーの後に元を消せなかった場合は、その項目が退避先と元の両方に残る。
     *
     * @param source 移す項目
     * @param target 退避先での名前（親ディレクトリは作成済み）
     * @param attrs source の属性（リンクをたどらずに読んだもの）
     * @throws IOException 移せない場合
     */
    private void moveItem(Path source, Path target, BasicFileAttributes attrs) throws IOException {
        AtomicMoveNotSupportedException unsupported;
        try {
            mover.move(source, target);
            return;
        } catch (AtomicMoveNotSupportedException e) {
            unsupported = e; // 別ファイルシステム：種類ごとに切り替える
        }
        Path name = source.getFileName();
        if (name == null || !isRepresentableName(name.toString())) {
            throw notMovable(source, target, "パスの規則で表せない名前の項目は、別のファイルシステムへは移せません", unsupported);
        }
        if (attrs.isSymbolicLink()) {
            Files.createSymbolicLink(target, Files.readSymbolicLink(source));
            Files.delete(source);
        } else if (attrs.isRegularFile()) {
            copyAtomically(source, target);
            Files.delete(source);
        } else {
            throw notMovable(source, target, "特殊ファイルは、別のファイルシステムへは移せません", unsupported);
        }
    }

    /** 別のファイルシステムへ移せない種類の項目の失敗。アトミックに移動できなかった例外を suppressed に加える。 */
    private static FileSystemException notMovable(Path source, Path target, String reason,
            AtomicMoveNotSupportedException unsupported) {
        FileSystemException e = new FileSystemException(source.toString(), target.toString(), reason);
        e.addSuppressed(unsupported);
        return e;
    }

    /** 名前（1 要素）が {@link SpacePath} の規則で表せるか。 */
    private static boolean isRepresentableName(String name) {
        try {
            SpacePathSupport.validate(name);
            return true;
        } catch (InvalidSpacePathException e) {
            return false;
        }
    }

    // ---- close ----

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        List<IOException> failures = new ArrayList<>();
        for (Path dir : issuedTemps.values()) {
            try {
                if (Files.exists(dir, NOFOLLOW)) {
                    deleteTree(dir);
                }
            } catch (IOException e) {
                failures.add(e);
            }
        }
        issuedTemps.clear();
        if (!failures.isEmpty()) {
            SpaceIoException ex = new SpaceIoException(
                    "一時領域を削除できませんでした（" + failures.size() + " 件）", failures.getFirst());
            failures.stream().skip(1).forEach(ex::addSuppressed);
            throw ex;
        }
    }

    // ---- 権限判定 ----

    private void ensureOpen() {
        if (closed) {
            throw new SpaceAccessDeniedException("閉じた FileSpaceManager は使えません");
        }
    }

    /**
     * 受け取った {@link SpacePath} の相対パスを、{@link SpacePath} を作るときと同じ規則で検証し直す（多重の防御）。
     * {@code SpacePath} は sealed だが、検証を経ない値が紛れ込んでも領域ルートやその外に届かないようにする。
     */
    private static void revalidate(SpacePath path, String name) {
        Objects.requireNonNull(path, name);
        Objects.requireNonNull(path.space(), name + ".space");
        SpacePathSupport.validate(path.relativePath());
    }

    /** 現在の機能ID。束縛されていない、または設定にない場合は null。 */
    private @Nullable String ownFunctionId() {
        if (!ExecutionContext.FUNCTION_ID.isBound()) {
            return null;
        }
        String functionId = ExecutionContext.FUNCTION_ID.get();
        return spaces.functionRoot(functionId).isPresent() ? functionId : null;
    }

    private boolean isOwn(Space space) {
        return switch (space) {
            case TempSpace temp -> issuedTemps.containsKey(temp.id());
            case FunctionSpace function -> function.functionId().equals(ownFunctionId());
            case SharedSpace shared -> {
                // 束縛され、設定にあり、その共用領域の使ってよい機能ID に含まれるときだけ
                String current = ownFunctionId();
                yield current != null && spaces.isSharedMember(shared.id(), current);
            }
            case RunSpace run -> isOwnRun(run);
        };
    }

    /**
     * 実行領域が自領域か。現在の機能ID が有効で持ち主と等しく、組が設定にあり、実行識別名を束縛していないか、
     * 束縛した実行識別名と等しいときだけ自領域とする。束縛した実行識別名が無効（空文字、{@code /} を含む、
     * 設定にない）なら、どの実行領域とも等しくならないので、どれも自領域にならない。
     */
    private boolean isOwnRun(RunSpace run) {
        String current = ownFunctionId();
        if (current == null || !run.functionId().equals(current) || spaces.runRoot(run).isEmpty()) {
            return false;
        }
        if (!ExecutionContext.RUN_NAME.isBound()) {
            return true; // 実行識別名を束縛しない処理は、現在の機能ID のすべての実行領域を使える
        }
        return run.runName().equals(ExecutionContext.RUN_NAME.get());
    }

    /**
     * 現在の機能ID が有効で、持ち主がそれと等しいのに、自領域でない実行領域か（同じ機能ID の別の実行の実行領域、
     * または設定にない実行識別名を束縛したとき・設定にない組のとき）。一覧と copy / move の手順 ①'' で、
     * 許可ルールより先に拒否するために使う。
     */
    private boolean isSameFunctionOtherRun(RunSpace run) {
        return run.functionId().equals(ownFunctionId()) && !isOwnRun(run);
    }

    /**
     * 同じ機能ID の自領域でない実行領域の拒否の文。実行領域の ID（組）だけを書き、実パスや、宣言済みのほかの
     * 実行識別名は書かない。{@link #requireDirect}、{@link #listFiles}、{@link #checkTransfer} の手順 ①'' で使う。
     */
    private static String deniedRun(RunSpace run) {
        return "実行領域 " + run.id() + " は自分の実行の領域ではないため使えません";
    }

    /** copy / move の判定用の ID。実行領域は持ち主の機能ID とし、ほかの領域は領域ID とする。 */
    private static String judgementId(Space space) {
        return space instanceof RunSpace run ? run.functionId() : space.id();
    }

    /**
     * 共用領域の拒否の文。共用領域の ID と現在の機能ID だけを書き、使ってよい機能ID の一覧と
     * 実際のパスは書かない。{@link #requireDirect}、{@link #listFiles}、{@link #checkTransfer} の手順 ①' で使う。
     */
    private static String deniedShared(SharedSpace shared) {
        if (!ExecutionContext.FUNCTION_ID.isBound()) {
            return "機能ID が束縛されていないため、共用領域 " + shared.id() + " は使えません";
        }
        return "共用領域 " + shared.id() + " の使用は許可されていません（機能ID: " + ExecutionContext.FUNCTION_ID.get() + "）";
    }

    /**
     * 現在の機能IDとの間に（向きを問わず）copy / move のルールがある他の機能ID領域か、その機能ID の実行領域か。
     * 一時領域を払い出しているかどうかは条件にしない。機能IDが束縛されていなければ false。
     *
     * <p>{@link FunctionSpace} と、持ち主が現在の機能ID と異なる {@link RunSpace} だけを対象にする。
     * 共用領域は「他の機能ID領域」ではないので常に false で、許可されていない共用領域を、許可ルールを理由に
     * 一覧させることはない。持ち主が現在の機能ID の実行領域も、許可ルールを理由に一覧させることはない。
     */
    private boolean isListableOther(Space space) {
        String owner;
        if (space instanceof FunctionSpace function && spaces.functionRoot(function.functionId()).isPresent()) {
            owner = function.functionId();
        } else if (space instanceof RunSpace run && spaces.runRoot(run).isPresent()) {
            owner = run.functionId();
        } else {
            return false;
        }
        String current = ownFunctionId();
        return current != null && !current.equals(owner) && spaces.policy().hasAnyRule(current, owner);
    }

    /**
     * 領域ルートの実パス。自分が払い出していない一時領域・設定にない機能ID・設定にない共用領域・設定にない組の
     * 実行領域は拒否する。
     */
    private Path rootOf(Space space) {
        return switch (space) {
            case TempSpace temp -> {
                Path root = issuedTemps.get(temp.id());
                if (root == null) {
                    throw new SpaceAccessDeniedException("このインスタンスが払い出した一時領域ではありません: " + temp.id());
                }
                yield root;
            }
            case FunctionSpace function -> spaces.functionRoot(function.functionId())
                    .orElseThrow(() -> new SpaceAccessDeniedException("設定にない機能ID です: " + function.functionId()));
            // 設定にない共用領域は拒否する
            case SharedSpace shared -> spaces.sharedRoot(shared.id())
                    .orElseThrow(() -> new SpaceAccessDeniedException("設定にない共用領域です: " + shared.id()));
            // 設定にない組の実行領域は拒否する
            case RunSpace run -> spaces.runRoot(run)
                    .orElseThrow(() -> new SpaceAccessDeniedException("設定にない実行領域です: " + run.id()));
        };
    }

    /** 直接操作は自領域に対してのみ許可する。 */
    private Path requireDirect(SpacePath path) {
        ensureOpen();
        revalidate(path, "path");
        if (!isOwn(path.space())) {
            if (path.space() instanceof SharedSpace shared) {
                throw new SpaceAccessDeniedException(deniedShared(shared));
            }
            if (path.space() instanceof RunSpace run && isSameFunctionOtherRun(run)) {
                throw new SpaceAccessDeniedException(deniedRun(run) + ": " + path);
            }
            throw new SpaceAccessDeniedException("自領域ではないため操作できません: " + path);
        }
        return rootOf(path.space());
    }

    /**
     * copy / move の権限判定。
     *
     * <p>自分の一時領域と、自領域の共用領域（現在の機能ID に使用を許可した共用領域）は、「現在の機能ID」の領域と
     * して判定する。これらどうし、これらと自機能ID領域の間は許可テーブルを見ずに許可し、
     * これらと他の機能ID領域 X の間は {@code (現在の機能ID, X)} または
     * {@code (X, 現在の機能ID)} のルールで判定する。機能IDが束縛されていなければ、一時領域と
     * 機能ID領域の間は拒否する。自領域でない共用領域が絡む場合は、許可テーブルを見る前に拒否する。
     *
     * <p>実行領域は置き換えず、持ち主の機能ID（{@link RunSpace#functionId()}）を判定用の ID にする。領域ID
     * （{@code <機能ID>/<実行識別名>}）は使わない。持ち主が現在の機能ID でありながら自領域でない実行領域（同じ機能ID
     * の別の実行）が絡む場合は、許可テーブルを見る前に拒否する。
     *
     * <p>手順は次のとおり。
     * <ol>
     *   <li>① 自領域でない一時領域が絡めば拒否</li>
     *   <li>①' 自領域でない共用領域が絡めば拒否</li>
     *   <li>①'' 持ち主が現在の機能ID で、自領域でない実行領域が絡めば拒否</li>
     *   <li>② どちらも自領域でなければ拒否。続けて両方のルートを引く（設定にないものはここで拒否）</li>
     *   <li>③ 両方が自分の一時領域なら許可（機能IDの束縛を問わない。一時領域どうしに限る）</li>
     *   <li>④ 置き換える領域（自分の一時領域、自領域の共用領域）が絡み、機能IDが束縛されていなければ拒否。
     *       束縛されていれば、置き換える領域の ID を現在の機能ID に置き換える。機能ID領域と実行領域は、持ち主の
     *       機能ID をそのまま使う</li>
     *   <li>⑤ 置き換えた ID が同じなら許可</li>
     *   <li>⑥ 許可テーブルで判定</li>
     * </ol>
     */
    private void checkTransfer(SpacePath source, SpacePath target, TransferAction action) {
        ensureOpen();
        revalidate(source, "source");
        revalidate(target, "target");
        Space from = source.space();
        Space to = target.space();
        // ① 自領域でない一時領域が絡めば、許可テーブルを見る前に拒否する
        if ((from instanceof TempSpace && !isOwn(from)) || (to instanceof TempSpace && !isOwn(to))) {
            throw new SpaceAccessDeniedException("このインスタンスが払い出した一時領域ではありません: " + source + " -> " + target);
        }
        // ①' 自領域でない共用領域が絡めば、許可テーブルを見る前に拒否する。
        // ② より前に置くのは、自領域でない共用領域と自機能ID領域の組み合わせが ② を通り、⑥ で共用領域の ID の
        // まま許可テーブルを引くことを防ぐため（許可ルールに共用領域の ID を書けないという設定の検査に頼らない多重の防御）
        if (from instanceof SharedSpace shared && !isOwn(from)) {
            throw new SpaceAccessDeniedException(deniedShared(shared) + ": " + source + " -> " + target);
        }
        if (to instanceof SharedSpace shared && !isOwn(to)) {
            throw new SpaceAccessDeniedException(deniedShared(shared) + ": " + source + " -> " + target);
        }
        // ①'' 持ち主が現在の機能ID でありながら自領域でない実行領域（同じ機能ID の別の実行）が絡めば、許可テーブルを
        // 見る前に拒否する。② と ⑤ より前に置くのは、判定用の ID がどちらも現在の機能ID になり、⑤ で許可されることを
        // 防ぐため。持ち主が別の機能ID の実行領域は、機能ID領域と同じく ② と ⑥ で判定する
        if (from instanceof RunSpace run && isSameFunctionOtherRun(run)) {
            throw new SpaceAccessDeniedException(deniedRun(run) + ": " + source + " -> " + target);
        }
        if (to instanceof RunSpace run && isSameFunctionOtherRun(run)) {
            throw new SpaceAccessDeniedException(deniedRun(run) + ": " + source + " -> " + target);
        }
        // ② どちらも自領域でなければ拒否する（無関係な第3領域どうし）
        if (!isOwn(from) && !isOwn(to)) {
            throw new SpaceAccessDeniedException("送信元・送信先のどちらも自領域ではありません: " + source + " -> " + target);
        }
        rootOf(from);
        rootOf(to);
        boolean fromTemp = from instanceof TempSpace;
        boolean toTemp = to instanceof TempSpace;
        // ③ 自分の一時領域どうしは、機能IDの束縛を問わず許可する
        if (fromTemp && toTemp) {
            return;
        }
        // ④ 自分の一時領域と自領域の共用領域を、判定用の機能IDに置き換える。
        // ここに来る共用領域は ①' により自領域なので、機能IDは束縛されている。null になるのは一時領域が絡む場合だけ。
        // 実行領域は置き換えず、持ち主の機能ID を判定用の ID にする（領域ID の「機能ID/実行識別名」は使わない）
        boolean fromMapped = fromTemp || from instanceof SharedSpace;
        boolean toMapped = toTemp || to instanceof SharedSpace;
        String current = ownFunctionId();
        String fromId;
        String toId;
        if (fromMapped || toMapped) {
            if (current == null) {
                throw new SpaceAccessDeniedException(
                        "機能ID が束縛されていないため、一時領域と機能ID領域の間では転送できません: " + source + " -> " + target);
            }
            fromId = fromMapped ? current : judgementId(from);
            toId = toMapped ? current : judgementId(to);
        } else {
            fromId = judgementId(from);
            toId = judgementId(to);
        }
        // ⑤ 同じ領域の中、一時領域・自領域の共用領域・自領域の実行領域 ⇔ 自機能ID領域 は許可する
        if (fromId.equals(toId)) {
            return;
        }
        // ⑥ 許可テーブルで判定する
        if (!spaces.policy().allows(fromId, toId, action)) {
            throw new SpaceAccessDeniedException(
                    action + " の許可ルールがありません: " + fromId + " -> " + toId + "（" + source + " -> " + target + "）");
        }
    }

    /** 送信元を、リンク自体を指すパスに解決する。存在しない・リンクなら拒否する。 */
    private Path resolveSource(SpacePath source) {
        Path src = PathGuard.resolveEntry(rootOf(source.space()), source.relativePath());
        if (!Files.exists(src, NOFOLLOW)) {
            throw new SpaceIoException("送信元が存在しません: " + source, new NoSuchFileException(src.toString()));
        }
        if (PathGuard.isSymbolicLink(src)) {
            throw new SpaceAccessDeniedException("シンボリックリンクは copy / move できません: " + source);
        }
        return src;
    }

    /** 送信先を解決し、自分の配下でないこと・存在しないことを確かめ、親ディレクトリを作る。 */
    private Path resolveTarget(SpacePath source, Path src, SpacePath target) {
        Path dst = PathGuard.resolveFollowing(rootOf(target.space()), target.relativePath());
        if (dst.startsWith(src)) {
            throw new InvalidSpacePathException("自分自身の配下へは copy / move できません: " + source + " -> " + target);
        }
        if (Files.exists(dst, NOFOLLOW)) {
            throw new SpaceIoException("送信先が既に存在します: " + target, new FileAlreadyExistsException(dst.toString()));
        }
        try {
            Files.createDirectories(dst.getParent());
        } catch (IOException e) {
            throw new SpaceIoException("送信先の親ディレクトリを作れません: " + target, e);
        }
        return dst;
    }

    // ---- ファイルツリー操作 ----

    /**
     * src（ファイルまたはディレクトリ）を、dst と同じディレクトリの一時名 {@code .filespace-tmp-<UUID>} へ
     * コピーし、完成してから dst に付け替える。コピー中、dst には何も現れない。
     *
     * <p>付け替えは、ファイルなら「無ければ作る」ハードリンク、ディレクトリなら直前の存在確認と
     * アトミックな移動で行う。失敗した場合は、自分が作った一時名のものだけを削除してから例外を投げる。
     * dst にあるもの（別の主体が作ったものを含む）には触れない。後始末の失敗は suppressed に加える。
     *
     * <p>送信元の配下の検査（シンボリックリンク・予約接頭辞の名前）は、{@link #copyTree} の走査の中で行う。
     * 拒否した場合も、途中までコピーした一時名のものだけを削除する。
     *
     * @param src 送信元
     * @param dst 送信先の最終名（親ディレクトリは作成済み）
     * @throws IOException コピーまたは付け替えに失敗した場合（dst が既にある場合は
     *     {@link FileAlreadyExistsException}）
     * @throws SpaceAccessDeniedException 配下にシンボリックリンク・予約接頭辞の名前がある場合
     */
    private void copyAtomically(Path src, Path dst) throws IOException {
        Path temp = dst.resolveSibling(SpacePathSupport.RESERVED_PREFIX + UUID.randomUUID());
        try {
            copyTree(src, temp);
            if (Files.isDirectory(temp, NOFOLLOW)) {
                installByMove(temp, dst);
            } else {
                installFile(temp, dst);
            }
        } catch (IOException | RuntimeException e) {
            try {
                if (Files.exists(temp, NOFOLLOW)) {
                    deleteTree(temp);
                }
            } catch (IOException cleanupFailure) {
                e.addSuppressed(cleanupFailure);
            }
            throw e;
        }
    }

    /**
     * data を、dst と同じディレクトリの一時名 {@code .filespace-tmp-<UUID>} に書き、書き終えてから dst に確定する
     * （{@link #write} の本体）。書いている間、dst には何も現れない。
     *
     * <p>確定は、overwrite が false なら {@link #installFile}（copy と同じ「無ければ作る」付け替え）、true なら
     * {@link AtomicMover} による置き換えで行う。標準の実装（{@code Files.move} に {@code ATOMIC_MOVE}）は、POSIX でも
     * Windows でも既存のファイルを置き換える。アトミックに移動できない（{@link AtomicMoveNotSupportedException}）場合も
     * そのまま失敗し、アトミックでない書き方には切り替えない。{@code fsync} はしない。
     *
     * <p>失敗した場合は一時名のファイルを削除してから例外を投げる。dst にあるものには触れない。後始末の失敗は
     * suppressed に加える（{@link #copyAtomically} と同じ形）。
     *
     * @param dst 書き込み先の最終名（親ディレクトリは作成済み）
     * @param data 書き込む内容
     * @param overwrite true なら dst を置き換える
     * @throws IOException 書き込みまたは確定に失敗した場合（overwrite が false で dst が既にある場合は
     *     {@link FileAlreadyExistsException}）
     */
    private void writeAtomically(Path dst, byte[] data, boolean overwrite) throws IOException {
        Path temp = dst.resolveSibling(SpacePathSupport.RESERVED_PREFIX + UUID.randomUUID());
        try {
            Files.write(temp, data, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE, NOFOLLOW);
            if (overwrite) {
                mover.move(temp, dst);
            } else {
                installFile(temp, dst);
            }
        } catch (IOException | RuntimeException e) {
            try {
                Files.deleteIfExists(temp);
            } catch (IOException cleanupFailure) {
                e.addSuppressed(cleanupFailure);
            }
            throw e;
        }
    }

    /**
     * 一時名のファイルを、最終名のハードリンクとして「無ければ作る」形で付け替え、一時名を削除する。
     *
     * <p>最終名が既にあれば（{@link FileAlreadyExistsException}）方法を切り替えずに失敗する。ハードリンクに
     * 対応していない（{@link UnsupportedOperationException}）、またはファイルシステムが拒否した
     * （それ以外の {@link FileSystemException}）場合だけ、ディレクトリと同じ方法（{@link #installByMove}）に切り替える。
     */
    private void installFile(Path temp, Path dst) throws IOException {
        try {
            linkCreator.createLink(dst, temp);
        } catch (FileAlreadyExistsException e) {
            throw e;
        } catch (UnsupportedOperationException | FileSystemException e) {
            installByMove(temp, dst);
            return;
        }
        try {
            Files.delete(temp);
        } catch (IOException e) {
            throw new SpaceIoException("コピー先は完成しましたが、作業中の一時名のファイルを削除できませんでした: " + temp, e);
        }
    }

    /**
     * 最終名が存在しないことを確かめてから、一時名をアトミックに付け替える。
     * 確認と付け替えの間に別の主体が同じ名前を作った場合に上書きしうる、極めて短い競合が残る（既知の限界）。
     */
    private void installByMove(Path temp, Path dst) throws IOException {
        if (Files.exists(dst, NOFOLLOW)) {
            throw new FileAlreadyExistsException(dst.toString());
        }
        mover.move(temp, dst);
    }

    /**
     * src（ファイルまたはディレクトリ）を dst へコピーする。走査の中で、配下（src 自体を除く）の予約接頭辞の名前と
     * シンボリックリンクを見つけたら {@link SpaceAccessDeniedException} で拒否し、通常でない
     * ファイルを見つけたら失敗する。検査を別の走査にしないのは、ツリーを 2 回歩かないためである。
     * 途中で失敗・拒否したときの後始末は呼び出し側（{@link #copyAtomically}）が行う。
     */
    private static void copyTree(Path src, Path dst) throws IOException {
        Files.walkFileTree(src, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                if (!dir.equals(src)) {
                    rejectReserved(dir);
                }
                Files.createDirectory(dst.resolve(src.relativize(dir).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                if (attrs.isSymbolicLink()) {
                    throw new SpaceAccessDeniedException("配下にシンボリックリンクがあるため拒否しました: " + file);
                }
                if (!file.equals(src)) {
                    rejectReserved(file);
                }
                if (!attrs.isRegularFile()) {
                    throw new FileSystemException(file.toString(), null, "通常のファイルではありません");
                }
                Path to = file.equals(src) ? dst : dst.resolve(src.relativize(file).toString());
                Files.copy(file, to, NOFOLLOW);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    /**
     * 配下（root 自体を除く）にシンボリックリンク、または予約接頭辞で始まる名前があれば拒否する。
     * 異常終了で残った作業中のものを運ばないためである。move のアトミックな移動の前だけに使う。
     * copy（と move のフォールバック）は、{@link #copyTree} の走査の中で同じ検査をする。
     */
    private static void ensureTransferable(Path root) throws IOException {
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                if (!dir.equals(root)) {
                    rejectReserved(dir);
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (attrs.isSymbolicLink()) {
                    throw new SpaceAccessDeniedException("配下にシンボリックリンクがあるため拒否しました: " + file);
                }
                if (!file.equals(root)) {
                    rejectReserved(file);
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private static void rejectReserved(Path path) {
        Path name = path.getFileName();
        if (name != null && SpacePathSupport.isReservedName(name.toString())) {
            throw new SpaceAccessDeniedException(
                    "配下に予約接頭辞 " + SpacePathSupport.RESERVED_PREFIX + " で始まる名前があるため拒否しました: " + path);
        }
    }

    /** path を配下ごと削除する。シンボリックリンクはたどらず、リンク自体を削除する。 */
    private static void deleteTree(Path path) throws IOException {
        Files.walkFileTree(path, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, @Nullable IOException exc) throws IOException {
                if (exc != null) {
                    throw exc;
                }
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
