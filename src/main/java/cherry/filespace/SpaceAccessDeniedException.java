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
 * 操作が許可されないことを表す例外（FR7.3）。
 *
 * <p>権限違反（FR3）、シンボリックリンクなどによる領域外への到達（FR8）、領域ルートの削除・move、
 * 閉じたインスタンスの操作、未定義の機能IDの指定で投げる。
 */
public class SpaceAccessDeniedException extends SpaceException {

    private static final long serialVersionUID = 1L;

    /**
     * メッセージを指定して例外を作る。
     *
     * @param message 詳細メッセージ
     */
    public SpaceAccessDeniedException(String message) {
        super(message);
    }
}
