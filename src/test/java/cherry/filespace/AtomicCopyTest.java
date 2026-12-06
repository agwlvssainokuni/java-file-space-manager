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
import cherry.filespace.config.SpaceDefinition;
import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;

/** 一時名を経由するアトミックなコピー。 */
class AtomicCopyTest extends SpaceTestSupport {

    private final FunctionSpace ingest = new FunctionSpace(FUNC_INGEST);
    private final FunctionSpace sftpA = new FunctionSpace(FUNC_SFTP_A_ROOT);

    private Path ingestDir() {
        return functionDir(FUNC_INGEST);
    }

    private Path sftpADir() {
        return functionDir(FUNC_SFTP_A_ROOT);
    }

    /** 付け替えの呼び出しで観測した、一時名・最終名の状態。 */
    private record Observation(String tempName, boolean tempInTargetDir, boolean tempExists, boolean finalExists,
            String tempContent) {
    }

    private static Observation observe(Path temp, Path finalName) throws IOException {
        return new Observation(
                temp.getFileName().toString(),
                temp.getParent().equals(finalName.getParent()),
                Files.exists(temp),
                Files.exists(finalName),
                Files.isRegularFile(temp) ? Files.readString(temp) : Files.readString(temp.resolve("a.txt")));
    }

    /** ファイルとディレクトリの copy が成功し、送信先の親に一時名のものが残らない。 */
    @Test
    void copiesFileAndDirectoryWithoutLeavingTemp() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "file");
        writeRaw(ingestDir().resolve("tree/a.txt"), "a");
        writeRaw(ingestDir().resolve("tree/sub/b.txt"), "b");
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> {
                manager.copy(ingest.path("a.txt"), sftpA.path("out/a.txt"));
                manager.copy(ingest.path("tree"), sftpA.path("out/tree"));
            });
        }
        assertEquals("file", Files.readString(sftpADir().resolve("out/a.txt")));
        assertEquals("a", Files.readString(sftpADir().resolve("out/tree/a.txt")));
        assertEquals("b", Files.readString(sftpADir().resolve("out/tree/sub/b.txt")));
        assertEquals(List.of(), reservedEntries(sftpADir().resolve("out")));
        assertEquals("file", Files.readString(ingestDir().resolve("a.txt")), "送信元は残す");
    }

    /** 付け替えの直前（コピー完了時）に、完成したものは一時名にあり、最終名にはまだ何もない。 */
    @Test
    void finalNameIsAbsentUntilInstalled() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "file");
        writeRaw(ingestDir().resolve("tree/a.txt"), "dir");
        List<Observation> seen = new ArrayList<>();
        LinkCreator observingLink = (link, existing) -> {
            seen.add(observe(existing, link));
            LinkCreator.DEFAULT.createLink(link, existing);
        };
        AtomicMover observingMover = (source, target) -> {
            seen.add(observe(source, target));
            AtomicMover.DEFAULT.move(source, target);
        };
        try (FileSpaceManager manager = spaces.openManager(observingMover, observingLink)) {
            runAs(FUNC_INGEST, () -> {
                manager.copy(ingest.path("a.txt"), sftpA.path("a.txt"));
                manager.copy(ingest.path("tree"), sftpA.path("tree"));
            });
        }
        assertEquals(2, seen.size(), "ファイルはハードリンク、ディレクトリは移動で 1 回ずつ付け替える");
        assertEquals("file", seen.get(0).tempContent());
        assertEquals("dir", seen.get(1).tempContent());
        for (Observation o : seen) {
            assertTrue(o.tempName().startsWith(".filespace-tmp-"), o.tempName());
            assertTrue(o.tempInTargetDir(), "一時名は送信先と同じディレクトリに作る");
            assertTrue(o.tempExists());
            assertFalse(o.finalExists(), "付け替えの前に最終名は存在しない");
        }
        assertEquals("file", Files.readString(sftpADir().resolve("a.txt")));
        assertEquals("dir", Files.readString(sftpADir().resolve("tree/a.txt")));
        assertEquals(List.of(), reservedEntries(sftpADir()));
    }

    /** ハードリンクに対応していなければ、直前確認と移動の方法で成功する。 */
    @Test
    void fileCopyFallsBackWhenHardLinkUnsupported() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "a");
        writeRaw(ingestDir().resolve("b.txt"), "b");
        AtomicInteger moves = new AtomicInteger();
        AtomicMover countingMover = (source, target) -> {
            moves.incrementAndGet();
            AtomicMover.DEFAULT.move(source, target);
        };
        LinkCreator unsupported = (link, existing) -> {
            throw new UnsupportedOperationException("模擬：ハードリンク非対応");
        };
        LinkCreator refused = (link, existing) -> {
            throw new FileSystemException(link.toString(), existing.toString(), "模擬：ハードリンクを拒否");
        };
        try (FileSpaceManager m1 = spaces.openManager(countingMover, unsupported);
                FileSpaceManager m2 = spaces.openManager(countingMover, refused)) {
            runAs(FUNC_INGEST, () -> {
                m1.copy(ingest.path("a.txt"), sftpA.path("a.txt"));
                m2.copy(ingest.path("b.txt"), sftpA.path("b.txt"));
            });
        }
        assertEquals(2, moves.get(), "移動の方法に切り替えている");
        assertEquals("a", Files.readString(sftpADir().resolve("a.txt")));
        assertEquals("b", Files.readString(sftpADir().resolve("b.txt")));
        assertEquals(List.of(), reservedEntries(sftpADir()));
    }

    /** FileAlreadyExistsException なら方法を切り替えずに失敗し、一時名のものは残らない。 */
    @Test
    void fileCopyFailsWhenLinkReportsAlreadyExists() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "a");
        AtomicInteger moves = new AtomicInteger();
        AtomicMover countingMover = (source, target) -> {
            moves.incrementAndGet();
            AtomicMover.DEFAULT.move(source, target);
        };
        LinkCreator exists = (link, existing) -> {
            throw new FileAlreadyExistsException(link.toString());
        };
        try (FileSpaceManager manager = spaces.openManager(countingMover, exists)) {
            runAs(FUNC_INGEST, () -> {
                SpaceIoException e = assertThrows(SpaceIoException.class,
                        () -> manager.copy(ingest.path("a.txt"), sftpA.path("a.txt")));
                assertInstanceOf(FileAlreadyExistsException.class, e.getCause());
            });
        }
        assertEquals(0, moves.get(), "移動の方法には切り替えない");
        assertFalse(Files.exists(sftpADir().resolve("a.txt")));
        assertEquals(List.of(), reservedEntries(sftpADir()));
    }

    /**
     * ハードリンクを作った後に一時名を削除できなければ {@link SpaceIoException} になる。このとき最終名は完成している
     * （仕様 7.7）。一時名の削除の失敗は、リンクを作った直後に一時名を空でないディレクトリに入れ替えて模擬する。
     * 入れ替えたディレクトリは、後始末で消える。
     */
    @Test
    void failureToDeleteTempAfterLinkLeavesCompletedFinalName() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "a");
        LinkCreator linkThenBlockTempDeletion = (link, existing) -> {
            LinkCreator.DEFAULT.createLink(link, existing);
            Files.delete(existing);
            writeRaw(existing.resolve("blocker.txt"), "blocker");
        };
        try (FileSpaceManager manager = spaces.openManager(AtomicMover.DEFAULT, linkThenBlockTempDeletion)) {
            runAs(FUNC_INGEST, () -> {
                SpaceIoException e = assertThrows(SpaceIoException.class,
                        () -> manager.copy(ingest.path("a.txt"), sftpA.path("a.txt")));
                assertInstanceOf(DirectoryNotEmptyException.class, e.getCause());
            });
        }
        assertEquals("a", Files.readString(sftpADir().resolve("a.txt")), "最終名は完成している");
        assertEquals(List.of(), reservedEntries(sftpADir()), "一時名のものは後始末で消える");
        assertEquals("a", Files.readString(ingestDir().resolve("a.txt")), "送信元は変わらない");
    }

    /** 付け替えの直前に別の主体が最終名のファイルを作ると失敗し、そのファイルは変わらない。 */
    @Test
    void interruptBeforeFileInstallKeepsIntrudersFile() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "mine");
        Path finalName = sftpADir().resolve("a.txt");
        LinkCreator intruding = (link, existing) -> {
            Files.writeString(link, "intruder");
            LinkCreator.DEFAULT.createLink(link, existing);
        };
        try (FileSpaceManager manager = spaces.openManager(AtomicMover.DEFAULT, intruding)) {
            runAs(FUNC_INGEST, () -> assertThrows(SpaceIoException.class,
                    () -> manager.copy(ingest.path("a.txt"), sftpA.path("a.txt"))));
        }
        assertEquals("intruder", Files.readString(finalName));
        assertEquals(List.of(), reservedEntries(sftpADir()));
    }

    /** ハードリンクを使えないときも、直前確認で別の主体のファイルを見つけたら上書きせずに失敗する。 */
    @Test
    void interruptBeforeFallbackCheckKeepsIntrudersFile() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "mine");
        Path finalName = sftpADir().resolve("a.txt");
        LinkCreator intrudingUnsupported = (link, existing) -> {
            Files.writeString(link, "intruder");
            throw new UnsupportedOperationException("模擬：ハードリンク非対応");
        };
        try (FileSpaceManager manager = spaces.openManager(AtomicMover.DEFAULT, intrudingUnsupported)) {
            runAs(FUNC_INGEST, () -> {
                SpaceIoException e = assertThrows(SpaceIoException.class,
                        () -> manager.copy(ingest.path("a.txt"), sftpA.path("a.txt")));
                assertInstanceOf(FileAlreadyExistsException.class, e.getCause());
            });
        }
        assertEquals("intruder", Files.readString(finalName));
        assertEquals(List.of(), reservedEntries(sftpADir()));
    }

    /**
     * ディレクトリの付け替えの直前に別の主体が最終名のファイルを作ると失敗し、そのファイルは変わらない。
     *
     * <p>POSIX の {@code rename} は、ディレクトリをファイルの位置に移せないので失敗する。Windows のアトミックな移動は
     * 移動先を置き換えるので、この保証はない（既知の限界）。
     */
    @Test
    @DisabledOnOs(value = OS.WINDOWS, disabledReason = "Windows のアトミックな移動は、移動先のファイルを置き換える")
    void interruptBeforeDirectoryInstallKeepsIntrudersFile() throws IOException {
        writeRaw(ingestDir().resolve("tree/a.txt"), "mine");
        Path finalName = sftpADir().resolve("tree");
        AtomicMover intruding = (source, target) -> {
            Files.writeString(target, "intruder");
            AtomicMover.DEFAULT.move(source, target);
        };
        try (FileSpaceManager manager = spaces.openManager(intruding, LinkCreator.DEFAULT)) {
            runAs(FUNC_INGEST, () -> assertThrows(SpaceIoException.class,
                    () -> manager.copy(ingest.path("tree"), sftpA.path("tree"))));
        }
        assertTrue(Files.isRegularFile(finalName));
        assertEquals("intruder", Files.readString(finalName));
        assertEquals(List.of(), reservedEntries(sftpADir()));
    }

    /** ディレクトリの copy が途中で失敗すると、最終名は作られず、一時名のものも残らない。 */
    @Test
    void directoryCopyFailureLeavesNothing() throws IOException {
        assumeTrue(isPosix(tempDir), "POSIX の権限でコピー失敗を模擬する");
        writeRaw(ingestDir().resolve("tree/a.txt"), "a");
        Path unreadable = ingestDir().resolve("tree/sub/locked.txt");
        writeRaw(unreadable, "locked");
        chmod(unreadable, "---------");
        try {
            assumeTrue(!Files.isReadable(unreadable), "root 権限ではコピー失敗を模擬できない");
            try (FileSpaceManager manager = spaces.openManager()) {
                runAs(FUNC_INGEST, () -> {
                    SpaceIoException e = assertThrows(SpaceIoException.class,
                            () -> manager.copy(ingest.path("tree"), sftpA.path("tree")));
                    assertInstanceOf(AccessDeniedException.class, e.getCause());
                });
            }
            assertFalse(Files.exists(sftpADir().resolve("tree")));
            assertEquals(List.of(), reservedEntries(sftpADir()));
        } finally {
            chmod(unreadable, "rw-r--r--");
        }
    }

    /** 別ファイルシステムの move は、一時名で完成させてから最終名に付け替え、その後に元を削除する。 */
    @Test
    void moveAcrossFileSystemsUsesAtomicCopy() throws IOException {
        writeRaw(ingestDir().resolve("tree/a.txt"), "a");
        writeRaw(ingestDir().resolve("tree/sub/b.txt"), "b");
        Path source = ingestDir().resolve("tree");
        List<Observation> seen = new ArrayList<>();
        List<Boolean> sourceExistedAtInstall = new ArrayList<>();
        AtomicMover observingCrossFs = (from, to) -> {
            if (from.getParent().equals(to.getParent())) {
                seen.add(observe(from, to));
                sourceExistedAtInstall.add(Files.exists(source));
            }
            CROSS_FS.move(from, to);
        };
        try (FileSpaceManager manager = spaces.openManager(observingCrossFs, LinkCreator.DEFAULT)) {
            runAs(FUNC_INGEST, () -> manager.move(ingest.path("tree"), sftpA.path("moved")));
        }
        assertEquals(1, seen.size(), "一時名から最終名への付け替えが 1 回ある");
        assertFalse(seen.getFirst().finalExists(), "付け替えの前に最終名は存在しない");
        assertEquals("a", seen.getFirst().tempContent());
        assertEquals(List.of(true), sourceExistedAtInstall, "元は付け替えの後に削除する");
        assertEquals("a", Files.readString(sftpADir().resolve("moved/a.txt")));
        assertEquals("b", Files.readString(sftpADir().resolve("moved/sub/b.txt")));
        assertFalse(Files.exists(source));
        assertEquals(List.of(), reservedEntries(sftpADir()));
    }

    /** 一時名のものがあるディレクトリを listFiles しても、それは含まれない。 */
    @Test
    void listFilesHidesReservedNames() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "a");
        writeRaw(ingestDir().resolve(".filespace-tmp-leftover"), "x");
        writeRaw(ingestDir().resolve(".filespace-tmp-dir/inner.txt"), "y");
        writeRaw(ingestDir().resolve(".filespace-tmpx"), "z");

        List<SpaceEntry> entries;
        try (FileSpaceManager manager = spaces.openManager()) {
            entries = callAs(FUNC_INGEST, () -> manager.listFiles(ingest.rootPath()));
        }
        assertEquals(List.of(
                new SpaceEntry(ingest.path(".filespace-tmpx"), EntryType.FILE, 1),
                new SpaceEntry(ingest.path("a.txt"), EntryType.FILE, 1)), entries);
    }

    /** 予約接頭辞で始まる要素を含む相対パス・サブパスは拒否する。 */
    @Test
    void reservedNamesAreRejectedAsPaths() {
        assertThrows(InvalidSpacePathException.class, () -> ingest.path("a/.filespace-tmp-x"));
        assertThrows(InvalidSpacePathException.class, () -> ingest.path("a").resolve(".filespace-tmp-x"));
        assertThrows(IllegalArgumentException.class,
                () -> SpaceDefinition.function("F", "app", "functions/.filespace-tmp-x"));
    }

    /** 配下に予約接頭辞の名前を含むディレクトリの copy / move は拒否し、送信先に何も残さない。 */
    @Test
    void sourceContainingReservedNameIsDenied() throws IOException {
        writeRaw(ingestDir().resolve("tree/a.txt"), "a");
        writeRaw(ingestDir().resolve("tree/.filespace-tmp-old"), "old");
        writeRaw(ingestDir().resolve("tree2/sub/.filespace-tmp-dir/x.txt"), "x");
        try (FileSpaceManager manager = spaces.openManager();
                FileSpaceManager crossFs = spaces.openManager(CROSS_FS)) {
            runAs(FUNC_INGEST, () -> {
                assertThrows(SpaceAccessDeniedException.class, () -> manager.copy(ingest.path("tree"), sftpA.path("c")));
                assertThrows(SpaceAccessDeniedException.class, () -> manager.move(ingest.path("tree"), sftpA.path("m")));
                assertThrows(SpaceAccessDeniedException.class,
                        () -> crossFs.move(ingest.path("tree"), sftpA.path("f")));
                assertThrows(SpaceAccessDeniedException.class,
                        () -> manager.copy(ingest.path("tree2"), sftpA.path("c2")));
            });
        }
        for (String name : List.of("c", "m", "f", "c2")) {
            assertFalse(Files.exists(sftpADir().resolve(name)), name);
        }
        assertEquals(List.of(), reservedEntries(sftpADir()));
        assertEquals("old", Files.readString(ingestDir().resolve("tree/.filespace-tmp-old")), "送信元は変えない");
        assertTrue(Files.exists(ingestDir().resolve("tree2/sub/.filespace-tmp-dir/x.txt")));
    }

    /**
     * 配下の検査はコピーの走査の中で行う。ルートのディレクトリを一時名に作った後で拒否しても、
     * 自分の一時名のものだけを消し、送信先には何も残らない（copy と move のフォールバックの両方）。
     */
    @Test
    void rejectionDuringCopyWalkRemovesOnlyOwnTemp() throws IOException {
        // 配下が予約名のディレクトリだけなので、ルートの一時名のディレクトリを作った後に必ず拒否される
        writeRaw(ingestDir().resolve("only/.filespace-tmp-old/x.txt"), "x");
        writeRaw(sftpADir().resolve("keep.txt"), "keep");
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.copy(ingest.path("only"), sftpA.path("c"))));
        }
        // move のフォールバック：移動前の検査をすり抜けた想定で、フォールバックのコピーの走査でも拒否する
        AtomicMover addReservedThenCrossFs = (source, target) -> {
            writeRaw(source.resolve("late/.Filespace-Tmp-late"), "late");
            CROSS_FS.move(source, target);
        };
        writeRaw(ingestDir().resolve("tree/a.txt"), "a");
        try (FileSpaceManager manager = spaces.openManager(addReservedThenCrossFs)) {
            runAs(FUNC_INGEST, () -> assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.move(ingest.path("tree"), sftpA.path("m"))));
        }
        assertFalse(Files.exists(sftpADir().resolve("c")));
        assertFalse(Files.exists(sftpADir().resolve("m")));
        assertEquals(List.of(), reservedEntries(sftpADir()));
        assertEquals("keep", Files.readString(sftpADir().resolve("keep.txt")), "送信先の他のものには触れない");
        assertEquals("x", Files.readString(ingestDir().resolve("only/.filespace-tmp-old/x.txt")), "送信元は変えない");
        assertEquals("a", Files.readString(ingestDir().resolve("tree/a.txt")), "拒否された move の送信元は残る");
    }

    /**
     * move を別ファイルシステム用のコピーに切り替えた後、コピーの走査の中でシンボリックリンクに当たれば拒否する。
     * 移動前の検査をすり抜けた想定で、移動の直前にリンクを足す。送信先には何も残らず、送信元とリンク先は残る
     * （仕様 7.8 の 7-1）。
     */
    @Test
    void symlinkFoundDuringMoveFallbackIsDenied() throws IOException {
        writeRaw(outside.resolve("secret.txt"), "secret");
        writeRaw(ingestDir().resolve("tree/a.txt"), "a");
        AtomicMover addLinkThenCrossFs = (source, target) -> {
            if (!source.getParent().equals(target.getParent())) {
                Files.createDirectories(source.resolve("sub"));
                Files.createSymbolicLink(source.resolve("sub/late-link"), outside.resolve("secret.txt"));
            }
            CROSS_FS.move(source, target);
        };
        try (FileSpaceManager manager = spaces.openManager(addLinkThenCrossFs)) {
            runAs(FUNC_INGEST, () -> assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.move(ingest.path("tree"), sftpA.path("m"))));
        }
        assertFalse(Files.exists(sftpADir().resolve("m"), LinkOption.NOFOLLOW_LINKS));
        assertEquals(List.of(), reservedEntries(sftpADir()), "一時名のものが残らない");
        assertEquals("a", Files.readString(ingestDir().resolve("tree/a.txt")), "送信元は残る");
        assertTrue(Files.isSymbolicLink(ingestDir().resolve("tree/sub/late-link")));
        assertEquals("secret", Files.readString(outside.resolve("secret.txt")), "リンク先は変わらない");
    }

    /** 配下の深い位置のシンボリックリンクも、コピーの走査の中で拒否し、送信先に何も残さない。 */
    @Test
    void symlinkDeepInTreeIsDeniedDuringCopyWalk() throws IOException {
        writeRaw(ingestDir().resolve("tree/a.txt"), "a");
        writeRaw(ingestDir().resolve("tree/sub/b.txt"), "b");
        try {
            Files.createSymbolicLink(ingestDir().resolve("tree/sub/deeper-link"), ingestDir().resolve("tree/a.txt"));
        } catch (UnsupportedOperationException | IOException e) {
            assumeTrue(false, "シンボリックリンクを作れない環境: " + e);
        }
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.copy(ingest.path("tree"), sftpA.path("c"))));
        }
        assertFalse(Files.exists(sftpADir().resolve("c")));
        assertEquals(List.of(), reservedEntries(sftpADir()));
    }

    /**
     * 大文字小文字の違う予約名も、listFiles の一覧から除き、copy / move の送信元の配下にあれば
     * 拒否する（判定はどちらも {@code SpacePathSupport.isReservedName}）。
     */
    @Test
    void reservedNamesInOtherCaseAreHiddenAndDenied() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "a");
        writeRaw(ingestDir().resolve(".FILESPACE-TMP-upper"), "u");
        writeRaw(ingestDir().resolve(".Filespace-Tmp-mixed/inner.txt"), "m");
        writeRaw(ingestDir().resolve("tree/b.txt"), "b");
        writeRaw(ingestDir().resolve("tree/.FILESPACE-TMP-old"), "old");
        List<SpaceEntry> entries;
        try (FileSpaceManager manager = spaces.openManager();
                FileSpaceManager crossFs = spaces.openManager(CROSS_FS)) {
            entries = callAs(FUNC_INGEST, () -> manager.listFiles(ingest.rootPath()));
            runAs(FUNC_INGEST, () -> {
                assertThrows(SpaceAccessDeniedException.class, () -> manager.copy(ingest.path("tree"), sftpA.path("c")));
                assertThrows(SpaceAccessDeniedException.class, () -> manager.move(ingest.path("tree"), sftpA.path("m")));
                assertThrows(SpaceAccessDeniedException.class,
                        () -> crossFs.move(ingest.path("tree"), sftpA.path("f")));
            });
        }
        assertEquals(List.of(
                new SpaceEntry(ingest.path("a.txt"), EntryType.FILE, 1),
                new SpaceEntry(ingest.path("tree"), EntryType.DIRECTORY, 0)), entries);
        for (String name : List.of("c", "m", "f")) {
            assertFalse(Files.exists(sftpADir().resolve(name)), name);
        }
        assertEquals(List.of(), reservedEntries(sftpADir()));
        assertEquals("old", Files.readString(ingestDir().resolve("tree/.FILESPACE-TMP-old")), "送信元は変えない");
    }
}
