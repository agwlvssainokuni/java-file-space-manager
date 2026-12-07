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
 * ファイル操作基盤の設定全体。Java コードで組み立て、構築時に検証する。
 *
 * <p>設定は不変で、アプリ全体で共有できる。不正な設定は {@link IllegalArgumentException} で拒否する。
 * 検証内容は次のとおり。
 * <ul>
 *   <li>基底ディレクトリ {@code app} が必須。基底ディレクトリ名の重複は不可</li>
 *   <li>一時領域 {@code @temp} は 1 つまで、領域ID の重複は不可</li>
 *   <li>未定義の基底ディレクトリを参照する領域、未定義の領域IDを参照する許可ルールは不可</li>
 *   <li>送信元または送信先に一時領域 {@code @temp} を書いた許可ルールは不可。一時領域は、許可判定では
 *       現在の機能IDの領域として扱うため、{@code @temp} のルールは意味を持たない</li>
 *   <li>同じ基底ディレクトリの中で、ある領域のルートが別の領域のルートの配下（または同じ）になる定義は不可。
 *       領域どうしが重なると、一方の領域の操作で他方の領域に到達できてしまうため。共用領域も対象にする</li>
 *   <li>共用領域の ID は、機能ID・{@code @temp}・他の共用領域の ID と重なってはならない</li>
 *   <li>共用領域の使ってよい機能ID は、どれも定義済みの機能ID（一時領域でない領域の定義の ID）でなければならない。
 *       未定義の ID、{@code @temp}、共用領域の ID は不可</li>
 *   <li>未定義の基底ディレクトリを参照する共用領域は不可</li>
 *   <li>送信元または送信先に共用領域の ID を書いた許可ルールは不可。共用領域は、許可判定では
 *       現在の機能IDの領域として扱うため、共用領域の ID のルールは意味を持たない</li>
 *   <li>実行領域の機能ID は、定義済みの機能ID（一時領域でない領域の定義の ID）でなければならない。
 *       未定義の ID、{@code @temp}、共用領域の ID は不可</li>
 *   <li>実行領域の機能ID と実行識別名の組の重複は不可。未定義の基底ディレクトリを参照する実行領域は不可</li>
 *   <li>実行領域も、同じ基底ディレクトリの重なりの検査の対象にする（ほかの実行領域を含むすべての領域と比べる）</li>
 * </ul>
 *
 * <p>許可ルールには実行領域の ID（{@code <機能ID>/<実行識別名>}）は書けない。実行領域の ID は領域の定義の ID では
 * ないので、未定義の領域ID として拒否する。ほかの機能ID の実行領域は、許可判定では持ち主の機能ID の領域として扱う。
 *
 * <p>正準コンストラクタは、要素 {@code runSpaces} を含む 5 引数である。実行領域を使わない設定は 4 引数の、
 * 共用領域も使わない設定は 3 引数のコンストラクタでも作れる。
 *
 * @param baseDirectories 基底ディレクトリ
 * @param spaces 領域の定義
 * @param transfers 明示の許可ルール（機能ID領域どうし）
 * @param sharedSpaces 共用領域の定義
 * @param runSpaces 実行領域の定義
 */
