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
import cherry.filespace.InvalidSpacePathException;
import cherry.filespace.SpaceAccessDeniedException;
import cherry.filespace.SpaceIoException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * 例外を、{@link ProblemDetail}（RFC 9457）の HTTP の応答に変える（FR5、ADR-005）。
 *
 * <p>状態コードは要件 FR5.1 の表のとおりに決める。
 * <ul>
 *   <li>{@link InvalidSpacePathException}（{@code ..} を含むパスなど）：400
 *   <li>{@link SpaceAccessDeniedException}：403。ただし機能ID が束縛されていなければ、Filter の作りの誤り
 *       （サーバ側の誤り）として 500（ADR-005）
 *   <li>{@link SpaceIoException}：原因の型で分ける。ファイルがない 404、既にある 409、ディレクトリでない 400、それ以外 500
 *   <li>許していない拡張子（{@code FileController} が投げる 400 の {@code ResponseStatusException}）と、
 *       設定にない接頭辞（{@link FunctionIdFilter} が渡す 404 の {@code ResponseStatusException}）：その状態コード
 *   <li>上の表にない例外：500
 * </ul>
 *
 * <p>Spring MVC の標準の例外（本文の読み込みの失敗、型の変換の失敗、対応するエンドポイントがない など）は、
 * 継承した {@link ResponseEntityExceptionHandler} が、それぞれの状態コードの {@code ProblemDetail} にする。
 *
 * <p><strong>本文に、ファイルの実際のパスや原因の例外のメッセージを出さない</strong>（FR5.2）。基盤の例外の原因
 * （{@code IOException}）のメッセージには絶対パスが入るためである。本文の説明（detail）は、ここで決めた定型の文だけにする。
 * 500 にした例外は、原因を調べられるようにサーバのログに残す。
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    /**
     * パスの規則違反を 400 にする。
     *
     * @param e 例外
     * @return 応答の本文
     */
    @ExceptionHandler(InvalidSpacePathException.class)
    public ProblemDetail handleInvalidPath(InvalidSpacePathException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "パスが規則に合いません");
    }

    /**
     * 権限違反を 403 にする。機能ID が束縛されていなければ 500 にする（ADR-005）。
     *
     * @param e 例外
     * @return 応答の本文
     */
    @ExceptionHandler(SpaceAccessDeniedException.class)
    public ProblemDetail handleAccessDenied(SpaceAccessDeniedException e) {
        if (!ExecutionContext.FUNCTION_ID.isBound()) {
            return internalError("機能ID が束縛されていない状態で基盤を呼びました", e);
        }
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "この操作は許可されていません");
    }

    /**
     * I/O の失敗を、原因の型で状態コードに分ける。
     *
     * @param e 例外
     * @return 応答の本文
     */
    @ExceptionHandler(SpaceIoException.class)
    public ProblemDetail handleIo(SpaceIoException e) {
        return switch (e.getCause()) {
            case NoSuchFileException _ -> ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "ファイルがありません");
            case FileAlreadyExistsException _ -> ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "ファイルが既にあります");
            case NotDirectoryException _ ->
                    ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "指定したパスはディレクトリではありません");
            default -> internalError("ファイルの操作に失敗しました", e);
        };
    }

    /**
     * 上の表にない例外を 500 にする。
     *
     * @param e 例外
     * @return 応答の本文
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleOther(Exception e) {
        return internalError("想定していない例外です", e);
    }

    /** 500 の本文を作る。原因はログにだけ残し、本文には定型の文だけを入れる。 */
    private ProblemDetail internalError(String logMessage, Exception e) {
        logger.error(logMessage, e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "サーバの内部で誤りが起きました");
    }
}
