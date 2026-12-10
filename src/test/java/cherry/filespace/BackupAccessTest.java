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
import static cherry.filespace.SharedSpaceTestConfigs.A;
import static cherry.filespace.SharedSpaceTestConfigs.B;
import static cherry.filespace.SharedSpaceTestConfigs.S2;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

/**
 * 退避（{@link FileSpaceManager#backup}）の権限の判定。
 *
 * <p>退避できるのは自領域だけで、許可ルールは見ない。自領域でない領域・設定にない領域・一時領域・閉じたインスタンスは
 * 拒否し、そのときは何も作らず何も移さない。拒否の文に実パスが出ないことも確かめる。
 *
 * <p>構成は、機能ID領域・一時領域は {@link TestConfigs}、共用領域は {@link SharedSpaceTestConfigs}、実行領域は
 * {@link RunSpaceTestConfigs} を、それぞれ一時ディレクトリの別の場所に作って使う。
 */
class BackupAccessTest {

    private static final LinkOption NOFOLLOW = LinkOption.NOFOLLOW_LINKS;

    @TempDir
    Path tempDir;

    // ---- 機能ID領域 ----

    /** 他の機能ID の機能ID領域は、許可ルール（FUNC_INGEST -> FUNC_SFTP_A_ROOT）があっても退避できない。 */
    @Test
    void otherFunctionSpaceIsDeniedEvenWithRule() throws IOException {
        FileSpaces spaces = initializeSpec();
        Path sftpA = specRoot().resolve("sftp-partner-a");
        writeRaw(sftpA.resolve("a.txt"), "a");

        try (FileSpaceManager manager = spaces.openManager()) {
            SpaceAccessDeniedException e = denied(TestConfigs.FUNC_INGEST,
                    () -> manager.backup(new FunctionSpace(TestConfigs.FUNC_SFTP_A_ROOT)));
            assertTrue(e.getMessage().contains("自領域ではないため退避できません"), e.getMessage());
            assertNoRealPath(e);
        }

        assertUntouched(sftpA, "a.txt");
    }

    /** 機能ID が束縛されていなければ、どの機能ID領域も退避できない。 */
    @Test
    void unboundFunctionIdIsDenied() throws IOException {
        FileSpaces spaces = initializeSpec();
        Path ingest = specRoot().resolve("app/functions/FUNC_INGEST");
        writeRaw(ingest.resolve("a.txt"), "a");

        try (FileSpaceManager manager = spaces.openManager()) {
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.backup(new FunctionSpace(TestConfigs.FUNC_INGEST)));
        }

