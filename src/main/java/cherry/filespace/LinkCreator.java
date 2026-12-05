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
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * ハードリンクの作成の差し替え口（FR2.2）。公開 API には出さない。
 *
 * <p>copy では、一時名に完成させたファイルを、最終名のハードリンクとして「無ければ作る」形で付け替える。
 * テストでは、{@link UnsupportedOperationException} や {@link java.nio.file.FileAlreadyExistsException} を
 * 投げる実装を渡して、ハードリンクを使えないファイルシステムや、付け替え直前の割り込みを模擬する。
 */
@FunctionalInterface
interface LinkCreator {

    /** {@link Files#createLink} を呼ぶ標準の実装。 */
    LinkCreator DEFAULT = Files::createLink;

    /**
     * existing を指すハードリンクを link に作る。link が既にあれば失敗する。
     *
     * @param link 作るリンク（最終名）
     * @param existing 既存のファイル（一時名）
     * @throws java.nio.file.FileAlreadyExistsException link が既にある場合
     * @throws UnsupportedOperationException ハードリンクに対応していない場合
     * @throws java.nio.file.FileSystemException ファイルシステムがハードリンクを拒否した場合など
     * @throws IOException そのほかの I/O エラー
     */
    void createLink(Path link, Path existing) throws IOException;
}
