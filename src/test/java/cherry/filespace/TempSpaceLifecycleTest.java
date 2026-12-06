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
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import cherry.filespace.config.FileSpacesConfig;
import cherry.filespace.config.SpaceDefinition;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** 一時領域の払い出しと close による一括削除。 */
class TempSpaceLifecycleTest extends SpaceTestSupport {

    @Test
    void createsMultipleTempSpacesAndCloseDeletesAll() {
        FileSpaceManager manager = spaces.openManager();
        TempSpace first = manager.createTempSpace();
        TempSpace second = manager.createTempSpace();
        runAs(FUNC_INGEST, () -> {
            write(manager, first.path("a/b.txt"), "first");
            write(manager, second.path("c.txt"), "second");
            write(manager, manager.currentSpace().path("kept.txt"), "kept");
        });

        assertNotEquals(first.id(), second.id());
        assertTrue(Files.isDirectory(tempRootDir().resolve(first.id())));
        assertTrue(Files.isDirectory(tempRootDir().resolve(second.id())));

        manager.close();

        assertFalse(Files.exists(tempRootDir().resolve(first.id())));
        assertFalse(Files.exists(tempRootDir().resolve(second.id())));
        assertTrue(Files.isDirectory(tempRootDir()));
        assertTrue(Files.exists(functionDir(FUNC_INGEST).resolve("kept.txt")));
    }

    /**
     * 一時領域の中に領域外を指すシンボリックリンク（ファイル・ディレクトリ）があっても、close はリンクをたどらずに
     * リンク自体を消す。リンク先の領域外のものは残る（仕様 7.10 の 3）。
     */
    @Test
    void closeDeletesLinksInsideTempWithoutFollowing() throws IOException {
        writeRaw(outside.resolve("secret.txt"), "secret");
        writeRaw(outside.resolve("sub/inner.txt"), "inner");
        FileSpaceManager manager = spaces.openManager();
        TempSpace temp = manager.createTempSpace();
        write(manager, temp.path("dir/own.txt"), "own");
        Path tempSpaceDir = tempRootDir().resolve(temp.id());
        Files.createSymbolicLink(tempSpaceDir.resolve("file-link"), outside.resolve("secret.txt"));
        Files.createSymbolicLink(tempSpaceDir.resolve("dir-link"), outside);
        Files.createSymbolicLink(tempSpaceDir.resolve("dir/nested-link"), outside.resolve("sub"));

        manager.close();

        assertFalse(Files.exists(tempSpaceDir, LinkOption.NOFOLLOW_LINKS), "一時領域はリンクごと消える");
        assertEquals("secret", Files.readString(outside.resolve("secret.txt")));
        assertEquals("inner", Files.readString(outside.resolve("sub/inner.txt")));
        try (Stream<Path> children = Files.list(outside)) {
            assertEquals(List.of("secret.txt", "sub"),
                    children.map(p -> p.getFileName().toString()).sorted().toList());
        }
    }

    @Test
    void closeTwiceIsNoOp() {
        FileSpaceManager manager = spaces.openManager();
        manager.createTempSpace();
        manager.close();

        assertDoesNotThrow(manager::close);
    }

    @Test
    void tempSpaceWorksWithoutFunctionId() {
        try (FileSpaceManager manager = spaces.openManager()) {
            TempSpace temp = manager.createTempSpace();
            write(manager, temp.path("x.txt"), "data");
            assertEquals("data", read(manager, temp.path("x.txt")));
        }
    }

    @Test
    void closeContinuesAfterFailureAndThrowsAtEnd() throws IOException {
        assumeTrue(isPosix(tempDir), "POSIX の権限で削除失敗を模擬する");
        FileSpaceManager manager = spaces.openManager();
        TempSpace locked = manager.createTempSpace();
        TempSpace other = manager.createTempSpace();
        write(manager, locked.path("sub/file.txt"), "x");
        write(manager, other.path("file.txt"), "y");
        Path lockedSub = tempRootDir().resolve(locked.id()).resolve("sub");
        chmod(lockedSub, "r-xr-xr-x");
        try {
            assumeTrue(!Files.isWritable(lockedSub), "root 権限では削除失敗を模擬できない");

            SpaceIoException e = assertThrows(SpaceIoException.class, manager::close);

            assertInstanceOf(IOException.class, e.getCause());
            assertFalse(Files.exists(tempRootDir().resolve(other.id())), "失敗しても残りの削除を試みる");
            assertTrue(Files.exists(lockedSub.resolve("file.txt")));
            assertDoesNotThrow(manager::close);
            assertThrows(SpaceAccessDeniedException.class, manager::createTempSpace);
        } finally {
            chmod(lockedSub, "rwxr-xr-x");
        }
    }

    @Test
    void createTempSpaceWithoutTempDefinitionIsDenied() {
        FileSpacesConfig noTemp = new FileSpacesConfig(
                TestConfigs.baseDirectories(tempDir),
                List.of(SpaceDefinition.function(FUNC_INGEST, "app", "functions/FUNC_INGEST")),
                List.of());
        try (FileSpaceManager manager = FileSpaces.initialize(noTemp).openManager()) {
            assertThrows(SpaceAccessDeniedException.class, manager::createTempSpace);
        }
    }
}
