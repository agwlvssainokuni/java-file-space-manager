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

import static cherry.filespace.config.TransferAction.COPY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** shared-space BR1.1〜BR1.9：共用領域の定義と、設定の構築時の検証。 */
class SharedSpaceConfigTest {

    private static final Path ROOT = Path.of("/data");

    private static List<BaseDirectory> bases() {
        return List.of(new BaseDirectory("app", ROOT.resolve("app")),
                new BaseDirectory("partner", ROOT.resolve("partner")));
    }

    /** 機能ID a・b・c と一時領域。 */
    private static List<SpaceDefinition> spaces() {
        return List.of(
                SpaceDefinition.temp("app", "temp"),
                SpaceDefinition.function("a", "app", "functions/a"),
                SpaceDefinition.function("b", "app", "functions/b"),
                SpaceDefinition.function("c", "partner", ""));
    }

    private static SharedSpaceDefinition s1() {
        return new SharedSpaceDefinition("s1", "app", "shared/s1", Set.of("a", "b"));
    }

    private static SharedSpaceDefinition s2() {
        return new SharedSpaceDefinition("s2", "app", "shared/s2", Set.of("a"));
    }

    private static FileSpacesConfig config(List<TransferRule> rules, SharedSpaceDefinition... shared) {
        return new FileSpacesConfig(bases(), spaces(), rules, List.of(shared));
    }

    private static void assertRejected(SharedSpaceDefinition... shared) {
        assertThrows(IllegalArgumentException.class, () -> config(List.of(), shared));
    }

    // ---- 正しい設定 ----

    @Test
    void buildsConfigWithSharedSpaces() {
        FileSpacesConfig config = config(List.of(TransferRule.of("a", "c", COPY)), s1(), s2());

        assertEquals(List.of(s1(), s2()), config.sharedSpaces());
        assertThrows(UnsupportedOperationException.class, () -> config.sharedSpaces().clear());
    }

    /** BR1.9：3 引数のコンストラクタでは、共用領域なしの設定になる。 */
    @Test
    void threeArgConstructorHasNoSharedSpaces() {
        FileSpacesConfig config = new FileSpacesConfig(bases(), spaces(), List.of());

        assertTrue(config.sharedSpaces().isEmpty());
        assertEquals(new FileSpacesConfig(bases(), spaces(), List.of(), List.of()), config);
    }

    // ---- SharedSpaceDefinition（BR1.1〜BR1.3） ----

    /** BR1.1：空、/ を含む、@ で始まる ID は拒否する（@temp もここで拒否される）。 */
    @ParameterizedTest
    @ValueSource(strings = {"", "s/1", "/s1", "@s1", SpaceDefinition.TEMP_ID})
    void definitionRejectsInvalidId(String id) {
        assertThrows(IllegalArgumentException.class,
                () -> new SharedSpaceDefinition(id, "app", "shared", Set.of("a")));
    }

    @Test
    void definitionRejectsNullIdAndNullSet() {
        assertThrows(NullPointerException.class,
                () -> new SharedSpaceDefinition(null, "app", "shared", Set.of("a")));
        assertThrows(NullPointerException.class,
                () -> new SharedSpaceDefinition("s1", "app", "shared", null));
    }

    /** BR1.2：基底ディレクトリ名とサブパスは SpaceDefinition と同じ規則で検証する。 */
    @ParameterizedTest
    @ValueSource(strings = {"../escape", "a/../b", "/abs", "a//b", "a/", "./a", "a\\b", ".filespace-tmp-x"})
    void definitionRejectsInvalidSubPath(String subPath) {
        assertThrows(IllegalArgumentException.class,
                () -> new SharedSpaceDefinition("s1", "app", subPath, Set.of("a")));
    }

    @Test
    void definitionRejectsEmptyBaseDirectoryName() {
        assertThrows(IllegalArgumentException.class,
                () -> new SharedSpaceDefinition("s1", "", "shared", Set.of("a")));
    }

