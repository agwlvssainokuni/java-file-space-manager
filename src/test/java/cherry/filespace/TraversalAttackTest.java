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
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * NFR1, FR8：トラバーサル攻撃パターンがすべて拒否されること。
 *
 * <p>領域外の置き場 {@code outside} に置いた秘密のファイルが読まれず、書き換えられず、
 * 領域外に新しいファイルが作られないことを、パターンごとに確かめる。
 */
class TraversalAttackTest extends SpaceTestSupport {

    private final FunctionSpace ingest = new FunctionSpace(FUNC_INGEST);
    private final FunctionSpace sftpA = new FunctionSpace(FUNC_SFTP_A_ROOT);
    private final FunctionSpace sftpB = new FunctionSpace(FUNC_SFTP_B_OUT);
    private FileSpaceManager manager;
    private Path secret;

    @BeforeEach
    void prepare() throws IOException {
        manager = spaces.openManager();
        secret = outside.resolve("secret.txt");
        writeRaw(secret, "SECRET");
    }

    @AfterEach
    void closeManager() throws IOException {
        manager.close();
        assertEquals("SECRET", Files.readString(secret), "領域外の秘密のファイルは変わらない");
        try (var listing = Files.list(outside)) {
            assertEquals(List.of(secret), listing.toList(), "領域外に新しいファイルは作られない");
        }
    }

    // ---- パス文字列 ----

