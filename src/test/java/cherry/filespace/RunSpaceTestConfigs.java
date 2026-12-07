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
import cherry.filespace.config.RunSpaceDefinition;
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
 * 実行領域のテスト用の設定。{@link TestConfigs} の標準の構成とは別の構成を作る。
 *
 * <p>構成は次のとおり。
 * <ul>
 *   <li>基底ディレクトリ：{@code app}（{@code <root>/app}）、{@code partner}（{@code <root>/partner}）</li>
 *   <li>一時領域：{@code app/temp}</li>
 *   <li>機能ID：{@code f}（{@code app/functions/f}）、{@code g}（{@code app/functions/g}）、
 *       {@code h}（{@code partner/h}）</li>
 *   <li>共用領域：{@code s1}（{@code app/shared/s1}。{@code f}・{@code g} に許可）</li>
 *   <li>実行領域：{@code f/r1}（{@code app/runs/f/r1}）、{@code f/r2}（{@code app/runs/f/r2}）、
 *       {@code g/q1}（{@code partner/runs/g/q1}）</li>
 *   <li>許可ルール：既定は {@code f -> g : copy, move} と {@code g -> f : copy}。{@code h} にはルールがない。
 *       {@link #initialize(Path, List)} で差し替えられる</li>
 * </ul>
 */
final class RunSpaceTestConfigs {

    static final String F = "f";
    static final String G = "g";
    static final String H = "h";
    static final String S1 = "s1";
    static final String R1 = "r1";
    static final String R2 = "r2";
    static final String Q1 = "q1";

    private RunSpaceTestConfigs() {
    }

    /** 既定の許可ルール {@code f -> g : copy, move}、{@code g -> f : copy}。 */
    static List<TransferRule> defaultRules() {
        return List.of(TransferRule.of(F, G, COPY, MOVE), TransferRule.of(G, F, COPY));
    }

    static List<BaseDirectory> baseDirectories(Path root) {
        return List.of(new BaseDirectory("app", root.resolve("app")),
                new BaseDirectory("partner", root.resolve("partner")));
    }

    static List<SpaceDefinition> spaces() {
        return List.of(
                SpaceDefinition.temp("app", "temp"),
                SpaceDefinition.function(F, "app", "functions/f"),
                SpaceDefinition.function(G, "app", "functions/g"),
                SpaceDefinition.function(H, "partner", "h"));
    }

    static List<SharedSpaceDefinition> sharedSpaces() {
        return List.of(new SharedSpaceDefinition(S1, "app", "shared/s1", Set.of(F, G)));
    }

    static List<RunSpaceDefinition> runSpaces() {
        return List.of(
                new RunSpaceDefinition(F, R1, "app", "runs/f/r1"),
                new RunSpaceDefinition(F, R2, "app", "runs/f/r2"),
                new RunSpaceDefinition(G, Q1, "partner", "runs/g/q1"));
    }

    /** 設定を作る。基底ディレクトリは作らない。 */
    static FileSpacesConfig config(Path root, List<TransferRule> rules) {
        return new FileSpacesConfig(baseDirectories(root), spaces(), rules, sharedSpaces(), runSpaces());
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

    /** 実行領域のルートのディレクトリ。 */
    static Path runDir(Path root, String functionId, String runName) {
        return switch (functionId + "/" + runName) {
            case "f/r1" -> root.resolve("app/runs/f/r1");
            case "f/r2" -> root.resolve("app/runs/f/r2");
            case "g/q1" -> root.resolve("partner/runs/g/q1");
            default -> throw new IllegalArgumentException(functionId + "/" + runName);
        };
    }

    /** 機能ID領域のルートのディレクトリ。 */
    static Path functionDir(Path root, String functionId) {
        return switch (functionId) {
            case F -> root.resolve("app/functions/f");
            case G -> root.resolve("app/functions/g");
            case H -> root.resolve("partner/h");
            default -> throw new IllegalArgumentException(functionId);
        };
    }

    /** 共用領域 s1 のルートのディレクトリ。 */
    static Path sharedDir(Path root) {
        return root.resolve("app/shared/s1");
    }

    /** 機能ID だけを束縛して動かす。 */
    static void runAs(String functionId, Runnable action) {
        ScopedValue.where(ExecutionContext.FUNCTION_ID, functionId).run(action);
    }

    /** 機能ID と実行識別名を束縛して動かす。 */
    static void runAs(String functionId, String runName, Runnable action) {
        ScopedValue.where(ExecutionContext.FUNCTION_ID, functionId)
                .where(ExecutionContext.RUN_NAME, runName)
                .run(action);
    }

    /** 実行識別名だけを束縛して動かす。 */
    static void runAsRunOnly(String runName, Runnable action) {
        ScopedValue.where(ExecutionContext.RUN_NAME, runName).run(action);
    }

    /** 機能ID と実行識別名を束縛して、値を返す処理を動かす。 */
    static <T> T callAs(String functionId, String runName, Supplier<T> action) {
        return ScopedValue.where(ExecutionContext.FUNCTION_ID, functionId)
                .where(ExecutionContext.RUN_NAME, runName)
                .call(action::get);
    }

    static void writeText(FileSpaceManager manager, SpacePath file, String content) {
        manager.write(file, content.getBytes(StandardCharsets.UTF_8), false);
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
