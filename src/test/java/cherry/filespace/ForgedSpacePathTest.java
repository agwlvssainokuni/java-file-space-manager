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
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * レビュー指摘 R-01 の回帰テスト：検証を経ない {@link SpacePath} では、領域ルートやその外に届かない。
 *
 * <p>{@code SpacePath} は sealed なので、利用側の独自実装はコンパイルできない。そこで、同じパッケージから
 * 検証を省いた生成口（{@link SpacePathSupport.DefaultSpacePath} のコンストラクタ）で不正な値を作って渡す。
 */
class ForgedSpacePathTest extends SpaceTestSupport {

    private final FunctionSpace ingest = new FunctionSpace(FUNC_INGEST);
    private FileSpaceManager manager;
    private Path root;

    @BeforeEach
    void open() throws IOException {
        manager = spaces.openManager();
        root = functionDir(FUNC_INGEST);
        writeRaw(root.resolve("keep.txt"), "keep");
        writeRaw(root.resolve("a/inner.txt"), "inner");
    }

    @AfterEach
    void close() {
        manager.close();
    }

    /** 検証を経ずに作った {@link SpacePath}。 */
    private static SpacePath forged(Space space, String relativePath) {
        return new SpacePathSupport.DefaultSpacePath(space, relativePath);
    }

    private void assertSpaceRootIntact() {
        assertTrue(Files.isDirectory(root), "領域ルートが残っていること");
        assertTrue(Files.exists(root.resolve("keep.txt")), "領域ルート直下のファイルが残っていること");
        assertTrue(Files.exists(root.resolve("a/inner.txt")), "配下のファイルが残っていること");
    }

    @Test
    void spacePathIsSealedWithSingleImplementation() {
        assertTrue(SpacePath.class.isSealed());
        assertArrayEquals(new Class<?>[] {SpacePathSupport.DefaultSpacePath.class},
                SpacePath.class.getPermittedSubclasses());
    }

    @ParameterizedTest
    @ValueSource(strings = {"..", "a/..", ".", "a/.", "/", "a/", "a//..", "../FUNC_INGEST"})
    void deleteWithForgedPathIsRejectedAndRootSurvives(String relativePath) {
        SpacePath target = forged(ingest, relativePath);
        runAs(FUNC_INGEST, () -> assertThrows(InvalidSpacePathException.class, () -> manager.delete(target)));
        assertSpaceRootIntact();
    }

    @ParameterizedTest
    @ValueSource(strings = {"..", "a/..", ".", "a/."})
    void moveWithForgedSourceIsRejectedAndRootSurvives(String relativePath) {
        SpacePath source = forged(ingest, relativePath);
        runAs(FUNC_INGEST, () -> assertThrows(InvalidSpacePathException.class,
                () -> manager.move(source, ingest.path("moved"))));
        assertSpaceRootIntact();
        assertFalse(Files.exists(root.resolve("moved")));
    }

    @Test
    void copyWithForgedSourceOrTargetIsRejected() {
        runAs(FUNC_INGEST, () -> {
            assertThrows(InvalidSpacePathException.class,
                    () -> manager.copy(forged(ingest, "a/.."), ingest.path("copied")));
            assertThrows(InvalidSpacePathException.class,
                    () -> manager.copy(ingest.path("keep.txt"), forged(ingest, "../escaped.txt")));
        });
        assertSpaceRootIntact();
        assertFalse(Files.exists(root.resolve("copied")));
        assertFalse(Files.exists(root.getParent().resolve("escaped.txt")), "領域の外にコピーされていないこと");
    }

    @Test
    void newOutputStreamAndListFilesWithForgedPathAreRejected() {
        runAs(FUNC_INGEST, () -> {
            assertThrows(InvalidSpacePathException.class,
                    () -> manager.newOutputStream(forged(ingest, "../escaped.txt"), true));
            assertThrows(InvalidSpacePathException.class,
                    () -> manager.newOutputStream(forged(ingest, "a/../keep.txt"), true));
            assertThrows(InvalidSpacePathException.class, () -> manager.listFiles(forged(ingest, "..")));
        });
        assertSpaceRootIntact();
        assertFalse(Files.exists(root.getParent().resolve("escaped.txt")), "領域の外に書き込まれていないこと");
        assertEquals("keep", readRaw(root.resolve("keep.txt")), "既存ファイルが切り詰められていないこと");
    }

    @ParameterizedTest
    @ValueSource(strings = {"..", "a/..", ".", "a/b/.."})
    void pathGuardResolveEntryRejectsTrailingDotSegments(String relativePath) throws IOException {
        Path rootReal = root.toRealPath();
        assertThrows(InvalidSpacePathException.class, () -> PathGuard.resolveEntry(rootReal, relativePath));
    }

    @Test
    void pathGuardResolveEntryAcceptsOrdinaryNames() throws IOException {
        Path rootReal = root.toRealPath();
        assertEquals(rootReal.resolve("a/inner.txt"), PathGuard.resolveEntry(rootReal, "a/inner.txt"));
        assertEquals(rootReal.resolve("a..b"), PathGuard.resolveEntry(rootReal, "a..b"));
        assertEquals(rootReal.resolve(".hidden"), PathGuard.resolveEntry(rootReal, ".hidden"));
    }

    private static String readRaw(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }
}
