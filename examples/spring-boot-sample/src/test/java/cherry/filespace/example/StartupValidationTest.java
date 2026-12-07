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

import cherry.filespace.FileSpaces;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * 起動時の設定の検査と、基底ディレクトリの用意を確かめる。
 *
 * <p>{@link ApplicationContextRunner} で、設定と Bean の組み立ての部分（{@link FileSpacesConfiguration}、
 * {@link BaseDirectoryInitializer}、{@link SampleProperties}）だけを起動する。基底ディレクトリは一時ディレクトリの中に置く。
 */
class StartupValidationTest {

    @TempDir
    Path tempDir;

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(StartupConfiguration.class);

    /** 起動の対象（事例の設定と Bean の組み立て）だけを読み込む。 */
    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(SampleProperties.class)
    @Import({FileSpacesConfiguration.class, BaseDirectoryInitializer.class})
    static class StartupConfiguration {
    }

    private ApplicationContextRunner withValidSettings(Path base) {
        return runner.withPropertyValues(
                "sample.base-directory=" + base,
                "sample.spaces.func-a=functions/a",
                "sample.spaces.func-b=functions/b",
                "sample.prefixes.a=func-a",
                "sample.prefixes.b=func-b");
    }

    @Test
    void startsWithoutExistingBaseDirectory() {
        Path base = tempDir.resolve("missing/app");

        withValidSettings(base).run(context -> {
            assertThat(context).hasNotFailed().hasSingleBean(FileSpaces.class);
            assertThat(base).isDirectory();
        });
    }

    @Test
    void allowsSeveralPrefixesForOneFunctionId() {
        withValidSettings(tempDir.resolve("app"))
                .withPropertyValues("sample.prefixes.c=func-a")
                .run(context -> assertThat(context).hasNotFailed());
    }

    @Test
    void omittedValuesGetDefaults() {
        runner.withPropertyValues("sample.base-directory=" + tempDir.resolve("app")).run(context -> {
            assertThat(context).hasNotFailed();
            SampleProperties properties = context.getBean(SampleProperties.class);
            assertThat(properties.spaces()).isEmpty();
            assertThat(properties.tempSpace()).isEqualTo("temp");
            assertThat(properties.prefixes()).isEmpty();
            assertThat(properties.allowedExtensions()).containsExactly("csv", "txt");
        });
    }

    /** 許す拡張子は、大文字や先頭のドットを含めて書いても、小文字・ドットなしにそろえて受け取る。 */
    @Test
    void allowedExtensionsAreNormalized() {
        withValidSettings(tempDir.resolve("app"))
                .withPropertyValues("sample.allowed-extensions=CSV, .Txt ,json")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBean(SampleProperties.class).allowedExtensions())
                            .containsExactly("csv", "txt", "json");
                });
    }

    @Test
    void defaultBaseDirectoryIsAppUnderBuild() {
        // 既定値のディレクトリを作らないよう、Bean の組み立ては読み込まずに設定の値だけを確かめる
        new ApplicationContextRunner().withUserConfiguration(PropertiesOnly.class).run(context ->
                assertThat(context.getBean(SampleProperties.class).baseDirectory()).isEqualTo("build/sample-data/app"));
    }

    /** 設定の値だけを読み込む。 */
    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(SampleProperties.class)
    static class PropertiesOnly {
    }

    @Test
    void failsWhenPrefixPointsToUndefinedFunctionId() {
        withValidSettings(tempDir.resolve("app"))
                .withPropertyValues("sample.prefixes.x=func-undefined")
                .run(context -> assertThat(context).getFailure()
                        .rootCause()
                        .isInstanceOf(IllegalArgumentException.class)
                        .hasMessageContaining("接頭辞 x の対応先の機能ID func-undefined"));
    }

    @Test
    void failsWithoutTempSpace() {
        withValidSettings(tempDir.resolve("app"))
                .withPropertyValues("sample.temp-space=")
                .run(context -> assertThat(context).getFailure()
                        .rootCause()
                        .isInstanceOf(IllegalArgumentException.class)
                        .hasMessageContaining("一時領域が定義されていません"));
    }

    @Test
    void failsOnLibraryConfigErrorOverlappingSpaces() {
        withValidSettings(tempDir.resolve("app"))
                .withPropertyValues("sample.spaces.func-a=temp/a")
                .run(context -> assertThat(context).getFailure()
                        .rootCause()
                        .isInstanceOf(IllegalArgumentException.class)
                        .hasMessageContaining("重なっています"));
    }

    @Test
    void failsOnLibraryConfigErrorInvalidSubPath() {
        withValidSettings(tempDir.resolve("app"))
                .withPropertyValues("sample.spaces.func-a=../outside")
                // 基盤は IllegalArgumentException（原因はパスの規則違反の InvalidSpacePathException）を投げる
                .run(context -> assertThat(context).getFailure()
                        .hasStackTraceContaining(IllegalArgumentException.class.getName())
                        .hasStackTraceContaining("領域 func-a のサブパスが不正です"));
    }

    /** 実行領域の機能ID が領域の定義にないと、基盤の設定の検査で起動が失敗する。 */
    @Test
    void failsOnLibraryConfigErrorRunSpaceWithUndefinedFunctionId() {
        withValidSettings(tempDir.resolve("app"))
                .withPropertyValues(
                        "sample.run-spaces[0].function-id=func-undefined",
                        "sample.run-spaces[0].run-name=run-1",
                        "sample.run-spaces[0].sub-path=runs/run-1")
                .run(context -> assertThat(context).getFailure()
                        .rootCause()
                        .isInstanceOf(IllegalArgumentException.class)
                        .hasMessageContaining("実行領域 func-undefined/run-1 の機能ID が、定義済みの機能ID ではありません"));
    }

    @Test
    void failsWhenBaseDirectoryCannotBeCreated() throws Exception {
        Path regularFile = Files.createFile(tempDir.resolve("regular-file"));

        withValidSettings(regularFile.resolve("app"))
                .run(context -> assertThat(context).getFailure()
                        .hasStackTraceContaining("基底ディレクトリを作れません"));
    }
}
