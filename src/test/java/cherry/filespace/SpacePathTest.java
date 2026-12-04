package cherry.filespace;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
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

    /** FR2.7：予約接頭辞で「始まる」要素だけを拒否する。似た名前は受理する。 */
    @Test
    void allowsNamesSimilarToReservedPrefix() {
        assertEquals("x.filespace-tmp-a/.filespace-tmpa/.filespace",
                SPACE.path("x.filespace-tmp-a/.filespace-tmpa/.filespace").relativePath());
    }
}
