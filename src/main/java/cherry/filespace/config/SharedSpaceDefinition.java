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

import cherry.filespace.InvalidSpacePathException;
import cherry.filespace.SpacePathSupport;
import java.util.Objects;
import java.util.Set;

/**
 * 共用領域の定義（shared-space FR1.1）。
 *
 * <p>共用領域は、{@code functionIds} に挙げた機能ID の処理が、自分の機能ID領域と同じように読み書きできる領域である。
 * 挙げていない機能ID と、機能ID が束縛されていない処理は、一覧を含めて一切使えない。
 *
 * <p>共用領域の中では、ファイルの持ち主を区別しない。使ってよい機能ID は、他の機能ID が置いたファイルも上書き・削除
 * できる（BR4.6）。
 *
 * <p>ここでは定義の単体で決まる規則だけを検証する。ID の重複、基底ディレクトリの存在、使ってよい機能ID が定義済みの
 * 機能ID か、置き場所の重なりは、{@link FileSpacesConfig} の構築時に検証する。
 *
 * @param id 共用領域の ID。機能ID・{@code @temp} と同じ名前空間に置く
 * @param baseDirectory 基底ディレクトリ名
 * @param subPath 基底ディレクトリからのサブパス。空文字なら基底ディレクトリ自体が領域ルート
 * @param functionIds 使ってよい機能ID の集合（1 つ以上。不変）
 */
public record SharedSpaceDefinition(String id, String baseDirectory, String subPath, Set<String> functionIds) {

    /**
     * 入力を検証し、集合を変更不可にする。
     *
     * @param id 共用領域の ID（null 不可。空文字・{@code /} を含むもの・{@code @} で始まるものは不可。BR1.1）
     * @param baseDirectory 基底ディレクトリ名（null・空文字不可。BR1.2）
     * @param subPath サブパス（null 不可。空文字以外は {@link SpaceDefinition} と同じ規則で検証する。BR1.2）
     * @param functionIds 使ってよい機能ID の集合（null 不可。空・null の要素を含むものは不可。BR1.3）
     * @throws NullPointerException {@code id} または {@code functionIds} が null の場合
     * @throws IllegalArgumentException 入力が不正な場合
     */
    public SharedSpaceDefinition {
        Objects.requireNonNull(id, "id");
        if (id.isEmpty()) {
            throw new IllegalArgumentException("共用領域の ID が空です");
        }
        if (id.indexOf('/') >= 0) {
            throw new IllegalArgumentException("共用領域の ID に / は使えません: " + id);
        }
        if (id.startsWith("@")) {
            throw new IllegalArgumentException("共用領域の ID は @ で始められません（@ は特別な ID のために予約）: " + id);
        }
        if (baseDirectory == null || baseDirectory.isEmpty()) {
            throw new IllegalArgumentException("共用領域 " + id + " の基底ディレクトリ名が空です");
        }
        if (subPath == null) {
            throw new IllegalArgumentException("共用領域 " + id + " のサブパスが null です");
        }
        try {
            SpacePathSupport.validate(subPath);
        } catch (InvalidSpacePathException e) {
            throw new IllegalArgumentException("共用領域 " + id + " のサブパスが不正です: " + e.getMessage(), e);
        }
        Objects.requireNonNull(functionIds, "functionIds");
        if (functionIds.isEmpty()) {
            throw new IllegalArgumentException("共用領域 " + id + " の使ってよい機能ID が空です");
        }
        // Set.copyOf は null の要素に NullPointerException を投げるので、先に 1 つずつ見る（BR1.3）
        for (String functionId : functionIds) {
            if (functionId == null) {
                throw new IllegalArgumentException("共用領域 " + id + " の使ってよい機能ID に null が含まれています");
            }
        }
        functionIds = Set.copyOf(functionIds);
    }
}
