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
 * 実行領域の定義。実行（機能ID と実行識別名の組）ごとに 1 つ宣言する。
 *
 * <p>実行領域は、同じ機能ID の処理を並行に動かすとき、実行ごとに分けて使う永続の領域である。機能ID と実行識別名を
 * 束縛した処理だけが自領域として使え、同じ機能ID の別の実行は使えない。実行識別名を束縛しない処理（振り分け・準備）
 * は、その機能ID のすべての実行領域を自領域として使える。
 *
 * <p>ここでは定義の単体で決まる規則だけを検証する。機能ID が定義済みの機能ID か、組の重複、基底ディレクトリの存在、
 * 置き場所の重なりは、{@link FileSpacesConfig} の構築時に検証する。
 *
 * @param functionId 持ち主の機能ID
 * @param runName 実行識別名。機能ID ごとの名前で、{@code /} を含まない
 * @param baseDirectory 基底ディレクトリ名
 * @param subPath 基底ディレクトリからのサブパス。空文字なら基底ディレクトリ自体が領域ルート
 */
public record RunSpaceDefinition(String functionId, String runName, String baseDirectory, String subPath) {

    /**
     * 入力を検証する。
     *
     * @param functionId 持ち主の機能ID（null・空文字不可）
     * @param runName 実行識別名（null・空文字・{@code /} を含むものは不可）
     * @param baseDirectory 基底ディレクトリ名（null・空文字不可）
     * @param subPath サブパス（null 不可。空文字以外は {@link SpaceDefinition} と同じ規則で検証する）
     * @throws IllegalArgumentException 入力が不正な場合
     */
    public RunSpaceDefinition {
        if (functionId == null || functionId.isEmpty()) {
            throw new IllegalArgumentException("実行領域の機能ID が空です");
        }
        if (runName == null || runName.isEmpty()) {
            throw new IllegalArgumentException("実行領域の実行識別名が空です（機能ID: " + functionId + "）");
        }
        if (runName.indexOf('/') >= 0) {
            throw new IllegalArgumentException("実行領域の実行識別名に / は使えません: " + functionId + "/" + runName);
        }
        String label = "実行領域 " + functionId + "/" + runName;
        if (baseDirectory == null || baseDirectory.isEmpty()) {
            throw new IllegalArgumentException(label + " の基底ディレクトリ名が空です");
        }
        if (subPath == null) {
            throw new IllegalArgumentException(label + " のサブパスが null です");
        }
        try {
            SpacePathSupport.validate(subPath);
        } catch (InvalidSpacePathException e) {
            throw new IllegalArgumentException(label + " のサブパスが不正です: " + e.getMessage(), e);
        }
    }

    /**
     * 実行領域の ID（{@code <機能ID>/<実行識別名>}）を返す。
     *
     * @return 実行領域の ID
     */
    public String id() {
        return functionId + "/" + runName;
    }
}
