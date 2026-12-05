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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
 * 共用領域の 3 つのエンドポイントを、MockMvc で通しで確かめる（shared-space BR7.1〜BR7.4、FR6.4）。
 *
 * <p>設定は {@code application.yml} のもの（共用領域 {@code exchange} は {@code func-ingest} だけに許可。
 * 接頭辞 {@code ingest} → {@code func-ingest}、{@code report} → {@code func-report}）を使う。基底ディレクトリは
 * JUnit の一時ディレクトリの中に置く。テストどうしが干渉しないよう、テストごとに別のパスを使う。
 */
@SpringBootTest
@AutoConfigureMockMvc
class SharedSpaceApiIntegrationTest {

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

    // ---- 許可された側（func-ingest） ----

    @Test
    void permittedPrefixWritesAndReads() throws Exception {
        byte[] body = bytes("shared");
        mockMvc.perform(write("/ingest/shared/exchange/files/rw.txt", body)).andExpect(status().isNoContent());

        mockMvc.perform(get("/ingest/shared/exchange/files/rw.txt"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM))
                .andExpect(content().bytes(body));
        // 共用領域の実際の置き場所（app/shared/exchange）に書かれている
        assertThat(baseDirectory().resolve("shared/exchange/rw.txt")).hasContent("shared");
    }

    @Test
    void permittedPrefixWritesNestedPathAndLists() throws Exception {
        mockMvc.perform(write("/ingest/shared/exchange/files/ls/a/b/c.txt", bytes("c"))).andExpect(status().isNoContent());
        mockMvc.perform(write("/ingest/shared/exchange/files/ls/x.txt", bytes("x"))).andExpect(status().isNoContent());

        mockMvc.perform(get("/ingest/shared/exchange/files").param("dir", "ls"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[?(@.name == 'x.txt')].type").value("FILE"))
                .andExpect(jsonPath("$[?(@.name == 'a')].type").value("DIRECTORY"));
        mockMvc.perform(get("/ingest/shared/exchange/files/ls/a/b/c.txt")).andExpect(content().bytes(bytes("c")));
    }

    @Test
    void sharedSpaceIsSeparateFromFunctionSpace() throws Exception {
        mockMvc.perform(write("/ingest/shared/exchange/files/sep/same.txt", bytes("shared"))).andExpect(status().isNoContent());

        // 同じ相対パスでも、機能ID の領域には現れない
        expectProblem(mockMvc.perform(get("/ingest/files/sep/same.txt")), 404);
    }

    // ---- 許可されていない側（func-report）：403 ----

    @Test
    void nonPermittedPrefixIs403ForWriteReadAndList() throws Exception {
        mockMvc.perform(write("/ingest/shared/exchange/files/deny/secret.txt", bytes("secret")))
                .andExpect(status().isNoContent());

        expectProblem(mockMvc.perform(write("/report/shared/exchange/files/deny/by-report.txt", bytes("r"))), 403);
        expectProblem(mockMvc.perform(get("/report/shared/exchange/files/deny/secret.txt")), 403);
        expectProblem(mockMvc.perform(get("/report/shared/exchange/files").param("dir", "deny")), 403);
        expectProblem(mockMvc.perform(get("/report/shared/exchange/files")), 403);
        assertThat(Files.exists(baseDirectory().resolve("shared/exchange/deny/by-report.txt"))).isFalse();
    }

    // ---- 設定にない共用領域：404 ----

    @Test
    void undefinedSharedSpaceIs404() throws Exception {
        expectProblem(mockMvc.perform(write("/ingest/shared/unknown/files/x.txt", bytes("x"))), 404);
        expectProblem(mockMvc.perform(get("/ingest/shared/unknown/files/x.txt")), 404);
        expectProblem(mockMvc.perform(get("/ingest/shared/unknown/files")), 404);
        // 機能ID を共用領域の ID として指定しても 404
        expectProblem(mockMvc.perform(get("/ingest/shared/func-ingest/files")), 404);
        // 許可されていない側でも、設定にない共用領域は 404（403 ではない）
        expectProblem(mockMvc.perform(get("/report/shared/unknown/files")), 404);
    }

    // ---- そのほかの状態コード（既存のファイル API と同じ） ----

    @Test
    void otherStatusesMatchFileApi() throws Exception {
        mockMvc.perform(write("/ingest/shared/exchange/files/st/file.txt", bytes("1"))).andExpect(status().isNoContent());

        expectProblem(mockMvc.perform(write("/ingest/shared/exchange/files/st/file.txt", bytes("2"))), 409);
        mockMvc.perform(write("/ingest/shared/exchange/files/st/file.txt", bytes("3")).param("overwrite", "true"))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/ingest/shared/exchange/files/st/file.txt")).andExpect(content().bytes(bytes("3")));
        expectProblem(mockMvc.perform(get("/ingest/shared/exchange/files/st/missing.txt")), 404);
        expectProblem(mockMvc.perform(get("/ingest/shared/exchange/files").param("dir", "..")), 400);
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
     * あわせて、本文に基底ディレクトリ（一時ディレクトリ）のパスが含まれないことを確かめる（BR7.3）。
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
                .doesNotContain("shared/exchange");
    }
}