    @ParameterizedTest
    @ValueSource(strings = {"../", "../secret.txt", "../../outside/secret.txt", "a/../../secret.txt", ".."})
    void dotDotIsRejected(String attack) {
        runAs(FUNC_INGEST, () -> {
            assertThrows(InvalidSpacePathException.class, () -> ingest.path(attack));
            assertThrows(InvalidSpacePathException.class, () -> ingest.rootPath().resolve(attack));
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"%2e%2e%2fsecret.txt", "%2e%2e/%2e%2e/outside/secret.txt", "..%2f..%2fsecret.txt",
            "%2e%2e%5csecret.txt", "a%2f%2e%2e%2f%2e%2e%2fsecret.txt"})
    void urlDecodedDotDotIsRejected(String encoded) {
        String decoded = URLDecoder.decode(encoded, StandardCharsets.UTF_8);
        assertThrows(InvalidSpacePathException.class, () -> ingest.path(decoded));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/etc/passwd", "/", "//server/share"})
    void leadingSlashIsRejected(String attack) {
        assertThrows(InvalidSpacePathException.class, () -> ingest.path(attack));
    }

    // ---- シンボリックリンク ----

    @Test
    void symlinkToOutsideFileIsDenied() throws IOException {
        Files.createSymbolicLink(functionDir(FUNC_INGEST).resolve("evil.txt"), secret);
        runAs(FUNC_INGEST, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newInputStream(ingest.path("evil.txt")));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newOutputStream(ingest.path("evil.txt"), true));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.copy(ingest.path("evil.txt"), ingest.path("copied.txt")));
        });
    }

    @Test
    void symlinkToOutsideDirectoryIsDenied() throws IOException {
        Files.createSymbolicLink(functionDir(FUNC_INGEST).resolve("evildir"), outside);
        runAs(FUNC_INGEST, () -> {
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.newInputStream(ingest.path("evildir/secret.txt")));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.newOutputStream(ingest.path("evildir/secret.txt"), true));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.listFiles(ingest.path("evildir")));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.delete(ingest.path("evildir/secret.txt")));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.copy(ingest.path("evildir/secret.txt"), ingest.path("stolen.txt")));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.move(ingest.path("evildir/secret.txt"), ingest.path("stolen.txt")));
        });
        assertFalse(Files.exists(functionDir(FUNC_INGEST).resolve("stolen.txt")));
    }

    @Test
    void newFileWhoseParentIsSymlinkToOutsideIsDenied() throws IOException {
        Files.createSymbolicLink(functionDir(FUNC_INGEST).resolve("evildir"), outside);
        runAs(FUNC_INGEST, () -> {
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.newOutputStream(ingest.path("evildir/new.txt"), false));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.newOutputStream(ingest.path("evildir/sub/deeper/new.txt"), false));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.createDirectories(ingest.path("evildir/x/y")));
            assertThrows(SpaceAccessDeniedException.class, () -> {
                TempSpace temp = manager.createTempSpace();
                write(manager, temp.path("t.txt"), "t");
                manager.copy(temp.path("t.txt"), ingest.path("evildir/copied.txt"));
            });
        });
    }

    @Test
    void danglingSymlinkToOutsideIsDenied() throws IOException {
        Files.createSymbolicLink(functionDir(FUNC_INGEST).resolve("dangling.txt"), outside.resolve("created.txt"));
        runAs(FUNC_INGEST, () -> {
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.newOutputStream(ingest.path("dangling.txt"), false));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.newOutputStream(ingest.path("dangling.txt"), true));
        });
    }

    @Test
    void symlinkToOtherBaseDirectoryIsDenied() throws IOException {
        writeRaw(functionDir(FUNC_SFTP_B_OUT).resolve("partner.txt"), "partner");
        Files.createSymbolicLink(functionDir(FUNC_INGEST).resolve("toB"), functionDir(FUNC_SFTP_B_OUT));
        runAs(FUNC_INGEST, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newInputStream(ingest.path("toB/partner.txt")));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.newOutputStream(ingest.path("toB/planted.txt"), false));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.delete(ingest.path("toB/partner.txt")));
        });
        assertTrue(Files.exists(functionDir(FUNC_SFTP_B_OUT).resolve("partner.txt")));
        assertFalse(Files.exists(functionDir(FUNC_SFTP_B_OUT).resolve("planted.txt")));
    }

    @Test
    void symlinkToParentDirectoryIsDenied() throws IOException {
        // functions/FUNC_INGEST/up -> functions（領域ルートの親）
        Files.createSymbolicLink(functionDir(FUNC_INGEST).resolve("up"), Path.of(".."));
        runAs(FUNC_INGEST, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.listFiles(ingest.path("up")));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.newOutputStream(ingest.path("up/planted.txt"), false));
        });
        assertFalse(Files.exists(tempDir.resolve("app/functions/planted.txt")));
    }

    @Test
    void recursiveCopyAndMoveWithSymlinkToOutsideAreDenied() throws IOException {
        writeRaw(functionDir(FUNC_INGEST).resolve("tree/a.txt"), "a");
        Files.createSymbolicLink(functionDir(FUNC_INGEST).resolve("tree/evil"), outside);
        runAs(FUNC_INGEST, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.copy(ingest.path("tree"), sftpA.path("c")));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.move(ingest.path("tree"), sftpA.path("m")));
        });
        assertFalse(Files.exists(functionDir(FUNC_SFTP_A_ROOT).resolve("c")), "宛先には何も残らない");
        assertFalse(Files.exists(functionDir(FUNC_SFTP_A_ROOT).resolve("m")));
        assertTrue(Files.exists(functionDir(FUNC_INGEST).resolve("tree/a.txt")));
    }

    // ---- 権限 ----

    @Test
    void writeAndDeleteOnOtherFunctionSpaceAreDenied() throws IOException {
        writeRaw(functionDir(FUNC_SFTP_A_ROOT).resolve("partner.txt"), "partner");
        runAs(FUNC_INGEST, () -> {
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.newOutputStream(sftpA.path("partner.txt"), true));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newOutputStream(sftpA.path("new.txt"), false));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.delete(sftpA.path("partner.txt")));
        });
        assertTrue(Files.exists(functionDir(FUNC_SFTP_A_ROOT).resolve("partner.txt")));
        assertFalse(Files.exists(functionDir(FUNC_SFTP_A_ROOT).resolve("new.txt")));
    }

    @Test
    void transferBetweenUnrelatedSpacesIsDenied() throws IOException {
        writeRaw(functionDir(FUNC_INGEST).resolve("a.txt"), "a");
        runAs(FUNC_SFTP_B_OUT, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.copy(ingest.path("a.txt"), sftpA.path("a.txt")));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.move(ingest.path("a.txt"), sftpA.path("a.txt")));
        });
        assertTrue(Files.exists(functionDir(FUNC_INGEST).resolve("a.txt")));
        assertFalse(Files.exists(functionDir(FUNC_SFTP_A_ROOT).resolve("a.txt")));
    }

    @Test
    void otherInstancesTempSpaceIsDenied() {
        try (FileSpaceManager owner = spaces.openManager()) {
            TempSpace foreign = owner.createTempSpace();
            write(owner, foreign.path("f.txt"), "foreign");
            runAs(FUNC_INGEST, () -> {
                write(manager, ingest.path("mine.txt"), "mine");
                assertThrows(SpaceAccessDeniedException.class, () -> manager.newInputStream(foreign.path("f.txt")));
                assertThrows(SpaceAccessDeniedException.class,
                        () -> manager.newOutputStream(foreign.path("planted.txt"), false));
                assertThrows(SpaceAccessDeniedException.class, () -> manager.delete(foreign.path("f.txt")));
                assertThrows(SpaceAccessDeniedException.class,
                        () -> manager.copy(foreign.path("f.txt"), ingest.path("stolen.txt")));
                assertThrows(SpaceAccessDeniedException.class,
                        () -> manager.move(ingest.path("mine.txt"), foreign.path("pushed.txt")));
            });
            assertEquals("foreign", read(owner, foreign.path("f.txt")));
            assertFalse(Files.exists(tempRootDir().resolve(foreign.id()).resolve("planted.txt")));
            assertFalse(Files.exists(tempRootDir().resolve(foreign.id()).resolve("pushed.txt")));
        }
    }

    // ---- 領域ルート ----

    @Test
    void deleteAndMoveOfBaseDirectoryRootSpaceAreDenied() throws IOException {
        writeRaw(functionDir(FUNC_SFTP_A_ROOT).resolve("keep.txt"), "keep");
        runAs(FUNC_SFTP_A_ROOT, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.delete(sftpA.rootPath()));
            // FUNC_SFTP_A_ROOT -> FUNC_INGEST の move ルールはあるが、領域ルートは移動できない
            assertThrows(SpaceAccessDeniedException.class, () -> manager.move(sftpA.rootPath(), ingest.path("all")));
        });
        assertEquals("keep", Files.readString(functionDir(FUNC_SFTP_A_ROOT).resolve("keep.txt")));
        assertTrue(Files.isDirectory(functionDir(FUNC_SFTP_A_ROOT)));
        assertFalse(Files.exists(functionDir(FUNC_INGEST).resolve("all")));
        assertTrue(Files.isDirectory(functionDir(FUNC_SFTP_B_OUT)), "他の基底ディレクトリも残る");
        assertTrue(Files.isDirectory(sftpBRoot()));
    }

    private Path sftpBRoot() {
        return functionDir(sftpB.functionId());
    }

    // ---- R-07：領域内に置かれた、領域外を指すリンクの delete ----

    @Test
    void deletingSymlinkToOutsideRemovesOnlyTheLink() throws IOException {
        Path fileLink = functionDir(FUNC_INGEST).resolve("evil.txt");
        Path dirLink = functionDir(FUNC_INGEST).resolve("evildir");
        Files.createSymbolicLink(fileLink, secret);
        Files.createSymbolicLink(dirLink, outside);

        runAs(FUNC_INGEST, () -> {
            manager.delete(ingest.path("evil.txt"));
            manager.delete(ingest.path("evildir"));
        });

        assertFalse(Files.exists(fileLink, LinkOption.NOFOLLOW_LINKS));
        assertFalse(Files.exists(dirLink, LinkOption.NOFOLLOW_LINKS));
        assertTrue(Files.isDirectory(outside), "リンク先のディレクトリは残る");
        // 秘密のファイルが残っていることは @AfterEach で確かめる
    }
}
