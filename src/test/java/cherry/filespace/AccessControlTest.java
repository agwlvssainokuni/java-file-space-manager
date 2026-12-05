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
import static cherry.filespace.TestConfigs.FUNC_SFTP_B_OUT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import org.junit.jupiter.api.Test;

/** FR3.1〜FR3.5：アクセス制御。 */
class AccessControlTest extends SpaceTestSupport {

    private final FunctionSpace ingest = new FunctionSpace(FUNC_INGEST);
    private final FunctionSpace sftpA = new FunctionSpace(FUNC_SFTP_A_ROOT);
    private final FunctionSpace sftpB = new FunctionSpace(FUNC_SFTP_B_OUT);

    @Test
    void directOperationsOnOwnSpaceAreAllowed() {
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> {
                manager.createDirectories(ingest.path("dir"));
                write(manager, ingest.path("dir/a.txt"), "hello");
                assertEquals("hello", read(manager, ingest.path("dir/a.txt")));
                manager.delete(ingest.path("dir"));
            });
        }
        assertFalse(Files.exists(functionDir(FUNC_INGEST).resolve("dir")));
    }

    @Test
    void directOperationsOnOtherFunctionSpaceAreDenied() throws IOException {
        writeRaw(functionDir(FUNC_SFTP_A_ROOT).resolve("secret.txt"), "secret");
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> {
                assertThrows(SpaceAccessDeniedException.class, () -> manager.newInputStream(sftpA.path("secret.txt")));
                assertThrows(SpaceAccessDeniedException.class, () -> manager.newOutputStream(sftpA.path("x.txt"), true));
                assertThrows(SpaceAccessDeniedException.class, () -> manager.createDirectories(sftpA.path("d")));
                assertThrows(SpaceAccessDeniedException.class, () -> manager.delete(sftpA.path("secret.txt")));
            });
        }
        assertTrue(Files.exists(functionDir(FUNC_SFTP_A_ROOT).resolve("secret.txt")));
        assertFalse(Files.exists(functionDir(FUNC_SFTP_A_ROOT).resolve("x.txt")));
    }

    @Test
    void listFilesOnOtherSpaceRequiresRule() throws IOException {
        writeRaw(functionDir(FUNC_SFTP_B_OUT).resolve("out.txt"), "out");
        writeRaw(functionDir(FUNC_INGEST).resolve("in.txt"), "in");
        try (FileSpaceManager manager = spaces.openManager()) {
            // FUNC_INGEST -> FUNC_SFTP_B_OUT の copy ルールがある
            runAs(FUNC_INGEST, () -> assertEquals(1, manager.listFiles(sftpB.rootPath()).size()));
            // 向きを問わない
            runAs(FUNC_SFTP_B_OUT, () -> assertEquals(1, manager.listFiles(ingest.rootPath()).size()));
            // FUNC_SFTP_A_ROOT と FUNC_SFTP_B_OUT の間にはルールがない
            runAs(FUNC_SFTP_A_ROOT,
                    () -> assertThrows(SpaceAccessDeniedException.class, () -> manager.listFiles(sftpB.rootPath())));
        }
    }

    @Test
    void transfersFollowRules() throws IOException {
        writeRaw(functionDir(FUNC_INGEST).resolve("a.txt"), "a");
        writeRaw(functionDir(FUNC_SFTP_B_OUT).resolve("b.txt"), "b");
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> {
                manager.copy(ingest.path("a.txt"), sftpA.path("a.txt"));
                manager.copy(ingest.path("a.txt"), sftpB.path("a.txt"));
                // FUNC_INGEST -> FUNC_SFTP_B_OUT は copy だけ
                assertThrows(SpaceAccessDeniedException.class,
                        () -> manager.move(ingest.path("a.txt"), sftpB.path("moved.txt")));
                // 逆向きのルールはない
                assertThrows(SpaceAccessDeniedException.class,
                        () -> manager.copy(sftpB.path("b.txt"), ingest.path("b.txt")));
            });
            // 明示ルールは、自領域が送信先の側でも使える
            runAs(FUNC_SFTP_A_ROOT, () -> manager.copy(ingest.path("a.txt"), sftpA.path("from-ingest.txt")));
        }
        assertTrue(Files.exists(functionDir(FUNC_SFTP_A_ROOT).resolve("a.txt")));
        assertTrue(Files.exists(functionDir(FUNC_SFTP_B_OUT).resolve("a.txt")));
        assertTrue(Files.exists(functionDir(FUNC_INGEST).resolve("a.txt")));
        assertTrue(Files.exists(functionDir(FUNC_SFTP_A_ROOT).resolve("from-ingest.txt")));
        assertFalse(Files.exists(functionDir(FUNC_INGEST).resolve("b.txt")));
    }

    @Test
    void transferBetweenUnrelatedSpacesIsDenied() throws IOException {
        writeRaw(functionDir(FUNC_INGEST).resolve("a.txt"), "a");
        try (FileSpaceManager manager = spaces.openManager()) {
            // ルールはあるが、どちらも自領域ではない
            runAs(FUNC_SFTP_B_OUT, () -> assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.copy(ingest.path("a.txt"), sftpA.path("a.txt"))));
        }
        assertFalse(Files.exists(functionDir(FUNC_SFTP_A_ROOT).resolve("a.txt")));
    }

    @Test
    void tempAndCurrentFunctionSpaceAreAutoAllowed() {
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> {
                TempSpace temp = manager.createTempSpace();
                TempSpace temp2 = manager.createTempSpace();
                write(manager, temp.path("t.txt"), "t");
                manager.copy(temp.path("t.txt"), ingest.path("t.txt"));
                manager.move(ingest.path("t.txt"), temp2.path("t.txt"));
                manager.copy(temp2.path("t.txt"), temp.path("t2.txt"));
                // 一時領域 ⇔ 他の機能ID領域 は、現在の機能IDのルールで判定する（FR1.3）。
                // FUNC_INGEST -> FUNC_SFTP_B_OUT は copy だけなので、move は拒否される
                assertThrows(SpaceAccessDeniedException.class,
                        () -> manager.move(temp.path("t.txt"), sftpB.path("t.txt")));
            });
        }
        assertFalse(Files.exists(functionDir(FUNC_INGEST).resolve("t.txt")));
        assertFalse(Files.exists(functionDir(FUNC_SFTP_B_OUT).resolve("t.txt")));
    }

    @Test
    void listFilesOnOtherSpaceWithoutFunctionIdIsDeniedEvenWithTemp() {
        try (FileSpaceManager manager = spaces.openManager()) {
            manager.createTempSpace();
            // 機能IDなし：一時領域を払い出していても、他の機能ID領域は一覧できない（FR1.5）
            assertThrows(SpaceAccessDeniedException.class, () -> manager.listFiles(ingest.rootPath()));
        }
    }

    @Test
    void otherInstancesTempSpaceIsDenied() {
        try (FileSpaceManager owner = spaces.openManager(); FileSpaceManager other = spaces.openManager()) {
            TempSpace foreign = owner.createTempSpace();
            write(owner, foreign.path("f.txt"), "foreign");
            runAs(FUNC_INGEST, () -> {
                write(other, ingest.path("mine.txt"), "mine");
                TempSpace forged = new TempSpace(foreign.id());

                assertThrows(SpaceAccessDeniedException.class, () -> other.newInputStream(foreign.path("f.txt")));
                assertThrows(SpaceAccessDeniedException.class, () -> other.newOutputStream(forged.path("x"), true));
                assertThrows(SpaceAccessDeniedException.class, () -> other.delete(foreign.path("f.txt")));
                assertThrows(SpaceAccessDeniedException.class, () -> other.listFiles(foreign.rootPath()));
                assertThrows(SpaceAccessDeniedException.class,
                        () -> other.copy(ingest.path("mine.txt"), foreign.path("mine.txt")));
                assertThrows(SpaceAccessDeniedException.class,
                        () -> other.move(foreign.path("f.txt"), ingest.path("stolen.txt")));
            });
            assertEquals("foreign", read(owner, foreign.path("f.txt")));
            assertFalse(Files.exists(functionDir(FUNC_INGEST).resolve("stolen.txt")));
        }
    }
}
