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
import static cherry.filespace.SharedSpaceTestConfigs.S1;
import static cherry.filespace.SharedSpaceTestConfigs.readRaw;
import static cherry.filespace.SharedSpaceTestConfigs.runAs;
import static cherry.filespace.SharedSpaceTestConfigs.writeRaw;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * 共用領域の中にある、領域外を指すシンボリックリンクの検査。
 *
 * <p>共用領域でも、機能ID領域と同じく、領域外（領域外の置き場、別の領域）を指すリンクを経由する操作を拒否する
 * （仕様 5.2・6.2・6.3）。構成は {@link SharedSpaceTestConfigs}（共用領域 {@code s1} は {@code a}・{@code b} に許可）。
 * {@code s1} の中に、次のリンクを置く。
 * <ul>
 *   <li>{@code evil.txt}：領域外の置き場の {@code secret.txt}</li>
 *   <li>{@code evildir}：領域外の置き場のディレクトリ</li>
 *   <li>{@code toA}：機能ID {@code a} の領域のルート</li>
 * </ul>
 */
class SharedSpaceSymlinkTest {

    @TempDir
    Path tempDir;

    private FileSpaceManager manager;
    private Path outside;
    private final SharedSpace s1 = new SharedSpace(S1);
    private final FunctionSpace a = new FunctionSpace(A);

    @BeforeEach
    void open() throws IOException {
        FileSpaces spaces = SharedSpaceTestConfigs.initialize(tempDir);
        manager = spaces.openManager();
        outside = Files.createDirectories(tempDir.resolve("outside"));
        writeRaw(outside.resolve("secret.txt"), "secret");
        writeRaw(aDir().resolve("a.txt"), "a");
        Files.createSymbolicLink(s1Dir().resolve("evil.txt"), outside.resolve("secret.txt"));
        Files.createSymbolicLink(s1Dir().resolve("evildir"), outside);
        Files.createSymbolicLink(s1Dir().resolve("toA"), aDir());
    }

    @AfterEach
    void close() {
        manager.close();
    }

    private Path s1Dir() {
        return SharedSpaceTestConfigs.sharedDir(tempDir, S1);
    }

    private Path aDir() {
        return SharedSpaceTestConfigs.functionDir(tempDir, A);
    }

    private static List<String> names(Path dir) throws IOException {
        try (Stream<Path> children = Files.list(dir)) {
            return children.map(p -> p.getFileName().toString()).sorted().toList();
        }
    }

    /** 領域外の置き場が、準備したときのまま（secret.txt だけ、内容も同じ）であること。 */
    private void assertOutsideIntact() throws IOException {
        assertEquals(List.of("secret.txt"), names(outside));
        assertEquals("secret", readRaw(outside.resolve("secret.txt")));
    }

    /** 領域外のファイルを指すリンクは、読みも書きもできない。 */
    @Test
    void linkToOutsideFileIsDeniedForReadAndWrite() throws IOException {
        runAs(A, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newInputStream(s1.path("evil.txt")));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.readAllBytes(s1.path("evil.txt")));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.newOutputStream(s1.path("evil.txt"), true));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.write(s1.path("evil.txt"), new byte[] {1}, true));
        });
        assertOutsideIntact();
    }

    /** 領域外のディレクトリを指すリンクを経由する、読み・書き・一覧・ディレクトリ作成・削除は、すべて拒否する。 */
    @Test
    void linkToOutsideDirectoryIsDeniedForEveryOperation() throws IOException {
        runAs(A, () -> {
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.newInputStream(s1.path("evildir/secret.txt")));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.readAllBytes(s1.path("evildir/secret.txt")));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.newOutputStream(s1.path("evildir/new.txt"), false));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.write(s1.path("evildir/secret.txt"), new byte[] {1}, true));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.listFiles(s1.path("evildir")));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.createDirectories(s1.path("evildir/x/y")));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.delete(s1.path("evildir/secret.txt")));
        });
        assertOutsideIntact();
    }

    /**
     * 共用領域を使ってよい機能ID でも、共用領域の中のリンクを経由して、使ってよくない機能ID領域
     * （ここでは {@code b} から見た {@code a} の領域）には届かない。
     */
    @Test
    void linkToAnotherSpaceIsDenied() throws IOException {
        runAs(B, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.readAllBytes(s1.path("toA/a.txt")));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.write(s1.path("toA/a.txt"), new byte[] {1}, true));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.newOutputStream(s1.path("toA/new.txt"), false));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.listFiles(s1.path("toA")));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.delete(s1.path("toA/a.txt")));
        });
        assertEquals(List.of("a.txt"), names(aDir()));
        assertEquals("a", readRaw(aDir().resolve("a.txt")));
    }

    /** copy / move の送信元・送信先として、リンクそのものやリンクを経由するパスは使えない。 */
    @Test
    void transfersThroughLinksAreDenied() throws IOException {
        runAs(A, () -> {
            // 送信元がリンクそのもの
            assertThrows(SpaceAccessDeniedException.class, () -> manager.copy(s1.path("evil.txt"), a.path("x1")));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.move(s1.path("evil.txt"), a.path("x2")));
            // 送信元の親がリンク
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.copy(s1.path("evildir/secret.txt"), a.path("x3")));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.move(s1.path("evildir/secret.txt"), a.path("x4")));
            // 送信先の親がリンク
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.copy(a.path("a.txt"), s1.path("evildir/stolen1.txt")));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.move(a.path("a.txt"), s1.path("evildir/stolen2.txt")));
        });
        assertOutsideIntact();
        assertEquals(List.of("a.txt"), names(aDir()), "送信先に何もできず、move の送信元は残る");
        assertTrue(Files.isSymbolicLink(s1Dir().resolve("evil.txt")), "送信元のリンクは残る");
    }

    /** 配下にリンクがあるディレクトリは、copy / move の送信元にできない。 */
    @Test
    void directoryContainingLinkCannotBeTransferred() throws IOException {
        writeRaw(s1Dir().resolve("tree/ok.txt"), "ok");
        Files.createSymbolicLink(s1Dir().resolve("tree/sub-link"), outside.resolve("secret.txt"));
        runAs(A, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.copy(s1.path("tree"), a.path("t1")));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.move(s1.path("tree"), a.path("t2")));
        });
        assertOutsideIntact();
        assertEquals(List.of("a.txt"), names(aDir()));
        assertEquals("ok", readRaw(s1Dir().resolve("tree/ok.txt")), "送信元は残る");
        assertTrue(Files.isSymbolicLink(s1Dir().resolve("tree/sub-link")));
    }

    /** リンクの delete は、リンク自体だけを消し、リンク先（領域外）は残す。 */
    @Test
    void deleteOfLinkRemovesOnlyTheLink() throws IOException {
        runAs(A, () -> {
            manager.delete(s1.path("evil.txt"));
            manager.delete(s1.path("evildir"));
        });
        assertFalse(Files.exists(s1Dir().resolve("evil.txt"), LinkOption.NOFOLLOW_LINKS));
        assertFalse(Files.exists(s1Dir().resolve("evildir"), LinkOption.NOFOLLOW_LINKS));
        assertOutsideIntact();
    }
}
