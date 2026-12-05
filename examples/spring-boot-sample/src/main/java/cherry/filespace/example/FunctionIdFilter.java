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

import cherry.filespace.ExecutionContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.ModelAndView;

/**
 * URL の接頭辞から機能ID を決め、リクエストの処理の間 {@link ExecutionContext#FUNCTION_ID} に束縛する（FR3、ADR-001）。
 *
 * <p>URL の先頭の 1 要素を接頭辞とし、{@link SampleProperties#prefixes()} の対応から機能ID を決める（例：{@code /ingest/...}
 * は {@code func-ingest}）。機能ID が決まれば、{@link ScopedValue#where} の中で後続の処理（コントローラと例外の変換）を呼ぶ。
 * {@code ScopedValue} の束縛は同じスレッドの中にだけ伝わるので、この事例は同期の処理に限る。
 *
 * <p>機能ID が決まらない（設定にない接頭辞、接頭辞のない URL）場合は、Spring の {@link HandlerExceptionResolver} に
 * 404 の例外を渡し、{@link ApiExceptionHandler} に {@code ProblemDetail} を作らせる（FR3.3、計画で決めること 4）。
 * こうすると、応答の本文の作り方をコントローラの例外と 1 か所で共有できる。
 *
 * <p><strong>認証はしない。</strong>実際のアプリでは、ここ（{@link #resolveFunctionId}）で、認証した利用者や呼び出し元から
 * 機能ID を決める。機能ID の決め方を差し替える場所は、このメソッドだけである（FR3.4）。
 */
@Component
public class FunctionIdFilter extends OncePerRequestFilter {

    private final SampleProperties properties;
    private final HandlerExceptionResolver exceptionResolver;

    /**
     * Filter を作る。
     *
     * @param properties 事例の設定（接頭辞と機能ID の対応）
     * @param exceptionResolver Spring MVC の例外の変換（{@code @RestControllerAdvice} を含む）
     */
    public FunctionIdFilter(
            SampleProperties properties,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) {
        this.properties = properties;
        this.exceptionResolver = exceptionResolver;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Optional<String> functionId = resolveFunctionId(request);
        if (functionId.isEmpty()) {
            rejectUnknownPrefix(request, response);
            return;
        }
        // ScopedValue.Carrier#call は 1 つのチェック例外の型しか通さないので、Exception として受けてから元の型で投げ直す。
        try {
            ScopedValue.where(ExecutionContext.FUNCTION_ID, functionId.get()).call(() -> {
                filterChain.doFilter(request, response);
                return Boolean.TRUE;
            });
        } catch (IOException | ServletException | RuntimeException e) {
            throw e;
        } catch (Exception e) {
            // FilterChain#doFilter はこれ以外のチェック例外を投げないので、ここには来ない。
            throw new ServletException("想定していない例外です", e);
        }
    }

    /**
     * リクエストから機能ID を決める。
     *
     * <p>この事例では、URL の先頭の 1 要素（接頭辞）を設定の対応表で引く。
     * 実際のアプリでは、ここを差し替えて、認証した利用者や呼び出し元から機能ID を決める（FR3.4）。
     *
     * @param request リクエスト
     * @return 機能ID。決まらなければ空
     */
    private Optional<String> resolveFunctionId(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        String rest = path.startsWith("/") ? path.substring(1) : path;
        int slash = rest.indexOf('/');
        String prefix = slash < 0 ? rest : rest.substring(0, slash);
        if (prefix.isEmpty()) {
            return Optional.empty();
        }
        return Optional.ofNullable(properties.prefixes().get(prefix));
    }

    /** 機能ID が決まらないリクエストを 404 にする。本文は {@link ApiExceptionHandler} が作る。 */
    private void rejectUnknownPrefix(HttpServletRequest request, HttpServletResponse response) throws IOException {
        ResponseStatusException notFound =
                new ResponseStatusException(HttpStatus.NOT_FOUND, "URL の接頭辞に対応する機能ID がありません");
        ModelAndView resolved = exceptionResolver.resolveException(request, response, null, notFound);
        if (resolved == null) {
            // 例外の変換が働かなかった場合も、404 は返す。
            response.sendError(HttpStatus.NOT_FOUND.value());
        }
    }
}
