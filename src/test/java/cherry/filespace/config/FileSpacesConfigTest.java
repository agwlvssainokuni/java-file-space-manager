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
import static cherry.filespace.config.TransferAction.MOVE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cherry.filespace.InvalidSpacePathException;
import cherry.filespace.TestConfigs;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 設定の組み立てと構築時の検証。 */
class FileSpacesConfigTest {

    private static final Path ROOT = Path.of("/data");

    @Test
    void buildsSpecConfig() {
        FileSpacesConfig config = TestConfigs.specConfig(ROOT);

        assertEquals(3, config.baseDirectories().size());
        assertEquals(4, config.spaces().size());
        assertEquals(3, config.transfers().size());
        assertEquals(SpaceDefinition.TEMP_ID, config.tempSpace().orElseThrow().id());
        assertEquals(Set.of(COPY), config.transfers().get(2).actions());
    }

    @Test
    void listsAreUnmodifiable() {
        List<TransferRule> rules = new ArrayList<>(TestConfigs.specTransfers());
        FileSpacesConfig config =
                new FileSpacesConfig(TestConfigs.baseDirectories(ROOT), TestConfigs.specSpaces(), rules);
        rules.clear();

        assertEquals(3, config.transfers().size());
        assertThrows(UnsupportedOperationException.class, () -> config.transfers().clear());
    }

    @Test
    void requiresAppBaseDirectory() {
        List<BaseDirectory> bases = List.of(new BaseDirectory("sftp-partner-a", ROOT.resolve("a")));
        List<SpaceDefinition> spaces = List.of(SpaceDefinition.function("F", "sftp-partner-a", ""));

        IllegalArgumentException e =
                assertThrows(IllegalArgumentException.class, () -> new FileSpacesConfig(bases, spaces, List.of()));
        assertTrue(e.getMessage().contains("app"));
    }

    @Test
    void rejectsDuplicateTempSpace() {
        List<SpaceDefinition> spaces = new ArrayList<>(TestConfigs.specSpaces());
        spaces.add(SpaceDefinition.temp("sftp-partner-a", "tmp2"));

        assertThrows(IllegalArgumentException.class,
                () -> new FileSpacesConfig(TestConfigs.baseDirectories(ROOT), spaces, List.of()));
    }

    @Test
    void rejectsUndefinedBaseDirectory() {
        List<SpaceDefinition> spaces = new ArrayList<>(TestConfigs.specSpaces());
        spaces.add(SpaceDefinition.function("FUNC_X", "no-such-base", "x"));

        assertThrows(IllegalArgumentException.class,
                () -> new FileSpacesConfig(TestConfigs.baseDirectories(ROOT), spaces, List.of()));
    }

    @Test
    void rejectsDuplicateSpaceId() {
        List<SpaceDefinition> spaces = new ArrayList<>(TestConfigs.specSpaces());
        spaces.add(SpaceDefinition.function(TestConfigs.FUNC_INGEST, "sftp-partner-b", "other"));

        assertThrows(IllegalArgumentException.class,
                () -> new FileSpacesConfig(TestConfigs.baseDirectories(ROOT), spaces, List.of()));
    }

    @Test
    void rejectsDuplicateBaseDirectoryName() {
        List<BaseDirectory> bases = new ArrayList<>(TestConfigs.baseDirectories(ROOT));
        bases.add(new BaseDirectory("app", ROOT.resolve("app2")));

        assertThrows(IllegalArgumentException.class,
                () -> new FileSpacesConfig(bases, TestConfigs.specSpaces(), List.of()));
    }

    @Test
    void rejectsRuleWithUndefinedSpaceId() {
        List<TransferRule> rules = List.of(TransferRule.of(TestConfigs.FUNC_INGEST, "FUNC_UNKNOWN", COPY));

        assertThrows(IllegalArgumentException.class,
                () -> new FileSpacesConfig(TestConfigs.baseDirectories(ROOT), TestConfigs.specSpaces(), rules));
    }

