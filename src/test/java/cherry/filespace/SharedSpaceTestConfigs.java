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

import static cherry.filespace.config.TransferAction.COPY;
import static cherry.filespace.config.TransferAction.MOVE;

import cherry.filespace.config.BaseDirectory;
import cherry.filespace.config.FileSpacesConfig;
import cherry.filespace.config.SharedSpaceDefinition;
import cherry.filespace.config.SpaceDefinition;
import cherry.filespace.config.TransferRule;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 共用領域のテスト用の設定（shared-space functional-spec.md §7）。既存の {@link TestConfigs} は変えずに、別の構成を作る。
 *
 * <p>構成は次のとおり。
 * <ul>
 *   <li>基底ディレクトリ：{@code app}（{@code <root>/app}）、{@code partner}（{@code <root>/partner}）</li>
 *   <li>一時領域：{@code app/temp}</li>
 *   <li>機能ID：{@code a}（{@code app/functions/a}）、{@code b}（{@code app/functions/b}）、
 *       {@code c}（{@code partner/c}）</li>
 *   <li>共用領域：{@code s1}（{@code app/shared/s1}。{@code a}・{@code b} に許可）、
 *       {@code s2}（{@code partner/shared/s2}。{@code a} に許可）</li>
 *   <li>許可ルール：既定は {@code a -> c : copy, move}。{@link #initialize(Path, List)} で差し替えられる</li>
 * </ul>
 */
final class SharedSpaceTestConfigs {

    static final String A = "a";
    static final String B = "b";
    static final String C = "c";
    static final String S1 = "s1";
    static final String S2 = "s2";

    private SharedSpaceTestConfigs() {
    }

    /** 既定の許可ルール {@code a -> c : copy, move}。 */
    static List<TransferRule> defaultRules() {
        return List.of(TransferRule.of(A, C, COPY, MOVE));
    }

    static List<BaseDirectory> baseDirectories(Path root) {
        return List.of(new BaseDirectory("app", root.resolve("app")),
                new BaseDirectory("partner", root.resolve("partner")));
    }

    static List<SpaceDefinition> spaces() {
        return List.of(
                SpaceDefinition.temp("app", "temp"),
                SpaceDefinition.function(A, "app", "functions/a"),
                SpaceDefinition.function(B, "app", "functions/b"),
                SpaceDefinition.function(C, "partner", "c"));
    }

    static List<SharedSpaceDefinition> sharedSpaces() {
        return List.of(
                new SharedSpaceDefinition(S1, "app", "shared/s1", Set.of(A, B)),
                new SharedSpaceDefinition(S2, "partner", "shared/s2", Set.of(A)));
    }

    /** 設定を作る。基底ディレクトリは作らない。 */
    static FileSpacesConfig config(Path root, List<TransferRule> rules) {
        return new FileSpacesConfig(baseDirectories(root), spaces(), rules, sharedSpaces());
    }

    /** 基底ディレクトリを作る（既にあればそのまま）。 */
    static void createBases(Path root) throws IOException {
        Files.createDirectories(root.resolve("app"));
        Files.createDirectories(root.resolve("partner"));
    }

    /** 基底ディレクトリを作り、許可ルールを指定して初期化する。 */
    static FileSpaces initialize(Path root, List<TransferRule> rules) throws IOException {
        createBases(root);
        return FileSpaces.initialize(config(root, rules));
    }

    /** 既定の許可ルールで初期化する。 */
    static FileSpaces initialize(Path root) throws IOException {
        return initialize(root, defaultRules());
    }

    /** 共用領域のルートのディレクトリ。 */
    static Path sharedDir(Path root, String sharedSpaceId) {
        return switch (sharedSpaceId) {
            case S1 -> root.resolve("app/shared/s1");
            case S2 -> root.resolve("partner/shared/s2");
            default -> throw new IllegalArgumentException(sharedSpaceId);
        };
    }

    /** 機能ID領域のルートのディレクトリ。 */
    static Path functionDir(Path root, String functionId) {
        return switch (functionId) {
            case A -> root.resolve("app/functions/a");
            case B -> root.resolve("app/functions/b");
            case C -> root.resolve("partner/c");
            default -> throw new IllegalArgumentException(functionId);
        };
    }

    static void runAs(String functionId, Runnable action) {
        ScopedValue.where(ExecutionContext.FUNCTION_ID, functionId).run(action);
    }

    static <T> T callAs(String functionId, Supplier<T> action) {
        return ScopedValue.where(ExecutionContext.FUNCTION_ID, functionId).call(action::get);
    }

    static void writeText(FileSpaceManager manager, SpacePath file, String content, boolean overwrite) {
        manager.write(file, content.getBytes(StandardCharsets.UTF_8), overwrite);
    }

    static String readText(FileSpaceManager manager, SpacePath file) {
        return new String(manager.readAllBytes(file), StandardCharsets.UTF_8);
    }

    static void writeRaw(Path file, String content) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, content);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static String readRaw(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
