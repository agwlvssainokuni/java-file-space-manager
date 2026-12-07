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
import static cherry.filespace.RunSpaceTestConfigs.R1;
import static cherry.filespace.RunSpaceTestConfigs.R2;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * 同じ機能ID の 2 つの実行を並行に動かしたときの分離。
 *
 * <p>実行 {@code f/r1} と {@code f/r2} を、それぞれのスレッドの中で機能ID と実行識別名を束縛して同時に動かす。
 * 各実行は自分の実行領域にだけファイルを作り、相手の実行領域は読めず、書けず、一覧できず、copy の送信先にもできない
 * ことを確かめる。束縛は別のスレッドへ伝わらないので、各スレッドの中で束縛する。
 */
class RunSpaceIsolationTest {

    /** 1 つの実行が作るファイルの数。 */
    private static final int FILES_PER_RUN = 20;

    @TempDir
    Path tempDir;

    private FileSpaces spaces;

    @BeforeEach
    void setUp() throws IOException {
        spaces = RunSpaceTestConfigs.initialize(tempDir);
        RunSpaceTestConfigs.writeRaw(RunSpaceTestConfigs.runDir(tempDir, F, R1).resolve("input.txt"), "in r1");
        RunSpaceTestConfigs.writeRaw(RunSpaceTestConfigs.runDir(tempDir, F, R2).resolve("input.txt"), "in r2");
    }

    @Test
    void concurrentRunsOnPlatformThreadsAreIsolated() throws Exception {
        runConcurrently(Executors.newFixedThreadPool(2));
    }

    @Test
    void concurrentRunsOnVirtualThreadsAreIsolated() throws Exception {
        runConcurrently(Executors.newVirtualThreadPerTaskExecutor());
    }

    private void runConcurrently(ExecutorService executor) throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(2);
        try (executor) {
            Future<Integer> first = executor.submit(() -> runBatch(R1, R2, barrier));
            Future<Integer> second = executor.submit(() -> runBatch(R2, R1, barrier));
            assertEquals(FILES_PER_RUN, first.get(30, TimeUnit.SECONDS));
            assertEquals(FILES_PER_RUN, second.get(30, TimeUnit.SECONDS));
        }
        assertOnlyOwnFiles(R1);
        assertOnlyOwnFiles(R2);
    }

    /**
     * 1 つの実行の処理。自分のスレッドの中で機能ID と実行識別名を束縛し、自分のマネージャで自分の実行領域にファイルを
     * 作りながら、相手の実行領域への操作がすべて拒否されることを確かめる。
     *
     * @return 自分の実行領域に作ったファイルの数
     */
    private int runBatch(String own, String other, CyclicBarrier barrier) throws Exception {
        barrier.await(10, TimeUnit.SECONDS); // 2 つの実行の開始をそろえる
        Supplier<Integer> body = () -> {
            try (FileSpaceManager manager = spaces.openManager()) {
                RunSpace mine = manager.currentRunSpace();
                RunSpace theirs = manager.runSpace(F, other);
                assertEquals(new RunSpace(F, own), mine);
                assertEquals("in " + own, RunSpaceTestConfigs.readText(manager, mine.path("input.txt")));
                for (int i = 0; i < FILES_PER_RUN; i++) {
                    RunSpaceTestConfigs.writeText(manager, mine.path("out/" + own + "-" + i + ".txt"), own);
                    int n = i;
                    assertThrows(SpaceAccessDeniedException.class,
                            () -> manager.readAllBytes(theirs.path("input.txt")));
                    assertThrows(SpaceAccessDeniedException.class, () -> manager.write(
                            theirs.path("out/" + own + "-" + n + ".txt"), own.getBytes(StandardCharsets.UTF_8), false));
                    assertThrows(SpaceAccessDeniedException.class, () -> manager.listFiles(theirs.rootPath()));
                    assertThrows(SpaceAccessDeniedException.class,
                            () -> manager.copy(mine.path("input.txt"), theirs.path("stolen-" + n + ".txt")));
                }
                return manager.listFiles(mine.path("out")).size();
            }
        };
        return RunSpaceTestConfigs.callAs(F, own, body);
    }

    /** 実行領域の out には自分の実行のファイルだけがあり、相手が作ろうとしたファイルはない。 */
    private void assertOnlyOwnFiles(String runName) throws IOException {
        Path dir = RunSpaceTestConfigs.runDir(tempDir, F, runName);
        Set<String> expected = IntStream.range(0, FILES_PER_RUN)
                .mapToObj(i -> runName + "-" + i + ".txt")
                .collect(Collectors.toSet());
        try (Stream<Path> children = Files.list(dir.resolve("out"))) {
            List<String> names = children.map(p -> p.getFileName().toString()).toList();
            assertEquals(expected, Set.copyOf(names));
        }
        try (Stream<Path> children = Files.list(dir)) {
            assertTrue(children.noneMatch(p -> p.getFileName().toString().startsWith("stolen-")));
        }
        assertEquals("in " + runName, RunSpaceTestConfigs.readRaw(dir.resolve("input.txt")));
    }
}
