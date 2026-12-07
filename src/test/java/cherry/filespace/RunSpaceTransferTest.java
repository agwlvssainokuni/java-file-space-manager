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
import static cherry.filespace.RunSpaceTestConfigs.S1;
import static cherry.filespace.RunSpaceTestConfigs.readRaw;
import static cherry.filespace.RunSpaceTestConfigs.runAs;
import static cherry.filespace.RunSpaceTestConfigs.writeRaw;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cherry.filespace.config.TransferRule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * 実行領域が絡む copy / move の判定（機能設計 WF6 の結果表の全行）。
 *
 * <p>構成は {@link RunSpaceTestConfigs}（許可ルールは {@code f -> g : copy, move}、{@code g -> f : copy}。
 * {@code h} にはルールがない）。
 */
class RunSpaceTransferTest {

    @TempDir
    Path tempDir;

    private FileSpaceManager manager;
    private final FunctionSpace f = new FunctionSpace(F);
    private final FunctionSpace h = new FunctionSpace(H);
    private final SharedSpace s1 = new SharedSpace(S1);
    private final RunSpace r1 = new RunSpace(F, R1);
    private final RunSpace r2 = new RunSpace(F, R2);
    private final RunSpace q1 = new RunSpace(G, Q1);

    /** 同じ機能ID の別の実行の実行領域を、手順 ①'' で拒否したときの文。 */
    private static String otherRunDenied(RunSpace run, SpacePath source, SpacePath target) {
        return "実行領域 " + run.id() + " は自分の実行の領域ではないため使えません: " + source + " -> " + target;
    }

    @BeforeEach
    void open() throws IOException {
        manager = RunSpaceTestConfigs.initialize(tempDir).openManager();
        seed();
    }

    @AfterEach
    void close() {
        manager.close();
    }

    /** 各領域に src.txt を置く。 */
    private void seed() {
        writeRaw(RunSpaceTestConfigs.functionDir(tempDir, F).resolve("src.txt"), "f");
        writeRaw(RunSpaceTestConfigs.functionDir(tempDir, G).resolve("src.txt"), "g");
        writeRaw(RunSpaceTestConfigs.functionDir(tempDir, H).resolve("src.txt"), "h");
        writeRaw(RunSpaceTestConfigs.sharedDir(tempDir).resolve("src.txt"), "s1");
        writeRaw(runDir(F, R1).resolve("src.txt"), "r1");
        writeRaw(runDir(F, R2).resolve("src.txt"), "r2");
        writeRaw(runDir(G, Q1).resolve("src.txt"), "q1");
    }

    private Path runDir(String functionId, String runName) {
        return RunSpaceTestConfigs.runDir(tempDir, functionId, runName);
    }

    private void reopen(List<TransferRule> rules) throws IOException {
        manager.close();
        manager = RunSpaceTestConfigs.initialize(tempDir, rules).openManager();
    }

    // ---- F と R を束縛 ----

    /** 自分の実行領域から、自機能ID領域・自分の一時領域・使ってよい共用領域へは、ルールなしで送れる。 */
    @Test
    void boundRunToOwnFunctionTempAndSharedAllowed() {
        runAs(F, R1, () -> {
            TempSpace temp = manager.createTempSpace();
            manager.copy(r1.path("src.txt"), f.path("from-r1.txt"));
            manager.copy(r1.path("src.txt"), temp.path("from-r1.txt"));
            manager.copy(r1.path("src.txt"), s1.path("from-r1.txt"));
            assertTrue(manager.readAllBytes(temp.path("from-r1.txt")).length > 0);
        });
        assertEquals("r1", readRaw(RunSpaceTestConfigs.functionDir(tempDir, F).resolve("from-r1.txt")));
        assertEquals("r1", readRaw(RunSpaceTestConfigs.sharedDir(tempDir).resolve("from-r1.txt")));
    }

    /** 自機能ID領域・自分の一時領域から、自分の実行領域へは、ルールなしで送れる。 */
    @Test
    void ownFunctionAndTempToBoundRunAllowed() {
        runAs(F, R1, () -> {
            TempSpace temp = manager.createTempSpace();
            RunSpaceTestConfigs.writeText(manager, temp.path("t.txt"), "temp");
            manager.copy(f.path("src.txt"), r1.path("from-f.txt"));
            manager.move(temp.path("t.txt"), r1.path("from-temp.txt"));
        });
        assertEquals("f", readRaw(runDir(F, R1).resolve("from-f.txt")));
        assertEquals("temp", readRaw(runDir(F, R1).resolve("from-temp.txt")));
    }

