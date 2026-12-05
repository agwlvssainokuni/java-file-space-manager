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

package cherry.filespace.config;

import java.nio.file.Path;

/**
 * 基底ディレクトリ（FR6.1）。アプリ単独用の {@code app} は必須で、連携用は任意個。
 *
 * @param name 基底ディレクトリ名（領域定義から参照する名前）
 * @param path 実際のディレクトリ。初期化時に存在していなければならない（FR6.6）
 */
public record BaseDirectory(String name, Path path) {

    /**
     * 入力を検証する。
     *
     * @param name 基底ディレクトリ名（null・空文字不可）
     * @param path 実際のディレクトリ（null 不可）
     * @throws IllegalArgumentException 名前が null または空の場合、パスが null の場合
     */
    public BaseDirectory {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("基底ディレクトリ名が空です");
        }
        if (path == null) {
            throw new IllegalArgumentException("基底ディレクトリ " + name + " のパスが null です");
        }
    }
}
