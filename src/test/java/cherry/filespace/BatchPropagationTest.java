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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * バッチでの機能ID伝播の検証。
 *
 * <p>通常の（プラットフォーム）スレッドで機能IDを束縛し、Web と同じ処理を行う。
 */
class BatchPropagationTest extends SpaceTestSupport {

    private static final int ITEMS_PER_JOB = 10;

    @Test
    void batchJobsOnPlatformThreadsOperateOnlyOnTheirOwnFunctionSpace() throws Exception {
        Set<String> tempIds = ConcurrentHashMap.newKeySet();
        Map<String, List<String>> observed = new ConcurrentHashMap<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();

        List<Thread> jobs = Stream.of(FUNC_INGEST, FUNC_SFTP_A_ROOT)
                .map(functionId -> Thread.ofPlatform().name("batch-" + functionId).unstarted(() -> {
                    try {
                        assertFalse(Thread.currentThread().isVirtual());
                        List<String> results = ScopedValue.where(ExecutionContext.FUNCTION_ID, functionId).call(() ->
                                IntStream.range(0, ITEMS_PER_JOB)
                                        .mapToObj(i -> PropagationWorkload.process(spaces, functionId + "-" + i, tempIds))
                                        .toList());
                        observed.put(functionId, results);
                    } catch (Throwable t) {
                        failure.compareAndSet(null, t);
                    }
                }))
                .toList();
        jobs.forEach(Thread::start);
        for (Thread job : jobs) {
            job.join();
        }

        assertNull(failure.get(), () -> "バッチ処理が失敗しました: " + failure.get());
        assertEquals(List.of(FUNC_INGEST), observed.get(FUNC_INGEST).stream().distinct().toList());
        assertEquals(List.of(FUNC_SFTP_A_ROOT), observed.get(FUNC_SFTP_A_ROOT).stream().distinct().toList());
        assertOnlyOwnResults(functionDir(FUNC_INGEST), FUNC_INGEST);
        assertOnlyOwnResults(functionDir(FUNC_SFTP_A_ROOT), FUNC_SFTP_A_ROOT);
        assertEquals(2 * ITEMS_PER_JOB * 2, tempIds.size(), "1 回の処理で一時領域を 2 つ作る");
        try (Stream<Path> remaining = Files.list(tempRootDir())) {
            assertEquals(0, remaining.count(), "一時領域はすべて消えている");
        }
    }

    @Test
    void bindingDoesNotLeakOutsideTheScope() {
        Set<String> tempIds = ConcurrentHashMap.newKeySet();
        String inside = ScopedValue.where(ExecutionContext.FUNCTION_ID, FUNC_INGEST)
                .call(() -> PropagationWorkload.process(spaces, "single", tempIds));

        assertEquals(FUNC_INGEST, inside);
        assertFalse(ExecutionContext.FUNCTION_ID.isBound(), "束縛はスコープの外に漏れない");
    }

    /**
     * 機能ID の束縛は、別のスレッドへは伝わらない（仕様 9.2）。束縛したスコープの中から {@link ExecutorService} に渡した
     * 処理では、機能ID が無効なので、自分の機能ID領域にも書けない。プラットフォームスレッドと仮想スレッドの両方で確かめる。
     */
    @Test
    void bindingDoesNotPropagateToOtherThreads() throws Exception {
        try (ExecutorService platform = Executors.newSingleThreadExecutor();
                ExecutorService virtual = Executors.newVirtualThreadPerTaskExecutor()) {
            for (ExecutorService executor : List.of(platform, virtual)) {
                ChildResult child = ScopedValue.where(ExecutionContext.FUNCTION_ID, FUNC_INGEST).call(() -> {
                    // 束縛した同じスレッドでは、自分の機能ID領域を使える
                    try (FileSpaceManager manager = spaces.openManager()) {
                        assertEquals(FUNC_INGEST, manager.currentSpace().functionId());
                    }
                    return executor.submit(this::tryOwnSpaceInChildThread).get();
                });
                assertFalse(child.bound(), "子のスレッドでは束縛されていない");
                assertInstanceOf(SpaceAccessDeniedException.class, child.currentSpaceFailure());
                assertInstanceOf(SpaceAccessDeniedException.class, child.writeFailure());
            }
        }
        assertFalse(Files.exists(functionDir(FUNC_INGEST).resolve("from-child.txt")));
    }

    /** 子のスレッドで観測したこと。 */
    private record ChildResult(boolean bound, Throwable currentSpaceFailure,
            Throwable writeFailure) {
    }

    /** 子のスレッドで、自分のマネージャを開き、束縛した親の機能ID の領域を使おうとする。 */
    private ChildResult tryOwnSpaceInChildThread() {
        try (FileSpaceManager manager = spaces.openManager()) {
            Throwable currentSpaceFailure = null;
            try {
                manager.currentSpace();
            } catch (RuntimeException e) {
                currentSpaceFailure = e;
            }
            Throwable writeFailure = null;
            try {
                manager.write(new FunctionSpace(FUNC_INGEST).path("from-child.txt"), new byte[] {1}, false);
            } catch (RuntimeException e) {
                writeFailure = e;
            }
            return new ChildResult(ExecutionContext.FUNCTION_ID.isBound(), currentSpaceFailure, writeFailure);
        }
    }

    private static void assertOnlyOwnResults(Path functionDir, String functionId) throws IOException {
        try (Stream<Path> files = Files.list(functionDir.resolve("results"))) {
            List<Path> results = files.toList();
            assertEquals(ITEMS_PER_JOB, results.size());
            for (Path result : results) {
                assertTrue(result.getFileName().toString().startsWith(functionId + "-"), result.toString());
                assertTrue(Files.readString(result).startsWith(functionId + ":"), result.toString());
            }
        }
    }
}
