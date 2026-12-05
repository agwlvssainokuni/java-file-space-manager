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
 * 領域内の相対パスが規則に違反したことを表す例外（FR7.2）。
 *
 * <p>{@code ..} や先頭 {@code /} を含むパス、自分自身の配下への copy / move などで投げる。
 */
public class InvalidSpacePathException extends SpaceException {

    private static final long serialVersionUID = 1L;

    /**
     * メッセージを指定して例外を作る。
     *
     * @param message 詳細メッセージ
     */
    public InvalidSpacePathException(String message) {
        super(message);
    }
}
