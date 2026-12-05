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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cherry.filespace.config.BaseDirectory;
import cherry.filespace.config.FileSpacesConfig;
import cherry.filespace.config.SpaceDefinition;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** FR6.6, FR7.5：領域ルートの初期化。 */
class FileSpacesInitTest {

    @TempDir
    Path tempDir;

    private void createBases() throws IOException {
        Files.createDirectories(tempDir.resolve("app"));
        Files.createDirectories(tempDir.resolve("sftp-partner-a"));
        Files.createDirectories(tempDir.resolve("sftp-partner-b"));
    }

    @Test
    void createsSpaceRoots() throws IOException {
        createBases();

        FileSpaces.initialize(TestConfigs.specConfig(tempDir));

        assertTrue(Files.isDirectory(tempDir.resolve("app/temp")));
        assertTrue(Files.isDirectory(tempDir.resolve("app/functions/FUNC_INGEST")));
        assertTrue(Files.isDirectory(tempDir.resolve("sftp-partner-b/outbox")));
    }

    @Test
    void reusesExistingRoots() throws IOException {
        createBases();
        FileSpaces.initialize(TestConfigs.specConfig(tempDir));
        Files.writeString(tempDir.resolve("app/functions/FUNC_INGEST/keep.txt"), "keep");

        assertDoesNotThrow(() -> FileSpaces.initialize(TestConfigs.specConfig(tempDir)));
        assertTrue(Files.exists(tempDir.resolve("app/functions/FUNC_INGEST/keep.txt")));
    }

    @Test
    void rejectsMissingBaseDirectory() throws IOException {
        Files.createDirectories(tempDir.resolve("app"));
        Files.createDirectories(tempDir.resolve("sftp-partner-a"));

        assertThrows(IllegalArgumentException.class, () -> FileSpaces.initialize(TestConfigs.specConfig(tempDir)));
    }

    @Test
    void rejectsBaseDirectoryThatIsAFile() throws IOException {
        createBases();
        Files.delete(tempDir.resolve("sftp-partner-b"));
        Files.writeString(tempDir.resolve("sftp-partner-b"), "file");

        assertThrows(IllegalArgumentException.class, () -> FileSpaces.initialize(TestConfigs.specConfig(tempDir)));
    }

    @Test
    void rejectsSubPathEscapingThroughSymlink() throws IOException {
        createBases();
        Path elsewhere = Files.createDirectories(tempDir.resolve("elsewhere"));
        Files.createSymbolicLink(tempDir.resolve("app/functions"), elsewhere);

        assertThrows(IllegalArgumentException.class, () -> FileSpaces.initialize(TestConfigs.specConfig(tempDir)));
    }

    @Test
    void rejectsOverlappingBaseDirectories() throws IOException {
        Files.createDirectories(tempDir.resolve("app"));
        FileSpacesConfig config = new FileSpacesConfig(
                List.of(new BaseDirectory("app", tempDir.resolve("app")),
                        new BaseDirectory("inner", tempDir.resolve("app"))),
                List.of(SpaceDefinition.temp("app", "temp"),
                        SpaceDefinition.function("F_INNER", "inner", "")),
                List.of());

        assertThrows(IllegalArgumentException.class, () -> FileSpaces.initialize(config));
    }
}
