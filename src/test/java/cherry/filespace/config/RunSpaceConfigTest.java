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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cherry.filespace.InvalidSpacePathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 実行領域の定義と、設定の構築時の検証。 */
class RunSpaceConfigTest {

    private static final Path ROOT = Path.of("/data");

    private static List<BaseDirectory> bases() {
        return List.of(new BaseDirectory("app", ROOT.resolve("app")),
                new BaseDirectory("partner", ROOT.resolve("partner")),
                new BaseDirectory("batch", ROOT.resolve("batch")));
    }

    /** 機能ID a・b・c と一時領域。 */
    private static List<SpaceDefinition> spaces() {
        return List.of(
                SpaceDefinition.temp("app", "temp"),
                SpaceDefinition.function("a", "app", "functions/a"),
                SpaceDefinition.function("b", "app", "functions/b"),
                SpaceDefinition.function("c", "partner", ""));
    }

    private static List<SharedSpaceDefinition> shared() {
        return List.of(new SharedSpaceDefinition("s1", "app", "shared/s1", Set.of("a", "b")));
    }

    private static RunSpaceDefinition r1() {
        return new RunSpaceDefinition("a", "r1", "app", "runs/a/r1");
    }

    private static RunSpaceDefinition r2() {
        return new RunSpaceDefinition("a", "r2", "app", "runs/a/r2");
    }

    private static FileSpacesConfig config(List<TransferRule> rules, RunSpaceDefinition... runs) {
        return new FileSpacesConfig(bases(), spaces(), rules, shared(), List.of(runs));
    }

    private static IllegalArgumentException assertRejected(RunSpaceDefinition... runs) {
        return assertThrows(IllegalArgumentException.class, () -> config(List.of(), runs));
    }

    // ---- 正しい設定 ----

    /** 同じ機能ID の実行領域を複数定義でき、一覧は変更できない。 */
    @Test
    void buildsConfigWithRunSpaces() {
        RunSpaceDefinition other = new RunSpaceDefinition("b", "r1", "app", "runs/b/r1");
        FileSpacesConfig config = config(List.of(TransferRule.of("a", "b", COPY)), r1(), r2(), other);

        assertEquals(List.of(r1(), r2(), other), config.runSpaces());
        assertThrows(UnsupportedOperationException.class, () -> config.runSpaces().clear());
        assertEquals("a/r1", r1().id());
    }

    /** 空のサブパス（基底ディレクトリ自体）も、ほかの領域と重ならなければ受理する。 */
    @Test
    void acceptsEmptySubPathOnUnusedBaseDirectory() {
        FileSpacesConfig config = config(List.of(), new RunSpaceDefinition("a", "r1", "batch", ""));

        assertEquals("", config.runSpaces().getFirst().subPath());
    }

    /** 4 引数・3 引数のコンストラクタでは、実行領域なしの設定になる。 */
    @Test
    void shorterConstructorsHaveNoRunSpaces() {
        FileSpacesConfig four = new FileSpacesConfig(bases(), spaces(), List.of(), shared());
        FileSpacesConfig three = new FileSpacesConfig(bases(), spaces(), List.of());

        assertTrue(four.runSpaces().isEmpty());
        assertTrue(three.runSpaces().isEmpty());
        assertEquals(new FileSpacesConfig(bases(), spaces(), List.of(), shared(), List.of()), four);
        assertEquals(new FileSpacesConfig(bases(), spaces(), List.of(), List.of(), List.of()), three);
    }

    // ---- RunSpaceDefinition ----

    /** 機能ID・実行識別名・基底ディレクトリ名の null と空文字は拒否する。 */
    @Test
    void definitionRejectsNullAndEmptyNames() {
        assertThrows(IllegalArgumentException.class, () -> new RunSpaceDefinition(null, "r1", "app", "runs"));
        assertThrows(IllegalArgumentException.class, () -> new RunSpaceDefinition("", "r1", "app", "runs"));
        assertThrows(IllegalArgumentException.class, () -> new RunSpaceDefinition("a", null, "app", "runs"));
        assertThrows(IllegalArgumentException.class, () -> new RunSpaceDefinition("a", "", "app", "runs"));
        assertThrows(IllegalArgumentException.class, () -> new RunSpaceDefinition("a", "r1", null, "runs"));
        assertThrows(IllegalArgumentException.class, () -> new RunSpaceDefinition("a", "r1", "", "runs"));
    }

    /** 実行識別名に / を含めない。 */
    @ParameterizedTest
    @ValueSource(strings = {"r/1", "/r1", "r1/"})
    void definitionRejectsSlashInRunName(String runName) {
        assertThrows(IllegalArgumentException.class, () -> new RunSpaceDefinition("a", runName, "app", "runs"));
    }

