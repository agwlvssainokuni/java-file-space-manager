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
import static cherry.filespace.RunSpaceTestConfigs.H;
import static cherry.filespace.RunSpaceTestConfigs.Q1;
import static cherry.filespace.RunSpaceTestConfigs.R1;
import static cherry.filespace.RunSpaceTestConfigs.R2;
import static cherry.filespace.RunSpaceTestConfigs.readRaw;
import static cherry.filespace.RunSpaceTestConfigs.readText;
import static cherry.filespace.RunSpaceTestConfigs.runAs;
import static cherry.filespace.RunSpaceTestConfigs.runAsRunOnly;
import static cherry.filespace.RunSpaceTestConfigs.writeRaw;
import static cherry.filespace.RunSpaceTestConfigs.writeText;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

/**
 * 実行領域のハンドルの取得と、直接の操作・一覧の判定。
 *
 * <p>構成は {@link RunSpaceTestConfigs}（機能ID {@code f} の実行領域 {@code f/r1}・{@code f/r2}、機能ID {@code g} の
 * 実行領域 {@code g/q1}。許可ルールは {@code f -> g}・{@code g -> f}、{@code h} にはルールがない）。
 */
class RunSpaceAccessTest {

    @TempDir
    Path tempDir;

    private FileSpaces spaces;
    private FileSpaceManager manager;
    private final RunSpace r1 = new RunSpace(F, R1);
    private final RunSpace r2 = new RunSpace(F, R2);
    private final RunSpace q1 = new RunSpace(G, Q1);

    @BeforeEach
    void open() throws IOException {
        spaces = RunSpaceTestConfigs.initialize(tempDir);
        manager = spaces.openManager();
        writeRaw(runDir(F, R1).resolve("keep.txt"), "keep r1");
        writeRaw(runDir(F, R2).resolve("keep.txt"), "keep r2");
        writeRaw(runDir(G, Q1).resolve("keep.txt"), "keep q1");
    }

    @AfterEach
    void close() {
        manager.close();
    }

    private Path runDir(String functionId, String runName) {
        return RunSpaceTestConfigs.runDir(tempDir, functionId, runName);
    }

    /** 直接の操作のすべて（listFiles、newInputStream、readAllBytes、newOutputStream、write、createDirectories、delete）。 */
    private static List<Executable> allOperations(FileSpaceManager manager, RunSpace run) {
        return List.of(
                () -> manager.listFiles(run.rootPath()),
                () -> manager.newInputStream(run.path("keep.txt")).close(),
                () -> manager.readAllBytes(run.path("keep.txt")),
                () -> manager.newOutputStream(run.path("new.txt"), false).close(),
                () -> manager.write(run.path("keep.txt"), new byte[] {1}, true),
                () -> manager.createDirectories(run.path("newdir")),
                () -> manager.delete(run.path("keep.txt")));
    }

    /** すべての操作が拒否され、拒否の文に実パスが出ず、実行領域の中身が変わっていないことを確かめる。 */
    private void assertAllDenied(RunSpace run) {
        for (Executable operation : allOperations(manager, run)) {
            SpaceAccessDeniedException e = assertThrows(SpaceAccessDeniedException.class, operation);
            assertNoRealPath(e);
        }
        Path dir = runDir(run.functionId(), run.runName());
        assertEquals("keep " + run.runName(), readRaw(dir.resolve("keep.txt")));
        assertFalse(Files.exists(dir.resolve("new.txt")));
        assertFalse(Files.exists(dir.resolve("newdir")));
    }

    /** 拒否の文に、一時ディレクトリ（基底ディレクトリの親）の実パスが出ないこと。 */
    private void assertNoRealPath(Exception e) {
        assertFalse(e.getMessage().contains(tempDir.toString()), e.getMessage());
        try {
            assertFalse(e.getMessage().contains(tempDir.toRealPath().toString()), e.getMessage());
        } catch (IOException io) {
            throw new UncheckedIOException(io);
        }
    }

    // ---- ハンドルの取得 ----

    /** 機能ID と実行識別名がどちらも束縛され、組が設定にあれば、currentRunSpace はその実行領域を返す。 */
    @Test
    void currentRunSpaceReturnsBoundPair() {
        runAs(F, R1, () -> assertEquals(r1, manager.currentRunSpace()));
        runAs(F, R2, () -> assertEquals(r2, manager.currentRunSpace()));
        runAs(G, Q1, () -> assertEquals(q1, manager.currentRunSpace()));
    }

    /** 機能ID・実行識別名の束縛がない、機能ID が設定にない、組が設定にない場合は拒否する。 */
    @Test
    void currentRunSpaceRejectsMissingOrUndefinedBinding() {
        assertThrows(SpaceAccessDeniedException.class, manager::currentRunSpace);
        runAs(F, () -> assertThrows(SpaceAccessDeniedException.class, manager::currentRunSpace));
        runAsRunOnly(R1, () -> assertThrows(SpaceAccessDeniedException.class, manager::currentRunSpace));
        runAs("unknown", R1, () -> assertThrows(SpaceAccessDeniedException.class, manager::currentRunSpace));
        runAs(G, R1, () -> {
            SpaceAccessDeniedException e = assertThrows(SpaceAccessDeniedException.class, manager::currentRunSpace);
            assertEquals("設定にない実行領域です: g/r1", e.getMessage());
        });
        runAs(F, "", () -> assertThrows(SpaceAccessDeniedException.class, manager::currentRunSpace));
        runAs(F, "r1/x", () -> assertThrows(SpaceAccessDeniedException.class, manager::currentRunSpace));
    }