public record FileSpacesConfig(
        List<BaseDirectory> baseDirectories,
        List<SpaceDefinition> spaces,
        List<TransferRule> transfers,
        List<SharedSpaceDefinition> sharedSpaces,
        List<RunSpaceDefinition> runSpaces
) {

    /** 必須の、アプリ単独用の基底ディレクトリ名。 */
    public static final String APP_BASE_DIRECTORY = "app";

    /**
     * 入力を検証し、リストを変更不可にする。
     *
     * @param baseDirectories 基底ディレクトリ（null 不可）
     * @param spaces 領域の定義（null 不可）
     * @param transfers 明示の許可ルール（null 不可。空でよい）
     * @param sharedSpaces 共用領域の定義（null 不可。空でよい）
     * @param runSpaces 実行領域の定義（null 不可。空でよい）
     * @throws IllegalArgumentException 設定が不正な場合
     */
    public FileSpacesConfig {
        baseDirectories = copy(baseDirectories, "基底ディレクトリ");
        spaces = copy(spaces, "領域");
        transfers = copy(transfers, "許可ルール");
        sharedSpaces = copy(sharedSpaces, "共用領域");
        runSpaces = copy(runSpaces, "実行領域");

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
        Set<String> functionIds = new HashSet<>();
        Map<String, List<Placement>> byBase = new HashMap<>();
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
            if (!space.ephemeral()) {
                functionIds.add(space.id());
            }
            byBase.computeIfAbsent(space.baseDirectory(), k -> new ArrayList<>())
                    .add(new Placement(space.id(), space.baseDirectory(), space.subPath()));
        }

        Set<String> sharedIds = new HashSet<>();
        for (SharedSpaceDefinition shared : sharedSpaces) {
            // 領域の ID は 1 つの名前空間（機能ID、@temp、共用領域の ID）
            if (spaceIds.contains(shared.id()) || !sharedIds.add(shared.id())) {
                throw new IllegalArgumentException("領域ID が重複しています: " + shared.id());
            }
            // 共用領域が参照する基底ディレクトリは定義済みでなければならない
            if (!baseNames.contains(shared.baseDirectory())) {
                throw new IllegalArgumentException("共用領域 " + shared.id() + " が未定義の基底ディレクトリを参照しています: "
                        + shared.baseDirectory());
            }
            // 未定義の ID、@temp、共用領域の ID は、どれも functionIds にないのでここで拒否される
            for (String functionId : shared.functionIds()) {
                if (!functionIds.contains(functionId)) {
                    throw new IllegalArgumentException("共用領域 " + shared.id()
                            + " の使ってよい機能ID が、定義済みの機能ID ではありません: " + functionId);
                }
            }
            // 共用領域も、同じ基底ディレクトリの重なりの検査に加える
            byBase.computeIfAbsent(shared.baseDirectory(), k -> new ArrayList<>())
                    .add(new Placement(shared.id(), shared.baseDirectory(), shared.subPath()));
        }

        Set<String> runIds = new HashSet<>();
        for (RunSpaceDefinition run : runSpaces) {
            // 未定義の ID、@temp、共用領域の ID は、どれも functionIds にないのでここで拒否される
            if (!functionIds.contains(run.functionId())) {
                throw new IllegalArgumentException(
                        "実行領域 " + run.id() + " の機能ID が、定義済みの機能ID ではありません: " + run.functionId());
            }
            // 実行識別名は / を含まないので、ID の重複は組の重複と同じ
            if (!runIds.add(run.id())) {
                throw new IllegalArgumentException("実行領域の機能ID と実行識別名の組が重複しています: " + run.id());
            }
            if (!baseNames.contains(run.baseDirectory())) {
                throw new IllegalArgumentException(
                        "実行領域 " + run.id() + " が未定義の基底ディレクトリを参照しています: " + run.baseDirectory());
            }
            // 実行領域も、同じ基底ディレクトリの重なりの検査に加える
            byBase.computeIfAbsent(run.baseDirectory(), k -> new ArrayList<>())
                    .add(new Placement(run.id(), run.baseDirectory(), run.subPath()));
        }
        for (List<Placement> sameBase : byBase.values()) {
            checkNoOverlap(sameBase);
        }

        for (TransferRule rule : transfers) {
            if (SpaceDefinition.TEMP_ID.equals(rule.from()) || SpaceDefinition.TEMP_ID.equals(rule.to())) {
                throw new IllegalArgumentException("許可ルールに一時領域 " + SpaceDefinition.TEMP_ID
                        + " は書けません（一時領域は現在の機能IDとして判定します）: " + rule.from() + " -> " + rule.to());
            }
            // 共用領域も、許可判定では現在の機能IDとして扱う
            if (sharedIds.contains(rule.from()) || sharedIds.contains(rule.to())) {
                throw new IllegalArgumentException("許可ルールに共用領域の ID は書けません（共用領域は現在の機能IDとして"
                        + "判定します）: " + rule.from() + " -> " + rule.to());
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
     * 実行領域なしの設定を作る。{@code runSpaces} を空にして、5 引数のコンストラクタと同じ検証を行う。
     *
     * @param baseDirectories 基底ディレクトリ（null 不可）
     * @param spaces 領域の定義（null 不可）
     * @param transfers 明示の許可ルール（null 不可。空でよい）
     * @param sharedSpaces 共用領域の定義（null 不可。空でよい）
     * @throws IllegalArgumentException 設定が不正な場合
     */
    public FileSpacesConfig(List<BaseDirectory> baseDirectories, List<SpaceDefinition> spaces,
            List<TransferRule> transfers, List<SharedSpaceDefinition> sharedSpaces) {
        this(baseDirectories, spaces, transfers, sharedSpaces, List.of());
    }

    /**
     * 共用領域と実行領域なしの設定を作る。{@code sharedSpaces} と {@code runSpaces} を空にして、5 引数の
     * コンストラクタと同じ検証を行う。
     *
     * @param baseDirectories 基底ディレクトリ（null 不可）
     * @param spaces 領域の定義（null 不可）
     * @param transfers 明示の許可ルール（null 不可。空でよい）
     * @throws IllegalArgumentException 設定が不正な場合
     */
    public FileSpacesConfig(List<BaseDirectory> baseDirectories, List<SpaceDefinition> spaces,
            List<TransferRule> transfers) {
        this(baseDirectories, spaces, transfers, List.of(), List.of());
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

    /**
     * 重なりの検査の対象（領域・共用領域・実行領域の定義に共通する、ID と置き場所）。公開しない。
     *
     * @param id 領域ID、共用領域の ID、または実行領域の ID
     * @param baseDirectory 基底ディレクトリ名
     * @param subPath サブパス
     */
    private record Placement(String id, String baseDirectory, String subPath) {
    }

    private static void checkNoOverlap(List<Placement> sameBase) {
        for (int i = 0; i < sameBase.size(); i++) {
            for (int j = i + 1; j < sameBase.size(); j++) {
                Placement a = sameBase.get(i);
                Placement b = sameBase.get(j);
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
