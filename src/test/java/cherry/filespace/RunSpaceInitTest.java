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

import static cherry.filespace.RunSpaceTestConfigs.F;
import static cherry.filespace.RunSpaceTestConfigs.G;
import static cherry.filespace.RunSpaceTestConfigs.Q1;
import static cherry.filespace.RunSpaceTestConfigs.R1;
import static cherry.filespace.RunSpaceTestConfigs.R2;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 実行領域の初期化とハンドルの型。 */
class RunSpaceInitTest {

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

    /** 初期化で実行領域のルートを作る。別の基底ディレクトリにも置ける。 */
    @Test
    void createsRunSpaceRoots() throws IOException {
        RunSpaceTestConfigs.initialize(tempDir);

        assertTrue(Files.isDirectory(RunSpaceTestConfigs.runDir(tempDir, F, R1)));
        assertTrue(Files.isDirectory(RunSpaceTestConfigs.runDir(tempDir, F, R2)));
        assertTrue(Files.isDirectory(RunSpaceTestConfigs.runDir(tempDir, G, Q1)));
    }

    /** 既にあるルートはそのまま使い、中身を消さない。 */
    @Test
    void reusesExistingRunSpaceRoot() throws IOException {
        Path existing = RunSpaceTestConfigs.runDir(tempDir, F, R1).resolve("input.csv");
        RunSpaceTestConfigs.writeRaw(existing, "kept");

        FileSpaces spaces = RunSpaceTestConfigs.initialize(tempDir);

        assertEquals("kept", RunSpaceTestConfigs.readRaw(existing));
        assertTrue(spaces.runRoot(new RunSpace(F, R1)).isPresent());
        assertTrue(spaces.runRoot(new RunSpace(F, "undeclared")).isEmpty());
    }

    /** リンクで基底ディレクトリの外に出る実行領域は、初期化で拒否する。 */
    @Test
    void rejectsRunRootEscapingBaseDirectoryThroughSymlink() throws IOException {
        RunSpaceTestConfigs.createBases(tempDir);
        Path elsewhere = Files.createDirectories(tempDir.resolve("elsewhere"));
        symlinkOrSkip(tempDir.resolve("app/runs"), elsewhere);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> FileSpaces.initialize(RunSpaceTestConfigs.config(tempDir, RunSpaceTestConfigs.defaultRules())));
        assertTrue(e.getMessage().contains("f/r1"));
    }

    /** リンクで実パスがほかの領域のルートと重なる実行領域は、初期化で拒否する。 */
    @Test
    void rejectsRunRootOverlappingAnotherRootThroughSymlink() throws IOException {
        RunSpaceTestConfigs.createBases(tempDir);
        Path functionG = Files.createDirectories(RunSpaceTestConfigs.functionDir(tempDir, G));
        symlinkOrSkip(RunSpaceTestConfigs.runDir(tempDir, F, R2), functionG);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> FileSpaces.initialize(RunSpaceTestConfigs.config(tempDir, RunSpaceTestConfigs.defaultRules())));
        assertTrue(e.getMessage().contains("f/r2"));
    }

    /** 実行領域どうしでも、リンクで実パスが重なれば拒否する。 */
    @Test
    void rejectsRunRootOverlappingAnotherRunRootThroughSymlink() throws IOException {
        RunSpaceTestConfigs.createBases(tempDir);
        Path r1 = Files.createDirectories(RunSpaceTestConfigs.runDir(tempDir, F, R1));
        symlinkOrSkip(RunSpaceTestConfigs.runDir(tempDir, F, R2), r1);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> FileSpaces.initialize(RunSpaceTestConfigs.config(tempDir, RunSpaceTestConfigs.defaultRules())));
        assertTrue(e.getMessage().contains("f/r2"));
        assertTrue(e.getMessage().contains("f/r1"));
    }

    /** ハンドルは null を NullPointerException で拒否する。 */
    @Test
    void handleRejectsNull() {
        assertThrows(NullPointerException.class, () -> new RunSpace(null, R1));
        assertThrows(NullPointerException.class, () -> new RunSpace(F, null));
    }

    /** ハンドルは空文字と、/ を含む実行識別名を IllegalArgumentException で拒否する。 */
    @ParameterizedTest
    @ValueSource(strings = {"", "r/1", "/r1", "r1/"})
    void handleRejectsInvalidRunName(String runName) {
        assertThrows(IllegalArgumentException.class, () -> new RunSpace(F, runName));
    }

    @Test
    void handleRejectsEmptyFunctionId() {
        assertThrows(IllegalArgumentException.class, () -> new RunSpace("", R1));
    }

    /** ID は「機能ID/実行識別名」、SpacePath の文字列表現は「機能ID/実行識別名:/相対パス」。 */
    @Test
    void handleIdAndPathRepresentation() {
        RunSpace run = new RunSpace(F, R1);

        assertEquals("f/r1", run.id());
        assertEquals("f/r1:/in/data.csv", run.path("in/data.csv").toString());
        assertEquals("f/r1:/", run.rootPath().toString());
        assertEquals(run.path("x/y.txt"), run.rootPath().resolve("x/y.txt"));
        assertNotEquals(new RunSpace(F, R2), run);
        assertNotEquals(new FunctionSpace(F), run);
    }
}
