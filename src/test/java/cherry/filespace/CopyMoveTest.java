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

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** copy / move。 */
class CopyMoveTest extends SpaceTestSupport {

    private final FunctionSpace ingest = new FunctionSpace(FUNC_INGEST);
    private final FunctionSpace sftpA = new FunctionSpace(FUNC_SFTP_A_ROOT);

    private Path ingestDir() {
        return functionDir(FUNC_INGEST);
    }

    private Path sftpADir() {
        return functionDir(FUNC_SFTP_A_ROOT);
    }

    @Test
    void copiesFileAndCreatesParents() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "content");
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> manager.copy(ingest.path("a.txt"), sftpA.path("in/box/a.txt")));
        }
        assertEquals("content", Files.readString(sftpADir().resolve("in/box/a.txt")));
        assertTrue(Files.exists(ingestDir().resolve("a.txt")));
    }

    @Test
    void copiesDirectoryRecursively() throws IOException {
        writeRaw(ingestDir().resolve("tree/a.txt"), "a");
        writeRaw(ingestDir().resolve("tree/sub/b.txt"), "b");
        Files.createDirectories(ingestDir().resolve("tree/empty"));
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> manager.copy(ingest.path("tree"), sftpA.path("tree")));
        }
        assertEquals("a", Files.readString(sftpADir().resolve("tree/a.txt")));
        assertEquals("b", Files.readString(sftpADir().resolve("tree/sub/b.txt")));
        assertTrue(Files.isDirectory(sftpADir().resolve("tree/empty")));
        assertTrue(Files.exists(ingestDir().resolve("tree/sub/b.txt")));
    }

    @Test
    void copyAndMoveToExistingTargetFail() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "new");
        writeRaw(sftpADir().resolve("a.txt"), "old");
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> {
                SpaceIoException copy = assertThrows(SpaceIoException.class,
                        () -> manager.copy(ingest.path("a.txt"), sftpA.path("a.txt")));
                assertInstanceOf(FileAlreadyExistsException.class, copy.getCause());
                SpaceIoException move = assertThrows(SpaceIoException.class,
                        () -> manager.move(ingest.path("a.txt"), sftpA.path("a.txt")));
                assertInstanceOf(FileAlreadyExistsException.class, move.getCause());
            });
        }
        assertEquals("old", Files.readString(sftpADir().resolve("a.txt")));
        assertEquals("new", Files.readString(ingestDir().resolve("a.txt")));
    }

    /** 存在しない送信元の copy / move は {@link SpaceIoException}（原因 {@link NoSuchFileException}）になる（仕様 7.7・7.8）。 */
    @Test
    void copyOrMoveOfMissingSourceFails() {
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> {
                SpaceIoException copy = assertThrows(SpaceIoException.class,
                        () -> manager.copy(ingest.path("missing"), sftpA.path("x")));
                assertInstanceOf(NoSuchFileException.class, copy.getCause());
                SpaceIoException move = assertThrows(SpaceIoException.class,
                        () -> manager.move(ingest.path("missing"), sftpA.path("y")));
                assertInstanceOf(NoSuchFileException.class, move.getCause());
            });
        }
        assertFalse(Files.exists(sftpADir().resolve("x")));
        assertFalse(Files.exists(sftpADir().resolve("y")));
    }

    @Test
    void movesFileAndDirectoryAtomically() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "a");
        writeRaw(ingestDir().resolve("tree/b.txt"), "b");
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> {
                manager.move(ingest.path("a.txt"), ingest.path("renamed/a.txt"));
                manager.move(ingest.path("tree"), sftpA.path("tree"));
            });
        }
        assertEquals("a", Files.readString(ingestDir().resolve("renamed/a.txt")));
        assertFalse(Files.exists(ingestDir().resolve("a.txt")));
        assertEquals("b", Files.readString(sftpADir().resolve("tree/b.txt")));
        assertFalse(Files.exists(ingestDir().resolve("tree")));
    }

    @Test
    void moveFallsBackToCopyAndDeleteAcrossFileSystems() throws IOException {
        writeRaw(ingestDir().resolve("tree/a.txt"), "a");
        writeRaw(ingestDir().resolve("tree/sub/b.txt"), "b");
        try (FileSpaceManager manager = spaces.openManager(CROSS_FS)) {
            runAs(FUNC_INGEST, () -> manager.move(ingest.path("tree"), sftpA.path("moved")));
        }
        assertEquals("a", Files.readString(sftpADir().resolve("moved/a.txt")));
        assertEquals("b", Files.readString(sftpADir().resolve("moved/sub/b.txt")));
        assertFalse(Files.exists(ingestDir().resolve("tree")));
    }

    @Test
    void fallbackCopyFailureRemovesPartialTarget() throws IOException {
        assumeTrue(isPosix(tempDir), "POSIX の権限でコピー失敗を模擬する");
        writeRaw(ingestDir().resolve("tree/a.txt"), "a");
        Path unreadable = ingestDir().resolve("tree/locked.txt");
        writeRaw(unreadable, "locked");
        chmod(unreadable, "---------");
        try {
            assumeTrue(!Files.isReadable(unreadable), "root 権限ではコピー失敗を模擬できない");
            try (FileSpaceManager manager = spaces.openManager(CROSS_FS)) {
                runAs(FUNC_INGEST, () -> {
                    SpaceIoException e = assertThrows(SpaceIoException.class,
                            () -> manager.move(ingest.path("tree"), sftpA.path("moved")));
                    assertInstanceOf(AccessDeniedException.class, e.getCause());
                });
            }
            assertFalse(Files.exists(sftpADir().resolve("moved")), "宛先の最終名は作らない");
            assertEquals(List.of(), reservedEntries(sftpADir()), "作業中の一時名のものは削除する");
            assertTrue(Files.exists(ingestDir().resolve("tree/a.txt")), "元は残す");
        } finally {
            chmod(unreadable, "rw-r--r--");
        }
    }

    @Test
    void fallbackDeleteFailureKeepsTarget() throws IOException {
        assumeTrue(isPosix(tempDir), "POSIX の権限で削除失敗を模擬する");
        Path tree = ingestDir().resolve("tree");
        writeRaw(tree.resolve("a.txt"), "a");
        chmod(tree, "r-xr-xr-x");
        try {
            assumeTrue(!Files.isWritable(tree), "root 権限では削除失敗を模擬できない");
            try (FileSpaceManager manager = spaces.openManager(CROSS_FS)) {
                runAs(FUNC_INGEST, () -> assertThrows(SpaceIoException.class,
                        () -> manager.move(ingest.path("tree"), sftpA.path("moved"))));
            }
            assertEquals("a", Files.readString(sftpADir().resolve("moved/a.txt")), "宛先は残す（データを失わない）");
            assertTrue(Files.exists(tree.resolve("a.txt")));
        } finally {
            chmod(tree, "rwxr-xr-x");
        }
    }

    @Test
    void otherAtomicMoveFailureIsReportedWithoutFallback() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "a");
        AtomicInteger calls = new AtomicInteger();
        AtomicMover failing = (source, target) -> {
            calls.incrementAndGet();
            throw new IOException("模擬：そのほかの I/O エラー");
        };
        try (FileSpaceManager manager = spaces.openManager(failing)) {
            runAs(FUNC_INGEST, () -> assertThrows(SpaceIoException.class,
                    () -> manager.move(ingest.path("a.txt"), sftpA.path("a.txt"))));
        }
        assertEquals(1, calls.get());
        assertFalse(Files.exists(sftpADir().resolve("a.txt")));
        assertTrue(Files.exists(ingestDir().resolve("a.txt")));
    }

    @Test
    void symbolicLinkInTreeIsDeniedAndPartialCopyRemoved() throws IOException {
        writeRaw(ingestDir().resolve("tree/a.txt"), "a");
        writeRaw(ingestDir().resolve("tree/z/inner.txt"), "z");
        Files.createSymbolicLink(ingestDir().resolve("tree/z/link"), ingestDir().resolve("tree/a.txt"));
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> {
                assertThrows(SpaceAccessDeniedException.class, () -> manager.copy(ingest.path("tree"), sftpA.path("c")));
                assertThrows(SpaceAccessDeniedException.class, () -> manager.move(ingest.path("tree"), sftpA.path("m")));
            });
        }
        assertFalse(Files.exists(sftpADir().resolve("c")));
        assertFalse(Files.exists(sftpADir().resolve("m")));
        assertTrue(Files.exists(ingestDir().resolve("tree/a.txt")));
    }

    @Test
    void symbolicLinkInTreeIsDeniedInFallbackToo() throws IOException {
        writeRaw(ingestDir().resolve("tree/a.txt"), "a");
        Files.createSymbolicLink(ingestDir().resolve("tree/link"), ingestDir().resolve("tree/a.txt"));
        try (FileSpaceManager manager = spaces.openManager(CROSS_FS)) {
            runAs(FUNC_INGEST, () -> assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.move(ingest.path("tree"), sftpA.path("m"))));
        }
        assertFalse(Files.exists(sftpADir().resolve("m")));
        assertTrue(Files.exists(ingestDir().resolve("tree/a.txt")));
    }

    @Test
    void sourceThatIsSymbolicLinkIsDenied() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "a");
        Files.createSymbolicLink(ingestDir().resolve("link.txt"), ingestDir().resolve("a.txt"));
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> {
                assertThrows(SpaceAccessDeniedException.class,
                        () -> manager.copy(ingest.path("link.txt"), sftpA.path("x")));
                assertThrows(SpaceAccessDeniedException.class,
                        () -> manager.move(ingest.path("link.txt"), sftpA.path("x")));
            });
        }
        assertFalse(Files.exists(sftpADir().resolve("x")));
    }

    @Test
    void moveOfSpaceRootIsDenied() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "a");
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.move(ingest.rootPath(), sftpA.path("all"))));
        }
        assertTrue(Files.exists(ingestDir().resolve("a.txt")));
        assertFalse(Files.exists(sftpADir().resolve("all")));
    }

    @Test
    void copyOrMoveIntoOwnSubtreeIsInvalid() throws IOException {
        writeRaw(ingestDir().resolve("a/x.txt"), "x");
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> {
                assertThrows(InvalidSpacePathException.class, () -> manager.copy(ingest.path("a"), ingest.path("a/b")));
                assertThrows(InvalidSpacePathException.class, () -> manager.move(ingest.path("a"), ingest.path("a/b")));
                assertThrows(InvalidSpacePathException.class, () -> manager.copy(ingest.path("a"), ingest.path("a")));
            });
        }
        assertFalse(Files.exists(ingestDir().resolve("a/b")));
    }
}
