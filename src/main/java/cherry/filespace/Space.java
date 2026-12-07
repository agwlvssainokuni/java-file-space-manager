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
 * 操作対象となる論理的な領域。
 *
 * <p>次の 4 種類がある。
 * <ul>
 *   <li>一時領域 {@link TempSpace}：{@link FileSpaceManager} のインスタンスが払い出し、閉じると消える</li>
 *   <li>機能ID領域 {@link FunctionSpace}：機能ID ごとの永続の領域</li>
 *   <li>共用領域 {@link SharedSpace}：設定で許可した複数の機能ID が使える永続の領域</li>
 *   <li>実行領域 {@link RunSpace}：機能ID の実行（実行識別名）ごとの永続の領域</li>
 * </ul>
 * 領域はハンドルにすぎず、操作の可否は {@link FileSpaceManager} が操作時に判定する。
 */
public sealed interface Space permits TempSpace, FunctionSpace, SharedSpace, RunSpace {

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