    /** サブパスの null は拒否し、規則に違反するサブパスは原因に InvalidSpacePathException を付けて拒否する。 */
    @ParameterizedTest
    @ValueSource(strings = {"../escape", "a/../b", "/abs", "a//b", "a/", "./a", "a\\b", ".filespace-tmp-x"})
    void definitionRejectsInvalidSubPath(String subPath) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new RunSpaceDefinition("a", "r1", "app", subPath));

        assertInstanceOf(InvalidSpacePathException.class, e.getCause());
        assertThrows(IllegalArgumentException.class, () -> new RunSpaceDefinition("a", "r1", "app", null));
    }

    // ---- FileSpacesConfig ----

    /** 機能ID は、一時領域でない領域定義の ID でなければならない。 */
    @ParameterizedTest
    @ValueSource(strings = {"unknown", SpaceDefinition.TEMP_ID, "s1"})
    void rejectsFunctionIdThatIsNotDefinedFunction(String functionId) {
        IllegalArgumentException e = assertRejected(new RunSpaceDefinition(functionId, "r1", "app", "runs/x"));

        assertTrue(e.getMessage().contains(functionId));
    }

    /** 同じ機能ID と実行識別名の組は 1 つだけ。別の機能ID の同じ実行識別名は受理する。 */
    @Test
    void rejectsDuplicatePair() {
        assertRejected(r1(), new RunSpaceDefinition("a", "r1", "partner", "runs"));

        FileSpacesConfig config = config(List.of(), r1(), new RunSpaceDefinition("b", "r1", "app", "runs/b/r1"));
        assertEquals(2, config.runSpaces().size());
    }

    @Test
    void rejectsUndefinedBaseDirectory() {
        assertRejected(new RunSpaceDefinition("a", "r1", "no-such-base", "runs"));
    }

    /** 実行領域どうしが同じ・祖先・子孫のサブパスになる定義は拒否する。名前の接頭辞が同じだけの兄弟は重ならない。 */
    @Test
    void rejectsOverlappingRunSpaces() {
        assertRejected(r1(), new RunSpaceDefinition("a", "r2", "app", "runs/a/r1"));
        assertRejected(r1(), new RunSpaceDefinition("a", "r2", "app", "runs/a"));
        assertRejected(r1(), new RunSpaceDefinition("a", "r2", "app", "runs/a/r1/inner"));
        assertRejected(r1(), new RunSpaceDefinition("b", "r1", "app", "runs/a/r1"));

        FileSpacesConfig config = config(List.of(), r1(), new RunSpaceDefinition("a", "r2", "app", "runs/a/r1x"));
        assertEquals(2, config.runSpaces().size());
    }

    /** 空のサブパスは、同じ基底ディレクトリのすべての領域の祖先とみなす。 */
    @Test
    void rejectsEmptySubPathOnUsedBaseDirectory() {
        assertRejected(new RunSpaceDefinition("a", "r1", "app", ""));
        assertRejected(new RunSpaceDefinition("a", "r1", "partner", ""));
        assertRejected(new RunSpaceDefinition("a", "r1", "batch", ""), new RunSpaceDefinition("a", "r2", "batch", "x"));
    }

    /** 実行領域と機能ID領域・一時領域・共用領域が重なる定義は拒否する。 */
    @Test
    void rejectsRunSpaceOverlappingOtherSpaces() {
        assertRejected(new RunSpaceDefinition("a", "r1", "app", "functions/a/runs/r1"));
        assertRejected(new RunSpaceDefinition("a", "r1", "app", "functions"));
        assertRejected(new RunSpaceDefinition("a", "r1", "app", "temp/r1"));
        assertRejected(new RunSpaceDefinition("a", "r1", "app", "shared/s1"));
        assertRejected(new RunSpaceDefinition("a", "r1", "app", "shared"));
        assertRejected(new RunSpaceDefinition("a", "r1", "partner", "runs"));
    }

    /** 一覧の null と null の要素は拒否する。 */
    @Test
    void rejectsNullRunSpaceList() {
        List<RunSpaceDefinition> withNull = new ArrayList<>();
        withNull.add(null);

        assertThrows(IllegalArgumentException.class,
                () -> new FileSpacesConfig(bases(), spaces(), List.of(), shared(), null));
        assertThrows(IllegalArgumentException.class,
                () -> new FileSpacesConfig(bases(), spaces(), List.of(), shared(), withNull));
    }

    /** 一覧は複製を持つ。渡した一覧を後で変えても設定は変わらない。 */
    @Test
    void copiesRunSpaceList() {
        List<RunSpaceDefinition> runs = new ArrayList<>(List.of(r1()));
        FileSpacesConfig config = new FileSpacesConfig(bases(), spaces(), List.of(), shared(), runs);
        runs.add(r2());

        assertEquals(List.of(r1()), config.runSpaces());
    }

    /** 許可ルールの送信元・送信先に実行領域の ID（機能ID/実行識別名）を書くと、未定義の領域ID として拒否する。 */
    @Test
    void rejectsRuleWithRunSpaceId() {
        IllegalArgumentException asSource = assertThrows(IllegalArgumentException.class,
                () -> config(List.of(TransferRule.of("a/r1", "b", COPY)), r1()));
        IllegalArgumentException asTarget = assertThrows(IllegalArgumentException.class,
                () -> config(List.of(TransferRule.of("b", "a/r1", COPY)), r1()));

        assertTrue(asSource.getMessage().contains("未定義の領域ID"));
        assertTrue(asSource.getMessage().contains("a/r1"));
        assertTrue(asTarget.getMessage().contains("未定義の領域ID"));
        assertTrue(asTarget.getMessage().contains("a/r1"));
    }
}