    /** BR1.3：空の集合と、null の要素を含む集合は拒否する。 */
    @Test
    void definitionRejectsEmptySetAndNullElement() {
        Set<String> withNull = new HashSet<>();
        withNull.add("a");
        withNull.add(null);

        assertThrows(IllegalArgumentException.class,
                () -> new SharedSpaceDefinition("s1", "app", "shared", Set.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new SharedSpaceDefinition("s1", "app", "shared", withNull));
    }

    /** BR1.3：集合は写しを不変で持つ。 */
    @Test
    void definitionCopiesFunctionIds() {
        Set<String> ids = new HashSet<>(Set.of("a", "b"));
        SharedSpaceDefinition definition = new SharedSpaceDefinition("s1", "app", "", ids);
        ids.clear();

        assertEquals(Set.of("a", "b"), definition.functionIds());
        assertThrows(UnsupportedOperationException.class, () -> definition.functionIds().clear());
    }

    // ---- FileSpacesConfig（BR1.4〜BR1.8） ----

    /** BR1.4：共用領域の ID は、機能ID・他の共用領域の ID と重ならない。 */
    @Test
    void rejectsSharedIdOverlappingOtherIds() {
        assertRejected(new SharedSpaceDefinition("a", "app", "shared/a", Set.of("b")));
        assertRejected(s1(), new SharedSpaceDefinition("s1", "partner", "other", Set.of("a")));
    }

    /** BR1.6：未定義の基底ディレクトリを参照する共用領域は拒否する。 */
    @Test
    void rejectsUndefinedBaseDirectory() {
        assertRejected(new SharedSpaceDefinition("s1", "no-such-base", "shared", Set.of("a")));
    }

    /** BR1.5：使ってよい機能ID は、一時領域でない定義の ID でなければならない。 */
    @ParameterizedTest
    @ValueSource(strings = {"unknown", SpaceDefinition.TEMP_ID, "s2"})
    void rejectsFunctionIdsThatAreNotDefinedFunctions(String functionId) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> config(List.of(), s2(),
                new SharedSpaceDefinition("s1", "app", "shared/s1", Set.of("a", functionId))));
        assertTrue(e.getMessage().contains(functionId));
    }

    /** BR1.7：同じ基底ディレクトリで、共用領域どうしが重なる定義は拒否する。 */
    @Test
    void rejectsOverlappingSharedSpaces() {
        assertRejected(s1(), new SharedSpaceDefinition("s2", "app", "shared/s1/inner", Set.of("a")));
        assertRejected(s1(), new SharedSpaceDefinition("s2", "app", "shared", Set.of("a")));
        assertRejected(s1(), new SharedSpaceDefinition("s2", "app", "shared/s1", Set.of("a")));
    }

    /** BR1.7：共用領域と機能ID・一時領域の領域が重なる定義は拒否する。名前の接頭辞が同じだけの兄弟は重ならない。 */
    @Test
    void rejectsSharedSpaceOverlappingFunctionOrTempSpace() {
        assertRejected(new SharedSpaceDefinition("s1", "app", "functions", Set.of("a")));
        assertRejected(new SharedSpaceDefinition("s1", "app", "temp/shared", Set.of("a")));
        assertRejected(new SharedSpaceDefinition("s1", "partner", "shared", Set.of("a")));

        FileSpacesConfig config = config(List.of(),
                new SharedSpaceDefinition("s1", "app", "functions-shared", Set.of("a")));
        assertEquals(1, config.sharedSpaces().size());
    }

    /** BR1.8：許可ルールの送信元・送信先に、共用領域の ID は書けない。 */
    @Test
    void rejectsRuleWithSharedId() {
        IllegalArgumentException asSource = assertThrows(IllegalArgumentException.class,
                () -> config(List.of(TransferRule.of("s1", "c", COPY)), s1()));
        IllegalArgumentException asTarget = assertThrows(IllegalArgumentException.class,
                () -> config(List.of(TransferRule.of("a", "s1", COPY)), s1()));

        assertTrue(asSource.getMessage().contains("共用領域"));
        assertTrue(asTarget.getMessage().contains("共用領域"));
    }

    @Test
    void rejectsNullSharedSpaceList() {
        List<SharedSpaceDefinition> withNull = new ArrayList<>();
        withNull.add(null);

        assertThrows(IllegalArgumentException.class,
                () -> new FileSpacesConfig(bases(), spaces(), List.of(), null));
        assertThrows(IllegalArgumentException.class,
                () -> new FileSpacesConfig(bases(), spaces(), List.of(), withNull));
    }
}
