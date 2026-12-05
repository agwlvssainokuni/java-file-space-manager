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

import cherry.filespace.ExecutionContext;
import cherry.filespace.SpaceAccessDeniedException;
import cherry.filespace.SpaceIoException;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;

/**
 * 例外の変換を、Spring を起動せずに単独で確かめる（FR5、ADR-005、FR6.1 の注）。
 *
 * <p>403 と「機能ID が束縛されていないときの 500」は、事例の URL からは起こしにくいので、
 * {@link ApiExceptionHandler} に基盤の例外を直接渡して確かめる。
 */
class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void accessDeniedIs403WhenFunctionIdIsBound() {
        ProblemDetail problem = ScopedValue.where(ExecutionContext.FUNCTION_ID, "func-ingest")
                .call(() -> handler.handleAccessDenied(new SpaceAccessDeniedException("自領域ではありません")));

        assertThat(problem.getStatus()).isEqualTo(403);
    }

    @Test
    void accessDeniedIs500WhenFunctionIdIsNotBound() {
        ProblemDetail problem = handler.handleAccessDenied(new SpaceAccessDeniedException("機能ID が束縛されていません"));

        assertThat(problem.getStatus()).isEqualTo(500);
    }

    @Test
    void otherIoFailureIs500WithoutCauseMessage() {
        String absolutePath = "/secret/base/app/functions/ingest/file.txt";
        ProblemDetail problem = handler.handleIo(
                new SpaceIoException("読み込みの上限を超えています", new IOException(absolutePath)));

        assertThat(problem.getStatus()).isEqualTo(500);
        assertThat(problem.getDetail()).doesNotContain(absolutePath);
    }

    @Test
    void unexpectedExceptionIs500WithoutMessage() {
        ProblemDetail problem = handler.handleOther(new IllegalStateException("/secret/path"));

        assertThat(problem.getStatus()).isEqualTo(500);
        assertThat(problem.getDetail()).doesNotContain("/secret/path");
    }
}
