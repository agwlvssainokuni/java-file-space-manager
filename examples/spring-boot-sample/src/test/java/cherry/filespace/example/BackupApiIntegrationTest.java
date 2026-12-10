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

import com.jayway.jsonpath.JsonPath;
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
 * 退避の 3 つのエンドポイント（機能ID の領域・共用領域・実行領域）を、MockMvc で通しで確かめる。
 *
 * <p>設定は {@code application.yml} のもの（接頭辞 {@code ingest}・{@code report}・{@code batch}、共用領域
 * {@code exchange} は {@code func-ingest} だけに許可、機能ID {@code func-batch} の実行領域 {@code run-1}・{@code run-2}）を
 * 使う。基底ディレクトリは JUnit の一時ディレクトリの中に置く。退避は領域の中身をすべて移すので、テストごとに
 * 自分の書いたファイルだけを確かめる。
 */
@SpringBootTest
@AutoConfigureMockMvc
class BackupApiIntegrationTest {

    /** 本文の退避先の形（{@code backup/yyyy-MM-dd_HHmmssSSS}）。 */
    private static final String BACKUP_PATTERN = "backup/\\d{4}-\\d{2}-\\d{2}_\\d{9}";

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

    /** 自分の機能ID の領域を退避すると、ファイルは同じ相対パスで退避先へ移り、ディレクトリは元に残る。 */
    @Test
    void backupOfFunctionSpaceMovesFilesAndKeepsDirectories() throws Exception {
        mockMvc.perform(write("/ingest/files/fn/in/a.csv", bytes("a,b"))).andExpect(status().isNoContent());

        String backup = backupCreated(mockMvc.perform(post("/ingest/backup")));

        Path root = baseDirectory().resolve("functions/ingest");
        assertThat(root.resolve(backup).resolve("fn/in/a.csv")).hasContent("a,b");
        assertThat(root.resolve("fn/in")).isDirectory();
        assertThat(Files.exists(root.resolve("fn/in/a.csv"))).isFalse();
        // 退避先は普通のディレクトリで、既存の API で読める
        mockMvc.perform(get("/ingest/files/" + backup + "/fn/in/a.csv"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(bytes("a,b")));
    }

    /** 使ってよい共用領域を退避できる。 */
    @Test
    void backupOfSharedSpaceMovesFiles() throws Exception {
        mockMvc.perform(write("/ingest/shared/exchange/files/sh/e.txt", bytes("e"))).andExpect(status().isNoContent());

        String backup = backupCreated(mockMvc.perform(post("/ingest/shared/exchange/backup")));

        Path root = baseDirectory().resolve("shared/exchange");
        assertThat(root.resolve(backup).resolve("sh/e.txt")).hasContent("e");
        assertThat(root.resolve("sh")).isDirectory();
        assertThat(Files.exists(root.resolve("sh/e.txt"))).isFalse();
    }

    /** 接頭辞 batch（機能ID だけを束縛する）からは、func-batch のどの実行領域も退避できる。 */
    @Test
    void batchCanBackUpItsRunSpaces() throws Exception {
        Path run1 = baseDirectory().resolve("runs/batch/run-1");
        Path run2 = baseDirectory().resolve("runs/batch/run-2");
        writeRaw(run1.resolve("work/w1.txt"), "w1");
        writeRaw(run2.resolve("work/w2.txt"), "w2");

        String backup1 = backupCreated(mockMvc.perform(post("/batch/runs/func-batch/run-1/backup")));
        String backup2 = backupCreated(mockMvc.perform(post("/batch/runs/func-batch/run-2/backup")));

        assertThat(run1.resolve(backup1).resolve("work/w1.txt")).hasContent("w1");
        assertThat(run2.resolve(backup2).resolve("work/w2.txt")).hasContent("w2");
        assertThat(run1.resolve("work")).isDirectory();
        assertThat(Files.exists(run1.resolve("work/w1.txt"))).isFalse();
        assertThat(Files.exists(run2.resolve("work/w2.txt"))).isFalse();
    }

    // ---- 自領域でない：403 ----

    /** 他の機能ID の実行領域は、許可ルール（func-ingest -> func-batch）があっても退避できない。何も作らない。 */
    @Test
    void otherFunctionRunSpaceIs403() throws Exception {
        Path run1 = baseDirectory().resolve("runs/batch/run-1");
        writeRaw(run1.resolve("deny/keep.txt"), "keep");
        boolean hadBackup = Files.exists(run1.resolve("backup"));

        expectProblem(mockMvc.perform(post("/ingest/runs/func-batch/run-1/backup")), 403);

        assertThat(run1.resolve("deny/keep.txt")).hasContent("keep");
        assertThat(Files.exists(run1.resolve("backup"))).isEqualTo(hadBackup);
    }

    /** 使ってよくない共用領域は 403。中身は変わらない。 */
    @Test
    void unpermittedSharedSpaceIs403() throws Exception {
        Path exchange = baseDirectory().resolve("shared/exchange");
        writeRaw(exchange.resolve("deny/keep.txt"), "keep");

        expectProblem(mockMvc.perform(post("/report/shared/exchange/backup")), 403);

        assertThat(exchange.resolve("deny/keep.txt")).hasContent("keep");
    }

    // ---- 設定にない領域：404 ----

    @Test
    void undefinedSharedOrRunSpaceIs404() throws Exception {
        expectProblem(mockMvc.perform(post("/ingest/shared/unknown/backup")), 404);
        expectProblem(mockMvc.perform(post("/batch/runs/func-batch/run-9/backup")), 404);
        expectProblem(mockMvc.perform(post("/report/runs/func-report/run-1/backup")), 404);
        assertThat(Files.exists(baseDirectory().resolve("runs/batch/run-9"))).isFalse();
    }

    // ---- 補助 ----

    /** 201 と、本文の退避先の形を確かめ、退避先（領域のルートからの相対パス）を返す。 */
    private static String backupCreated(ResultActions actions) throws Exception {
        MvcResult result = actions
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.backup").isString())
                .andReturn();
        String backup = JsonPath.read(result.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.backup");
        assertThat(backup).matches(BACKUP_PATTERN);
        return backup;
    }

    private static MockHttpServletRequestBuilder write(String url, byte[] body) {
        return put(url).contentType(MediaType.APPLICATION_OCTET_STREAM).content(body);
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static void writeRaw(Path file, String content) throws Exception {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    /**
     * 状態コードと、本文が {@code ProblemDetail} であることを確かめる。
     * あわせて、本文に基底ディレクトリ（一時ディレクトリ）のパスが含まれないことを確かめる。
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
