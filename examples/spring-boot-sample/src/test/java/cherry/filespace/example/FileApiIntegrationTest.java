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
 * 4 つのエンドポイントと、機能ID の束縛・例外の変換を、MockMvc で通しで確かめる（FR3〜FR6.1）。
 *
 * <p>基底ディレクトリは JUnit の一時ディレクトリの中に置き（FR2.4）、まだない状態から起動させる（FR2.3）。
 * 設定は {@code application.yml} のもの（接頭辞 {@code ingest} → {@code func-ingest}、{@code report} → {@code func-report}、
 * 拡張子 {@code csv}・{@code txt}）を使う。テストどうしが干渉しないよう、テストごとに別のパスを使う。
 */
@SpringBootTest
@AutoConfigureMockMvc
class FileApiIntegrationTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("sample.base-directory", () -> baseDirectory().toString());
    }

    @Autowired
    MockMvc mockMvc;

    private static Path baseDirectory() {
        return tempDir.resolve("not-yet-created/app");
    }

    // ---- 正常な動き（FR4） ----

    @Test
    void writesAndReadsNestedPath() throws Exception {
        byte[] body = "hello".getBytes(StandardCharsets.UTF_8);
        mockMvc.perform(write("/ingest/files/rw/a/b/c.txt", body)).andExpect(status().isNoContent());

        mockMvc.perform(get("/ingest/files/rw/a/b/c.txt"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM))
                .andExpect(content().bytes(body));
    }

    @Test
    void writesAndReadsBinaryBody() throws Exception {
        byte[] body = {0, 1, 2, (byte) 0xff, (byte) 0xfe};
        mockMvc.perform(write("/ingest/files/rw/binary.dat", body)).andExpect(status().isNoContent());

        mockMvc.perform(get("/ingest/files/rw/binary.dat")).andExpect(content().bytes(body));
    }

    @Test
    void listsDirectoryWithNameAndType() throws Exception {
        mockMvc.perform(write("/ingest/files/ls/x.txt", bytes("x"))).andExpect(status().isNoContent());
        mockMvc.perform(write("/ingest/files/ls/sub/y.txt", bytes("y"))).andExpect(status().isNoContent());

        mockMvc.perform(get("/ingest/files").param("dir", "ls"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[?(@.name == 'x.txt')].type").value("FILE"))
                .andExpect(jsonPath("$[?(@.name == 'sub')].type").value("DIRECTORY"));
    }

    @Test
    void listsSpaceRootWithoutDir() throws Exception {
        mockMvc.perform(write("/report/files/root-listed.txt", bytes("r"))).andExpect(status().isNoContent());

        mockMvc.perform(get("/report/files"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == 'root-listed.txt')].type").value("FILE"));
    }

    @Test
    void importsThroughTempSpace() throws Exception {
        byte[] body = bytes("id,name\n1,a\n");
        mockMvc.perform(importFile("/ingest/imports/data.csv", body)).andExpect(status().isCreated());

        mockMvc.perform(get("/ingest/files/imports/data.csv")).andExpect(status().isOk()).andExpect(content().bytes(body));
    }

    @Test
    void importAcceptsUpperCaseExtension() throws Exception {
        mockMvc.perform(importFile("/ingest/imports/UPPER.TXT", bytes("u"))).andExpect(status().isCreated());
    }

    @Test
    void overwritesExistingFileWhenRequested() throws Exception {
        mockMvc.perform(write("/ingest/files/ow/file.txt", bytes("old"))).andExpect(status().isNoContent());
        mockMvc.perform(write("/ingest/files/ow/file.txt", bytes("new")).param("overwrite", "true"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/ingest/files/ow/file.txt")).andExpect(content().bytes(bytes("new")));
    }

    // ---- 機能ID ごとの分離（FR3） ----

    @Test
    void prefixesAreIsolatedByFunctionId() throws Exception {
        mockMvc.perform(write("/ingest/files/iso/same.txt", bytes("ingest"))).andExpect(status().isNoContent());

        // 片方の接頭辞で書いたファイルは、もう片方の接頭辞では見えない
        expectProblem(mockMvc.perform(get("/report/files/iso/same.txt")), 404);

        // 同じパスに書いても、別々のファイルになる
        mockMvc.perform(write("/report/files/iso/same.txt", bytes("report"))).andExpect(status().isNoContent());
        mockMvc.perform(get("/ingest/files/iso/same.txt")).andExpect(content().bytes(bytes("ingest")));
        mockMvc.perform(get("/report/files/iso/same.txt")).andExpect(content().bytes(bytes("report")));
    }

    // ---- 400 ----

    @Test
    void encodedDotDotPathIs400() throws Exception {
        // MockMvc の正規化を避けるため、URI をそのまま渡す（%2e%2e は Spring がデコードして .. になる）
        expectProblem(mockMvc.perform(get(URI.create("/ingest/files/%2e%2e/secret.txt"))), 400);
        expectProblem(mockMvc.perform(put(URI.create("/ingest/files/a/%2e%2e/%2e%2e/x.txt"))
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .content(bytes("x"))), 400);
    }

    @Test
    void importWithDisallowedExtensionIs400AndNotImported() throws Exception {
        expectProblem(mockMvc.perform(importFile("/ingest/imports/run.sh", bytes("echo"))), 400);

        expectProblem(mockMvc.perform(get("/ingest/files/imports/run.sh")), 404);
    }

    @Test
    void importWithoutExtensionIs400() throws Exception {
        expectProblem(mockMvc.perform(importFile("/ingest/imports/README", bytes("r"))), 400);
    }

    @Test
    void listingAFileIs400() throws Exception {
        mockMvc.perform(write("/ingest/files/notdir/file.txt", bytes("f"))).andExpect(status().isNoContent());

        expectProblem(mockMvc.perform(get("/ingest/files").param("dir", "notdir/file.txt")), 400);
    }

    // ---- 403 ----

    @Test
    void readingADirectoryIs403() throws Exception {
        mockMvc.perform(write("/ingest/files/dir403/file.txt", bytes("f"))).andExpect(status().isNoContent());

        expectProblem(mockMvc.perform(get("/ingest/files/dir403")), 403);
    }

    // ---- 404 ----

    @Test
    void missingFileIs404() throws Exception {
        expectProblem(mockMvc.perform(get("/ingest/files/missing/none.txt")), 404);
    }

    @Test
    void unknownPrefixIs404() throws Exception {
        expectProblem(mockMvc.perform(get("/unknown/files/x.txt")), 404);
    }

    @Test
    void urlWithoutPrefixIs404() throws Exception {
        expectProblem(mockMvc.perform(get("/")), 404);
    }

    // ---- 409 ----

    @Test
    void writingExistingFileWithoutOverwriteIs409() throws Exception {
        mockMvc.perform(write("/ingest/files/dup/file.txt", bytes("1"))).andExpect(status().isNoContent());

        expectProblem(mockMvc.perform(write("/ingest/files/dup/file.txt", bytes("2"))), 409);
        mockMvc.perform(get("/ingest/files/dup/file.txt")).andExpect(content().bytes(bytes("1")));
    }

    @Test
    void importToExistingTargetIs409() throws Exception {
        mockMvc.perform(importFile("/report/imports/twice.txt", bytes("1"))).andExpect(status().isCreated());

        expectProblem(mockMvc.perform(importFile("/report/imports/twice.txt", bytes("2"))), 409);
    }

    // ---- 補助 ----

    private static MockHttpServletRequestBuilder write(String url, byte[] body) {
        return put(url).contentType(MediaType.APPLICATION_OCTET_STREAM).content(body);
    }

    private static MockHttpServletRequestBuilder importFile(String url, byte[] body) {
        return post(url).contentType(MediaType.APPLICATION_OCTET_STREAM).content(body);
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 状態コードと、本文が {@code ProblemDetail} であることを確かめる。
     * あわせて、本文に基底ディレクトリ（一時ディレクトリ）のパスが含まれないことを確かめる（FR5.2）。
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
                .doesNotContain(tempDir.toRealPath().toString());
    }
}
