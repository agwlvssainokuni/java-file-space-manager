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
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * FR9.1, FR9.3：Web での機能ID伝播の検証。
 *
 * <p>フレームワークを使わず、JDK 標準の {@link HttpServer} を仮想スレッドで動かす。リクエストのパス
 * {@code /fn/{機能ID}/{リクエストID}} から機能IDを取り出し、{@code ScopedValue} に束縛して基盤を呼ぶ。
 */
class WebPropagationTest extends SpaceTestSupport {

    private static final int REQUESTS_PER_FUNCTION = 15;

    private HttpServer server;
    private ExecutorService executor;
    private final Set<String> tempIds = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean allVirtual = new AtomicBoolean(true);

    @BeforeEach
    void startServer() throws IOException {
        executor = Executors.newVirtualThreadPerTaskExecutor();
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setExecutor(executor);
        server.createContext("/fn/", this::handle);
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
        executor.close();
    }

    private void handle(HttpExchange exchange) throws IOException {
        int status;
        String body;
        try {
            String[] parts = exchange.getRequestURI().getPath().split("/", -1);
            // ["", "fn", 機能ID, リクエストID]
            if (parts.length != 4) {
                throw new IllegalArgumentException("パスの形式が不正です: " + exchange.getRequestURI());
            }
            String functionId = parts[2];
            String requestId = parts[3];
            if (!Thread.currentThread().isVirtual()) {
                allVirtual.set(false);
            }
            body = ScopedValue.where(ExecutionContext.FUNCTION_ID, functionId)
                    .call(() -> PropagationWorkload.process(spaces, requestId, tempIds));
            status = 200;
        } catch (RuntimeException e) {
            status = 500;
            body = e.toString();
        }
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    @Test
    void concurrentRequestsOperateOnlyOnTheirOwnFunctionSpace() throws IOException {
        int port = server.getAddress().getPort();
        List<String> expected = new ArrayList<>();
        List<CompletableFuture<HttpResponse<String>>> futures = new ArrayList<>();
        try (HttpClient client = HttpClient.newBuilder().executor(executor).build()) {
            for (int i = 0; i < REQUESTS_PER_FUNCTION; i++) {
                for (String functionId : List.of(FUNC_INGEST, FUNC_SFTP_A_ROOT)) {
                    URI uri = URI.create("http://127.0.0.1:" + port + "/fn/" + functionId + "/" + functionId + "-" + i);
                    expected.add(functionId);
                    futures.add(client.sendAsync(HttpRequest.newBuilder(uri).GET().build(),
                            HttpResponse.BodyHandlers.ofString()));
                }
            }
            CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).join();
        }

        assertTrue(futures.size() >= 20, "20 件以上のリクエストを同時に送る");
        for (int i = 0; i < futures.size(); i++) {
            HttpResponse<String> response = futures.get(i).join();
            assertEquals(200, response.statusCode(), response.body());
            assertEquals(expected.get(i), response.body(), "各レスポンスは自分の機能IDを返す");
        }
        assertTrue(allVirtual.get(), "リクエストは仮想スレッドで処理される");

        assertOnlyOwnResults(functionDir(FUNC_INGEST), FUNC_INGEST);
        assertOnlyOwnResults(functionDir(FUNC_SFTP_A_ROOT), FUNC_SFTP_A_ROOT);
        assertEquals(futures.size() * 2, tempIds.size(), "1 回の処理で一時領域を 2 つ作る");
        try (Stream<Path> remaining = Files.list(tempRootDir())) {
            assertEquals(0, remaining.count(), "一時領域はすべて消えている");
        }
    }

    /** 機能ID領域の結果ファイルが、すべてその機能IDの処理によるものであること。 */
    private static void assertOnlyOwnResults(Path functionDir, String functionId) throws IOException {
        try (Stream<Path> files = Files.list(functionDir.resolve("results"))) {
            List<Path> results = files.toList();
            assertEquals(REQUESTS_PER_FUNCTION, results.size());
            for (Path result : results) {
                assertTrue(result.getFileName().toString().startsWith(functionId + "-"), result.toString());
                assertTrue(Files.readString(result).startsWith(functionId + ":"), result.toString());
            }
        }
    }
}