    /** 設定にある組なら、束縛によらずハンドルを返す。 */
    @Test
    void runSpaceReturnsHandleRegardlessOfBinding() {
        assertEquals(r1, manager.runSpace(F, R1));
        runAs(H, () -> assertEquals(q1, manager.runSpace(G, Q1)));
        runAs(F, R1, () -> assertEquals(r2, manager.runSpace(F, R2)));
    }

    /** 設定にない組・null・形の不正な値は拒否する。文は「設定にない実行領域です: 機能ID/実行識別名」。 */
    @Test
    void runSpaceRejectsUndefinedPairs() {
        runAs(F, () -> {
            for (String[] pair : new String[][] {{F, "zz"}, {G, R1}, {"unknown", R1}, {F, ""}, {F, "r1/x"},
                    {"s1", R1}}) {
                SpaceAccessDeniedException e =
                        assertThrows(SpaceAccessDeniedException.class, () -> manager.runSpace(pair[0], pair[1]));
                assertEquals("設定にない実行領域です: " + pair[0] + "/" + pair[1], e.getMessage());
            }
            assertThrows(SpaceAccessDeniedException.class, () -> manager.runSpace(null, R1));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.runSpace(F, null));
        });
    }

    // ---- 自領域の実行領域 ----

    /** 機能ID と実行識別名を束縛した処理は、自分の実行領域ですべての直接操作と一覧ができる。 */
    @Test
    void boundRunCanUseAllOperationsOnOwnRunSpace() {
        runAs(F, R1, () -> {
            RunSpace own = manager.currentRunSpace();
            assertEquals("keep r1", readText(manager, own.path("keep.txt")));
            writeText(manager, own.path("out/result.txt"), "result");
            manager.write(own.path("keep.txt"), "rewritten".getBytes(StandardCharsets.UTF_8), true);
            manager.createDirectories(own.path("made/deep"));
            try (OutputStream out = manager.newOutputStream(own.path("made/deep/s.txt"), false)) {
                out.write("stream".getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            try (InputStream in = manager.newInputStream(own.path("made/deep/s.txt"))) {
                assertEquals("stream", new String(in.readAllBytes(), StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            List<String> names = manager.listFiles(own.rootPath()).stream().map(e -> e.path().fileName()).toList();
            assertEquals(List.of("keep.txt", "made", "out"), names);
            manager.delete(own.path("made"));
        });
        assertEquals("result", readRaw(runDir(F, R1).resolve("out/result.txt")));
        assertEquals("rewritten", readRaw(runDir(F, R1).resolve("keep.txt")));
        assertFalse(Files.exists(runDir(F, R1).resolve("made")));
        assertEquals("keep r2", readRaw(runDir(F, R2).resolve("keep.txt")));
    }

    /** 機能ID だけを束縛した処理（振り分け・準備）は、その機能ID のすべての実行領域を使える。 */
    @Test
    void functionOnlyBindingCanUseAllRunSpacesOfFunction() {
        runAs(F, () -> {
            writeText(manager, manager.runSpace(F, R1).path("input.csv"), "for r1");
            writeText(manager, manager.runSpace(F, R2).path("input.csv"), "for r2");
            assertEquals("keep r1", readText(manager, r1.path("keep.txt")));
            assertEquals(2, manager.listFiles(r2.rootPath()).size());
        });
        assertEquals("for r1", readRaw(runDir(F, R1).resolve("input.csv")));
        assertEquals("for r2", readRaw(runDir(F, R2).resolve("input.csv")));
    }

    // ---- 自領域でない実行領域 ----

    /** 実行識別名を束縛した処理は、同じ機能ID の別の実行の実行領域を、一覧を含めて一切使えない。 */
    @Test
    void boundRunCannotUseOtherRunOfSameFunction() {
        runAs(F, R1, () -> assertAllDenied(r2));
        runAs(F, R2, () -> assertAllDenied(r1));
    }

    /** 拒否の文は実行領域の ID と対象のパスだけを書く。 */
    @Test
    void otherRunDenialNamesOnlyIds() {
        runAs(F, R1, () -> {
            SpaceAccessDeniedException e =
                    assertThrows(SpaceAccessDeniedException.class, () -> manager.readAllBytes(r2.path("keep.txt")));
            assertEquals("実行領域 f/r2 は自分の実行の領域ではないため使えません: f/r2:/keep.txt", e.getMessage());
        });
    }

    /** 設定にない実行識別名を束縛すると、どの実行領域も自領域にならない。機能ID領域は今までどおり使える。 */
    @Test
    void undeclaredRunNameMakesNoRunSpaceOwn() {
        runAs(F, "undeclared", () -> {
            assertAllDenied(r1);
            assertAllDenied(r2);
            writeText(manager, new FunctionSpace(F).path("still-own.txt"), "ok");
        });
        assertEquals("ok", readRaw(RunSpaceTestConfigs.functionDir(tempDir, F).resolve("still-own.txt")));
    }

    /** 機能ID の束縛がない、または設定にない機能ID なら、実行識別名を束縛していても、どの実行領域も使えない。 */
    @Test
    void invalidFunctionIdMakesNoRunSpaceOwn() {
        runAsRunOnly(R1, () -> assertAllDenied(r1));
        runAs("unknown", R1, () -> assertAllDenied(r1));
        assertAllDenied(r1);
    }

    /** 設定にない組の手作りのハンドルは、機能ID が持ち主でも使えない。文には組の ID だけを書く。 */
    @Test
    void handmadeUndeclaredHandleIsDenied() {
        RunSpace undeclared = new RunSpace(F, "zz");
        runAs(F, () -> {
            SpaceAccessDeniedException e = assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.write(undeclared.path("x.txt"), new byte[] {1}, false));
            assertTrue(e.getMessage().contains("f/zz"), e.getMessage());
            assertNoRealPath(e);
            assertThrows(SpaceAccessDeniedException.class, () -> manager.listFiles(undeclared.rootPath()));
        });
        runAs(G, () -> assertThrows(SpaceAccessDeniedException.class,
                () -> manager.listFiles(new RunSpace(F, "zz").rootPath())));
        assertFalse(Files.exists(tempDir.resolve("app/runs/f/zz")));
    }

    /** ほかの機能ID の実行領域へは、許可ルールがあっても直接の読み書きはできない。 */
    @Test
    void otherFunctionRunSpaceIsNotDirectlyAccessible() {
        runAs(F, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.readAllBytes(q1.path("keep.txt")));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.write(q1.path("new.txt"), new byte[] {1}, false));
        });
        assertFalse(Files.exists(runDir(G, Q1).resolve("new.txt")));
    }

    /** ほかの機能ID の実行領域は、その機能ID との間に許可ルールがあれば一覧でき、なければ一覧できない。 */
    @Test
    void otherFunctionRunSpaceListableOnlyWithRule() {
        runAs(F, R1, () -> assertEquals(1, manager.listFiles(q1.rootPath()).size()));
        runAs(G, () -> assertEquals(1, manager.listFiles(r1.rootPath()).size()));
        runAs(H, () -> {
            SpaceAccessDeniedException e =
                    assertThrows(SpaceAccessDeniedException.class, () -> manager.listFiles(q1.rootPath()));
            assertNoRealPath(e);
        });
        assertThrows(SpaceAccessDeniedException.class, () -> manager.listFiles(q1.rootPath()));
    }

    // ---- 閉じたインスタンス・寿命・ルートの保護 ----

    /** 閉じたインスタンスでは、ハンドルの取得と、実行領域へのすべての操作を拒否する。 */
    @Test
    void closedManagerRejectsEverything() {
        manager.close();
        runAs(F, R1, () -> {
            assertEquals("閉じた FileSpaceManager は使えません",
                    assertThrows(SpaceAccessDeniedException.class, manager::currentRunSpace).getMessage());
            assertEquals("閉じた FileSpaceManager は使えません",
                    assertThrows(SpaceAccessDeniedException.class, () -> manager.runSpace(F, R1)).getMessage());
            for (Executable operation : allOperations(manager, r1)) {
                assertEquals("閉じた FileSpaceManager は使えません",
                        assertThrows(SpaceAccessDeniedException.class, operation).getMessage());
            }
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.copy(r1.path("keep.txt"), new FunctionSpace(F).path("x.txt")));
        });
    }

    /** close() は実行領域の中身を消さない。 */
    @Test
    void closeKeepsRunSpaceContents() {
        runAs(F, R1, () -> writeText(manager, r1.path("result.txt"), "kept"));
        manager.close();

        assertEquals("kept", readRaw(runDir(F, R1).resolve("result.txt")));
        assertTrue(Files.isDirectory(runDir(F, R1)));
    }

    /** 実行領域のルートは、削除・送信元にした移動・書き込みを拒否し、送信先にした copy は既に存在するため失敗する。 */
    @Test
    void runSpaceRootIsProtected() {
        runAs(F, R1, () -> {
            writeText(manager, new FunctionSpace(F).path("a.txt"), "a");
            assertThrows(SpaceAccessDeniedException.class, () -> manager.delete(r1.rootPath()));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.write(r1.rootPath(), new byte[] {1}, true));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.move(r1.rootPath(), new FunctionSpace(F).path("moved")));
            SpaceIoException e = assertThrows(SpaceIoException.class,
                    () -> manager.copy(new FunctionSpace(F).path("a.txt"), r1.rootPath()));
            assertInstanceOf(FileAlreadyExistsException.class, e.getCause());
        });
        assertTrue(Files.isDirectory(runDir(F, R1)));
        assertEquals("keep r1", readRaw(runDir(F, R1).resolve("keep.txt")));
    }
}
