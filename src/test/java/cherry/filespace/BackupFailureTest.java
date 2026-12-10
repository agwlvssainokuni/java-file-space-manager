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

import static cherry.filespace.BackupStructureTest.CLOCK;
import static cherry.filespace.BackupStructureTest.NAME;
import static cherry.filespace.BackupStructureTest.isFifo;
import static cherry.filespace.BackupStructureTest.names;
import static cherry.filespace.BackupStructureTest.requireFifo;
import static cherry.filespace.BackupStructureTest.requireOddName;
import static cherry.filespace.BackupStructureTest.requireSymlink;
import static cherry.filespace.TestConfigs.FUNC_INGEST;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * 退避（{@link FileSpaceManager#backup}）の時計と失敗。
 *
 * <p>差し替えた時計での退避先の名前、同じ時刻の衝突、{@code backup} がディレクトリでないとき、途中の失敗（止めて、
 * 移した分は戻さない）、別のファイルシステムの模擬（{@link SpaceTestSupport#CROSS_FS}）での種類ごとの扱い、退避先の
 * ディレクトリが元の属性を引き継がないことを確かめる。
 */
class BackupFailureTest extends SpaceTestSupport {

    private static final LinkOption NOFOLLOW = LinkOption.NOFOLLOW_LINKS;

    private final FunctionSpace ingest = new FunctionSpace(FUNC_INGEST);

    private Path ingestDir() {
        return functionDir(FUNC_INGEST);
    }

    private Path dest() {
        return ingestDir().resolve("backup/" + NAME);
    }

    // ---- 時計 ----

    /** 退避先の名前は、時計の時刻を yyyy-MM-dd_HHmmssSSS（0 埋め）にしたもの。 */
    @Test
    void nameIsZeroPaddedFormOfClock() {
        Clock clock = Clock.fixed(Instant.parse("2027-01-02T03:04:05.006Z"), ZoneOffset.UTC);

        SpacePath result = backupWith(clock);

        assertEquals("backup/2027-01-02_030405006", result.relativePath());
        assertTrue(Files.isDirectory(ingestDir().resolve("backup/2027-01-02_030405006")));
    }

    /** 名前の日時は、時計のタイムゾーンで表す（サーバーの既定のタイムゾーンに頼らない）。 */
    @Test
    void nameUsesTimeZoneOfClock() {
        Clock clock = Clock.fixed(Instant.parse("2027-01-02T03:04:05.006Z"), ZoneId.of("Asia/Tokyo"));

        SpacePath result = backupWith(clock);

        assertEquals("backup/2027-01-02_120405006", result.relativePath());
    }

    // ---- 何も移さない失敗 ----

    /** 同じ時刻の 2 回目は、退避先が既にあるので失敗し、何も移さない。 */
    @Test
    void sameTimeCollisionFailsWithoutMoving() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "a");
        backupWith(CLOCK);
        writeRaw(ingestDir().resolve("b.txt"), "b");

        SpaceIoException e = assertThrows(SpaceIoException.class, () -> backupWith(CLOCK));

        assertInstanceOf(FileAlreadyExistsException.class, e.getCause());
        assertTrue(e.getMessage().contains("FUNC_INGEST:/backup/" + NAME), e.getMessage());
        assertNoRealPath(e);
        assertEquals("b", Files.readString(ingestDir().resolve("b.txt")));
        assertEquals(List.of("a.txt"), names(dest()));
    }

    /** ルートの直下の backup がファイルなら失敗し、何も作らず何も移さない。 */
    @Test
    void backupAsFileFailsWithoutMoving() throws IOException {
        writeRaw(ingestDir().resolve("backup"), "not a directory");
        writeRaw(ingestDir().resolve("a.txt"), "a");

        SpaceIoException e = assertThrows(SpaceIoException.class, () -> backupWith(CLOCK));

        assertInstanceOf(NotDirectoryException.class, e.getCause());
        assertNoRealPath(e);
        assertEquals(List.of("a.txt", "backup"), names(ingestDir()));
        assertEquals("not a directory", Files.readString(ingestDir().resolve("backup")));
    }

    /** ルートの直下の backup がシンボリックリンクなら、たどらずに失敗し、リンク先にも何も作らない。 */
    @Test
    void backupAsSymbolicLinkFailsWithoutFollowing() throws IOException {
        Path elsewhere = Files.createDirectories(outside.resolve("elsewhere"));
        requireSymlink(ingestDir().resolve("backup"), elsewhere);
        writeRaw(ingestDir().resolve("a.txt"), "a");

        SpaceIoException e = assertThrows(SpaceIoException.class, () -> backupWith(CLOCK));

        assertInstanceOf(NotDirectoryException.class, e.getCause());
        assertEquals(List.of(), names(elsewhere));
        assertEquals(List.of("a.txt", "backup"), names(ingestDir()));
        assertTrue(Files.isSymbolicLink(ingestDir().resolve("backup")));
    }

    // ---- 途中の失敗 ----

    /** 途中で移せなくなったら止める。移した分は戻さず、例外の文に退避先を載せ、原因の I/O 例外を付ける。 */
    @Test
    void midwayFailureStopsAndKeepsMovedItems() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "a");
        writeRaw(ingestDir().resolve("b.txt"), "b");
        writeRaw(ingestDir().resolve("c.txt"), "c");
        IOException failure = new IOException("模擬：移動の失敗");
        AtomicInteger calls = new AtomicInteger();
        AtomicMover failingSecond = (source, target) -> {
            if (calls.incrementAndGet() == 2) {
                throw failure;
            }
            AtomicMover.DEFAULT.move(source, target);
        };

        SpaceIoException e;
        try (FileSpaceManager manager = spaces.openManager(failingSecond, LinkCreator.DEFAULT, CLOCK)) {
            e = callAs(FUNC_INGEST, () -> assertThrows(SpaceIoException.class, () -> manager.backup(ingest)));
        }

        assertSame(failure, e.getCause());
        assertEquals("退避の途中で失敗しました。移した分は元に戻していません。退避先: FUNC_INGEST:/backup/" + NAME,
                e.getMessage());
        assertEquals(2, calls.get(), "失敗の後は残りの項目に触れないこと");
        assertEquals(1, names(dest()).size(), "移した 1 件は退避先に残ること");
        assertEquals(3, names(ingestDir()).size(), "残りの 2 件と backup が元にあること");
    }

    // ---- 別のファイルシステムの模擬 ----

    /** 付け替えられない通常のファイルは、一時名を経由してコピーしてから元を消す。一時名のものは残らない。 */
    @Test
    void crossFileSystemRegularFileIsCopiedThenDeleted() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "a");
        writeRaw(ingestDir().resolve("IN/x.csv"), "x");

        try (FileSpaceManager manager = spaces.openManager(CROSS_FS, LinkCreator.DEFAULT, CLOCK)) {
            runAs(FUNC_INGEST, () -> manager.backup(ingest));
        }

        assertEquals("a", Files.readString(dest().resolve("a.txt")));
        assertEquals("x", Files.readString(dest().resolve("IN/x.csv")));
        assertFalse(Files.exists(ingestDir().resolve("a.txt"), NOFOLLOW));
        assertFalse(Files.exists(ingestDir().resolve("IN/x.csv"), NOFOLLOW));
        assertEquals(List.of(), reservedEntries(dest()));
        assertEquals(List.of(), reservedEntries(dest().resolve("IN")));
    }

    /** 付け替えられないシンボリックリンクは、同じリンク先のリンクを作ってから元を消す。リンク先には触れない。 */
    @Test
    void crossFileSystemSymbolicLinkIsRecreated() throws IOException {
        writeRaw(outside.resolve("secret.txt"), "secret");
        requireSymlink(ingestDir().resolve("link"), outside.resolve("secret.txt"));

        try (FileSpaceManager manager = spaces.openManager(CROSS_FS, LinkCreator.DEFAULT, CLOCK)) {
            runAs(FUNC_INGEST, () -> manager.backup(ingest));
        }

        assertTrue(Files.isSymbolicLink(dest().resolve("link")));
        assertEquals(outside.resolve("secret.txt"), Files.readSymbolicLink(dest().resolve("link")));
        assertFalse(Files.exists(ingestDir().resolve("link"), NOFOLLOW));
        assertEquals("secret", Files.readString(outside.resolve("secret.txt")));
    }

    /** 付け替えられない特殊ファイルは失敗にし、元に残す。 */
    @Test
    void crossFileSystemSpecialFileFails() throws IOException, InterruptedException {
        Path fifo = ingestDir().resolve("pipe");
        requireFifo(fifo);

        SpaceIoException e;
        try (FileSpaceManager manager = spaces.openManager(CROSS_FS, LinkCreator.DEFAULT, CLOCK)) {
            e = callAs(FUNC_INGEST, () -> assertThrows(SpaceIoException.class, () -> manager.backup(ingest)));
        }

        assertInstanceOf(FileSystemException.class, e.getCause());
        assertTrue(e.getMessage().startsWith("退避の途中で失敗しました"), e.getMessage());
        assertTrue(isFifo(fifo), "FIFO が元に残ること");
        assertEquals(List.of(), names(dest()));
    }

    /** 付け替えられない、パスの規則で表せない名前の項目は失敗にし、元に残す。 */
    @Test
    void crossFileSystemUnrepresentableNameFails() throws IOException {
        Path odd = requireOddName(ingestDir());

        SpaceIoException e;
        try (FileSpaceManager manager = spaces.openManager(CROSS_FS, LinkCreator.DEFAULT, CLOCK)) {
            e = callAs(FUNC_INGEST, () -> assertThrows(SpaceIoException.class, () -> manager.backup(ingest)));
        }

        assertInstanceOf(FileSystemException.class, e.getCause());
        assertNoRealPath(e);
        assertEquals("odd", Files.readString(odd));
        assertEquals(List.of(), names(dest()));
    }

    // ---- 属性 ----

    /** 退避先に作るディレクトリは既定の属性で作り、元のディレクトリの権限・更新時刻を引き継がない。 */
    @Test
    void destinationDirectoriesDoNotInheritAttributes() throws IOException {
        Path in = ingestDir().resolve("IN");
        writeRaw(in.resolve("x.csv"), "x");
        assumeTrue(isPosix(in), "POSIX 環境でのみ実行する");
        String unusual = "rwx--x---";
        FileTime old = FileTime.from(Instant.parse("2000-01-01T00:00:00Z"));
        chmod(in, unusual);
        Files.setLastModifiedTime(in, old);

        backupWith(CLOCK);

        Path copied = dest().resolve("IN");
        assertTrue(Files.isDirectory(copied));
        assertNotEquals(unusual, PosixFilePermissions.toString(Files.getPosixFilePermissions(copied)));
        assertNotEquals(old, Files.getLastModifiedTime(copied));
        assertEquals(unusual, PosixFilePermissions.toString(Files.getPosixFilePermissions(in)), "元は変えないこと");
    }

    // ---- 補助 ----

    /** 時計を差し替えたマネージャで、FUNC_INGEST の機能ID領域を退避する。 */
    private SpacePath backupWith(Clock clock) {
        try (FileSpaceManager manager = spaces.openManager(clock)) {
            return callAs(FUNC_INGEST, () -> manager.backup(ingest));
        }
    }

    /** 例外の文に、一時ディレクトリ（基底ディレクトリを含む）の実パスが出ないこと。 */
    private void assertNoRealPath(Exception e) throws IOException {
        String message = String.valueOf(e.getMessage());
        assertFalse(message.contains(tempDir.toString()), message);
        assertFalse(message.contains(tempDir.toRealPath().toString()), message);
    }
}
