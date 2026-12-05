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

package cherry.filespace.archunit;

import static cherry.filespace.archunit.FileSpaceArchRules.NO_DIRECT_FILE_ACCESS;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cherry.filespace.FileSpaceManager;
import cherry.filespace.archunit.samples.CallsToFile;
import cherry.filespace.archunit.samples.CallsToRealPath;
import cherry.filespace.archunit.samples.HasFileParameter;
import cherry.filespace.archunit.samples.UsesFileChannel;
import cherry.filespace.archunit.samples.UsesFileStream;
import cherry.filespace.archunit.samples.UsesFileSystemProvider;
import cherry.filespace.archunit.samples.UsesFileSystems;
import cherry.filespace.archunit.samples.UsesFiles;
import cherry.filespace.archunit.samples.UsesPathOnly;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.Location;
import com.tngtech.archunit.lang.EvaluationResult;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * 配る ArchUnit ルール {@link FileSpaceArchRules#NO_DIRECT_FILE_ACCESS} を確かめる。
 *
 * <p>main・testFixtures・test は同じパッケージ名を共有するので、パッケージ名では取り込まない。
 * クラスの場所（出力ディレクトリ）か、クラスそのもので絞る。サンプルは取り込むだけで、実行しない。
 */
class FileSpaceArchRulesTest {

    private static final String DESCRIPTION = "基盤（cherry.filespace）の外のクラスはファイル API を直接使ってはならない";

    /**
     * 違反用サンプルと、違反の詳細に現れるはずの API の名前。禁止する API の 5 つの分類（{@code Files}、{@code java.io} の
     * ファイル系、ファイルのチャネル、{@code Path} の禁止メソッド、ファイルシステムの入口）をすべて含む。
     */
    static Stream<Arguments> violatingSamples() {
        return Stream.of(
                Arguments.of(UsesFiles.class, "java.nio.file.Files"),
                Arguments.of(UsesFileStream.class, "java.io.FileInputStream"),
                Arguments.of(HasFileParameter.class, "java.io.File"),
                Arguments.of(UsesFileChannel.class, "java.nio.channels.FileChannel"),
                Arguments.of(CallsToFile.class, "java.nio.file.Path.toFile()"),
                Arguments.of(CallsToRealPath.class, "java.nio.file.Path.toRealPath("),
                Arguments.of(UsesFileSystems.class, "java.nio.file.FileSystems"),
                Arguments.of(UsesFileSystemProvider.class, "java.nio.file.spi.FileSystemProvider"));
    }

    /** 検出の確認：違反用サンプルごとに、違反が報告される。 */
    @ParameterizedTest
    @MethodSource("violatingSamples")
    void reportsViolation(Class<?> sample, String forbiddenApi) {
        EvaluationResult result = NO_DIRECT_FILE_ACCESS.evaluate(new ClassFileImporter().importClasses(sample));

        assertTrue(result.hasViolation(), sample.getName());
        String details = String.join("\n", result.getFailureReport().getDetails());
        assertTrue(details.contains(sample.getName()), details);
        assertTrue(details.contains(forbiddenApi), details);
    }

    /** 違反しないこと：Path.of と Path#resolve だけを使い、Path 型の引数を持つクラス。 */
    @Test
    void allowsPathOnly() {
        EvaluationResult result = NO_DIRECT_FILE_ACCESS.evaluate(
                new ClassFileImporter().importClasses(UsesPathOnly.class));

        assertFalse(result.hasViolation(), () -> String.join("\n", result.getFailureReport().getDetails()));
    }

    /** メッセージ：説明文、違反したクラスの名前、使った API の名前を含む。 */
    @Test
    void messageContainsDescriptionClassAndApi() {
        JavaClasses classes = new ClassFileImporter().importClasses(UsesFiles.class);

        AssertionError error = assertThrows(AssertionError.class, () -> NO_DIRECT_FILE_ACCESS.check(classes));

        String message = String.valueOf(error.getMessage());
        assertTrue(message.contains(DESCRIPTION), message);
        assertTrue(message.contains("cherry.filespace.archunit.samples.UsesFiles"), message);
        assertTrue(message.contains("java.nio.file.Files"), message);
    }

    /**
     * 回帰の見張り：本体（main）のクラスだけを取り込み、違反 0 件で合格する。
     *
     * <p>本体のクラスはすべて許可するパッケージにあるので、現時点では検査対象が 0 件である。
     * 基盤の外のパッケージが本体に加わったときの見張りである。
     */
    @Test
    void mainClassesHaveNoViolation() throws URISyntaxException {
        JavaClasses classes = importLocationOf(FileSpaceManager.class);

        assertFalse(classes.isEmpty());
        NO_DIRECT_FILE_ACCESS.check(classes);
    }

    /** ルールのクラス自身：testFixtures の出力のクラスだけを取り込み、違反 0 件である。 */
    @Test
    void ruleClassesHaveNoViolation() throws URISyntaxException {
        JavaClasses classes = importLocationOf(FileSpaceArchRules.class);

        assertTrue(classes.contain(FileSpaceArchRules.class));
        NO_DIRECT_FILE_ACCESS.check(classes);
    }

    /**
     * クラスの場所にあるクラスだけを取り込む。Gradle のテストでは、main と testFixtures は JAR として
     * クラスパスに載ることがあるので、出力ディレクトリと JAR の両方を扱う。
     */
    private static JavaClasses importLocationOf(Class<?> type) throws URISyntaxException {
        URI location = type.getProtectionDomain().getCodeSource().getLocation().toURI();
        if (location.getPath().endsWith(".jar")) {
            location = URI.create("jar:" + location + "!/");
        }
        return new ClassFileImporter().importLocations(List.of(Location.of(location)));
    }
}
