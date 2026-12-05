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

import java.util.Objects;

/**
 * {@link FileSpaceManager#listFiles(SpacePath)} の返却要素（FR4.1）。
 *
 * @param path 要素の領域内パス
 * @param type 種別
 * @param size バイト数（ディレクトリは 0）
 */
public record SpaceEntry(
        SpacePath path,
        EntryType type,
        long size
) {

    /**
     * 入力を検証する。
     *
     * @param path 要素の領域内パス（null 不可）
     * @param type 種別（null 不可）
     * @param size バイト数（負数不可）
     */
    public SpaceEntry {
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(type, "type");
        if (size < 0) {
            throw new IllegalArgumentException("size が負です: " + size);
        }
    }

    /** 要素の種別。 */
    public enum EntryType {
        /** 通常のファイル。 */
        FILE,
        /** ディレクトリ。 */
        DIRECTORY
    }
}
