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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * {@link FileSpaceManager} の実装（FR2〜FR5）。スレッドセーフではない。
 *
 * <p>自領域は「現在の機能IDの機能ID領域」と「このインスタンスが払い出した一時領域」。
 * 一時領域は ID からルートの実パスへの対応表で管理し、表にない {@code TempSpace} は自領域とみなさない。
 */
final class DefaultFileSpaceManager implements FileSpaceManager {

    private static final LinkOption NOFOLLOW = LinkOption.NOFOLLOW_LINKS;

    private final FileSpaces spaces;
    private final AtomicMover mover;
    private final Map<String, Path> issuedTemps = new LinkedHashMap<>();
    private boolean closed;

    DefaultFileSpaceManager(FileSpaces spaces, AtomicMover mover) {
        this.spaces = Objects.requireNonNull(spaces, "spaces");
        this.mover = Objects.requireNonNull(mover, "mover");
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

    // ---- 一覧 ----

    @Override
    public List<SpaceEntry> listFiles(SpacePath directory) {
        ensureOpen();
        revalidate(directory, "directory");
        Space space = directory.space();
        if (!isOwn(space) && !isListableOther(space)) {
            throw new SpaceAccessDeniedException("一覧する権限がありません: " + directory);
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
                BasicFileAttributes attrs = Files.readAttributes(child, BasicFileAttributes.class, NOFOLLOW);
                if (!attrs.isRegularFile() && !attrs.isDirectory()) {
                    continue; // シンボリックリンクと特殊ファイルは一覧に含めない（FR4.1）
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
        Path root = requireDirect(file);
        Path real = PathGuard.resolveFollowing(root, file.relativePath());
        // R-02：通常のファイル以外（ディレクトリ・FIFO・デバイスなど）は開かない。FIFO は開くとブロックしうる
        BasicFileAttributes attrs;
        try {
            attrs = Files.readAttributes(real, BasicFileAttributes.class, NOFOLLOW);
        } catch (IOException e) {
            throw new SpaceIoException("ファイルを開けません: " + file, e);
        }
        if (!attrs.isRegularFile()) {
            throw new SpaceAccessDeniedException("通常のファイルではないため読み込めません: " + file);
        }
        try {
            return Files.newInputStream(real, NOFOLLOW);
        } catch (IOException e) {
            throw new SpaceIoException("ファイルを開けません: " + file, e);
        }
    }

    @Override
    public OutputStream newOutputStream(SpacePath file, boolean overwrite) {
        Path root = requireDirect(file);
        Path real = PathGuard.resolveFollowing(root, file.relativePath());
        // R-02：既にある対象が通常のファイルでなければ（ディレクトリ・FIFO・デバイスなど）開かない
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
        // R-07：対象自体（リンクならリンク自体）を、親ディレクトリの実パスで検証して解決する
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
            copyTree(src, dst);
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
            // アトミックな移動ではリンクがそのまま運ばれるため、先に配下を調べる（FR5.5）
            ensureNoSymbolicLinks(src);
            mover.move(src, dst);
            return;
        } catch (AtomicMoveNotSupportedException e) {
            // 別ファイルシステム：コピー → 元を削除 に切り替える（FR5.2）
        } catch (IOException e) {
            throw new SpaceIoException("移動に失敗しました: " + source + " -> " + target, e);
        }
        try {
            copyTree(src, dst);
        } catch (IOException e) {
            throw new SpaceIoException("移動（コピー段階）に失敗しました。宛先の途中のファイルは削除しました: "
                    + source + " -> " + target, e);
        }
        try {
            deleteTree(src);
        } catch (IOException e) {
            throw new SpaceIoException("移動（元の削除段階）に失敗しました。宛先は残しています: "
                    + source + " -> " + target, e);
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
     * 受け取った {@link SpacePath} の相対パスを、FR1.2 の規則で検証し直す（レビュー指摘 R-01 の多重の防御）。
     * {@code SpacePath} は sealed だが、検証を経ない値が紛れ込んでも領域ルートやその外に届かないようにする。
     */
    private static void revalidate(SpacePath path, String name) {
        Objects.requireNonNull(path, name);
        Objects.requireNonNull(path.space(), name + ".space");
        SpacePathSupport.validate(path.relativePath());
    }

    /** 現在の機能ID。束縛されていない、または設定にない場合は null。 */
    private String ownFunctionId() {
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
        };
    }

    /**
     * FR1.5：現在の機能IDとの間に（向きを問わず）copy / move のルールがある他の機能ID領域か。
     * 一時領域を払い出しているかどうかは条件にしない。機能IDが束縛されていなければ false。
     */
    private boolean isListableOther(Space space) {
        if (!(space instanceof FunctionSpace function) || spaces.functionRoot(function.functionId()).isEmpty()) {
            return false;
        }
        String current = ownFunctionId();
        return current != null && spaces.policy().hasAnyRule(current, function.functionId(), current);
    }

    /** 領域ルートの実パス。自分が払い出していない一時領域・設定にない機能ID は拒否する。 */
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
        };
    }

    /** FR3.1：直接操作は自領域に対してのみ許可する。 */
    private Path requireDirect(SpacePath path) {
        ensureOpen();
        revalidate(path, "path");
        if (!isOwn(path.space())) {
            throw new SpaceAccessDeniedException("自領域ではないため操作できません: " + path);
        }
        return rootOf(path.space());
    }

    /**
     * copy / move の権限判定（PoC 要件 FR3.3、FR1.1〜FR1.4、FR1.8）。
     *
     * <p>自分の一時領域は「現在の機能ID」の領域として判定する（FR1.1）。一時領域どうし、一時領域と自機能ID領域の
     * 間は許可テーブルを見ずに許可し（FR1.2）、一時領域と他の機能ID領域 X の間は {@code (現在の機能ID, X)}
     * または {@code (X, 現在の機能ID)} のルールで判定する（FR1.3）。機能IDが束縛されていなければ、一時領域と
     * 機能ID領域の間は拒否する（FR1.4）。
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
        // ② どちらも自領域でなければ拒否する（無関係な第3領域どうし）
        if (!isOwn(from) && !isOwn(to)) {
            throw new SpaceAccessDeniedException("送信元・送信先のどちらも自領域ではありません: " + source + " -> " + target);
        }
        rootOf(from);
        rootOf(to);
        boolean fromTemp = from instanceof TempSpace;
        boolean toTemp = to instanceof TempSpace;
        // ③ 自分の一時領域どうしは、機能IDの束縛を問わず許可する（FR1.2, FR1.4）
        if (fromTemp && toTemp) {
            return;
        }
        // ④ 自分の一時領域を、判定用の機能IDに置き換える（FR1.1）
        String current = ownFunctionId();
        if ((fromTemp || toTemp) && current == null) {
            throw new SpaceAccessDeniedException(
                    "機能ID が束縛されていないため、一時領域と機能ID領域の間では転送できません: " + source + " -> " + target);
        }
        String fromId = fromTemp ? current : from.id();
        String toId = toTemp ? current : to.id();
        // ⑤ 同じ領域の中、一時領域 ⇔ 自機能ID領域 は許可する（FR1.2）
        if (fromId.equals(toId)) {
            return;
        }
        // ⑥ 許可テーブルで判定する（FR1.3）
        if (!spaces.policy().allows(fromId, toId, action, current)) {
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
     * src（ファイルまたはディレクトリ）を dst へコピーする。シンボリックリンクを見つけたら拒否する。
     * 失敗した場合は、宛先に作った途中のファイル・ディレクトリを削除してから例外を投げる（FR5.3, FR5.5）。
     */
    private static void copyTree(Path src, Path dst) throws IOException {
        try {
            Files.walkFileTree(src, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                    Files.createDirectory(dst.resolve(src.relativize(dir).toString()));
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    if (attrs.isSymbolicLink()) {
                        throw new SpaceAccessDeniedException("配下にシンボリックリンクがあるため拒否しました: " + file);
                    }
                    if (!attrs.isRegularFile()) {
                        throw new FileSystemException(file.toString(), null, "通常のファイルではありません");
                    }
                    Path to = file.equals(src) ? dst : dst.resolve(src.relativize(file).toString());
                    Files.copy(file, to, NOFOLLOW);
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException | RuntimeException e) {
            try {
                if (Files.exists(dst, NOFOLLOW)) {
                    deleteTree(dst);
                }
            } catch (IOException cleanupFailure) {
                e.addSuppressed(cleanupFailure);
            }
            throw e;
        }
    }

    /** 配下にシンボリックリンクがあれば拒否する。 */
    private static void ensureNoSymbolicLinks(Path root) throws IOException {
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (attrs.isSymbolicLink()) {
                    throw new SpaceAccessDeniedException("配下にシンボリックリンクがあるため拒否しました: " + file);
                }
                return FileVisitResult.CONTINUE;
            }
        });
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
            public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                if (exc != null) {
                    throw exc;
                }
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
