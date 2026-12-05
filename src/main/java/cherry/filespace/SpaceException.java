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

/**
 * ファイル操作基盤が投げる非チェック例外の共通基底クラス（FR7.1）。
 *
 * <p>実行時のファイル操作の失敗はすべてこの系統で表す。設定の不正（起動時の設定ミス）は
 * この系統ではなく {@link IllegalArgumentException} で表す（FR7.5）。
 */
public class SpaceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * メッセージを指定して例外を作る。
     *
     * @param message 詳細メッセージ
     */
    public SpaceException(String message) {
        super(message);
    }

    /**
     * メッセージと原因を指定して例外を作る。
     *
     * @param message 詳細メッセージ
     * @param cause 原因
     */
    public SpaceException(String message, Throwable cause) {
        super(message, cause);
    }
}