        assertUntouched(ingest, "a.txt");
    }

    /** 設定にない機能ID の領域は拒否する。 */
    @Test
    void undefinedFunctionSpaceIsDenied() throws IOException {
        FileSpaces spaces = initializeSpec();
        try (FileSpaceManager manager = spaces.openManager()) {
            SpaceAccessDeniedException e = denied(TestConfigs.FUNC_INGEST,
                    () -> manager.backup(new FunctionSpace("FUNC_UNKNOWN")));
            assertNoRealPath(e);
        }
    }

    // ---- 一時領域・閉じたインスタンス・null ----

    /** 一時領域は、払い出したものでも、払い出していないものでも拒否する。払い出した一時領域の中身は変わらない。 */
    @Test
    void tempSpaceIsDeniedEvenIfIssued() throws IOException {
        FileSpaces spaces = initializeSpec();
        try (FileSpaceManager manager = spaces.openManager()) {
            ScopedValue.where(ExecutionContext.FUNCTION_ID, TestConfigs.FUNC_INGEST).run(() -> {
                TempSpace temp = manager.createTempSpace();
                manager.write(temp.path("t.txt"), new byte[] {1}, false);
                SpaceAccessDeniedException issued =
                        assertThrows(SpaceAccessDeniedException.class, () -> manager.backup(temp));
                assertTrue(issued.getMessage().contains("一時領域は退避できません"), issued.getMessage());
                assertNoRealPath(issued);
                assertThrows(SpaceAccessDeniedException.class, () -> manager.backup(new TempSpace("not-issued")));
                assertEquals(1, manager.readAllBytes(temp.path("t.txt")).length);
                assertEquals(List.of(new SpaceEntry(temp.path("t.txt"), SpaceEntry.EntryType.FILE, 1)),
                        manager.listFiles(temp.rootPath()));
            });
        }
    }

    /** 閉じたインスタンスでは、null の検査より先に拒否する。 */
    @Test
    void closedManagerIsDeniedBeforeNullCheck() throws IOException {
        FileSpaces spaces = initializeSpec();
        FileSpaceManager manager = spaces.openManager();
        manager.close();

        assertThrows(SpaceAccessDeniedException.class, () -> manager.backup(nullSpace()));
        assertThrows(SpaceAccessDeniedException.class,
                () -> manager.backup(new FunctionSpace(TestConfigs.FUNC_INGEST)));
    }

    /** null は {@link NullPointerException}。 */
    @Test
    void nullIsRejected() throws IOException {
        FileSpaces spaces = initializeSpec();
        try (FileSpaceManager manager = spaces.openManager()) {
            assertThrows(NullPointerException.class, () -> manager.backup(nullSpace()));
        }
    }

    // ---- 共用領域 ----

    /** 使ってよくない共用領域は、共用領域の拒否の文で拒否し、何も作らない。設定にない共用領域も拒否する。 */
    @Test
    void unpermittedOrUndefinedSharedSpaceIsDenied() throws IOException {
        Path root = tempDir.resolve("shared");
        FileSpaces spaces = SharedSpaceTestConfigs.initialize(root);
        Path s2Dir = SharedSpaceTestConfigs.sharedDir(root, S2);
        writeRaw(s2Dir.resolve("s.txt"), "s");

        try (FileSpaceManager manager = spaces.openManager()) {
            SpaceAccessDeniedException e = denied(B, () -> manager.backup(new SharedSpace(S2)));
            assertTrue(e.getMessage().contains("共用領域 s2 の使用は許可されていません"), e.getMessage());
            assertNoRealPath(e);
            assertNoRealPath(denied(A, () -> manager.backup(new SharedSpace("s-unknown"))));
        }

        assertUntouched(s2Dir, "s.txt");
    }

    // ---- 実行領域 ----

    /** 他の機能ID の実行領域は、許可ルール（f -> g）があっても退避できない。 */
    @Test
    void otherFunctionRunSpaceIsDeniedEvenWithRule() throws IOException {
        Path root = tempDir.resolve("run");
        FileSpaces spaces = RunSpaceTestConfigs.initialize(root);
        Path q1Dir = RunSpaceTestConfigs.runDir(root, G, Q1);
        writeRaw(q1Dir.resolve("q.txt"), "q");

        try (FileSpaceManager manager = spaces.openManager()) {
            SpaceAccessDeniedException e = denied(F, () -> manager.backup(new RunSpace(G, Q1)));
            assertTrue(e.getMessage().contains("自領域ではないため退避できません"), e.getMessage());
            assertNoRealPath(e);
        }

        assertUntouched(q1Dir, "q.txt");
    }

    /** 実行識別名を束縛した処理から、同じ機能ID の別の実行の実行領域は、実行領域の拒否の文で拒否する。設定にない組も拒否する。 */
    @Test
    void sameFunctionOtherRunOrUndefinedRunIsDenied() throws IOException {
        Path root = tempDir.resolve("run");
        FileSpaces spaces = RunSpaceTestConfigs.initialize(root);
        Path r2Dir = RunSpaceTestConfigs.runDir(root, F, R2);
        writeRaw(r2Dir.resolve("r.txt"), "r");

        try (FileSpaceManager manager = spaces.openManager()) {
            RunSpaceTestConfigs.runAs(F, R1, () -> {
                SpaceAccessDeniedException e =
                        assertThrows(SpaceAccessDeniedException.class, () -> manager.backup(new RunSpace(F, R2)));
                assertTrue(e.getMessage().contains("自分の実行の領域ではない"), e.getMessage());
                assertNoRealPath(e);
            });
            assertNoRealPath(denied(F, () -> manager.backup(new RunSpace(F, "r9"))));
        }

        assertUntouched(r2Dir, "r.txt");
    }

    /** 機能ID だけを束縛した処理は、その機能ID のすべての実行領域を退避できる。 */
    @Test
    void functionOnlyBindingCanBackUpAllRuns() throws IOException {
        Path root = tempDir.resolve("run");
        FileSpaces spaces = RunSpaceTestConfigs.initialize(root);
        writeRaw(RunSpaceTestConfigs.runDir(root, F, R1).resolve("a.txt"), "1");
        writeRaw(RunSpaceTestConfigs.runDir(root, F, R2).resolve("a.txt"), "2");

        try (FileSpaceManager manager = spaces.openManager()) {
            RunSpaceTestConfigs.runAs(F, () -> {
                SpacePath b1 = manager.backup(new RunSpace(F, R1));
                SpacePath b2 = manager.backup(new RunSpace(F, R2));
                assertEquals("1", RunSpaceTestConfigs.readText(manager, b1.resolve("a.txt")));
                assertEquals("2", RunSpaceTestConfigs.readText(manager, b2.resolve("a.txt")));
            });
        }

        assertFalse(Files.exists(RunSpaceTestConfigs.runDir(root, F, R1).resolve("a.txt"), NOFOLLOW));
        assertFalse(Files.exists(RunSpaceTestConfigs.runDir(root, F, R2).resolve("a.txt"), NOFOLLOW));
    }

    // ---- 補助 ----

    private Path specRoot() {
        return tempDir.resolve("spec");
    }

    /** {@link TestConfigs} の標準の構成で初期化する。 */
    private FileSpaces initializeSpec() throws IOException {
        Path root = specRoot();
        Files.createDirectories(root.resolve("app"));
        Files.createDirectories(root.resolve("sftp-partner-a"));
        Files.createDirectories(root.resolve("sftp-partner-b"));
        return FileSpaces.initialize(TestConfigs.specConfig(root));
    }

    /** 機能ID を束縛して action を呼び、{@link SpaceAccessDeniedException} で拒否されることを確かめる。 */
    private static SpaceAccessDeniedException denied(String functionId, Executable action) {
        return ScopedValue.where(ExecutionContext.FUNCTION_ID, functionId)
                .call(() -> assertThrows(SpaceAccessDeniedException.class, action));
    }

    /** 拒否の文に、一時ディレクトリ（基底ディレクトリを含む）の実パスが出ないこと。 */
    private void assertNoRealPath(Exception e) {
        String message = String.valueOf(e.getMessage());
        assertFalse(message.contains(tempDir.toString()), message);
        try {
            assertFalse(message.contains(tempDir.toRealPath().toString()), message);
        } catch (IOException ex) {
            throw new AssertionError(ex);
        }
    }

    /** 領域ルートが変わっていない（backup を作っておらず、file が残っている）こと。 */
    private static void assertUntouched(Path root, String file) throws IOException {
        assertFalse(Files.exists(root.resolve("backup"), NOFOLLOW), "backup を作らないこと");
        assertEquals(List.of(file), BackupStructureTest.names(root));
    }

    private static void writeRaw(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    /** null の {@link Space}（null の検査を確かめるため）。 */
    private static Space nullSpace() {
        return null;
    }
}
