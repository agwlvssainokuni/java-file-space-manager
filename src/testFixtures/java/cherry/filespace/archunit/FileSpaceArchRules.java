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

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import com.tngtech.archunit.lang.ArchRule;
import java.util.Set;

/**
 * 利用側のアプリに配る ArchUnit ルール（FR4.1〜FR4.3）。
 *
 * <p>このクラス自身はファイル API を使わない（BR4.8）。禁止する型は、クラスリテラルではなく完全修飾名で指定する。
 * クラスリテラルも、ArchUnit では依存として数えるためである。
 */
public final class FileSpaceArchRules {

    /** ファイル API を使ってよい基盤のパッケージ（完全一致。サブパッケージは含まない。BR4.2）。 */
    private static final String[] ALLOWED_PACKAGES = {"cherry.filespace", "cherry.filespace.config"};

    /** 依存を禁止する型（BR4.3）。呼び出し、生成、フィールドの参照、引数・戻り値・フィールドの型、継承を含む。 */
    private static final Set<String> FORBIDDEN_TYPES = Set.of(
            "java.nio.file.Files",
            "java.io.File",
            "java.io.FileInputStream",
            "java.io.FileOutputStream",
            "java.io.FileReader",
            "java.io.FileWriter",
            "java.io.RandomAccessFile",
            "java.nio.channels.FileChannel",
            "java.nio.channels.AsynchronousFileChannel",
            "java.nio.file.FileSystems",
            "java.nio.file.spi.FileSystemProvider");

    /** 呼び出しを禁止する {@code java.nio.file.Path} のメソッド（BR4.3）。ほかの {@code Path} のメソッドは許可する（BR4.4）。 */
    private static final String PATH_TYPE = "java.nio.file.Path";
    private static final Set<String> FORBIDDEN_PATH_METHODS = Set.of("toFile", "toRealPath");

    private static final DescribedPredicate<JavaClass> FORBIDDEN_TYPE = DescribedPredicate.describe(
            "ファイル API の型 " + FORBIDDEN_TYPES.stream().sorted().toList(),
            javaClass -> FORBIDDEN_TYPES.contains(javaClass.getName()));

    private static final DescribedPredicate<JavaMethodCall> FORBIDDEN_PATH_CALL = DescribedPredicate.describe(
            "Path#toFile または Path#toRealPath",
            call -> call.getTargetOwner().getName().equals(PATH_TYPE)
                    && FORBIDDEN_PATH_METHODS.contains(call.getName()));

    /**
     * 基盤（{@code cherry.filespace}、{@code cherry.filespace.config}）の外のクラスが、ファイル API を直接使うことを禁止する。
     *
     * <p>違反したときのメッセージには、ルールの説明文、違反したクラスの名前、使った API の名前が含まれる（BR4.5）。
     * 検査対象が 0 件でも失敗しない（BR4.6）。
     *
     * <pre>{@code
     * @AnalyzeClasses(packages = "com.example.app", importOptions = ImportOption.DoNotIncludeTests.class)
     * class FileAccessArchTest {
     *     @ArchTest
     *     static final ArchRule noDirectFileAccess = FileSpaceArchRules.NO_DIRECT_FILE_ACCESS;
     * }
     * }</pre>
     */
    public static final ArchRule NO_DIRECT_FILE_ACCESS = noClasses()
            .that().resideOutsideOfPackages(ALLOWED_PACKAGES)
            .should().dependOnClassesThat(FORBIDDEN_TYPE)
            .orShould().callMethodWhere(FORBIDDEN_PATH_CALL)
            .as("基盤（cherry.filespace）の外のクラスはファイル API を直接使ってはならない")
            .because("ファイルの操作を基盤の領域に限り、パスのトラバーサル対策を迂回させないため")
            .allowEmptyShould(true);

    private FileSpaceArchRules() {
    }
}
