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

import static cherry.filespace.TestConfigs.FUNC_INGEST;
import static cherry.filespace.TestConfigs.FUNC_SFTP_A_ROOT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.abort;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * 退避（{@link FileSpaceManager#backup}）の結果の構造。
 *
 * <p>領域の中の項目が {@code backup/<日時>/} の下へ同じ相対パスで移ること、ディレクトリが元に残ること、
 * シンボリックリンク・特殊ファイル・パスの規則で表せない名前の項目もそのものが移ること、ルートの直下の
 * {@code backup} と作業中の一時名が除かれること、戻り値、退避先を既存の API で使えること、3 種類の領域
 * （機能ID領域・共用領域・実行領域）を退避できることを確かめる。時計は固定し、退避先の名前を決めておく。
 */
class BackupStructureTest extends SpaceTestSupport {

    /** 2026-12-10 15:30:12.345（Asia/Tokyo）を指す固定の時計。 */
    static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-10T06:30:12.345Z"), ZoneId.of("Asia/Tokyo"));

    /** {@link #CLOCK} での退避先の名前。 */
    static final String NAME = "2026-12-10_153012345";

    private static final LinkOption NOFOLLOW = LinkOption.NOFOLLOW_LINKS;

    private final FunctionSpace ingest = new FunctionSpace(FUNC_INGEST);
    private FileSpaceManager manager;

    @BeforeEach
    void open() {
        manager = spaces.openManager(CLOCK);
    }

    @AfterEach
    void close() {
        manager.close();
    }

    private Path ingestDir() {
        return functionDir(FUNC_INGEST);
    }

    private Path dest() {
        return ingestDir().resolve("backup/" + NAME);
    }

    // ---- 同じ相対パスで移す・ディレクトリは残す ----

    /** ファイルは同じ相対パスで退避先へ移り、元からは消える。入れ子と空のディレクトリは、退避先に作られ、元にも残る。 */
    @Test
    void movesFilesWithSameRelativePathAndKeepsDirectories() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "a");
        writeRaw(ingestDir().resolve("IN/x.csv"), "x");
        writeRaw(ingestDir().resolve("IN/sub/y.csv"), "y");
        Files.createDirectories(ingestDir().resolve("EMPTY"));

        runAs(FUNC_INGEST, () -> manager.backup(ingest));

        assertEquals("a", Files.readString(dest().resolve("a.txt")));
        assertEquals("x", Files.readString(dest().resolve("IN/x.csv")));
        assertEquals("y", Files.readString(dest().resolve("IN/sub/y.csv")));
        assertTrue(Files.isDirectory(dest().resolve("EMPTY")), "空のディレクトリも退避先に作ること");
        // 元にはディレクトリ（空になったもの）と backup だけが残る
        assertEquals(List.of("EMPTY", "IN", "backup"), names(ingestDir()));
        assertEquals(List.of("sub"), names(ingestDir().resolve("IN")));
        assertEquals(List.of(), names(ingestDir().resolve("IN/sub")));
        assertEquals(List.of(), names(ingestDir().resolve("EMPTY")));
    }

    /** 名前が . で始まるファイル・ディレクトリも、ほかと同じに移す。 */
    @Test
    void hiddenEntriesAreMovedLikeOthers() throws IOException {
        writeRaw(ingestDir().resolve(".hidden"), "h");
        writeRaw(ingestDir().resolve(".dir/.inner"), "i");

        runAs(FUNC_INGEST, () -> manager.backup(ingest));

        assertEquals("h", Files.readString(dest().resolve(".hidden")));
        assertEquals("i", Files.readString(dest().resolve(".dir/.inner")));
        assertFalse(Files.exists(ingestDir().resolve(".hidden"), NOFOLLOW));
        assertTrue(Files.isDirectory(ingestDir().resolve(".dir")), "ディレクトリは元に残ること");
    }

    // ---- リンク・特殊ファイル・規則で表せない名前 ----

    /** シンボリックリンクはリンクそのものを移す。リンク先のディレクトリには入らず、リンク先には触れない。 */
    @Test
    void symbolicLinksThemselvesAreMoved() throws IOException {
        writeRaw(outside.resolve("secret.txt"), "secret");
        writeRaw(outside.resolve("dir/inner.txt"), "inner");
        requireSymlink(ingestDir().resolve("file-link"), outside.resolve("secret.txt"));
        Files.createSymbolicLink(ingestDir().resolve("dir-link"), outside.resolve("dir"));

        runAs(FUNC_INGEST, () -> manager.backup(ingest));

        assertTrue(Files.isSymbolicLink(dest().resolve("file-link")));
        assertEquals(outside.resolve("secret.txt"), Files.readSymbolicLink(dest().resolve("file-link")));
        assertTrue(Files.isSymbolicLink(dest().resolve("dir-link")));
        assertEquals(outside.resolve("dir"), Files.readSymbolicLink(dest().resolve("dir-link")));
        assertFalse(Files.exists(ingestDir().resolve("file-link"), NOFOLLOW));
        assertFalse(Files.exists(ingestDir().resolve("dir-link"), NOFOLLOW));
        // リンク先はそのまま
        assertEquals("secret", Files.readString(outside.resolve("secret.txt")));
        assertEquals("inner", Files.readString(outside.resolve("dir/inner.txt")));
    }

    /** 特殊ファイル（FIFO）も、開かずにそのものを移す。 */
    @Test
    void specialFileIsMoved() throws IOException, InterruptedException {
        Path fifo = ingestDir().resolve("pipe");
        requireFifo(fifo);

        runAs(FUNC_INGEST, () -> manager.backup(ingest));

        assertTrue(isFifo(dest().resolve("pipe")), "退避先に FIFO があること");
        assertFalse(Files.exists(fifo, NOFOLLOW));
    }

    /** パスの規則で表せない名前（バックスラッシュを含む名前）の項目も、そのものを移す。 */
    @Test
    void unrepresentableNameIsMoved() throws IOException {
        Path odd = requireOddName(ingestDir().resolve("IN"));

        runAs(FUNC_INGEST, () -> manager.backup(ingest));

        assertEquals("odd", Files.readString(dest().resolve("IN").resolve(odd.getFileName().toString())));
        assertFalse(Files.exists(odd, NOFOLLOW));
    }

    // ---- 除外 ----

    /** ルートの直下の backup とその配下は退避しない。下の階層の backup は普通のディレクトリとして退避する。 */
    @Test
    void rootBackupIsExcludedButNestedBackupIsMoved() throws IOException {
        writeRaw(ingestDir().resolve("backup/old/keep.txt"), "old");
        writeRaw(ingestDir().resolve("IN/backup/z.txt"), "z");

        runAs(FUNC_INGEST, () -> manager.backup(ingest));

        assertEquals("old", Files.readString(ingestDir().resolve("backup/old/keep.txt")));
        assertEquals(List.of(NAME, "old"), names(ingestDir().resolve("backup")));
        assertEquals("z", Files.readString(dest().resolve("IN/backup/z.txt")));
        assertFalse(Files.exists(ingestDir().resolve("IN/backup/z.txt"), NOFOLLOW));
        assertFalse(Files.exists(dest().resolve("backup"), NOFOLLOW), "ルートの backup を退避先に写さないこと");
    }

    /** 作業中の一時名（大文字小文字を区別しない）の項目は、どの階層でも退避せず、元に残す。ディレクトリなら中にも入らない。 */
    @Test
    void reservedNamesAreExcludedAtAnyDepth() throws IOException {
        writeRaw(ingestDir().resolve(".filespace-tmp-a"), "t1");
        writeRaw(ingestDir().resolve("IN/.filespace-tmp-b"), "t2");
        writeRaw(ingestDir().resolve(".FILESPACE-TMP-dir/inner.txt"), "t3");
        writeRaw(ingestDir().resolve("IN/ok.txt"), "ok");

        runAs(FUNC_INGEST, () -> manager.backup(ingest));

        assertEquals("t1", Files.readString(ingestDir().resolve(".filespace-tmp-a")));
        assertEquals("t2", Files.readString(ingestDir().resolve("IN/.filespace-tmp-b")));
        assertEquals("t3", Files.readString(ingestDir().resolve(".FILESPACE-TMP-dir/inner.txt")));
        assertEquals("ok", Files.readString(dest().resolve("IN/ok.txt")));
        assertEquals(List.of("IN"), names(dest()));
        assertEquals(List.of("ok.txt"), names(dest().resolve("IN")));
    }

    // ---- 空の領域・戻り値 ----

    /** 退避の対象がない領域でも、backup と空の退避先を作って返す。 */
    @Test
    void emptySpaceCreatesEmptyDestination() throws IOException {
        SpacePath result = callAs(FUNC_INGEST, () -> manager.backup(ingest));

        assertEquals(ingest.path("backup/" + NAME), result);
        assertTrue(Files.isDirectory(dest()));
        assertEquals(List.of(), names(dest()));
    }

    /** 戻り値は対象の領域の backup/<日時> を指し、文字列の形は {@code <領域ID>:/backup/<日時>}。 */
    @Test
    void returnsSpacePathOfDestination() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "a");

        SpacePath result = callAs(FUNC_INGEST, () -> manager.backup(ingest));

        assertEquals(ingest, result.space());
        assertEquals("backup/" + NAME, result.relativePath());
        assertEquals("FUNC_INGEST:/backup/" + NAME, result.toString());
    }

    /** 退避先は普通のディレクトリで、既存の API で一覧・読み取り・削除できる。 */
    @Test
    void destinationIsUsableWithExistingApis() throws IOException {
        writeRaw(ingestDir().resolve("IN/x.csv"), "x");

        runAs(FUNC_INGEST, () -> {
            SpacePath result = manager.backup(ingest);
            assertEquals(List.of(new SpaceEntry(result, SpaceEntry.EntryType.DIRECTORY, 0)),
                    manager.listFiles(ingest.path("backup")));
            assertEquals("x", new String(manager.readAllBytes(result.resolve("IN/x.csv")), StandardCharsets.UTF_8));
            manager.delete(result);
        });

        assertFalse(Files.exists(dest(), NOFOLLOW));
        assertTrue(Files.isDirectory(ingestDir().resolve("backup")));
    }

    // ---- 3 種類の領域 ----

    /** サブパスが空の機能ID領域（基底ディレクトリそのもの）も退避できる。 */
    @Test
    void functionSpaceAtBaseDirectoryCanBeBackedUp() throws IOException {
        Path dir = functionDir(FUNC_SFTP_A_ROOT);
        writeRaw(dir.resolve("out/a.txt"), "a");
        FunctionSpace sftpA = new FunctionSpace(FUNC_SFTP_A_ROOT);

        SpacePath result = callAs(FUNC_SFTP_A_ROOT, () -> manager.backup(sftpA));

        assertEquals(sftpA.path("backup/" + NAME), result);
        assertEquals("a", Files.readString(dir.resolve("backup/" + NAME + "/out/a.txt")));
        assertTrue(Files.isDirectory(dir.resolve("out")));
    }

    /** 使ってよい共用領域を退避できる。 */
    @Test
    void sharedSpaceCanBeBackedUp() throws IOException {
        Path root = tempDir.resolve("shared-config");
        FileSpaces sharedSpaces = SharedSpaceTestConfigs.initialize(root);
        Path s1Dir = SharedSpaceTestConfigs.sharedDir(root, SharedSpaceTestConfigs.S1);
        writeRaw(s1Dir.resolve("exchange/e.txt"), "e");
        SharedSpace s1 = new SharedSpace(SharedSpaceTestConfigs.S1);

        try (FileSpaceManager m = sharedSpaces.openManager(CLOCK)) {
            SpacePath result = callAs(SharedSpaceTestConfigs.B, () -> m.backup(s1));
            assertEquals("s1:/backup/" + NAME, result.toString());
        }

        assertEquals("e", Files.readString(s1Dir.resolve("backup/" + NAME + "/exchange/e.txt")));
        assertFalse(Files.exists(s1Dir.resolve("exchange/e.txt"), NOFOLLOW));
    }

    /** 機能ID と実行識別名を束縛した処理は、自分の実行領域を退避できる。 */
    @Test
    void runSpaceCanBeBackedUp() throws IOException {
        Path root = tempDir.resolve("run-config");
        FileSpaces runSpaces = RunSpaceTestConfigs.initialize(root);
        Path r1Dir = RunSpaceTestConfigs.runDir(root, RunSpaceTestConfigs.F, RunSpaceTestConfigs.R1);
        writeRaw(r1Dir.resolve("work/w.txt"), "w");
        RunSpace r1 = new RunSpace(RunSpaceTestConfigs.F, RunSpaceTestConfigs.R1);

        try (FileSpaceManager m = runSpaces.openManager(CLOCK)) {
            SpacePath result = RunSpaceTestConfigs.callAs(RunSpaceTestConfigs.F, RunSpaceTestConfigs.R1,
                    () -> m.backup(r1));
            assertEquals("f/r1:/backup/" + NAME, result.toString());
        }

        assertEquals("w", Files.readString(r1Dir.resolve("backup/" + NAME + "/work/w.txt")));
        assertTrue(Files.isDirectory(r1Dir.resolve("work")));
        assertFalse(Files.exists(r1Dir.resolve("work/w.txt"), NOFOLLOW));
    }

    // ---- 補助 ----

    /** dir 直下の名前を昇順で返す。 */
    static List<String> names(Path dir) throws IOException {
        try (Stream<Path> children = Files.list(dir)) {
            return children.map(p -> p.getFileName().toString()).sorted().toList();
        }
    }

    /** シンボリックリンクを作る。作れない環境では、テストをスキップする。 */
    static void requireSymlink(Path link, Path target) throws IOException {
        Files.createDirectories(link.getParent());
        try {
            Files.createSymbolicLink(link, target);
        } catch (UnsupportedOperationException | IOException e) {
            abort("シンボリックリンクを作れない環境ではスキップする: " + e);
        }
    }

    /**
     * dir の中に、パスの規則で表せない名前（バックスラッシュを含む名前）のファイルを作る。作れない環境（Windows など）
     * では、テストをスキップする。
     */
    static Path requireOddName(Path dir) throws IOException {
        Files.createDirectories(dir);
        String name = "odd\\name.txt";
        Path odd;
        try {
            odd = dir.resolve(name);
        } catch (InvalidPathException e) {
            return abort("バックスラッシュを含む名前を作れない環境ではスキップする");
        }
        assumeTrue(name.equals(odd.getFileName().toString()), "バックスラッシュが区切りになる環境ではスキップする");
        try {
            Files.writeString(odd, "odd");
        } catch (IOException e) {
            return abort("バックスラッシュを含む名前を作れない環境ではスキップする: " + e);
        }
        return odd;
    }

    /** POSIX の環境で FIFO を作る。作れない環境では、テストをスキップする。 */
    static void requireFifo(Path fifo) throws IOException, InterruptedException {
        Files.createDirectories(fifo.getParent());
        assumeTrue(isPosix(fifo.getParent()), "POSIX 環境でのみ実行する");
        assumeTrue(mkfifo(fifo), "mkfifo が使えない環境ではスキップする");
        assertTrue(isFifo(fifo), "FIFO が作られていること");
    }

    static boolean isFifo(Path path) throws IOException {
        return Files.exists(path, NOFOLLOW)
                && Files.readAttributes(path, BasicFileAttributes.class, NOFOLLOW).isOther();
    }

    /** {@code mkfifo} コマンドで FIFO を作る。コマンドが使えない、または失敗したら false。 */
    private static boolean mkfifo(Path path) throws InterruptedException {
        Process process;
        try {
            process = new ProcessBuilder("mkfifo", path.toString()).redirectErrorStream(true).start();
        } catch (IOException e) {
            return false;
        }
        if (!process.waitFor(10, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            return false;
        }
        return process.exitValue() == 0 && Files.exists(path, NOFOLLOW);
    }
}
