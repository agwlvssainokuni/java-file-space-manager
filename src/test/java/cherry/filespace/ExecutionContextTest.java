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
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** FR2.1〜FR2.3, FR2.6：実行コンテキストと領域ハンドル。 */
class ExecutionContextTest extends SpaceTestSupport {

    @Test
    void currentSpaceUsesBoundFunctionId() {
        try (FileSpaceManager manager = spaces.openManager()) {
            assertEquals(new FunctionSpace(FUNC_INGEST), callAs(FUNC_INGEST, manager::currentSpace));
            // 機能ID は呼び出しのたびに ScopedValue から読む
            assertEquals(new FunctionSpace(FUNC_SFTP_A_ROOT), callAs(FUNC_SFTP_A_ROOT, manager::currentSpace));
        }
    }

    @Test
    void currentSpaceWithoutFunctionIdIsDenied() {
        try (FileSpaceManager manager = spaces.openManager()) {
            assertThrows(SpaceAccessDeniedException.class, manager::currentSpace);
        }
    }

    @Test
    void currentSpaceWithUndefinedFunctionIdIsDenied() {
        try (FileSpaceManager manager = spaces.openManager()) {
            runAs("FUNC_UNKNOWN", () -> assertThrows(SpaceAccessDeniedException.class, manager::currentSpace));
        }
    }

    @Test
    void ownFunctionSpaceIsNotOwnWithoutBinding() {
        try (FileSpaceManager manager = spaces.openManager()) {
            SpacePath file = new FunctionSpace(FUNC_INGEST).path("a.txt");
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newOutputStream(file, false));
        }
    }

    @Test
    void spaceReturnsHandleForDefinedId() {
        try (FileSpaceManager manager = spaces.openManager()) {
            assertEquals(new FunctionSpace(FUNC_SFTP_A_ROOT), manager.space(FUNC_SFTP_A_ROOT));
        }
    }

    @Test
    void spaceWithUndefinedIdIsDenied() {
        try (FileSpaceManager manager = spaces.openManager()) {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.space("FUNC_UNKNOWN"));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.space("@temp"));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.space(null));
        }
    }

    @Test
    void operationsAfterCloseAreDenied() {
        FileSpaceManager manager = spaces.openManager();
        TempSpace temp = manager.createTempSpace();
        manager.close();

        runAs(FUNC_INGEST, () -> {
            SpacePath own = new FunctionSpace(FUNC_INGEST).path("a.txt");
            assertThrows(SpaceAccessDeniedException.class, manager::createTempSpace);
            assertThrows(SpaceAccessDeniedException.class, manager::currentSpace);
            assertThrows(SpaceAccessDeniedException.class, () -> manager.space(FUNC_INGEST));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.listFiles(own.parent().orElseThrow()));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newOutputStream(own, false));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newInputStream(own));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.createDirectories(own));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.delete(own));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.copy(temp.path("x"), own));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.move(temp.path("x"), own));
        });
    }
}
