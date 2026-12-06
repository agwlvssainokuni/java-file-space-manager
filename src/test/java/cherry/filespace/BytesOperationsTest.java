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
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 全部読む（readAllBytes）と全部書く（write）。 */
class BytesOperationsTest extends SpaceTestSupport {

    private final FunctionSpace ingest = new FunctionSpace(FUNC_INGEST);
    private final FunctionSpace sftpA = new FunctionSpace(FUNC_SFTP_A_ROOT);

    private Path ingestDir() {
        return functionDir(FUNC_INGEST);
    }

    /** 0〜255 のすべてのバイト値を含む内容。 */
    private static byte[] allByteValues() {
        byte[] data = new byte[256];
        for (int i = 0; i < data.length; i++) {
            data[i] = (byte) i;
        }
        return data;
    }

    /** シンボリックリンクを作る。作れない環境では、そのテストを飛ばす。 */
    private static void symlinkOrSkip(Path link, Path target) {
        try {
            Files.createSymbolicLink(link, target);
        } catch (IOException | UnsupportedOperationException e) {
            assumeTrue(false, "シンボリックリンクを作れない環境: " + e);
        }
    }

    // ---- 全部読む ----

    /** 書いた内容（バイナリ）と同じバイト列が返る。 */
    @Test
    void readAllBytesReturnsBinaryContent() throws IOException {
        byte[] data = allByteValues();
        Files.createDirectories(ingestDir().resolve("dir"));
        Files.write(ingestDir().resolve("dir/data.bin"), data);
        try (FileSpaceManager manager = spaces.openManager()) {
            byte[] read = callAs(FUNC_INGEST, () -> manager.readAllBytes(ingest.path("dir/data.bin")));
            assertArrayEquals(data, read);
        }
    }

    /** 空のファイルでは、長さ 0 の配列が返る。 */
    @Test
    void readAllBytesOfEmptyFileReturnsEmptyArray() throws IOException {
        writeRaw(ingestDir().resolve("empty.txt"), "");
        try (FileSpaceManager manager = spaces.openManager()) {
            byte[] read = callAs(FUNC_INGEST, () -> manager.readAllBytes(ingest.path("empty.txt")));
            assertEquals(0, read.length);
        }
    }