    /**
     * 判定用の ID は持ち主の機能ID（{@code RunSpace.functionId()}）で、領域ID（{@code f/r1}）ではない。許可ルールが
     * 1 つもなくても、自分の実行領域と自機能ID領域の間は、copy も move も両方向で許可する。
     */
    @Test
    void boundRunAndOwnFunctionAllowedWithoutAnyRule() throws IOException {
        reopen(List.of());
        runAs(F, R1, () -> {
            manager.copy(r1.path("src.txt"), f.path("copied-from-r1.txt"));
            manager.move(f.path("copied-from-r1.txt"), r1.path("moved-back.txt"));
            manager.copy(f.path("src.txt"), r1.path("copied-from-f.txt"));
            manager.move(r1.path("copied-from-f.txt"), f.path("moved-from-r1.txt"));
        });
        assertEquals("r1", readRaw(runDir(F, R1).resolve("moved-back.txt")));
        assertEquals("f", readRaw(RunSpaceTestConfigs.functionDir(tempDir, F).resolve("moved-from-r1.txt")));
    }

    /** 自分の実行領域から、同じ機能ID の別の実行の実行領域へは送れない（手順 ①''）。逆向きも同じ。 */
    @Test
    void boundRunToOtherRunOfSameFunctionDenied() {
        runAs(F, R1, () -> {
            SpaceAccessDeniedException toOther = assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.copy(r1.path("src.txt"), r2.path("x.txt")));
            assertEquals(otherRunDenied(r2, r1.path("src.txt"), r2.path("x.txt")), toOther.getMessage());
            SpaceAccessDeniedException fromOther = assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.move(r2.path("src.txt"), r1.path("x.txt")));
            assertEquals(otherRunDenied(r2, r2.path("src.txt"), r1.path("x.txt")), fromOther.getMessage());
        });
        assertFalse(Files.exists(runDir(F, R2).resolve("x.txt")));
        assertFalse(Files.exists(runDir(F, R1).resolve("x.txt")));
        assertEquals("r2", readRaw(runDir(F, R2).resolve("src.txt")));
    }

    /**
     * 自機能ID領域と、同じ機能ID の別の実行の実行領域の間も、許可テーブルより先に手順 ①'' で拒否する。
     * 判定用の ID はどちらも {@code f} なので、①'' がなければ手順 ⑤ で許可されてしまう。
     */
    @Test
    void ownFunctionAndOtherRunOfSameFunctionDeniedBeforePolicy() {
        runAs(F, R1, () -> {
            SpaceAccessDeniedException toOther = assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.copy(f.path("src.txt"), r2.path("x.txt")));
            assertEquals(otherRunDenied(r2, f.path("src.txt"), r2.path("x.txt")), toOther.getMessage());
            SpaceAccessDeniedException fromOther = assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.copy(r2.path("src.txt"), f.path("x.txt")));
            assertEquals(otherRunDenied(r2, r2.path("src.txt"), f.path("x.txt")), fromOther.getMessage());
            // 一時領域・共用領域との間も同じ
            TempSpace temp = manager.createTempSpace();
            assertThrows(SpaceAccessDeniedException.class, () -> manager.copy(r2.path("src.txt"), temp.path("x.txt")));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.copy(s1.path("src.txt"), r2.path("x.txt")));
            // ほかの機能ID とのルールがあっても、別の実行の実行領域は送信元にできない
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.copy(r2.path("src.txt"), q1.path("x.txt")));
        });
        assertFalse(Files.exists(runDir(F, R2).resolve("x.txt")));
        assertFalse(Files.exists(RunSpaceTestConfigs.functionDir(tempDir, F).resolve("x.txt")));
        assertFalse(Files.exists(runDir(G, Q1).resolve("x.txt")));
    }

    /** 自分の実行領域と、ほかの機能ID の実行領域の間は、持ち主の機能ID どうしのルールで判定する。 */
    @Test
    void boundRunAndOtherFunctionRunJudgedByOwners() {
        runAs(F, R1, () -> {
            manager.copy(r1.path("src.txt"), q1.path("from-r1.txt")); // f -> g : copy
            manager.copy(q1.path("src.txt"), r1.path("from-q1.txt")); // g -> f : copy
            SpaceAccessDeniedException e = assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.move(q1.path("src.txt"), r1.path("moved.txt"))); // g -> f に move はない
            assertEquals("MOVE の許可ルールがありません: g -> f（" + q1.path("src.txt") + " -> " + r1.path("moved.txt")
                    + "）", e.getMessage());
            assertThrows(SpaceAccessDeniedException.class, () -> manager.copy(r1.path("src.txt"), h.path("x.txt")));
        });
        assertEquals("r1", readRaw(runDir(G, Q1).resolve("from-r1.txt")));
        assertEquals("q1", readRaw(runDir(F, R1).resolve("from-q1.txt")));
        assertEquals("q1", readRaw(runDir(G, Q1).resolve("src.txt")));
    }

    // ---- F だけを束縛 ----

    /** 機能ID だけを束縛した処理は、同じ機能ID の実行領域どうし、自機能ID領域との間で、ルールなしで送れる。 */
    @Test
    void functionOnlyBindingMovesAcrossOwnRuns() {
        runAs(F, () -> {
            manager.copy(r1.path("src.txt"), r2.path("from-r1.txt"));
            manager.move(f.path("src.txt"), r1.path("from-f.txt"));
        });
        assertEquals("r1", readRaw(runDir(F, R2).resolve("from-r1.txt")));
        assertEquals("f", readRaw(runDir(F, R1).resolve("from-f.txt")));
    }

    // ---- ほかの機能ID の実行領域 ----

    /** 自機能ID領域からほかの機能ID の実行領域へは、F -> G のルールで判定する（実行識別名の束縛によらない）。 */
    @Test
    void ownFunctionToOtherFunctionRunUsesRule() {
        runAs(F, () -> manager.copy(f.path("src.txt"), q1.path("a.txt")));
        runAs(F, R1, () -> manager.move(f.path("src.txt"), q1.path("b.txt")));
        runAs(H, () -> {
            SpaceAccessDeniedException e = assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.copy(h.path("src.txt"), q1.path("c.txt")));
            // 判定用の ID は持ち主の機能ID g で、領域ID g/q1 ではない
            assertTrue(e.getMessage().startsWith("COPY の許可ルールがありません: h -> g（"), e.getMessage());
        });
        assertEquals("f", readRaw(runDir(G, Q1).resolve("a.txt")));
        assertEquals("f", readRaw(runDir(G, Q1).resolve("b.txt")));
        assertFalse(Files.exists(runDir(G, Q1).resolve("c.txt")));
    }

    /** ほかの機能ID の実行領域から自機能ID領域へは、G -> F のルールで判定する。 */
    @Test
    void otherFunctionRunToOwnFunctionUsesRule() {
        runAs(F, () -> {
            manager.copy(q1.path("src.txt"), f.path("from-q1.txt"));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.move(q1.path("src.txt"), f.path("moved.txt")));
        });
        runAs(H, () -> assertThrows(SpaceAccessDeniedException.class,
                () -> manager.copy(q1.path("src.txt"), h.path("x.txt"))));
        assertEquals("q1", readRaw(RunSpaceTestConfigs.functionDir(tempDir, F).resolve("from-q1.txt")));
        assertFalse(Files.exists(RunSpaceTestConfigs.functionDir(tempDir, H).resolve("x.txt")));
    }

    /** どちらも自領域でなければ拒否する（ほかの機能ID の実行領域とその機能ID領域の間など）。 */
    @Test
    void neitherOwnDenied() {
        runAs(F, R1, () -> assertThrows(SpaceAccessDeniedException.class,
                () -> manager.copy(q1.path("src.txt"), new FunctionSpace(G).path("x.txt"))));
        assertFalse(Files.exists(RunSpaceTestConfigs.functionDir(tempDir, G).resolve("x.txt")));
    }

    // ---- 無効な束縛・設定にない組 ----

    /** 設定にない実行識別名を束縛すると、自機能ID領域と自分の機能ID の実行領域の間も ①'' で拒否する。 */
    @Test
    void undeclaredRunNameDeniedAgainstOwnFunction() {
        runAs(F, "undeclared", () -> {
            SpaceAccessDeniedException e = assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.copy(f.path("src.txt"), r1.path("x.txt")));
            assertEquals(otherRunDenied(r1, f.path("src.txt"), r1.path("x.txt")), e.getMessage());
        });
        assertFalse(Files.exists(runDir(F, R1).resolve("x.txt")));
    }

    /** 機能ID の束縛がなければ、自分の一時領域と実行領域の間は手順 ④ で拒否する。 */
    @Test
    void noFunctionIdDeniesTempToRun() {
        TempSpace temp = manager.createTempSpace();
        RunSpaceTestConfigs.writeText(manager, temp.path("t.txt"), "temp");
        SpaceAccessDeniedException e = assertThrows(SpaceAccessDeniedException.class,
                () -> manager.copy(temp.path("t.txt"), q1.path("x.txt")));
        assertTrue(e.getMessage().startsWith("機能ID が束縛されていないため"), e.getMessage());
        assertThrows(SpaceAccessDeniedException.class, () -> manager.copy(temp.path("t.txt"), r1.path("x.txt")));
        assertFalse(Files.exists(runDir(G, Q1).resolve("x.txt")));
        assertFalse(Files.exists(runDir(F, R1).resolve("x.txt")));
    }

    /** 設定にない組の実行領域は、送信元にも送信先にもできない。文には組の ID だけを書く。 */
    @Test
    void undeclaredPairDeniedAsSourceOrTarget() {
        RunSpace undeclaredOther = new RunSpace(G, "zz");
        RunSpace undeclaredOwn = new RunSpace(F, "zz");
        runAs(F, () -> {
            SpaceAccessDeniedException asTarget = assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.copy(f.path("src.txt"), undeclaredOther.path("x.txt")));
            assertEquals("設定にない実行領域です: g/zz", asTarget.getMessage());
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.copy(undeclaredOther.path("src.txt"), f.path("x.txt")));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.copy(f.path("src.txt"), undeclaredOwn.path("x.txt")));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.move(undeclaredOwn.path("src.txt"), f.path("x.txt")));
        });
        assertFalse(Files.exists(tempDir.resolve("partner/runs/g/zz")));
        assertFalse(Files.exists(tempDir.resolve("app/runs/f/zz")));
        assertFalse(Files.exists(RunSpaceTestConfigs.functionDir(tempDir, F).resolve("x.txt")));
    }
}
