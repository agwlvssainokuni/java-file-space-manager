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
import static cherry.filespace.SharedSpaceTestConfigs.C;
import static cherry.filespace.SharedSpaceTestConfigs.S1;
import static cherry.filespace.SharedSpaceTestConfigs.S2;
import static cherry.filespace.SharedSpaceTestConfigs.runAs;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import cherry.filespace.config.SpaceDefinition;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** shared-space BR2.1、BR2.2、BR3.1〜BR3.3：共用領域の初期化とハンドルの取得。 */
class SharedSpaceInitTest {

    @TempDir
    Path tempDir;

    /** シンボリックリンクを作る。作れない環境では、そのテストを飛ばす。 */
    private static void symlinkOrSkip(Path link, Path target) throws IOException {
        Files.createDirectories(link.getParent());
        boolean created;
        try {
            Files.createSymbolicLink(link, target);
            created = true;
        } catch (UnsupportedOperationException | IOException e) {
            created = false;
        }
        assumeTrue(created, "シンボリックリンクを作れない環境");
    }

    /** BR2.1：初期化で共用領域のルートを作る。別の基底ディレクトリにも置ける。 */
    @Test
    void createsSharedSpaceRoots() throws IOException {
        SharedSpaceTestConfigs.initialize(tempDir);

        assertTrue(Files.isDirectory(SharedSpaceTestConfigs.sharedDir(tempDir, S1)));
        assertTrue(Files.isDirectory(SharedSpaceTestConfigs.sharedDir(tempDir, S2)));
    }

    /** BR2.1：リンクで実パスが他の領域のルートと重なる共用領域は、初期化で拒否する。 */
    @Test
    void rejectsSharedRootOverlappingAnotherRootThroughSymlink() throws IOException {
        SharedSpaceTestConfigs.createBases(tempDir);
        Path functionA = Files.createDirectories(SharedSpaceTestConfigs.functionDir(tempDir, A));
        symlinkOrSkip(SharedSpaceTestConfigs.sharedDir(tempDir, S1), functionA);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> FileSpaces.initialize(SharedSpaceTestConfigs.config(tempDir, SharedSpaceTestConfigs.defaultRules())));
        assertTrue(e.getMessage().contains(S1));
    }

    /** BR2.1：リンクで基底ディレクトリの外に出る共用領域は、初期化で拒否する。 */
    @Test
    void rejectsSharedRootEscapingBaseDirectoryThroughSymlink() throws IOException {
        SharedSpaceTestConfigs.createBases(tempDir);
        Path elsewhere = Files.createDirectories(tempDir.resolve("elsewhere"));
        symlinkOrSkip(tempDir.resolve("partner/shared"), elsewhere);

        assertThrows(IllegalArgumentException.class,
                () -> FileSpaces.initialize(SharedSpaceTestConfigs.config(tempDir, SharedSpaceTestConfigs.defaultRules())));
    }

    /** BR3.2：設定にある ID ならハンドルを返す。許可されていない機能ID や、束縛なしでも返す。 */
    @Test
    void sharedSpaceReturnsHandleRegardlessOfPermission() throws IOException {
        FileSpaces spaces = SharedSpaceTestConfigs.initialize(tempDir);
        try (FileSpaceManager manager = spaces.openManager()) {
            assertEquals(new SharedSpace(S1), manager.sharedSpace(S1));
            runAs(A, () -> assertEquals(new SharedSpace(S2), manager.sharedSpace(S2)));
            runAs(C, () -> assertEquals(new SharedSpace(S1), manager.sharedSpace(S1)));
        }
    }

    /** BR3.2、BR3.3：未定義の ID・機能ID・@temp・null は sharedSpace で、共用領域の ID は space で拒否する。 */
    @Test
    void rejectsUndefinedIdsAndCrossKindLookups() throws IOException {
        FileSpaces spaces = SharedSpaceTestConfigs.initialize(tempDir);
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs(A, () -> {
                for (String id : new String[] {"unknown", A, SpaceDefinition.TEMP_ID}) {
                    SpaceAccessDeniedException e =
                            assertThrows(SpaceAccessDeniedException.class, () -> manager.sharedSpace(id));
                    assertEquals("設定にない共用領域です: " + id, e.getMessage());
                }
                assertThrows(SpaceAccessDeniedException.class, () -> manager.sharedSpace(null));
                assertThrows(SpaceAccessDeniedException.class, () -> manager.space(S1));
            });
        }
    }

    /** BR3.1：ハンドルは null と空文字だけを拒否し、同じ文字列の機能ID領域とは等しくない。 */
    @Test
    void handleValidatesIdAndDiffersFromFunctionSpace() {
        assertThrows(NullPointerException.class, () -> new SharedSpace(null));
        assertThrows(IllegalArgumentException.class, () -> new SharedSpace(""));
        assertEquals("anything", new SharedSpace("anything").id());
        assertNotEquals(new SharedSpace(A), new FunctionSpace(A));
        assertEquals(new SharedSpace(S1).path("x/y.txt"), new SharedSpace(S1).rootPath().resolve("x/y.txt"));
    }
}
