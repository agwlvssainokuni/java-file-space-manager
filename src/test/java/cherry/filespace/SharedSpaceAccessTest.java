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

import static cherry.filespace.SharedSpaceTestConfigs.A;
import static cherry.filespace.SharedSpaceTestConfigs.B;
import static cherry.filespace.SharedSpaceTestConfigs.C;
import static cherry.filespace.SharedSpaceTestConfigs.S1;
import static cherry.filespace.SharedSpaceTestConfigs.S2;
import static cherry.filespace.SharedSpaceTestConfigs.readRaw;
import static cherry.filespace.SharedSpaceTestConfigs.readText;
import static cherry.filespace.SharedSpaceTestConfigs.runAs;
import static cherry.filespace.SharedSpaceTestConfigs.writeRaw;
import static cherry.filespace.SharedSpaceTestConfigs.writeText;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.function.Executable;

/**
 * 共用領域の直接の操作の判定。
 *
 * <p>構成は {@link SharedSpaceTestConfigs}（共用領域 {@code s1} は {@code a}・{@code b}、{@code s2} は {@code a} に許可）。
 */
class SharedSpaceAccessTest {

    @TempDir
    Path tempDir;

    private FileSpaces spaces;
    private FileSpaceManager manager;
    private final SharedSpace s1 = new SharedSpace(S1);
    private final SharedSpace s2 = new SharedSpace(S2);

    @BeforeEach
    void open() throws IOException {
        spaces = SharedSpaceTestConfigs.initialize(tempDir);
        manager = spaces.openManager();
        writeRaw(s1Dir().resolve("keep.txt"), "keep");
        writeRaw(s1Dir().resolve("dir/inner.txt"), "inner");
    }

    @AfterEach
    void close() {
        manager.close();
    }

    private Path s1Dir() {
        return SharedSpaceTestConfigs.sharedDir(tempDir, S1);
    }

    /** 直接の操作のすべて（listFiles、newInputStream、readAllBytes、newOutputStream、write、createDirectories、delete）。 */
    private static List<Executable> allOperations(FileSpaceManager manager, SharedSpace shared) {
        return List.of(
                () -> manager.listFiles(shared.rootPath()),
                () -> manager.newInputStream(shared.path("keep.txt")).close(),
                () -> manager.readAllBytes(shared.path("keep.txt")),
                () -> manager.newOutputStream(shared.path("new.txt"), false).close(),
                () -> manager.write(shared.path("keep.txt"), new byte[] {1}, true),
                () -> manager.createDirectories(shared.path("newdir")),
                () -> manager.delete(shared.path("keep.txt")));
    }

    /** すべての操作が拒否され、共用領域の中身が変わっていないことを確かめる。 */
    private void assertAllDenied(SharedSpace shared, Consumer<SpaceAccessDeniedException> messageCheck) {
        for (Executable operation : allOperations(manager, shared)) {
            messageCheck.accept(assertThrows(SpaceAccessDeniedException.class, operation));
        }
        assertEquals("keep", readRaw(s1Dir().resolve("keep.txt")));
        assertFalse(Files.exists(s1Dir().resolve("new.txt")));
        assertFalse(Files.exists(s1Dir().resolve("newdir")));
    }

    // ---- 許可された機能ID ----

    /** 許可された a と b が、同じファイルを互いに読み書きでき、他方のファイルを上書き・削除できる。 */
    @Test
    void membersShareFilesAndCanOverwriteAndDeleteEachOthers() {
        runAs(A, () -> writeText(manager, s1.path("from-a.txt"), "by a", false));
        runAs(B, () -> {
            assertEquals("by a", readText(manager, s1.path("from-a.txt")));
            writeText(manager, s1.path("from-a.txt"), "overwritten by b", true);
            writeText(manager, s1.path("from-b.txt"), "by b", false);
        });
        runAs(A, () -> {
            assertEquals("overwritten by b", readText(manager, s1.path("from-a.txt")));
            assertEquals("by b", readText(manager, s1.path("from-b.txt")));
            manager.delete(s1.path("from-b.txt"));
        });
        assertFalse(Files.exists(s1Dir().resolve("from-b.txt")));
        assertEquals("overwritten by b", readRaw(s1Dir().resolve("from-a.txt")));
    }