    /** 送信元に @temp を書いた許可ルールは、設定の構築時に拒否する。 */
    @Test
    void rejectsRuleWithTempAsSource() {
        List<TransferRule> rules = new ArrayList<>(TestConfigs.specTransfers());
        rules.add(TransferRule.of(SpaceDefinition.TEMP_ID, TestConfigs.FUNC_INGEST, COPY));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new FileSpacesConfig(TestConfigs.baseDirectories(ROOT), TestConfigs.specSpaces(), rules));
        assertTrue(e.getMessage().contains(SpaceDefinition.TEMP_ID));
    }

    /** 送信先に @temp を書いた許可ルールは、設定の構築時に拒否する。 */
    @Test
    void rejectsRuleWithTempAsTarget() {
        List<TransferRule> rules = new ArrayList<>(TestConfigs.specTransfers());
        rules.add(TransferRule.of(TestConfigs.FUNC_INGEST, SpaceDefinition.TEMP_ID, COPY, MOVE));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new FileSpacesConfig(TestConfigs.baseDirectories(ROOT), TestConfigs.specSpaces(), rules));
        assertTrue(e.getMessage().contains(SpaceDefinition.TEMP_ID));
    }

    @ParameterizedTest
    @ValueSource(strings = {"../escape", "a/../b", "/abs", "a//b", "a/", "./a", "a\\b"})
    void rejectsInvalidSubPath(String subPath) {
        assertThrows(IllegalArgumentException.class, () -> SpaceDefinition.function("F", "app", subPath));
    }

    @Test
    void rejectsOverlappingSpacesInSameBaseDirectory() {
        List<SpaceDefinition> nested = List.of(
                SpaceDefinition.function("F1", "app", "functions"),
                SpaceDefinition.function("F2", "app", "functions/F2"));
        List<SpaceDefinition> rootAndChild = List.of(
                SpaceDefinition.temp("app", "temp"),
                SpaceDefinition.function("F_ROOT", "app", ""));
        List<BaseDirectory> bases = List.of(new BaseDirectory("app", ROOT));

        assertThrows(IllegalArgumentException.class, () -> new FileSpacesConfig(bases, nested, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new FileSpacesConfig(bases, rootAndChild, List.of()));
    }

    @Test
    void allowsSiblingSpacesWithCommonNamePrefix() {
        List<SpaceDefinition> siblings = List.of(
                SpaceDefinition.function("F1", "app", "functions/F"),
                SpaceDefinition.function("F2", "app", "functions/F2"));
        List<BaseDirectory> bases = List.of(new BaseDirectory("app", ROOT));

        assertEquals(2, new FileSpacesConfig(bases, siblings, List.of()).spaces().size());
    }

    @Test
    void rejectsInconsistentTempDefinition() {
        assertThrows(IllegalArgumentException.class, () -> new SpaceDefinition("TEMP2", "app", "t", true));
        assertThrows(IllegalArgumentException.class,
                () -> new SpaceDefinition(SpaceDefinition.TEMP_ID, "app", "t", false));
    }

    @Test
    void rejectsEmptyRuleActions() {
        assertThrows(IllegalArgumentException.class, () -> new TransferRule("A", "B", Set.of()));
        assertThrows(IllegalArgumentException.class, () -> TransferRule.of("A", "B"));
    }

    /** BaseDirectory：name が null または空文字、path が null なら拒否する（仕様 4.1）。 */
    @Test
    void baseDirectoryRejectsNullAndEmpty() {
        assertThrows(IllegalArgumentException.class, () -> new BaseDirectory(null, ROOT));
        assertThrows(IllegalArgumentException.class, () -> new BaseDirectory("", ROOT));
        assertThrows(IllegalArgumentException.class, () -> new BaseDirectory("app", null));
    }

    /** SpaceDefinition：id・baseDirectory が null または空文字、subPath が null なら拒否する（仕様 4.1）。 */
    @Test
    void spaceDefinitionRejectsNullAndEmpty() {
        assertThrows(IllegalArgumentException.class, () -> new SpaceDefinition(null, "app", "f", false));
        assertThrows(IllegalArgumentException.class, () -> new SpaceDefinition("", "app", "f", false));
        assertThrows(IllegalArgumentException.class, () -> new SpaceDefinition("F", null, "f", false));
        assertThrows(IllegalArgumentException.class, () -> new SpaceDefinition("F", "", "f", false));
        assertThrows(IllegalArgumentException.class, () -> new SpaceDefinition("F", "app", null, false));
    }

    /** SpaceDefinition：機能ID領域の id に {@code /} を含めない。サブパスの空文字は受理する（仕様 4.1）。 */
    @Test
    void spaceDefinitionRejectsSlashInIdAndAcceptsEmptySubPath() {
        assertThrows(IllegalArgumentException.class, () -> SpaceDefinition.function("A/B", "app", "f"));
        assertEquals("", SpaceDefinition.function("F", "app", "").subPath());
    }

    /** SpaceDefinition：サブパスが 6.1 の規則に違反するときは、原因に InvalidSpacePathException を付ける（仕様 4.1）。 */
    @Test
    void invalidSubPathCarriesInvalidSpacePathCause() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> SpaceDefinition.function("F", "app", "a/../b"));
        assertInstanceOf(InvalidSpacePathException.class, e.getCause());
    }

    /** TransferRule：from・to が null または空文字、actions が null または null の要素を含むなら拒否する（仕様 4.1）。 */
    @Test
    void transferRuleRejectsNullAndEmpty() {
        Set<TransferAction> withNull = new HashSet<>();
        withNull.add(COPY);
        withNull.add(null);
        assertThrows(IllegalArgumentException.class, () -> new TransferRule(null, "B", Set.of(COPY)));
        assertThrows(IllegalArgumentException.class, () -> new TransferRule("", "B", Set.of(COPY)));
        assertThrows(IllegalArgumentException.class, () -> new TransferRule("A", null, Set.of(COPY)));
        assertThrows(IllegalArgumentException.class, () -> new TransferRule("A", "", Set.of(COPY)));
        assertThrows(IllegalArgumentException.class, () -> new TransferRule("A", "B", null));
        assertThrows(IllegalArgumentException.class, () -> new TransferRule("A", "B", withNull));
    }

    /** FileSpacesConfig：各リストが null、または null の要素を含むなら拒否する（仕様 4.2）。 */
    @Test
    void configRejectsNullListsAndNullElements() {
        List<BaseDirectory> bases = TestConfigs.baseDirectories(ROOT);
        List<SpaceDefinition> spaces = TestConfigs.specSpaces();
        List<TransferRule> rules = TestConfigs.specTransfers();
        assertThrows(IllegalArgumentException.class, () -> new FileSpacesConfig(null, spaces, rules));
        assertThrows(IllegalArgumentException.class, () -> new FileSpacesConfig(bases, null, rules));
        assertThrows(IllegalArgumentException.class, () -> new FileSpacesConfig(bases, spaces, null));
        assertThrows(IllegalArgumentException.class, () -> new FileSpacesConfig(bases, spaces, rules, null));
        assertThrows(IllegalArgumentException.class, () -> new FileSpacesConfig(withNull(bases), spaces, rules));
        assertThrows(IllegalArgumentException.class, () -> new FileSpacesConfig(bases, withNull(spaces), rules));
        assertThrows(IllegalArgumentException.class, () -> new FileSpacesConfig(bases, spaces, withNull(rules)));
        assertThrows(IllegalArgumentException.class,
                () -> new FileSpacesConfig(bases, spaces, rules, withNull(List.<SharedSpaceDefinition>of())));
    }

    /** baseDirectories()・spaces()・sharedSpaces() も、変更できないリストを返す（仕様 4.2）。 */
    @Test
    void everyListAccessorIsUnmodifiable() {
        List<BaseDirectory> bases = new ArrayList<>(TestConfigs.baseDirectories(ROOT));
        List<SpaceDefinition> spaces = new ArrayList<>(TestConfigs.specSpaces());
        FileSpacesConfig config = new FileSpacesConfig(bases, spaces, TestConfigs.specTransfers());
        bases.clear();
        spaces.clear();

        assertEquals(3, config.baseDirectories().size(), "渡したリストを変えても影響しない");
        assertEquals(4, config.spaces().size(), "渡したリストを変えても影響しない");
        assertThrows(UnsupportedOperationException.class, () -> config.baseDirectories().clear());
        assertThrows(UnsupportedOperationException.class, () -> config.spaces().clear());
        assertThrows(UnsupportedOperationException.class, () -> config.sharedSpaces().clear());
    }

    /** 要素の末尾に null を足した、変更できるリスト。 */
    private static <T> List<T> withNull(List<T> list) {
        List<T> copy = new ArrayList<>(list);
        copy.add(null);
        return copy;
    }

    @Test
    void ruleActionsAreCopied() {
        assertEquals(Set.of(COPY, MOVE), TransferRule.of("A", "B", MOVE, COPY).actions());
    }
}
