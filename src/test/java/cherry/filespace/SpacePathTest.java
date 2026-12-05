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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** FR1.1〜FR1.5：SpacePath の検証と操作。 */
class SpacePathTest {

    private static final FunctionSpace SPACE = new FunctionSpace("FUNC_INGEST");

    @Test
    void acceptsNormalRelativePath() {
        SpacePath path = SPACE.path("a/b/c");

        assertEquals("a/b/c", path.relativePath());
        assertEquals(SPACE, path.space());
        assertEquals("c", path.fileName());
        assertEquals("a/b", path.parent().orElseThrow().relativePath());
    }

    @Test
    void emptyStringIsRoot() {
        SpacePath root = SPACE.path("");

        assertEquals(SPACE.rootPath(), root);
        assertEquals("", root.fileName());
        assertTrue(root.parent().isEmpty());
    }

    @Test
    void parentOfSingleSegmentIsRoot() {
        assertEquals(SPACE.rootPath(), SPACE.path("a").parent().orElseThrow());
    }

    @Test
    void resolveJoinsChild() {
        assertEquals(SPACE.path("a/b/c"), SPACE.path("a").resolve("b/c"));
        assertEquals(SPACE.path("x"), SPACE.rootPath().resolve("x"));
        assertEquals(SPACE.path("a"), SPACE.path("a").resolve(""));
    }

    @ParameterizedTest
    @ValueSource(strings = {"..", "../b", "/a", "./a", "a/", "a//b", "a\\b"})
    void resolveValidatesChild(String child) {
        assertThrows(InvalidSpacePathException.class, () -> SPACE.path("a").resolve(child));
    }

    @Test
    void equalsAndHashCodeUseSpaceAndPath() {
        assertEquals(SPACE.path("a/b"), new FunctionSpace("FUNC_INGEST").path("a/b"));
        assertEquals(SPACE.path("a/b").hashCode(), new FunctionSpace("FUNC_INGEST").path("a/b").hashCode());
        assertNotEquals(SPACE.path("a/b"), new FunctionSpace("FUNC_OTHER").path("a/b"));
        assertNotEquals(SPACE.path("a/b"), new TempSpace("FUNC_INGEST").path("a/b"));
        assertNotEquals(SPACE.path("a/b"), SPACE.path("a/c"));
    }

    /** FR1 の受け入れ条件にある 7 つの拒否パターンに、補足のパターンと予約接頭辞のパターン（FR2.7）を加えたもの。 */
    @ParameterizedTest
    @ValueSource(strings = {"../a", "a/../b", "/a", "./a", "a//b", "a/", "a\\b",
            "..", ".", "a/..", "a/.", "/", "//", "a\0b",
            ".filespace-tmp-", ".filespace-tmp-x", "a/.filespace-tmp-x", ".filespace-tmp-x/a"})
    void rejectsInvalidPatterns(String relativePath) {
        assertThrows(InvalidSpacePathException.class, () -> SPACE.path(relativePath));
    }

    @Test
    void rejectsNull() {
        assertThrows(InvalidSpacePathException.class, () -> SPACE.path(null));
    }

    @Test
    void allowsDotsInsideNames() {
        assertEquals("a..b/.hidden/c...", SPACE.path("a..b/.hidden/c...").relativePath());
    }

    /** レビュー指摘 R-03：予約接頭辞の判定は大文字小文字を区別しない。 */
    @ParameterizedTest
    @ValueSource(strings = {".FILESPACE-TMP-x", ".Filespace-Tmp-x", "a/.FileSpace-tmp-x", ".fILESPACE-tMP-x/a"})
    void rejectsReservedPrefixIgnoringCase(String relativePath) {
        assertThrows(InvalidSpacePathException.class, () -> SPACE.path(relativePath));
        assertThrows(InvalidSpacePathException.class, () -> SPACE.rootPath().resolve(relativePath));
    }

    /** レビュー指摘 R-03：listFiles の除外と copy / move の送信元の検査が使う判定も、大文字小文字を区別しない。 */
    @Test
    void isReservedNameIgnoresCase() {
        assertTrue(SpacePathSupport.isReservedName(".filespace-tmp-x"));
        assertTrue(SpacePathSupport.isReservedName(".FILESPACE-TMP-x"));
        assertTrue(SpacePathSupport.isReservedName(".Filespace-Tmp-x"));
        assertFalse(SpacePathSupport.isReservedName(".FILESPACE-TMPx"));
        assertFalse(SpacePathSupport.isReservedName("x.FILESPACE-TMP-a"));
        assertFalse(SpacePathSupport.isReservedName(".filespace-tm"));
        assertFalse(SpacePathSupport.isReservedName(""));
    }

    /** FR2.7：予約接頭辞で「始まる」要素だけを拒否する。似た名前は受理する。 */
    @Test
    void allowsNamesSimilarToReservedPrefix() {
        assertEquals("x.filespace-tmp-a/.filespace-tmpa/.filespace",
                SPACE.path("x.filespace-tmp-a/.filespace-tmpa/.filespace").relativePath());
    }

    /**
     * bytes-extension-api FR1、FR2：要件 FR1 の表（領域ルート以外）のとおりの拡張子と、拡張子を除いた名前を返す。
     * 拡張子があるときは {@code baseName() + "." + extension()} が {@code fileName()} と等しい（FR2.2）。
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            report.csv     | csv | report
            archive.tar.gz | gz  | archive.tar
            IMAGE.PNG      | PNG | IMAGE
            README         | ''  | README
            .hidden        | ''  | .hidden
            .hidden.txt    | txt | .hidden
            a.             | ''  | a.
            c...           | ''  | c...
            a..b           | b   | a.
            dir/report.csv | csv | report
            """)
    void extensionAndBaseNameFollowTheRules(String relativePath, String extension, String baseName) {
        SpacePath path = SPACE.path(relativePath);

        assertEquals(extension, path.extension());
        assertEquals(baseName, path.baseName());
        if (extension.isEmpty()) {
            assertEquals(path.fileName(), path.baseName());
        } else {
            assertEquals(path.fileName(), path.baseName() + "." + path.extension());
        }
    }

    /** bytes-extension-api FR1.2、FR2：領域ルートでは、拡張子も拡張子を除いた名前も空文字。 */
    @Test
    void extensionAndBaseNameOfRootAreEmpty() {
        SpacePath root = SPACE.rootPath();

        assertEquals("", root.extension());
        assertEquals("", root.baseName());
    }
}
