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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import cherry.filespace.SpaceEntry.EntryType;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** ファイル操作。 */
class FileOperationsTest extends SpaceTestSupport {

    private final FunctionSpace ingest = new FunctionSpace(FUNC_INGEST);
    private FileSpaceManager manager;

    @BeforeEach
    void open() {
        manager = spaces.openManager();
    }

    @AfterEach
    void close() {
        manager.close();
    }

    @Test
    void listFilesReturnsSortedEntriesWithTypeAndSize() throws IOException {
        Path dir = functionDir(FUNC_INGEST);
        writeRaw(dir.resolve("b.txt"), "abc");
        writeRaw(dir.resolve("c.txt"), "");
        Files.createDirectories(dir.resolve("a/nested"));

        List<SpaceEntry> entries = callAs(FUNC_INGEST, () -> manager.listFiles(ingest.rootPath()));

        assertEquals(List.of(
                new SpaceEntry(ingest.path("a"), EntryType.DIRECTORY, 0),
                new SpaceEntry(ingest.path("b.txt"), EntryType.FILE, 3),
                new SpaceEntry(ingest.path("c.txt"), EntryType.FILE, 0)), entries);
    }

    @Test
    void listFilesExcludesSymbolicLinks() throws IOException {
        Path dir = functionDir(FUNC_INGEST);
        writeRaw(dir.resolve("real.txt"), "r");
        writeRaw(outside.resolve("secret.txt"), "s");
        Files.createSymbolicLink(dir.resolve("inside-link"), dir.resolve("real.txt"));
        Files.createSymbolicLink(dir.resolve("outside-link"), outside.resolve("secret.txt"));

        List<SpaceEntry> entries = callAs(FUNC_INGEST, () -> manager.listFiles(ingest.rootPath()));

        assertEquals(List.of(new SpaceEntry(ingest.path("real.txt"), EntryType.FILE, 1)), entries);
    }

    @Test
    void listFilesOnMissingOrNonDirectoryFails() throws IOException {
        writeRaw(functionDir(FUNC_INGEST).resolve("file.txt"), "f");
        runAs(FUNC_INGEST, () -> {
            SpaceIoException missing = assertThrows(SpaceIoException.class,
                    () -> manager.listFiles(ingest.path("missing")));
            assertInstanceOf(NoSuchFileException.class, missing.getCause());
            SpaceIoException file = assertThrows(SpaceIoException.class,
                    () -> manager.listFiles(ingest.path("file.txt")));
            assertInstanceOf(NotDirectoryException.class, file.getCause());
        });
    }

    /** listFiles が返すリストは変更できない（仕様 7.1）。 */
    @Test
    void listFilesReturnsUnmodifiableList() throws IOException {
        writeRaw(functionDir(FUNC_INGEST).resolve("a.txt"), "a");
        List<SpaceEntry> entries = callAs(FUNC_INGEST, () -> manager.listFiles(ingest.rootPath()));
        assertThrows(UnsupportedOperationException.class,
                () -> entries.add(new SpaceEntry(ingest.path("b.txt"), EntryType.FILE, 0)));
        assertThrows(UnsupportedOperationException.class, () -> entries.remove(0));
        assertEquals(1, entries.size());
    }

    /**
     * {@code SpacePath} で表せない名前（6.1 の規則に違反する名前）は、一覧に含めない（仕様 6.5）。バックスラッシュを
     * 含む名前を作れる POSIX の環境だけで確かめる。
     */
    @Test
    void listFilesHidesNamesThatSpacePathCannotRepresent() throws IOException {
        Path dir = functionDir(FUNC_INGEST);
        assumeTrue(isPosix(dir), "バックスラッシュを含む名前は POSIX の環境でだけ作れる");
        writeRaw(dir.resolve("ok.txt"), "ok");
        writeRaw(dir.resolve("back\\slash.txt"), "x");
        Files.createDirectories(dir.resolve("dir\\name"));

        List<SpaceEntry> entries = callAs(FUNC_INGEST, () -> manager.listFiles(ingest.rootPath()));

        assertEquals(List.of(new SpaceEntry(ingest.path("ok.txt"), EntryType.FILE, 2)), entries);
    }

