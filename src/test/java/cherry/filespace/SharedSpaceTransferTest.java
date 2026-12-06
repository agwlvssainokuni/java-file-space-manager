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
import static cherry.filespace.SharedSpaceTestConfigs.callAs;
import static cherry.filespace.SharedSpaceTestConfigs.readRaw;
import static cherry.filespace.SharedSpaceTestConfigs.readText;
import static cherry.filespace.SharedSpaceTestConfigs.runAs;
import static cherry.filespace.SharedSpaceTestConfigs.writeRaw;
import static cherry.filespace.SharedSpaceTestConfigs.writeText;
import static cherry.filespace.config.TransferAction.COPY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cherry.filespace.config.TransferRule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * 共用領域が絡む copy / move の判定。
 *
 * <p>構成は {@link SharedSpaceTestConfigs}。許可された共用領域は、現在の機能ID の領域として判定する。
 */
class SharedSpaceTransferTest {

    @TempDir
    Path tempDir;

    private final SharedSpace s1 = new SharedSpace(S1);
    private final SharedSpace s2 = new SharedSpace(S2);
    private final FunctionSpace a = new FunctionSpace(A);
    private final FunctionSpace b = new FunctionSpace(B);
    private final FunctionSpace c = new FunctionSpace(C);

    private FileSpaces spacesWith(List<TransferRule> rules) throws IOException {
        return SharedSpaceTestConfigs.initialize(tempDir, rules);
    }

    private Path dir(SharedSpace shared) {
        return SharedSpaceTestConfigs.sharedDir(tempDir, shared.id());
    }

    private Path dir(FunctionSpace function) {
        return SharedSpaceTestConfigs.functionDir(tempDir, function.id());
    }

    // ---- 許可（⑤：置き換えた ID が同じ） ----

    /** S ⇔ 自分の機能ID領域：ルールなしで許可（copy と move）。 */
    @Test
    void sharedAndOwnFunctionNeedNoRule() throws IOException {
        try (FileSpaceManager manager = spacesWith(List.of()).openManager()) {
            runAs(A, () -> {
                writeText(manager, s1.path("x.txt"), "x", false);
                manager.copy(s1.path("x.txt"), a.path("copied.txt"));
                manager.move(a.path("copied.txt"), s1.path("back.txt"));
                manager.move(s1.path("x.txt"), a.path("moved.txt"));
                manager.copy(a.path("moved.txt"), s1.path("again.txt"));
            });
        }
        assertEquals("x", readRaw(dir(s1).resolve("back.txt")));
        assertEquals("x", readRaw(dir(s1).resolve("again.txt")));
        assertEquals("x", readRaw(dir(a).resolve("moved.txt")));
        assertFalse(Files.exists(dir(s1).resolve("x.txt")));
    }

    /** S ⇔ 自分の一時領域：ルールなしで許可。 */
    @Test
    void sharedAndOwnTempNeedNoRule() throws IOException {
        try (FileSpaceManager manager = spacesWith(List.of()).openManager()) {
            runAs(B, () -> {
                TempSpace temp = manager.createTempSpace();
                writeText(manager, temp.path("t.txt"), "t", false);
                manager.copy(temp.path("t.txt"), s1.path("t.txt"));
                manager.move(s1.path("t.txt"), temp.path("t2.txt"));
                manager.move(temp.path("t2.txt"), s1.path("t3.txt"));
                manager.copy(s1.path("t3.txt"), temp.path("t4.txt"));
                assertEquals("t", readText(manager, temp.path("t4.txt")));
            });
        }
        assertEquals("t", readRaw(dir(s1).resolve("t3.txt")));
    }

    /** S ⇔ S2（別の基底ディレクトリにある、許可された別の共用領域）：ルールなしで許可。 */
    @Test
    void betweenPermittedSharedSpacesNeedsNoRule() throws IOException {
        try (FileSpaceManager manager = spacesWith(List.of()).openManager()) {
            runAs(A, () -> {
                writeText(manager, s1.path("d/x.txt"), "x", false);
                manager.copy(s1.path("d"), s2.path("d"));
                manager.move(s2.path("d/x.txt"), s1.path("from-s2.txt"));
            });
        }
        assertEquals("x", readRaw(dir(s1).resolve("from-s2.txt")));
        assertTrue(Files.isDirectory(dir(s2).resolve("d")));
        assertFalse(Files.exists(dir(s2).resolve("d/x.txt")));
    }

    /** 同じ共用領域の中：ルールなしで許可。 */
    @Test
    void withinSameSharedSpaceNeedsNoRule() throws IOException {
        try (FileSpaceManager manager = spacesWith(List.of()).openManager()) {
            runAs(B, () -> {
                writeText(manager, s1.path("x.txt"), "x", false);
                manager.copy(s1.path("x.txt"), s1.path("sub/copy.txt"));
                manager.move(s1.path("x.txt"), s1.path("sub/moved.txt"));
            });
        }
        assertEquals("x", readRaw(dir(s1).resolve("sub/copy.txt")));
        assertEquals("x", readRaw(dir(s1).resolve("sub/moved.txt")));
    }

