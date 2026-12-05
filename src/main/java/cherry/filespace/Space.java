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
 * 操作対象となる論理的な領域（FR2）。
 *
 * <p>一時領域 {@link TempSpace} と機能ID領域 {@link FunctionSpace} の 2 種類がある。
 * 領域はハンドルにすぎず、操作の可否は {@link FileSpaceManager} が操作時に判定する。
 */
public sealed interface Space permits TempSpace, FunctionSpace {

    /**
     * 領域IDを返す。
     *
     * @return 領域ID
     */
    String id();

    /**
     * 領域ルートを表す {@link SpacePath} を返す。
     *
     * @return 領域ルート
     */
    SpacePath rootPath();

    /**
     * 領域ルートからの相対パスで {@link SpacePath} を作る。
     *
     * @param relativePath {@code /} 区切りの相対パス（空文字は領域ルート）
     * @return 領域内パス
     * @throws InvalidSpacePathException 相対パスが規則に違反する場合
     */
    SpacePath path(String relativePath);
}