    /** 他の機能ID領域のファイルは読めない（一覧できる領域でも）。 */
    @Test
    void readAllBytesRejectsOtherFunctionSpace() throws IOException {
        writeRaw(functionDir(FUNC_SFTP_A_ROOT).resolve("a.txt"), "partner");
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.readAllBytes(sftpA.path("a.txt"))));
        }
    }

    /** 領域外を指すシンボリックリンクは、実パスの検証で拒否する。 */
    @Test
    void readAllBytesRejectsSymlinkToOutside() throws IOException {
        Path secret = outside.resolve("secret.txt");
        Files.writeString(secret, "secret");
        Files.createDirectories(ingestDir());
        symlinkOrSkip(ingestDir().resolve("evil.txt"), secret);
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.readAllBytes(ingest.path("evil.txt"))));
        }
    }

    /** 通常のファイルでない（ディレクトリ）ものは読まない。 */
    @Test
    void readAllBytesRejectsDirectory() throws IOException {
        Files.createDirectories(ingestDir().resolve("dir"));
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.readAllBytes(ingest.path("dir"))));
        }
    }

    /** 存在しないファイルは SpaceIoException。 */
    @Test
    void readAllBytesOfMissingFileFails() {
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> {
                SpaceIoException e = assertThrows(SpaceIoException.class,
                        () -> manager.readAllBytes(ingest.path("missing.txt")));
                assertInstanceOf(NoSuchFileException.class, e.getCause());
            });
        }
    }

    /**
     * 上限を超えるファイルは、読まずに SpaceIoException（原因は IOException）。上限ちょうどは読める。
     * あわせて、上限まで読む処理に上限より長いストリームを渡すと、打ち切って IOException になる
     * （大きさを見てから読み終わるまでに伸びた場合）。
     */
    @Test
    void readAllBytesRejectsContentOverLimit() throws IOException {
        writeRaw(ingestDir().resolve("ten.txt"), "0123456789");
        try (FileSpaceManager manager = spaces.openManager()) {
            DefaultFileSpaceManager impl = (DefaultFileSpaceManager) manager;
            runAs(FUNC_INGEST, () -> {
                SpaceIoException e = assertThrows(SpaceIoException.class,
                        () -> impl.readAllBytesUpTo(ingest.path("ten.txt"), 9));
                assertInstanceOf(IOException.class, e.getCause());
                assertArrayEquals("0123456789".getBytes(StandardCharsets.UTF_8),
                        impl.readAllBytesUpTo(ingest.path("ten.txt"), 10));
            });
        }
        assertEquals(Integer.MAX_VALUE - 8, DefaultFileSpaceManager.MAX_READ_BYTES);

        byte[] eleven = new byte[11];
        assertThrows(IOException.class,
                () -> DefaultFileSpaceManager.readUpTo(new ByteArrayInputStream(eleven), 10));
        assertEquals(10, DefaultFileSpaceManager.readUpTo(new ByteArrayInputStream(new byte[10]), 10).length);
    }

    // ---- 全部書く ----

    /** 書いて読むと同じ内容になり、親ディレクトリが作られ、一時名が残らない。自一時領域でも同じ。 */
    @Test
    void writeThenReadReturnsSameContent() throws IOException {
        byte[] data = allByteValues();
        try (FileSpaceManager manager = spaces.openManager()) {
            TempSpace temp = manager.createTempSpace();
            runAs(FUNC_INGEST, () -> {
                manager.write(ingest.path("new/dir/data.bin"), data, false);
                assertArrayEquals(data, manager.readAllBytes(ingest.path("new/dir/data.bin")));
                manager.write(temp.path("t/data.bin"), data, true);
                assertArrayEquals(data, manager.readAllBytes(temp.path("t/data.bin")));
            });
            assertTrue(Files.isDirectory(ingestDir().resolve("new/dir")), "親ディレクトリが作られる");
            assertArrayEquals(data, Files.readAllBytes(ingestDir().resolve("new/dir/data.bin")));
            assertEquals(List.of(), reservedEntries(ingestDir().resolve("new/dir")));
            assertEquals(List.of(), reservedEntries(tempRootDir().resolve(temp.id()).resolve("t")));
        }
    }

    /** 長さ 0 の配列を書くと、空のファイルになる。 */
    @Test
    void writeEmptyArrayCreatesEmptyFile() throws IOException {
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> manager.write(ingest.path("empty.bin"), new byte[0], false));
        }
        Path file = ingestDir().resolve("empty.bin");
        assertTrue(Files.isRegularFile(file));
        assertEquals(0, Files.size(file));
    }

    /** overwrite=false で既にあると SpaceIoException になり、既存の内容が残る。一時名も残らない。 */
    @Test
    void writeWithoutOverwriteFailsWhenFileExists() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "existing");
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> {
                SpaceIoException e = assertThrows(SpaceIoException.class,
                        () -> manager.write(ingest.path("a.txt"), "new".getBytes(StandardCharsets.UTF_8), false));
                assertInstanceOf(FileAlreadyExistsException.class, e.getCause());
            });
        }
        assertEquals("existing", Files.readString(ingestDir().resolve("a.txt")));
        assertEquals(List.of(), reservedEntries(ingestDir()));
    }

    /**
     * overwrite=false の確定は copy と同じ付け替えで行う。ハードリンクに対応していない、またはファイルシステムが
     * 拒否した場合は、存在確認とアトミックな移動に切り替えて成功する（仕様 7.5 の 6）。
     */
    @Test
    void writeWithoutOverwriteFallsBackWhenHardLinkUnavailable() throws IOException {
        LinkCreator unsupported = (link, existing) -> {
            throw new UnsupportedOperationException("模擬：ハードリンク非対応");
        };
        LinkCreator refused = (link, existing) -> {
            throw new FileSystemException(link.toString(), existing.toString(), "模擬：ハードリンクを拒否");
        };
        try (FileSpaceManager m1 = spaces.openManager(AtomicMover.DEFAULT, unsupported);
                FileSpaceManager m2 = spaces.openManager(AtomicMover.DEFAULT, refused)) {
            runAs(FUNC_INGEST, () -> {
                m1.write(ingest.path("a.txt"), "a".getBytes(StandardCharsets.UTF_8), false);
                m2.write(ingest.path("b.txt"), "b".getBytes(StandardCharsets.UTF_8), false);
            });
        }
        assertEquals("a", Files.readString(ingestDir().resolve("a.txt")));
        assertEquals("b", Files.readString(ingestDir().resolve("b.txt")));
        assertEquals(List.of(), reservedEntries(ingestDir()));
    }

    /**
     * overwrite=false の確定の直前に別の主体が対象を作ると、ハードリンクを使える場合も使えない場合も
     * {@link SpaceIoException}（原因 {@link FileAlreadyExistsException}）になり、別の主体のファイルは変わらない
     * （仕様 7.5 の 6）。
     */
    @Test
    void writeWithoutOverwriteKeepsIntrudersFile() throws IOException {
        LinkCreator intruding = (link, existing) -> {
            Files.writeString(link, "intruder-1");
            LinkCreator.DEFAULT.createLink(link, existing);
        };
        LinkCreator intrudingUnsupported = (link, existing) -> {
            Files.writeString(link, "intruder-2");
            throw new UnsupportedOperationException("模擬：ハードリンク非対応");
        };
        try (FileSpaceManager m1 = spaces.openManager(AtomicMover.DEFAULT, intruding);
                FileSpaceManager m2 = spaces.openManager(AtomicMover.DEFAULT, intrudingUnsupported)) {
            runAs(FUNC_INGEST, () -> {
                SpaceIoException e1 = assertThrows(SpaceIoException.class,
                        () -> m1.write(ingest.path("a.txt"), "mine".getBytes(StandardCharsets.UTF_8), false));
                assertInstanceOf(FileAlreadyExistsException.class, e1.getCause());
                SpaceIoException e2 = assertThrows(SpaceIoException.class,
                        () -> m2.write(ingest.path("b.txt"), "mine".getBytes(StandardCharsets.UTF_8), false));
                assertInstanceOf(FileAlreadyExistsException.class, e2.getCause());
            });
        }
        assertEquals("intruder-1", Files.readString(ingestDir().resolve("a.txt")));
        assertEquals("intruder-2", Files.readString(ingestDir().resolve("b.txt")));
        assertEquals(List.of(), reservedEntries(ingestDir()));
    }

    /** overwrite=true で既存の内容が置き換わる。一時名は残らない。 */
    @Test
    void writeWithOverwriteReplacesContent() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "existing and longer");
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> manager.write(ingest.path("a.txt"), "new".getBytes(StandardCharsets.UTF_8), true));
        }
        assertEquals("new", Files.readString(ingestDir().resolve("a.txt")));
        assertEquals(List.of(), reservedEntries(ingestDir()));
    }

    /**
     * design-notes 5.5：領域内のファイルを指すシンボリックリンクに overwrite=true で書くと、
     * リンク先のファイルが置き換わり、リンク自体は残る（newOutputStream と同じ）。一時名は残らない。
     */
    @Test
    void writeWithOverwriteThroughSymlinkReplacesTarget() throws IOException {
        Files.createDirectories(ingestDir().resolve("real"));
        writeRaw(ingestDir().resolve("real/target.txt"), "existing");
        Path link = ingestDir().resolve("link.txt");
        symlinkOrSkip(link, ingestDir().resolve("real/target.txt"));
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> manager.write(ingest.path("link.txt"), "new".getBytes(StandardCharsets.UTF_8), true));
        }
        assertTrue(Files.isSymbolicLink(link), "リンク自体は残る");
        assertEquals("new", Files.readString(ingestDir().resolve("real/target.txt")));
        assertEquals(List.of(), reservedEntries(ingestDir()));
        assertEquals(List.of(), reservedEntries(ingestDir().resolve("real")));
    }

    /** 他の機能ID領域には書けない。既存の対象がディレクトリなら書かない。 */
    @Test
    void writeRejectsOtherFunctionSpaceAndDirectory() throws IOException {
        Files.createDirectories(ingestDir().resolve("dir"));
        byte[] data = "x".getBytes(StandardCharsets.UTF_8);
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> {
                assertThrows(SpaceAccessDeniedException.class, () -> manager.write(sftpA.path("a.txt"), data, true));
                assertThrows(SpaceAccessDeniedException.class, () -> manager.write(ingest.path("dir"), data, true));
                assertThrows(SpaceAccessDeniedException.class, () -> manager.write(ingest.path("dir"), data, false));
            });
        }
        assertFalse(Files.exists(functionDir(FUNC_SFTP_A_ROOT).resolve("a.txt")));
        assertTrue(Files.isDirectory(ingestDir().resolve("dir")));
        assertEquals(List.of(), reservedEntries(ingestDir()));
    }

    /** data が null なら、権限のない領域を指していても NullPointerException。 */
    @Test
    void writeChecksNullDataBeforePermission() {
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(FUNC_INGEST, () -> {
                assertThrows(NullPointerException.class, () -> manager.write(sftpA.path("a.txt"), null, false));
                assertThrows(NullPointerException.class, () -> manager.write(ingest.path("a.txt"), null, true));
            });
        }
        assertFalse(Files.exists(ingestDir().resolve("a.txt")));
    }

    /**
     * 置き換えの付け替えがアトミックにできない（AtomicMoveNotSupportedException）と
     * SpaceIoException になり、既存の内容が残り、一時名も残らない。アトミックでない書き方には切り替えない。
     */
    @Test
    void writeFailsWhenAtomicReplaceUnsupported() throws IOException {
        writeRaw(ingestDir().resolve("a.txt"), "existing");
        AtomicMover unsupported = (source, target) -> {
            throw new AtomicMoveNotSupportedException(source.toString(), target.toString(), "模擬：アトミックな移動に非対応");
        };
        try (FileSpaceManager manager = spaces.openManager(unsupported, LinkCreator.DEFAULT)) {
            runAs(FUNC_INGEST, () -> {
                SpaceIoException e = assertThrows(SpaceIoException.class,
                        () -> manager.write(ingest.path("a.txt"), "new".getBytes(StandardCharsets.UTF_8), true));
                assertInstanceOf(AtomicMoveNotSupportedException.class, e.getCause());
                assertThrows(SpaceIoException.class,
                        () -> manager.write(ingest.path("b.txt"), "new".getBytes(StandardCharsets.UTF_8), true));
            });
        }
        assertEquals("existing", Files.readString(ingestDir().resolve("a.txt")));
        assertFalse(Files.exists(ingestDir().resolve("b.txt")));
        assertEquals(List.of(), reservedEntries(ingestDir()));
    }
}