    /** 許可された機能ID は、ストリームでの読み書き、ディレクトリの作成、一覧ができる。 */
    @Test
    void memberCanUseStreamsDirectoriesAndList() {
        runAs(B, () -> {
            manager.createDirectories(s1.path("made/deep"));
            try (OutputStream out = manager.newOutputStream(s1.path("made/deep/s.txt"), false)) {
                out.write("stream".getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            try (InputStream in = manager.newInputStream(s1.path("made/deep/s.txt"))) {
                assertEquals("stream", new String(in.readAllBytes(), StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            assertEquals(List.of(s1.path("dir"), s1.path("keep.txt"), s1.path("made")),
                    manager.listFiles(s1.rootPath()).stream().map(SpaceEntry::path).toList());
            manager.delete(s1.path("dir"));
        });
        assertFalse(Files.exists(s1Dir().resolve("dir")));
    }

    /** 共用領域ごとに許可が分かれる：a は s2 を使えるが、b は使えない。 */
    @Test
    void permissionIsPerSharedSpace() {
        runAs(A, () -> writeText(manager, s2.path("only-a.txt"), "a", false));
        runAs(B, () -> assertThrows(SpaceAccessDeniedException.class, () -> manager.listFiles(s2.rootPath())));
        runAs(B, () -> assertThrows(SpaceAccessDeniedException.class, () -> manager.readAllBytes(s2.path("only-a.txt"))));
    }

    /** 手作りの new SharedSpace("s1") でも、許可された機能ID なら操作できる。 */
    @Test
    void handcraftedHandleWorksForMember() {
        runAs(A, () -> {
            SharedSpace handmade = new SharedSpace("s1");
            assertEquals("keep", readText(manager, handmade.path("keep.txt")));
            writeText(manager, handmade.path("handmade.txt"), "h", false);
        });
        assertEquals("h", readRaw(s1Dir().resolve("handmade.txt")));
    }

    // ---- 拒否 ----

    /** 許可されていない c は、一覧を含むすべての操作を拒否される（a -> c のルールがあっても一覧できない）。 */
    @Test
    void nonMemberIsDeniedEverything() {
        runAs(C, () -> assertAllDenied(s1,
                e -> assertEquals("共用領域 s1 の使用は許可されていません（機能ID: c）", e.getMessage())));
    }

    /** 機能ID が束縛されていなければ、すべての操作を拒否する。 */
    @Test
    void unboundIsDeniedEverything() {
        assertAllDenied(s1, e -> assertEquals("機能ID が束縛されていないため、共用領域 s1 は使えません", e.getMessage()));
    }

    /** 束縛されているが設定にない機能ID は、すべての操作を拒否される。 */
    @Test
    void unknownFunctionIdIsDeniedEverything() {
        // 拒否の理由まで確かめる。設定にない機能ID は、許可されていない機能ID と同じ文になる
        runAs("zzz", () -> assertAllDenied(s1,
                e -> assertEquals("共用領域 s1 の使用は許可されていません（機能ID: zzz）", e.getMessage())));
    }

    /** 設定にない ID で手作りした SharedSpace は、許可された機能ID でも拒否される。 */
    @Test
    void handcraftedUndefinedSharedSpaceIsDenied() {
        runAs(A, () -> {
            for (Executable operation : allOperations(manager, new SharedSpace("nope"))) {
                // 拒否の文は 5.8 の文。「設定にない共用領域です」は sharedSpace(id) だけの文
                assertEquals("共用領域 nope の使用は許可されていません（機能ID: a）",
                        assertThrows(SpaceAccessDeniedException.class, operation).getMessage());
            }
        });
        for (Executable operation : allOperations(manager, new SharedSpace("nope"))) {
            assertEquals("機能ID が束縛されていないため、共用領域 nope は使えません",
                    assertThrows(SpaceAccessDeniedException.class, operation).getMessage());
        }
        assertFalse(Files.exists(tempDir.resolve("app/shared/nope")));
    }

    /** 閉じたマネージャでは、sharedSpace も共用領域の操作も拒否する。 */
    @Test
    void closedManagerIsDenied() {
        manager.close();
        runAs(A, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.sharedSpace(S1));
            for (Executable operation : allOperations(manager, s1)) {
                assertThrows(SpaceAccessDeniedException.class, operation);
            }
        });
    }

    // ---- パスの検査と寿命 ----

    /** 共用領域のルートは削除できない。close() の後も中身は残る。 */
    @Test
    void rootCannotBeDeletedAndContentsSurviveClose() {
        runAs(A, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.delete(s1.rootPath()));
            writeText(manager, s1.path("persist.txt"), "p", false);
        });
        manager.close();
        assertTrue(Files.isDirectory(s1Dir()));
        assertEquals("p", readRaw(s1Dir().resolve("persist.txt")));
        assertEquals("keep", readRaw(s1Dir().resolve("keep.txt")));
    }

    /** 偽造した SpacePath（検証を経ない値）は、共用領域でも拒否される（ForgedSpacePathTest と同じ作り）。 */
    @Test
    void forgedPathIsRejected() {
        runAs(A, () -> {
            assertThrows(InvalidSpacePathException.class,
                    () -> manager.delete(new SpacePathSupport.DefaultSpacePath(s1, "dir/..")));
            assertThrows(InvalidSpacePathException.class,
                    () -> manager.newOutputStream(new SpacePathSupport.DefaultSpacePath(s1, "../escaped.txt"), true));
            assertThrows(InvalidSpacePathException.class,
                    () -> manager.listFiles(new SpacePathSupport.DefaultSpacePath(s1, "..")));
            assertThrows(InvalidSpacePathException.class,
                    () -> manager.write(new SpacePathSupport.DefaultSpacePath(s1, "a/../keep.txt"), new byte[0], true));
        });
        assertTrue(Files.exists(s1Dir().resolve("dir/inner.txt")));
        assertEquals("keep", readRaw(s1Dir().resolve("keep.txt")));
        assertFalse(Files.exists(s1Dir().getParent().resolve("escaped.txt")));
    }

    // ---- メッセージ ----

    /** 拒否のメッセージに、使ってよい機能ID の一覧と実際のパスを含めない。 */
    @Test
    void denialMessageHasNoMemberListOrRealPath() {
        SpaceAccessDeniedException e = SharedSpaceTestConfigs.callAs(B,
                () -> assertThrows(SpaceAccessDeniedException.class, () -> manager.write(s2.path("x"), new byte[0], false)));

        assertEquals("共用領域 s2 の使用は許可されていません（機能ID: b）", e.getMessage());
        assertFalse(e.getMessage().contains(tempDir.toString()));
        assertFalse(e.getMessage().contains("a"), "使ってよい機能ID（a）を書かないこと");
    }
}