    @Test
    void newOutputStreamCreatesParentsAndHonoursOverwrite() {
        runAs(FUNC_INGEST, () -> {
            write(manager, ingest.path("x/y/z.txt"), "first");
            SpaceIoException exists = assertThrows(SpaceIoException.class,
                    () -> manager.newOutputStream(ingest.path("x/y/z.txt"), false));
            assertInstanceOf(FileAlreadyExistsException.class, exists.getCause());
            assertEquals("first", read(manager, ingest.path("x/y/z.txt")));

            try (OutputStream out = manager.newOutputStream(ingest.path("x/y/z.txt"), true)) {
                out.write("2nd".getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new AssertionError(e);
            }
            assertEquals("2nd", read(manager, ingest.path("x/y/z.txt")));
        });
        assertTrue(Files.isRegularFile(functionDir(FUNC_INGEST).resolve("x/y/z.txt")));
    }

    @Test
    void newInputStreamOnMissingFileOrDirectoryFails() throws IOException {
        Files.createDirectories(functionDir(FUNC_INGEST).resolve("dir"));
        runAs(FUNC_INGEST, () -> {
            assertThrows(SpaceIoException.class, () -> manager.newInputStream(ingest.path("missing.txt")));
            // ディレクトリは通常のファイルではないため、権限違反として拒否する
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newInputStream(ingest.path("dir")));
        });
    }

    @Test
    void createDirectoriesCreatesIntermediateDirectories() throws IOException {
        writeRaw(functionDir(FUNC_INGEST).resolve("file"), "f");
        runAs(FUNC_INGEST, () -> {
            manager.createDirectories(ingest.path("a/b/c"));
            manager.createDirectories(ingest.path("a/b/c"));
            assertThrows(SpaceIoException.class, () -> manager.createDirectories(ingest.path("file")));
        });
        assertTrue(Files.isDirectory(functionDir(FUNC_INGEST).resolve("a/b/c")));
    }

    @Test
    void deleteRemovesFilesAndDirectoriesRecursively() throws IOException {
        Path dir = functionDir(FUNC_INGEST);
        writeRaw(dir.resolve("f.txt"), "f");
        writeRaw(dir.resolve("tree/sub/deep.txt"), "d");
        runAs(FUNC_INGEST, () -> {
            manager.delete(ingest.path("f.txt"));
            manager.delete(ingest.path("tree"));
            SpaceIoException missing = assertThrows(SpaceIoException.class,
                    () -> manager.delete(ingest.path("missing")));
            assertInstanceOf(NoSuchFileException.class, missing.getCause());
        });
        assertFalse(Files.exists(dir.resolve("f.txt")));
        assertFalse(Files.exists(dir.resolve("tree")));
        assertTrue(Files.isDirectory(dir));
    }

    @Test
    void deleteOfSpaceRootIsDenied() throws IOException {
        writeRaw(functionDir(FUNC_SFTP_A_ROOT).resolve("keep.txt"), "k");
        runAs(FUNC_INGEST, () -> assertThrows(SpaceAccessDeniedException.class,
                () -> manager.delete(ingest.rootPath())));
        runAs(FUNC_SFTP_A_ROOT, () -> assertThrows(SpaceAccessDeniedException.class,
                () -> manager.delete(new FunctionSpace(FUNC_SFTP_A_ROOT).rootPath())));
        assertTrue(Files.isDirectory(functionDir(FUNC_INGEST)));
        assertTrue(Files.exists(functionDir(FUNC_SFTP_A_ROOT).resolve("keep.txt")));
    }