    // ---- 許可ルールでの判定（⑥） ----

    /** S → Y：現在の機能ID X の X → Y のルールで判定する。b（ルールなし）は同じ共用領域から送れない。 */
    @Test
    void sharedToOtherFunctionUsesCurrentFunctionRule() throws IOException {
        try (FileSpaceManager manager = spacesWith(List.of(TransferRule.of(A, C, COPY))).openManager()) {
            runAs(A, () -> {
                writeText(manager, s1.path("x.txt"), "x", false);
                manager.copy(s1.path("x.txt"), c.path("by-a.txt"));
                // move のルールはない
                assertThrows(SpaceAccessDeniedException.class, () -> manager.move(s1.path("x.txt"), c.path("moved.txt")));
                // a -> b のルールはない
                assertThrows(SpaceAccessDeniedException.class, () -> manager.copy(s1.path("x.txt"), b.path("x.txt")));
            });
            runAs(B, () -> assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.copy(s1.path("x.txt"), c.path("by-b.txt"))));
        }
        assertEquals("x", readRaw(dir(c).resolve("by-a.txt")));
        assertFalse(Files.exists(dir(c).resolve("moved.txt")));
        assertFalse(Files.exists(dir(c).resolve("by-b.txt")));
        assertTrue(Files.exists(dir(s1).resolve("x.txt")));
    }

    /** Y → S：Y → X のルールが要る。向きが逆の X → Y だけでは拒否する。 */
    @Test
    void otherFunctionToSharedNeedsReverseRule() throws IOException {
        writeRaw(dir(c).resolve("in.txt"), "in");
        try (FileSpaceManager manager = spacesWith(List.of(TransferRule.of(A, C, COPY))).openManager()) {
            runAs(A, () -> assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.copy(c.path("in.txt"), s1.path("in.txt"))));
        }
        assertFalse(Files.exists(dir(s1).resolve("in.txt")));

        try (FileSpaceManager manager = spacesWith(List.of(TransferRule.of(C, A, COPY))).openManager()) {
            runAs(A, () -> manager.copy(c.path("in.txt"), s1.path("in.txt")));
        }
        assertEquals("in", readRaw(dir(s1).resolve("in.txt")));
    }

    // ---- 拒否（①'：許可されていない共用領域） ----

    /** N が送信元・送信先：ルールの有無によらず、許可テーブルを見る前に拒否する。 */
    @Test
    void nonPermittedSharedSpaceIsDeniedAsSourceOrTarget() throws IOException {
        writeRaw(dir(s2).resolve("s2.txt"), "s2");
        writeRaw(dir(b).resolve("b.txt"), "b");
        try (FileSpaceManager manager = spacesWith(List.of(TransferRule.of(A, B, COPY))).openManager()) {
            // b は s2 を許可されていない。自分の機能ID領域との間でも拒否する
            runAs(B, () -> {
                SpaceAccessDeniedException e = assertThrows(SpaceAccessDeniedException.class,
                        () -> manager.copy(s2.path("s2.txt"), b.path("s2.txt")));
                assertTrue(e.getMessage().startsWith("共用領域 s2 の使用は許可されていません（機能ID: b）"));
                assertNoMembersOrRealPath(e);
                SpaceAccessDeniedException reverse = assertThrows(SpaceAccessDeniedException.class,
                        () -> manager.move(b.path("b.txt"), s2.path("b.txt")));
                assertTrue(reverse.getMessage().startsWith("共用領域 s2 の使用は許可されていません（機能ID: b）"));
                assertNoMembersOrRealPath(reverse);
            });
            // c は s1 を許可されていない。自分の機能ID領域との間でも拒否する
            runAs(C, () -> {
                assertThrows(SpaceAccessDeniedException.class, () -> manager.copy(s1.path("x"), c.path("x")));
                assertThrows(SpaceAccessDeniedException.class, () -> manager.copy(c.path("x"), s1.path("x")));
            });
        }
        assertFalse(Files.exists(dir(b).resolve("s2.txt")));
        assertFalse(Files.exists(dir(s2).resolve("b.txt")));
        assertTrue(Files.exists(dir(b).resolve("b.txt")));
    }

    /** 束縛なし：S が絡む転送はすべて拒否する（自分の一時領域との間も）。 */
    @Test
    void unboundIsDenied() throws IOException {
        writeRaw(dir(s1).resolve("x.txt"), "x");
        try (FileSpaceManager manager = spacesWith(SharedSpaceTestConfigs.defaultRules()).openManager()) {
            TempSpace temp = manager.createTempSpace();
            writeText(manager, temp.path("t.txt"), "t", false);
            assertThrows(SpaceAccessDeniedException.class, () -> manager.copy(s1.path("x.txt"), temp.path("x.txt")));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.move(temp.path("t.txt"), s1.path("t.txt")));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.copy(s1.path("x.txt"), a.path("x.txt")));
        }
        assertFalse(Files.exists(dir(s1).resolve("t.txt")));
        assertFalse(Files.exists(dir(a).resolve("x.txt")));
    }

    /** 束縛されているが設定にない機能ID：S は自領域にならず拒否する。 */
    @Test
    void unknownFunctionIdIsDenied() throws IOException {
        writeRaw(dir(s1).resolve("x.txt"), "x");
        try (FileSpaceManager manager = spacesWith(SharedSpaceTestConfigs.defaultRules()).openManager()) {
            runAs("zzz", () -> {
                TempSpace temp = manager.createTempSpace();
                assertThrows(SpaceAccessDeniedException.class, () -> manager.copy(s1.path("x.txt"), temp.path("x.txt")));
                assertThrows(SpaceAccessDeniedException.class, () -> manager.copy(s1.path("x.txt"), c.path("x.txt")));
            });
        }
        assertFalse(Files.exists(dir(c).resolve("x.txt")));
    }

    // ---- 拒否（そのほかの経路） ----

    /** S ⇔ 他の機能（他のマネージャ）の一時領域：どちらの向きも手順 ① で拒否する。 */
    @Test
    void otherManagersTempIsDenied() throws IOException {
        FileSpaces spaces = spacesWith(SharedSpaceTestConfigs.defaultRules());
        try (FileSpaceManager owner = spaces.openManager(); FileSpaceManager manager = spaces.openManager()) {
            TempSpace foreign = callAs(A, owner::createTempSpace);
            runAs(A, () -> {
                writeText(owner, foreign.path("f.txt"), "f", false);
                writeText(manager, s1.path("x.txt"), "x", false);
                SpaceAccessDeniedException toForeign = assertThrows(SpaceAccessDeniedException.class,
                        () -> manager.copy(s1.path("x.txt"), foreign.path("x.txt")));
                assertNoMembersOrRealPath(toForeign);
                SpaceAccessDeniedException fromForeign = assertThrows(SpaceAccessDeniedException.class,
                        () -> manager.move(foreign.path("f.txt"), s1.path("f.txt")));
                assertNoMembersOrRealPath(fromForeign);
            });
        }
        assertFalse(Files.exists(dir(s1).resolve("f.txt")));
    }

    /**
     * 転送の拒否のメッセージに、使ってよい機能ID の一覧と実際のパスが含まれないこと。
     * s1 は a と b、s2 は a に許可しているので、「a, b」などの一覧の形と、一時ディレクトリの絶対パスを調べる。
     */
    private void assertNoMembersOrRealPath(SpaceAccessDeniedException e) {
        String message = e.getMessage();
        assertFalse(message.contains("[a"), message);
        assertFalse(message.contains("a, b"), message);
        assertFalse(message.contains("b, a"), message);
        assertFalse(message.contains(tempDir.toString()), message);
        assertFalse(message.contains(tempDir.toAbsolutePath().toString()), message);
    }

    /** S → 設定にない機能ID の FunctionSpace：rootOf で拒否する。 */
    @Test
    void undefinedFunctionSpaceIsDenied() throws IOException {
        try (FileSpaceManager manager = spacesWith(SharedSpaceTestConfigs.defaultRules()).openManager()) {
            runAs(A, () -> {
                writeText(manager, s1.path("x.txt"), "x", false);
                assertThrows(SpaceAccessDeniedException.class,
                        () -> manager.copy(s1.path("x.txt"), new FunctionSpace("nope").path("x.txt")));
            });
        }
    }

    /** 設定にない ID で手作りした SharedSpace：自領域でないので手順 ①' で拒否する（どちらの向きも）。 */
    @Test
    void handcraftedUndefinedSharedSpaceIsDenied() throws IOException {
        writeRaw(dir(a).resolve("a.txt"), "a");
        SharedSpace nope = new SharedSpace("nope");
        try (FileSpaceManager manager = spacesWith(SharedSpaceTestConfigs.defaultRules()).openManager()) {
            runAs(A, () -> {
                SpaceAccessDeniedException asSource = assertThrows(SpaceAccessDeniedException.class,
                        () -> manager.copy(nope.path("x"), a.path("x")));
                assertEquals("共用領域 nope の使用は許可されていません（機能ID: a）: " + nope.path("x") + " -> " + a.path("x"),
                        asSource.getMessage());
                SpaceAccessDeniedException asTarget = assertThrows(SpaceAccessDeniedException.class,
                        () -> manager.copy(a.path("a.txt"), nope.path("a.txt")));
                assertEquals("共用領域 nope の使用は許可されていません（機能ID: a）: " + a.path("a.txt") + " -> "
                        + nope.path("a.txt"), asTarget.getMessage());
            });
        }
    }

    /** 閉じたマネージャ：拒否する。 */
    @Test
    void closedManagerIsDenied() throws IOException {
        writeRaw(dir(s1).resolve("x.txt"), "x");
        FileSpaceManager manager = spacesWith(SharedSpaceTestConfigs.defaultRules()).openManager();
        manager.close();
        runAs(A, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.copy(s1.path("x.txt"), a.path("x.txt")));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.move(s1.path("x.txt"), s2.path("x.txt")));
        });
        assertTrue(Files.exists(dir(s1).resolve("x.txt")));
    }
}
