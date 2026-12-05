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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * FR2.4：NullAway が実際に効いていることを確かめる（WF2、BR2.4、BR2.5）。
 *
 * <p>本体のコンパイルと同じ NullAway の設定（build.gradle.kts の nullAwayArgs）を、システムプロパティで受け取る。
 * 同じ構成の 2 つのソース（違いは {@code Probe#value()} の戻り値だけ）をコンパイルし、比較用はエラーなく通り、
 * 違反用は NullAway のエラーで失敗することを確かめる。NullAway を外す（または OFF にする）と、このテストは失敗する。
 */
class NullAwayProbeTest {

    private static final String NULLAWAY_ARGS = "filespace.nullaway.args";
    private static final String ERRORPRONE_PATH = "filespace.errorprone.path";
    private static final String PROBE_CLASSPATH = "filespace.probe.classpath";

    @Test
    void nullAwayRejectsViolationAndAcceptsClean(@TempDir Path cleanOut, @TempDir Path violationOut)
            throws IOException, URISyntaxException {
        String nullAwayArgs = requiredProperty(NULLAWAY_ARGS);
        String errorpronePath = requiredProperty(ERRORPRONE_PATH);
        String probeClasspath = requiredProperty(PROBE_CLASSPATH);
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler, "JDK のコンパイラを取得できません");

        List<String> options = List.of(
                "-XDcompilePolicy=simple",
                "--should-stop=ifError=FLOW",
                "-processorpath", errorpronePath,
                "-classpath", probeClasspath);

        // 比較用：エラーなくコンパイルできる。できなければ、確認の仕組みが壊れている
        Result clean = compile(compiler, options, nullAwayArgs, "clean", cleanOut);
        assertTrue(clean.success(), () -> "比較用のソースがコンパイルできません（確認の仕組みの故障）:\n" + clean.errors());

        // 違反用：NullAway のエラーで失敗する
        Result violation = compile(compiler, options, nullAwayArgs, "violation", violationOut);
        assertFalse(violation.success(), "違反用のソースがコンパイルできてしまいました（NullAway が効いていません）");
        assertFalse(violation.errors().isEmpty(), "違反用のソースのエラーの診断がありません");
        for (String error : violation.errors()) {
            assertTrue(error.contains("[NullAway]"), () -> "NullAway 以外の理由で失敗しました:\n" + violation.errors());
        }
    }

    private record Result(boolean success, List<String> errors) {
    }

    private static Result compile(JavaCompiler compiler, List<String> baseOptions, String nullAwayArgs, String variant,
            Path out) throws IOException, URISyntaxException {
        Path dir = resourceDirectory("/nullaway-probe/" + variant + "/probe");
        List<String> options = new ArrayList<>(baseOptions);
        options.addAll(List.of("-d", out.toString(), "-Xplugin:ErrorProne " + nullAwayArgs));

        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager fileManager =
                compiler.getStandardFileManager(diagnostics, Locale.ROOT, StandardCharsets.UTF_8)) {
            Iterable<? extends JavaFileObject> sources = fileManager.getJavaFileObjectsFromPaths(
                    List.of(dir.resolve("package-info.java"), dir.resolve("Probe.java")));
            boolean success = compiler.getTask(null, fileManager, diagnostics, options, null, sources).call();
            List<String> errors = diagnostics.getDiagnostics().stream()
                    .filter(d -> d.getKind() == Diagnostic.Kind.ERROR)
                    .map(d -> d.getMessage(Locale.ROOT))
                    .toList();
            return new Result(success, errors);
        }
    }

    private static Path resourceDirectory(String name) throws URISyntaxException {
        URL url = NullAwayProbeTest.class.getResource(name);
        assertNotNull(url, "テストのリソースがありません: " + name);
        return Path.of(url.toURI());
    }

    private static String requiredProperty(String key) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            fail("システムプロパティ " + key + " がありません。./gradlew test で動かしてください");
        }
        return value;
    }
}