    /**
     * 領域ルートは書き込みの対象にできない（ディレクトリなので通常のファイルでない）。サブパスが空文字の領域
     * （基底ディレクトリ自体が領域ルート）も同じ（仕様 6.7）。
     */
    @Test
    void writingToSpaceRootIsDenied() throws IOException {
        FunctionSpace sftpA = new FunctionSpace(FUNC_SFTP_A_ROOT);
        writeRaw(functionDir(FUNC_INGEST).resolve("keep.txt"), "k");
        writeRaw(functionDir(FUNC_SFTP_A_ROOT).resolve("keep.txt"), "k");
        runAs(FUNC_INGEST, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newOutputStream(ingest.rootPath(), true));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newOutputStream(ingest.rootPath(), false));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.write(ingest.rootPath(), new byte[] {1}, true));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.write(ingest.rootPath(), new byte[] {1}, false));
        });
        runAs(FUNC_SFTP_A_ROOT, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newOutputStream(sftpA.rootPath(), true));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.write(sftpA.rootPath(), new byte[] {1}, true));
        });
        assertRootIntact(functionDir(FUNC_INGEST));
        assertRootIntact(functionDir(FUNC_SFTP_A_ROOT));
    }

    /**
     * 領域ルートを copy / move の送信先にすると、既に存在するので {@link SpaceIoException}（原因
     * {@link FileAlreadyExistsException}）になる。サブパスが空文字の領域も同じ（仕様 6.7・7.7・7.8）。
     */
    @Test
    void transferToSpaceRootFails() throws IOException {
        FunctionSpace sftpA = new FunctionSpace(FUNC_SFTP_A_ROOT);
        writeRaw(functionDir(FUNC_INGEST).resolve("keep.txt"), "k");
        writeRaw(functionDir(FUNC_SFTP_A_ROOT).resolve("keep.txt"), "k");
        writeRaw(functionDir(FUNC_INGEST).resolve("src.txt"), "src");
        runAs(FUNC_INGEST, () -> {
            for (SpacePath root : List.of(ingest.rootPath(), sftpA.rootPath())) {
                SpaceIoException copy = assertThrows(SpaceIoException.class,
                        () -> manager.copy(ingest.path("src.txt"), root));
                assertInstanceOf(FileAlreadyExistsException.class, copy.getCause());
                SpaceIoException move = assertThrows(SpaceIoException.class,
                        () -> manager.move(ingest.path("src.txt"), root));
                assertInstanceOf(FileAlreadyExistsException.class, move.getCause());
            }
        });
        assertEquals("src", Files.readString(functionDir(FUNC_INGEST).resolve("src.txt")), "move の送信元は残る");
        assertEquals(List.of("keep.txt", "src.txt"), names(functionDir(FUNC_INGEST)));
        assertRootIntact(functionDir(FUNC_SFTP_A_ROOT));
    }

    /** 領域ルートが、ディレクトリのまま keep.txt だけを持ち、一時名のものもないこと。 */
    private static void assertRootIntact(Path root) throws IOException {
        assertTrue(Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS));
        assertEquals(List.of("keep.txt"), names(root));
        assertEquals("k", Files.readString(root.resolve("keep.txt")));
    }

    private static List<String> names(Path dir) throws IOException {
        try (Stream<Path> children = Files.list(dir)) {
            return children.map(p -> p.getFileName().toString()).sorted().toList();
        }
    }

    @Test
    void symbolicLinkInsideSpaceIsUsable() throws IOException {
        Path dir = functionDir(FUNC_INGEST);
        writeRaw(dir.resolve("data/real.txt"), "inside");
        Files.createSymbolicLink(dir.resolve("alias.txt"), dir.resolve("data/real.txt"));
        Files.createSymbolicLink(dir.resolve("alias-dir"), dir.resolve("data"));

        runAs(FUNC_INGEST, () -> {
            assertEquals("inside", read(manager, ingest.path("alias.txt")));
            assertEquals(1, manager.listFiles(ingest.path("alias-dir")).size());
            manager.delete(ingest.path("alias-dir"));
        });
        assertFalse(Files.exists(dir.resolve("alias-dir"), java.nio.file.LinkOption.NOFOLLOW_LINKS));
        assertTrue(Files.exists(dir.resolve("data/real.txt")), "リンクだけを削除し、リンク先は残す");
    }
}
