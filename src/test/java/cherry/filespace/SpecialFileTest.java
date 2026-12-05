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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * レビュー指摘 R-02 の回帰テスト：{@code newInputStream} / {@code newOutputStream} は、通常のファイル以外
 * （ディレクトリ・FIFO）を開かずに {@link SpaceAccessDeniedException} で拒否する。FIFO を開くとブロックしうるため、
 * 拒否がすぐ返ることも確かめる。
 */
class SpecialFileTest extends SpaceTestSupport {

    private static final Duration NO_BLOCK = Duration.ofSeconds(5);

    private final FunctionSpace ingest = new FunctionSpace(FUNC_INGEST);
    private FileSpaceManager manager;

    @BeforeEach
    void open() {
        manager = spaces.openManager();
    }

    @AfterEach
    void close() {
        manager.close();
    }

    @Test
    void regularFileIsStillReadableAndWritable() {
        runAs(FUNC_INGEST, () -> {
            write(manager, ingest.path("ok.txt"), "ok");
            assertEquals("ok", read(manager, ingest.path("ok.txt")));
        });
    }

    @Test
    void directoryIsRejectedForInputAndOutput() throws IOException {
        Path dir = Files.createDirectories(functionDir(FUNC_INGEST).resolve("dir"));
        runAs(FUNC_INGEST, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newInputStream(ingest.path("dir")));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newOutputStream(ingest.path("dir"), true));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newOutputStream(ingest.path("dir"), false));
        });
        assertTrue(Files.isDirectory(dir), "ディレクトリが残っていること");
    }

    @Test
    void fifoIsRejectedWithoutBlocking() throws IOException, InterruptedException {
        Path fifo = functionDir(FUNC_INGEST).resolve("pipe");
        assumeTrue(isPosix(functionDir(FUNC_INGEST)), "POSIX 環境でのみ実行する");
        assumeTrue(mkfifo(fifo), "mkfifo が使えない環境ではスキップする");
        assertTrue(Files.readAttributes(fifo, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS).isOther(),
                "FIFO が作られていること");

        // 別スレッドで実行されるため、機能IDの束縛はラムダの中で行う
        assertTimeoutPreemptively(NO_BLOCK, () -> runAs(FUNC_INGEST, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newInputStream(ingest.path("pipe")));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newOutputStream(ingest.path("pipe"), true));
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newOutputStream(ingest.path("pipe"), false));
        }));
        assertTrue(Files.exists(fifo, LinkOption.NOFOLLOW_LINKS), "FIFO が残っていること");
    }

    @Test
    void symbolicLinkToFifoInsideSpaceIsRejected() throws IOException, InterruptedException {
        Path dir = functionDir(FUNC_INGEST);
        Path fifo = dir.resolve("pipe");
        assumeTrue(isPosix(dir), "POSIX 環境でのみ実行する");
        assumeTrue(mkfifo(fifo), "mkfifo が使えない環境ではスキップする");
        Files.createSymbolicLink(dir.resolve("pipe-link"), fifo);

        assertTimeoutPreemptively(NO_BLOCK, () -> runAs(FUNC_INGEST, () -> {
            assertThrows(SpaceAccessDeniedException.class, () -> manager.newInputStream(ingest.path("pipe-link")));
            assertThrows(SpaceAccessDeniedException.class,
                    () -> manager.newOutputStream(ingest.path("pipe-link"), true));
        }));
    }

    /** {@code mkfifo} コマンドで FIFO を作る。コマンドが使えない、または失敗したら false。 */
    private static boolean mkfifo(Path path) throws InterruptedException {
        Process process;
        try {
            process = new ProcessBuilder("mkfifo", path.toString()).redirectErrorStream(true).start();
        } catch (IOException e) {
            return false;
        }
        if (!process.waitFor(10, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            return false;
        }
        return process.exitValue() == 0 && Files.exists(path, LinkOption.NOFOLLOW_LINKS);
    }
}
