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

/**
 * 領域の定義。
 *
 * @param id 領域ID。一時領域は {@link #TEMP_ID}、それ以外は機能ID
 * @param baseDirectory 基底ディレクトリ名
 * @param subPath 基底ディレクトリからのサブパス。空文字なら基底ディレクトリ自体が領域ルート
 * @param ephemeral 一時領域かどうか
 */
public record SpaceDefinition(String id, String baseDirectory, String subPath, boolean ephemeral) {

    /** 一時領域の領域ID。 */
    public static final String TEMP_ID = "@temp";

    /**
     * 入力を検証する。
     *
     * @param id 領域ID（null・空文字不可。一時領域なら {@link #TEMP_ID} でなければならない）
     * @param baseDirectory 基底ディレクトリ名（null・空文字不可）
     * @param subPath サブパス（null 不可。空文字以外は {@code SpacePath} の相対パスと同じ規則で検証する）
     * @param ephemeral 一時領域かどうか
     * @throws IllegalArgumentException 入力が不正な場合
     */
    public SpaceDefinition {
        if (id == null || id.isEmpty()) {
            throw new IllegalArgumentException("領域ID が空です");
        }
        if (baseDirectory == null || baseDirectory.isEmpty()) {
            throw new IllegalArgumentException("領域 " + id + " の基底ディレクトリ名が空です");
        }
        if (subPath == null) {
            throw new IllegalArgumentException("領域 " + id + " のサブパスが null です");
        }
        try {
            SpacePathSupport.validate(subPath);
        } catch (InvalidSpacePathException e) {
            throw new IllegalArgumentException("領域 " + id + " のサブパスが不正です: " + e.getMessage(), e);
        }
        if (ephemeral && !TEMP_ID.equals(id)) {
            throw new IllegalArgumentException("一時領域の ID は " + TEMP_ID + " でなければなりません: " + id);
        }
        if (!ephemeral && TEMP_ID.equals(id)) {
            throw new IllegalArgumentException(TEMP_ID + " は一時領域としてだけ定義できます");
        }
        if (!ephemeral && id.indexOf('/') >= 0) {
            throw new IllegalArgumentException("機能ID に / は使えません: " + id);
        }
    }

    /**
     * 一時領域（ID {@code @temp}）の定義を作る。
     *
     * @param baseDirectory 基底ディレクトリ名
     * @param subPath サブパス
     * @return 一時領域の定義
     */
    public static SpaceDefinition temp(String baseDirectory, String subPath) {
        return new SpaceDefinition(TEMP_ID, baseDirectory, subPath, true);
    }

    /**
     * 機能ID領域の定義を作る。
     *
     * @param functionId 機能ID
     * @param baseDirectory 基底ディレクトリ名
     * @param subPath サブパス（空文字なら基底ディレクトリ直下）
     * @return 機能ID領域の定義
     */
    public static SpaceDefinition function(String functionId, String baseDirectory, String subPath) {
        return new SpaceDefinition(functionId, baseDirectory, subPath, false);
    }
}
