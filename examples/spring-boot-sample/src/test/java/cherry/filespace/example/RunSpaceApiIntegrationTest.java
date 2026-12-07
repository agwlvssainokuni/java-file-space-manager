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

package cherry.filespace.example;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * 実行領域へ送る・実行領域から受け取る 2 つのエンドポイントを、MockMvc で通しで確かめる。
 *
 * <p>設定は {@code application.yml} のもの（機能ID {@code func-batch} の実行領域 {@code run-1}・{@code run-2}、
 * 許可ルール {@code func-ingest -> func-batch}・{@code func-batch -> func-report}。どちらも copy だけ）を使う。
 * 基底ディレクトリは JUnit の一時ディレクトリの中に置く。テストどうしが干渉しないよう、テストごとに別のパスを使う。
 */
@SpringBootTest
@AutoConfigureMockMvc
class RunSpaceApiIntegrationTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("sample.base-directory", () -> baseDirectory().toString());
    }

    @Autowired
    MockMvc mockMvc;

    private static Path baseDirectory() {
        return tempDir.resolve("app");
    }

    // ---- 成功：201 ----

    /** ingest から func-batch の実行領域へ送ると、送信先にファイルができ、送信元は残る。 */
    @Test
    void sendCopiesToRunSpaceAndKeepsSource() throws Exception {
        mockMvc.perform(write("/ingest/files/send/input.csv", bytes("a,b"))).andExpect(status().isNoContent());

        mockMvc.perform(post("/ingest/runs/func-batch/run-1/send/send/input.csv")).andExpect(status().isCreated());

        assertThat(baseDirectory().resolve("runs/batch/run-1/send/input.csv")).hasContent("a,b");
        assertThat(baseDirectory().resolve("functions/ingest/send/input.csv")).hasContent("a,b");
        // 同じ機能ID の別の実行の実行領域には現れない
        assertThat(Files.exists(baseDirectory().resolve("runs/batch/run-2/send/input.csv"))).isFalse();
    }

    /** func-batch の実行領域から report へ受け取ると、受け取った側にファイルができ、実行領域のファイルは残る。 */
    @Test
    void receiveCopiesFromRunSpaceAndKeepsSource() throws Exception {
        Path result = baseDirectory().resolve("runs/batch/run-2/receive/result.txt");
        Files.createDirectories(result.getParent());
        Files.writeString(result, "done");

        mockMvc.perform(post("/report/runs/func-batch/run-2/receive/receive/result.txt"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/report/files/receive/result.txt"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(bytes("done")));
        assertThat(result).hasContent("done");
    }

    // ---- 許可ルールがない：403 ----

    /** report から送る、ingest が受け取る、は許可ルールがないので 403。どちらの領域も変わらない。 */
    @Test
    void transferWithoutRuleIs403() throws Exception {
        mockMvc.perform(write("/report/files/deny/r.txt", bytes("r"))).andExpect(status().isNoContent());
        Path inRun = baseDirectory().resolve("runs/batch/run-1/deny/b.txt");
        Files.createDirectories(inRun.getParent());
        Files.writeString(inRun, "b");

        expectProblem(mockMvc.perform(post("/report/runs/func-batch/run-1/send/deny/r.txt")), 403);
        expectProblem(mockMvc.perform(post("/ingest/runs/func-batch/run-1/receive/deny/b.txt")), 403);

        assertThat(Files.exists(baseDirectory().resolve("runs/batch/run-1/deny/r.txt"))).isFalse();
        assertThat(Files.exists(baseDirectory().resolve("functions/ingest/deny/b.txt"))).isFalse();
    }

    // ---- 設定にない実行領域：404 ----

    @Test
    void undefinedRunSpaceIs404() throws Exception {
        mockMvc.perform(write("/ingest/files/undef/x.txt", bytes("x"))).andExpect(status().isNoContent());

        expectProblem(mockMvc.perform(post("/ingest/runs/func-batch/run-9/send/undef/x.txt")), 404);
        expectProblem(mockMvc.perform(post("/ingest/runs/func-report/run-1/send/undef/x.txt")), 404);
        expectProblem(mockMvc.perform(post("/report/runs/func-batch/run-9/receive/undef/x.txt")), 404);
        assertThat(Files.exists(baseDirectory().resolve("runs/batch/run-9"))).isFalse();
    }

    // ---- 送信元がない：404、送信先が既にある：409、不正なパス：400 ----

    @Test
    void missingSourceIs404() throws Exception {
        expectProblem(mockMvc.perform(post("/ingest/runs/func-batch/run-1/send/missing/none.csv")), 404);
        expectProblem(mockMvc.perform(post("/report/runs/func-batch/run-1/receive/missing/none.csv")), 404);
    }

    @Test
    void existingTargetIs409() throws Exception {
        mockMvc.perform(write("/ingest/files/dup/d.csv", bytes("first"))).andExpect(status().isNoContent());
        mockMvc.perform(post("/ingest/runs/func-batch/run-1/send/dup/d.csv")).andExpect(status().isCreated());
        mockMvc.perform(write("/ingest/files/dup/d.csv", bytes("second")).param("overwrite", "true"))
                .andExpect(status().isNoContent());

        expectProblem(mockMvc.perform(post("/ingest/runs/func-batch/run-1/send/dup/d.csv")), 409);
        assertThat(baseDirectory().resolve("runs/batch/run-1/dup/d.csv")).hasContent("first");
    }

    @Test
    void invalidPathIs400() throws Exception {
        // MockMvc の正規化を避けるため、URI をそのまま渡す（%2e%2e は Spring がデコードして .. になる）
        expectProblem(mockMvc.perform(post(URI.create("/ingest/runs/func-batch/run-1/send/%2e%2e/secret.txt"))), 400);
        expectProblem(mockMvc.perform(post(URI.create("/report/runs/func-batch/run-1/receive/a/%2e%2e/%2e%2e/x.txt"))),
                400);
    }

    // ---- 補助 ----

    private static MockHttpServletRequestBuilder write(String url, byte[] body) {
        return put(url).contentType(MediaType.APPLICATION_OCTET_STREAM).content(body);
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 状態コードと、本文が {@code ProblemDetail} であることを確かめる。
     * あわせて、本文に基底ディレクトリ（一時ディレクトリ）のパスと、実行領域の置き場所が含まれないことを確かめる。
     */
    private static void expectProblem(ResultActions actions, int expectedStatus) throws Exception {
        MvcResult result = actions
                .andExpect(status().is(expectedStatus))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(expectedStatus))
                .andReturn();
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(body)
                .doesNotContain(tempDir.toString())
                .doesNotContain(tempDir.toRealPath().toString())
                .doesNotContain("runs/batch");
    }
}
