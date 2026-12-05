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

import java.io.IOException;
import java.util.Objects;

/**
 * ファイル操作中の I/O エラーを表す例外（FR7.4）。原因の {@link IOException} を必ず保持する。
 */
public class SpaceIoException extends SpaceException {

    private static final long serialVersionUID = 1L;

    /**
     * メッセージと原因の {@link IOException} を指定して例外を作る。
     *
     * @param message 詳細メッセージ
     * @param cause 原因の I/O 例外（null 不可）
     */
    public SpaceIoException(String message, IOException cause) {
        super(message, Objects.requireNonNull(cause, "cause"));
    }

    /**
     * 原因の I/O 例外を返す。
     *
     * @return 原因の {@link IOException}
     */
    @Override
    public synchronized IOException getCause() {
        // コンストラクタで null でない原因を渡しており、Throwable の原因は後から変えられないので、null にならない
        return (IOException) Objects.requireNonNull(super.getCause(), "cause");
    }
}
