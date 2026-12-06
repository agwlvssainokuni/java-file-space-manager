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
import static cherry.filespace.config.TransferAction.COPY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cherry.filespace.config.FileSpacesConfig;
import cherry.filespace.config.TransferRule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 自分の一時領域を現在の機能IDとして扱う権限判定。 */
class TempSpacePermissionTest extends SpaceTestSupport {

    private final FunctionSpace ingest = new FunctionSpace(FUNC_INGEST);
    private final FunctionSpace sftpA = new FunctionSpace(FUNC_SFTP_A_ROOT);
    private final FunctionSpace sftpB = new FunctionSpace(FUNC_SFTP_B_OUT);

    /** 標準の構成と同じ領域で、許可ルールを差し替えた基盤（基底ディレクトリは setUp で作り済み）。 */
    private FileSpaces spacesWith(List<TransferRule> rules) {
        return FileSpaces.initialize(
                new FileSpacesConfig(TestConfigs.baseDirectories(tempDir), TestConfigs.specSpaces(), rules));
    }

    /** FUNC_INGEST -> FUNC_SFTP_A_ROOT : copy だけがあるとき。 */
    @Test
    void tempToOtherFunctionUsesCurrentFunctionRule() {
        FileSpaces copyOnly = spacesWith(List.of(TransferRule.of(FUNC_INGEST, FUNC_SFTP_A_ROOT, COPY)));
        try (FileSpaceManager manager = copyOnly.openManager()) {
            runAs(FUNC_INGEST, () -> {
                TempSpace temp = manager.createTempSpace();
                write(manager, temp.path("work.txt"), "work");
                manager.copy(temp.path("work.txt"), sftpA.path("copied.txt"));
                assertThrows(SpaceAccessDeniedException.class,
                        () -> manager.move(temp.path("work.txt"), sftpA.path("moved.txt")));
            });
            runAs(FUNC_SFTP_B_OUT, () -> {
                TempSpace temp = manager.createTempSpace();
                write(manager, temp.path("work.txt"), "other");
                assertThrows(SpaceAccessDeniedException.class,
                        () -> manager.copy(temp.path("work.txt"), sftpA.path("by-b.txt")));
            });
        }
        assertTrue(Files.exists(functionDir(FUNC_SFTP_A_ROOT).resolve("copied.txt")));
        assertFalse(Files.exists(functionDir(FUNC_SFTP_A_ROOT).resolve("moved.txt")));
        assertFalse(Files.exists(functionDir(FUNC_SFTP_A_ROOT).resolve("by-b.txt")));
    }

