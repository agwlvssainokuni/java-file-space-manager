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

package cherry.filespace.example;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cherry.filespace.archunit.FileSpaceArchRules;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.importer.Location;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * 基盤が配る ArchUnit のルール（ファイル API を基盤の外で使わない）を、事例の本体のクラスに当てる（FR6.2）。
 *
 * <p>テストのクラスは {@link ImportOption.DoNotIncludeTests} で外す。テストでは一時ディレクトリの用意などに
 * ファイル API を使うためである。
 *
 * <p><strong>ルールの例外（ADR-004）</strong>：{@link BaseDirectoryInitializer} だけを、{@link ExcludeBaseDirectoryInitializer}
 * で検査の対象から外す。基盤の {@code FileSpaces#initialize} は基底ディレクトリが既にあることを求めるので、
 * 起動時にディレクトリを作るために、このクラスだけはファイル API（{@code Files#createDirectories}）を直接使う。
 * 除外したクラスにファイル操作を足してもルールでは検出されないので、このクラスは小さく保つ。
 */
@AnalyzeClasses(
        packages = "cherry.filespace.example",
        importOptions = {ImportOption.DoNotIncludeTests.class, FileAccessArchTest.ExcludeBaseDirectoryInitializer.class})
class FileAccessArchTest {

    /** 事例の本体のクラス（{@code BaseDirectoryInitializer} を除く）は、ファイル API を直接使わない。 */
    @ArchTest
    static final ArchRule noDirectFileAccess = FileSpaceArchRules.NO_DIRECT_FILE_ACCESS;

    /**
     * {@link BaseDirectoryInitializer} とその内部クラス（名前が {@code BaseDirectoryInitializer} または
     * {@code BaseDirectoryInitializer$...} のクラス）だけを取り込みから外す（計画で決めること 2）。
     */
    public static final class ExcludeBaseDirectoryInitializer implements ImportOption {

        private static final Pattern EXCLUDED =
                Pattern.compile(".*/cherry/filespace/example/BaseDirectoryInitializer(\\$[^/]*)?\\.class$");

        @Override
        public boolean includes(Location location) {
            return !location.matches(EXCLUDED);
        }
    }

    @Test
    void excludesOnlyBaseDirectoryInitializer() {
        JavaClasses imported = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .withImportOption(new ExcludeBaseDirectoryInitializer())
                .importPackages("cherry.filespace.example");

        assertThat(imported.contain(BaseDirectoryInitializer.class)).isFalse();
        assertThat(imported.contain(FileController.class)).isTrue();
        assertThat(imported.contain(FileSpacesConfiguration.class)).isTrue();
        assertThat(imported.contain(FunctionIdFilter.class)).isTrue();
    }

    @Test
    void baseDirectoryInitializerViolatesRuleWithoutExclusion() {
        // ルールが事例のクラスに効いていること（除外が実際に必要な 1 か所だけであること）を確かめる
        JavaClasses imported = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("cherry.filespace.example");

        assertThatThrownBy(() -> FileSpaceArchRules.NO_DIRECT_FILE_ACCESS.check(imported))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining(BaseDirectoryInitializer.class.getName())
                .hasMessageNotContaining(FileController.class.getName())
                .hasMessageNotContaining(FileSpacesConfiguration.class.getName());
    }
}
