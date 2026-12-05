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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * ファイル操作基盤の設定全体（FR6）。Java コードで組み立て、構築時に検証する。
 *
 * <p>設定は不変で、アプリ全体で共有できる。不正な設定は {@link IllegalArgumentException} で拒否する（FR7.5）。
 * 検証内容は次のとおり。
 * <ul>
 *   <li>基底ディレクトリ {@code app} が必須（FR6.2）。基底ディレクトリ名の重複は不可</li>
 *   <li>一時領域 {@code @temp} は 1 つまで、領域ID の重複は不可（FR6.4）</li>
 *   <li>未定義の基底ディレクトリを参照する領域、未定義の領域IDを参照する許可ルールは不可（FR6.4）</li>
 *   <li>送信元または送信先に一時領域 {@code @temp} を書いた許可ルールは不可。一時領域は、許可判定では
 *       現在の機能IDの領域として扱うため、{@code @temp} のルールは意味を持たない</li>
 *   <li>同じ基底ディレクトリの中で、ある領域のルートが別の領域のルートの配下（または同じ）になる定義は不可。
 *       領域どうしが重なると、一方の領域の操作で他方の領域に到達できてしまうため</li>
 * </ul>
 *
 * @param baseDirectories 基底ディレクトリ
 * @param spaces 領域の定義
 * @param transfers 明示の許可ルール（機能ID領域どうし）
 */
public record FileSpacesConfig(
        List<BaseDirectory> baseDirectories,
        List<SpaceDefinition> spaces,
        List<TransferRule> transfers
) {

    /** 必須の、アプリ単独用の基底ディレクトリ名。 */
    public static final String APP_BASE_DIRECTORY = "app";

    /**
     * 入力を検証し、リストを変更不可にする。
     *
     * @param baseDirectories 基底ディレクトリ（null 不可）
     * @param spaces 領域の定義（null 不可）
     * @param transfers 明示の許可ルール（null 不可。空でよい）
     * @throws IllegalArgumentException 設定が不正な場合
     */
    public FileSpacesConfig {
        baseDirectories = copy(baseDirectories, "基底ディレクトリ");
        spaces = copy(spaces, "領域");
        transfers = copy(transfers, "許可ルール");

        Set<String> baseNames = new HashSet<>();
        for (BaseDirectory base : baseDirectories) {
            if (!baseNames.add(base.name())) {
                throw new IllegalArgumentException("基底ディレクトリ名が重複しています: " + base.name());
            }
        }
        if (!baseNames.contains(APP_BASE_DIRECTORY)) {
            throw new IllegalArgumentException("基底ディレクトリ " + APP_BASE_DIRECTORY + " は必須です");
        }

        Set<String> spaceIds = new HashSet<>();
        Map<String, List<SpaceDefinition>> byBase = new HashMap<>();
        for (SpaceDefinition space : spaces) {
            if (!spaceIds.add(space.id())) {
                if (space.ephemeral()) {
                    throw new IllegalArgumentException("一時領域 " + SpaceDefinition.TEMP_ID + " は 1 つだけ定義できます");
                }
                throw new IllegalArgumentException("領域ID が重複しています: " + space.id());
            }
            if (!baseNames.contains(space.baseDirectory())) {
                throw new IllegalArgumentException(
                        "領域 " + space.id() + " が未定義の基底ディレクトリを参照しています: " + space.baseDirectory());
            }
            byBase.computeIfAbsent(space.baseDirectory(), k -> new ArrayList<>()).add(space);
        }
        for (List<SpaceDefinition> sameBase : byBase.values()) {
            checkNoOverlap(sameBase);
        }

        for (TransferRule rule : transfers) {
            if (SpaceDefinition.TEMP_ID.equals(rule.from()) || SpaceDefinition.TEMP_ID.equals(rule.to())) {
                throw new IllegalArgumentException("許可ルールに一時領域 " + SpaceDefinition.TEMP_ID
                        + " は書けません（一時領域は現在の機能IDとして判定します）: " + rule.from() + " -> " + rule.to());
            }
            if (!spaceIds.contains(rule.from())) {
                throw new IllegalArgumentException("許可ルールが未定義の領域ID を参照しています: " + rule.from());
            }
            if (!spaceIds.contains(rule.to())) {
                throw new IllegalArgumentException("許可ルールが未定義の領域ID を参照しています: " + rule.to());
            }
        }
    }

    /**
     * 一時領域の定義を返す。
     *
     * @return 一時領域の定義（定義されていなければ空）
     */
    public Optional<SpaceDefinition> tempSpace() {
        return spaces.stream().filter(SpaceDefinition::ephemeral).findFirst();
    }

    private static <T> List<T> copy(List<T> list, String label) {
        if (list == null) {
            throw new IllegalArgumentException(label + "のリストが null です");
        }
        if (list.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(label + "のリストに null が含まれています");
        }
        return List.copyOf(list);
    }

    private static void checkNoOverlap(List<SpaceDefinition> sameBase) {
        for (int i = 0; i < sameBase.size(); i++) {
            for (int j = i + 1; j < sameBase.size(); j++) {
                SpaceDefinition a = sameBase.get(i);
                SpaceDefinition b = sameBase.get(j);
                if (isPrefix(a.subPath(), b.subPath()) || isPrefix(b.subPath(), a.subPath())) {
                    throw new IllegalArgumentException(
                            "領域 " + a.id() + " と " + b.id() + " のルートが重なっています（基底ディレクトリ "
                                    + a.baseDirectory() + "）");
                }
            }
        }
    }

    /** 要素単位で、prefix が path と同じか path の祖先であるかを返す。 */
    private static boolean isPrefix(String prefix, String path) {
        if (prefix.isEmpty()) {
            return true;
        }
        List<String> p = Arrays.asList(prefix.split("/"));
        List<String> q = path.isEmpty() ? List.of() : Arrays.asList(path.split("/"));
        return q.size() >= p.size() && q.subList(0, p.size()).equals(p);
    }
}