    /** 一時領域が送信先なら (X, 現在の機能ID) のルールで判定する。逆向きのルールは使わない。 */
    @Test
    void otherFunctionToTempUsesReverseRule() throws IOException {
        writeRaw(functionDir(FUNC_SFTP_A_ROOT).resolve("a.txt"), "a");
        writeRaw(functionDir(FUNC_SFTP_B_OUT).resolve("b.txt"), "b");
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> {
                TempSpace temp = manager.createTempSpace();
                // FUNC_SFTP_A_ROOT -> FUNC_INGEST : copy, move がある
                manager.copy(sftpA.path("a.txt"), temp.path("a.txt"));
                assertEquals("a", read(manager, temp.path("a.txt")));
                // FUNC_INGEST -> FUNC_SFTP_B_OUT はあるが、FUNC_SFTP_B_OUT -> FUNC_INGEST はない
                assertThrows(SpaceAccessDeniedException.class,
                        () -> manager.copy(sftpB.path("b.txt"), temp.path("b.txt")));
                assertThrows(SpaceIoException.class, () -> read(manager, temp.path("b.txt")));
            });
        }
        assertTrue(Files.exists(functionDir(FUNC_SFTP_B_OUT).resolve("b.txt")));
    }

    /** 一時領域どうし、一時領域 ⇔ 自機能ID領域 は、許可ルールがなくても許可する。 */
    @Test
    void tempAndOwnFunctionNeedNoRule() {
        FileSpaces noRules = spacesWith(List.of());
        try (FileSpaceManager manager = noRules.openManager()) {
            runAs(FUNC_INGEST, () -> {
                TempSpace first = manager.createTempSpace();
                TempSpace second = manager.createTempSpace();
                write(manager, first.path("t.txt"), "t");
                manager.copy(first.path("t.txt"), second.path("t.txt"));
                manager.move(second.path("t.txt"), ingest.path("t.txt"));
                manager.copy(ingest.path("t.txt"), first.path("back.txt"));
                manager.move(first.path("back.txt"), second.path("back.txt"));
                assertEquals("t", read(manager, second.path("back.txt")));
                // ルールがないので、他の機能ID領域へは転送できない
                assertThrows(SpaceAccessDeniedException.class,
                        () -> manager.copy(first.path("t.txt"), sftpA.path("t.txt")));
            });
        }
        assertTrue(Files.exists(functionDir(FUNC_INGEST).resolve("t.txt")));
        assertFalse(Files.exists(functionDir(FUNC_SFTP_A_ROOT).resolve("t.txt")));
    }

    /**
     * 自分の一時領域では、機能ID が無効でも、すべての直接操作と listFiles ができる（仕様 5.2・5.6）。
     */
    @Test
    void ownTempSupportsEveryDirectOperationWithoutFunctionId() {
        try (FileSpaceManager manager = spaces.openManager()) {
            TempSpace temp = manager.createTempSpace();
            manager.createDirectories(temp.path("dir/sub"));
            write(manager, temp.path("dir/a.txt"), "a");
            manager.write(temp.path("dir/b.txt"), new byte[] {1, 2}, false);

            assertEquals(List.of(
                    new SpaceEntry(temp.path("dir/a.txt"), SpaceEntry.EntryType.FILE, 1),
                    new SpaceEntry(temp.path("dir/b.txt"), SpaceEntry.EntryType.FILE, 2),
                    new SpaceEntry(temp.path("dir/sub"), SpaceEntry.EntryType.DIRECTORY, 0)),
                    manager.listFiles(temp.path("dir")));
            assertEquals("a", read(manager, temp.path("dir/a.txt")));
            assertEquals(2, manager.readAllBytes(temp.path("dir/b.txt")).length);

            manager.delete(temp.path("dir/a.txt"));
            manager.delete(temp.path("dir/sub"));
            assertEquals(List.of(new SpaceEntry(temp.path("dir/b.txt"), SpaceEntry.EntryType.FILE, 2)),
                    manager.listFiles(temp.path("dir")));
            manager.delete(temp.path("dir"));
            assertEquals(List.of(), manager.listFiles(temp.rootPath()));
        }
    }

    /** ディレクトリも、一時領域 ⇔ 自分の機能ID領域 の間で、許可ルールなしに copy / move できる（仕様 5.5）。 */
    @Test
    void directoriesMoveBetweenTempAndOwnFunctionWithoutRule() throws IOException {
        writeRaw(functionDir(FUNC_INGEST).resolve("tree/a.txt"), "a");
        writeRaw(functionDir(FUNC_INGEST).resolve("tree/sub/b.txt"), "b");
        FileSpaces noRules = spacesWith(List.of());
        try (FileSpaceManager manager = noRules.openManager()) {
            runAs(FUNC_INGEST, () -> {
                TempSpace temp = manager.createTempSpace();
                manager.copy(ingest.path("tree"), temp.path("copied"));
                manager.move(ingest.path("tree"), temp.path("moved"));
                assertEquals("b", read(manager, temp.path("copied/sub/b.txt")));
                assertEquals("b", read(manager, temp.path("moved/sub/b.txt")));

                manager.copy(temp.path("copied"), ingest.path("back-copied"));
                manager.move(temp.path("moved"), ingest.path("back-moved"));
                assertEquals(List.of(new SpaceEntry(temp.path("copied"), SpaceEntry.EntryType.DIRECTORY, 0)),
                        manager.listFiles(temp.rootPath()), "move した送信元は消え、copy した送信元は残る");
            });
        }
        Path ingestDir = functionDir(FUNC_INGEST);
        assertFalse(Files.exists(ingestDir.resolve("tree")), "move の送信元は消える");
        assertEquals("a", Files.readString(ingestDir.resolve("back-copied/a.txt")));
        assertEquals("b", Files.readString(ingestDir.resolve("back-copied/sub/b.txt")));
        assertEquals("a", Files.readString(ingestDir.resolve("back-moved/a.txt")));
        assertEquals("b", Files.readString(ingestDir.resolve("back-moved/sub/b.txt")));
    }

    /** 機能IDが未束縛なら、一時領域どうしだけを許可する。 */
    @Test
    void withoutFunctionIdOnlyTempToTempIsAllowed() throws IOException {
        writeRaw(functionDir(FUNC_INGEST).resolve("in.txt"), "in");
        try (FileSpaceManager manager = spaces.openManager()) {
            TempSpace first = manager.createTempSpace();
            TempSpace second = manager.createTempSpace();
            write(manager, first.path("t.txt"), "t");

            manager.copy(first.path("t.txt"), second.path("t.txt"));
            assertEquals("t", read(manager, second.path("t.txt")));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.copy(first.path("t.txt"), ingest.path("t.txt")));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.copy(ingest.path("in.txt"), first.path("in.txt")));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.move(first.path("t.txt"), sftpA.path("t.txt")));
        }
        assertFalse(Files.exists(functionDir(FUNC_INGEST).resolve("t.txt")));
        assertFalse(Files.exists(functionDir(FUNC_SFTP_A_ROOT).resolve("t.txt")));
    }

    /** 現在の機能IDとの間にルールがある機能ID領域は一覧できる。 */
    @Test
    void listFilesAllowedWhenCurrentFunctionHasRule() throws IOException {
        writeRaw(functionDir(FUNC_SFTP_A_ROOT).resolve("a.txt"), "a");
        writeRaw(functionDir(FUNC_SFTP_B_OUT).resolve("b.txt"), "b");
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> {
                assertEquals(List.of(sftpA.path("a.txt")),
                        manager.listFiles(sftpA.rootPath()).stream().map(SpaceEntry::path).toList());
                assertEquals(List.of(sftpB.path("b.txt")),
                        manager.listFiles(sftpB.rootPath()).stream().map(SpaceEntry::path).toList());
            });
        }
    }

    /** ルールがなければ、一時領域を払い出した後でも一覧できない。 */
    @Test
    void listFilesDeniedWithoutRuleEvenAfterTempIssued() {
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_SFTP_B_OUT, () -> {
                assertThrows(SpaceAccessDeniedException.class, () -> manager.listFiles(sftpA.rootPath()));
                manager.createTempSpace();
                assertThrows(SpaceAccessDeniedException.class, () -> manager.listFiles(sftpA.rootPath()));
            });
        }
    }

    /** 機能IDが未束縛なら、一時領域を払い出していても一覧できない。 */
    @Test
    void listFilesDeniedWithoutFunctionId() {
        try (FileSpaceManager manager = spaces.openManager()) {
            for (FunctionSpace space : List.of(ingest, sftpA, sftpB)) {
                assertThrows(SpaceAccessDeniedException.class, () -> manager.listFiles(space.rootPath()));
            }
            manager.createTempSpace();
            for (FunctionSpace space : List.of(ingest, sftpA, sftpB)) {
                assertThrows(SpaceAccessDeniedException.class, () -> manager.listFiles(space.rootPath()));
            }
        }
    }

    /** 他インスタンスの一時領域が絡む転送は、ルールや機能IDによらず拒否する。 */
    @Test
    void otherInstancesTempIsDeniedBeforePolicy() {
        try (FileSpaceManager owner = spaces.openManager(); FileSpaceManager other = spaces.openManager()) {
            TempSpace foreign = owner.createTempSpace();
            write(owner, foreign.path("f.txt"), "foreign");
            runAs(FUNC_INGEST, () -> {
                TempSpace mine = other.createTempSpace();
                write(other, mine.path("m.txt"), "mine");
                assertThrows(SpaceAccessDeniedException.class,
                        () -> other.copy(foreign.path("f.txt"), mine.path("f.txt")));
                assertThrows(SpaceAccessDeniedException.class,
                        () -> other.copy(mine.path("m.txt"), foreign.path("m.txt")));
                assertThrows(SpaceAccessDeniedException.class,
                        () -> other.move(foreign.path("f.txt"), sftpA.path("f.txt")));
                assertThrows(SpaceIoException.class, () -> read(other, mine.path("f.txt")));
            });
            assertThrows(SpaceIoException.class, () -> read(owner, foreign.path("m.txt")));
            assertEquals("foreign", read(owner, foreign.path("f.txt")));
        }
        assertFalse(Files.exists(functionDir(FUNC_SFTP_A_ROOT).resolve("f.txt")));
    }
}
