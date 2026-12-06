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
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@code newInputStream} / {@code newOutputStream} は、通常のファイル以外
 * （ディレクトリ・FIFO）を開かずに {@link SpaceAccessDeniedException} で拒否する。FIFO を開くとブロックしうるため、
 * 拒否がすぐ返ることも確かめる。
 */
class SpecialFileTest extends SpaceTestSupport {

    private static final Duration NO_BLOCK = Duration.ofSeconds(5);

    private final FunctionSpace ingest = new FunctionSpace(FUNC_INGEST);
    private final FunctionSpace sftpA = new FunctionSpace(FUNC_SFTP_A_ROOT);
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
    void regularFileIsStillReadableAndWritable() {
        runAs(FUNC_INGEST, () -> {
            write(manager, ingest.path("ok.txt"), "ok");
            assertEquals("ok", read(manager, ingest.path("ok.txt")));
        });
    }

    @Test
    void directoryIsRejectedForInputAndOutput() throws IOException {
        Path dir = Files.createDirectories(functionDir(FUNC_INGEST).resolve("dir"));
        runAs(FUNC_INGEST, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newInputStream(ingest.path("dir")));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newOutputStream(ingest.path("dir"), true));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newOutputStream(ingest.path("dir"), false));
        });
        assertTrue(Files.isDirectory(dir), "ディレクトリが残っていること");
    }

    @Test
    void fifoIsRejectedWithoutBlocking() throws IOException, InterruptedException {
        Path fifo = functionDir(FUNC_INGEST).resolve("pipe");
        assumeTrue(isPosix(functionDir(FUNC_INGEST)), "POSIX 環境でのみ実行する");
        assumeTrue(mkfifo(fifo), "mkfifo が使えない環境ではスキップする");
        assertTrue(Files.readAttributes(fifo, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS).isOther(),
                "FIFO が作られていること");

        // 別スレッドで実行されるため、機能IDの束縛はラムダの中で行う
        assertTimeoutPreemptively(NO_BLOCK, () -> runAs(FUNC_INGEST, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newInputStream(ingest.path("pipe")));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newOutputStream(ingest.path("pipe"), true));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newOutputStream(ingest.path("pipe"), false));
        }));
        assertTrue(Files.exists(fifo, LinkOption.NOFOLLOW_LINKS), "FIFO が残っていること");
    }

    @Test
    void symbolicLinkToFifoInsideSpaceIsRejected() throws IOException, InterruptedException {
        Path dir = functionDir(FUNC_INGEST);
        Path fifo = dir.resolve("pipe");
        assumeTrue(isPosix(dir), "POSIX 環境でのみ実行する");
        assumeTrue(mkfifo(fifo), "mkfifo が使えない環境ではスキップする");
        Files.createSymbolicLink(dir.resolve("pipe-link"), fifo);

        assertTimeoutPreemptively(NO_BLOCK, () -> runAs(FUNC_INGEST, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newInputStream(ingest.path("pipe-link")));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.newOutputStream(ingest.path("pipe-link"), true));
        }));
    }

    /** {@code readAllBytes} / {@code write} も、FIFO を開かずに拒否する（仕様 6.4）。 */
    @Test
    void fifoIsRejectedByReadAllBytesAndWriteWithoutBlocking() throws IOException, InterruptedException {
        Path fifo = functionDir(FUNC_INGEST).resolve("pipe");
        requireFifo(fifo);

        assertTimeoutPreemptively(NO_BLOCK, () -> runAs(FUNC_INGEST, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.readAllBytes(ingest.path("pipe")));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.write(ingest.path("pipe"), new byte[] {1}, true));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.write(ingest.path("pipe"), new byte[] {1}, false));
        }));
        assertTrue(isFifo(fifo), "FIFO が残っていること");
        assertEquals(List.of(), reservedEntries(functionDir(FUNC_INGEST)), "write の一時名が残らないこと");
    }

    /** 領域内のリンクが FIFO を指す場合も、{@code readAllBytes} / {@code write} は拒否する。 */
    @Test
    void symbolicLinkToFifoIsRejectedByReadAllBytesAndWrite() throws IOException, InterruptedException {
        Path dir = functionDir(FUNC_INGEST);
        Path fifo = dir.resolve("pipe");
        requireFifo(fifo);
        Files.createSymbolicLink(dir.resolve("pipe-link"), fifo);

        assertTimeoutPreemptively(NO_BLOCK, () -> runAs(FUNC_INGEST, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.readAllBytes(ingest.path("pipe-link")));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.write(ingest.path("pipe-link"), new byte[] {1}, true));
        }));
        assertTrue(isFifo(fifo), "FIFO が残っていること");
        assertTrue(Files.isSymbolicLink(dir.resolve("pipe-link")), "リンクが残っていること");
    }

    /**
     * 配下に FIFO があるディレクトリの copy は、コピーの走査で FIFO に当たって {@link SpaceIoException}
     * （原因 {@link FileSystemException}）になり、送信先には何も残らない（仕様 6.4・7.7）。
     */
    @Test
    void copyOfDirectoryContainingFifoFails() throws IOException, InterruptedException {
        writeRaw(functionDir(FUNC_INGEST).resolve("tree/a.txt"), "a");
        Path fifo = functionDir(FUNC_INGEST).resolve("tree/pipe");
        requireFifo(fifo);

        SpaceIoException e = assertTimeoutPreemptively(NO_BLOCK, () -> callAs(FUNC_INGEST,
                () -> assertThrows(SpaceIoException.class,
                        () -> manager.copy(ingest.path("tree"), sftpA.path("c")))));

        assertInstanceOf(FileSystemException.class, e.getCause());
        assertFalse(Files.exists(functionDir(FUNC_SFTP_A_ROOT).resolve("c"), LinkOption.NOFOLLOW_LINKS));
        assertEquals(List.of(), reservedEntries(functionDir(FUNC_SFTP_A_ROOT)), "一時名のものが残らないこと");
        assertTrue(isFifo(fifo), "送信元の FIFO が残っていること");
        assertEquals("a", Files.readString(functionDir(FUNC_INGEST).resolve("tree/a.txt")));
    }

    /**
     * 別ファイルシステムへの move は、切り替えたコピーの走査で FIFO に当たって {@link SpaceIoException} になる。
     * 送信先には何も残らず、送信元は残る（仕様 6.4・7.8 の 7-1）。
     */
    @Test
    void moveAcrossFileSystemsOfDirectoryContainingFifoFails() throws IOException, InterruptedException {
        writeRaw(functionDir(FUNC_INGEST).resolve("tree/a.txt"), "a");
        Path fifo = functionDir(FUNC_INGEST).resolve("tree/pipe");
        requireFifo(fifo);

        try (FileSpaceManager crossFs = spaces.openManager(CROSS_FS)) {
            assertTimeoutPreemptively(NO_BLOCK, () -> runAs(FUNC_INGEST, () -> assertThrows(SpaceIoException.class,
                    () -> crossFs.move(ingest.path("tree"), sftpA.path("m")))));
        }

        assertFalse(Files.exists(functionDir(FUNC_SFTP_A_ROOT).resolve("m"), LinkOption.NOFOLLOW_LINKS));
        assertEquals(List.of(), reservedEntries(functionDir(FUNC_SFTP_A_ROOT)), "一時名のものが残らないこと");
        assertTrue(isFifo(fifo), "送信元の FIFO が残っていること");
        assertEquals("a", Files.readString(functionDir(FUNC_INGEST).resolve("tree/a.txt")));
    }

    /** listFiles は、通常のファイルでもディレクトリでもない要素（FIFO）を一覧に含めない（仕様 6.4・6.5）。 */
    @Test
    void listFilesHidesFifo() throws IOException, InterruptedException {
        writeRaw(functionDir(FUNC_INGEST).resolve("ok.txt"), "ok");
        requireFifo(functionDir(FUNC_INGEST).resolve("pipe"));

        List<SpaceEntry> entries = assertTimeoutPreemptively(NO_BLOCK,
                () -> callAs(FUNC_INGEST, () -> manager.listFiles(ingest.rootPath())));

        assertEquals(List.of(new SpaceEntry(ingest.path("ok.txt"), SpaceEntry.EntryType.FILE, 2)), entries);
    }

    /** delete は、FIFO も削除できる（仕様 6.4）。 */
    @Test
    void deleteRemovesFifo() throws IOException, InterruptedException {
        Path fifo = functionDir(FUNC_INGEST).resolve("pipe");
        requireFifo(fifo);

        assertTimeoutPreemptively(NO_BLOCK, () -> runAs(FUNC_INGEST, () -> manager.delete(ingest.path("pipe"))));

        assertFalse(Files.exists(fifo, LinkOption.NOFOLLOW_LINKS));
    }

    /** POSIX の環境で FIFO を作る。作れない環境では、テストをスキップする。 */
    private void requireFifo(Path fifo) throws IOException, InterruptedException {
        assumeTrue(isPosix(functionDir(FUNC_INGEST)), "POSIX 環境でのみ実行する");
        assumeTrue(mkfifo(fifo), "mkfifo が使えない環境ではスキップする");
        assertTrue(isFifo(fifo), "FIFO が作られていること");
    }

    private static boolean isFifo(Path path) throws IOException {
        return Files.exists(path, LinkOption.NOFOLLOW_LINKS)
                && Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS).isOther();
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
        return process.exitValue() == 0 && Files.exists(path, LinkOption.NOFOLLOW_LINKS);
    }
}
