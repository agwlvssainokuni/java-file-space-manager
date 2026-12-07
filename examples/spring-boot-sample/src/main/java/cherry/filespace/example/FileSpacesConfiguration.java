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

import cherry.filespace.FileSpaces;
import cherry.filespace.config.BaseDirectory;
import cherry.filespace.config.FileSpacesConfig;
import cherry.filespace.config.RunSpaceDefinition;
import cherry.filespace.config.SharedSpaceDefinition;
import cherry.filespace.config.SpaceDefinition;
import cherry.filespace.config.TransferRule;
import cherry.filespace.example.SampleProperties.RunSpaceProperties;
import cherry.filespace.example.SampleProperties.SharedSpaceProperties;
import cherry.filespace.example.SampleProperties.TransferProperties;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 事例の設定（{@link SampleProperties}）から基盤の設定を組み立て、{@link FileSpaces} の Bean を作る。
 *
 * <p>起動時に次の順で処理し、どこかで失敗すれば理由が分かるメッセージで起動を失敗させる。
 * <ol>
 *   <li>事例の設定を検査する（一時領域があること、接頭辞の対応先の機能ID が領域にあること）
 *   <li>基盤の {@link FileSpacesConfig} を組み立てる（基盤の検査に反すれば {@link IllegalArgumentException}）
 *   <li>{@link BaseDirectoryInitializer} で基底ディレクトリを用意する
 *   <li>{@link FileSpaces#initialize(FileSpacesConfig)} で {@link FileSpaces} を作る
 * </ol>
 *
 * <p>{@link FileSpaces} は不変でスレッド間で共有できるので、シングルトンの Bean にする。
 * 一時領域とのあいだの移動は、現在の機能ID の領域とだけ行うので、許可ルールはいらない
 * （基盤は、一時領域と現在の機能ID の領域とのあいだを許可ルールなしで認める）。許可ルール（{@code sample.transfers}）は、
 * 機能ID どうし（実行領域の送る・受け取るを含む）の copy / move のために、基盤の {@link TransferRule} に変換する。
 *
 * <p>共用領域（{@code sample.shared-spaces}）と実行領域（{@code sample.run-spaces}）は、基底ディレクトリ {@code app} の
 * 中に置く基盤の {@link SharedSpaceDefinition}・{@link RunSpaceDefinition} に変換する。
 */
@Configuration(proxyBeanMethods = false)
public class FileSpacesConfiguration {

    /**
     * {@link FileSpaces} の Bean を作る。
     *
     * @param properties 事例の設定
     * @param initializer 基底ディレクトリを用意する Bean
     * @return 初期化した {@link FileSpaces}
     * @throws IllegalArgumentException 設定に誤りがある場合
     * @throws IllegalStateException 基底ディレクトリを作れない場合
     */
    @Bean
    public FileSpaces fileSpaces(SampleProperties properties, BaseDirectoryInitializer initializer) {
        validate(properties);
        FileSpacesConfig config = toFileSpacesConfig(properties);
        for (BaseDirectory base : config.baseDirectories()) {
            initializer.ensureExists(base.path());
        }
        return FileSpaces.initialize(config);
    }

    /**
     * 事例の設定の整合を検査する。
     *
     * <p>複数の接頭辞が同じ機能ID を指すことは認める。接頭辞の重複は、YAML の対応表（キー）では起きないので検査しない。
     */
    static void validate(SampleProperties properties) {
        if (properties.tempSpace().isBlank()) {
            throw new IllegalArgumentException(
                    "一時領域が定義されていません。sample.temp-space に一時領域のサブパスを指定してください");
        }
        for (Map.Entry<String, String> mapping : new TreeMap<>(properties.prefixes()).entrySet()) {
            if (!properties.spaces().containsKey(mapping.getValue())) {
                throw new IllegalArgumentException("接頭辞 " + mapping.getKey() + " の対応先の機能ID " + mapping.getValue()
                        + " が、領域の定義（sample.spaces）にありません");
            }
        }
    }

    /** 事例の設定から、基盤の設定を組み立てる。基底ディレクトリは基盤が必須とする {@code app} の 1 つだけ。 */
    static FileSpacesConfig toFileSpacesConfig(SampleProperties properties) {
        String app = FileSpacesConfig.APP_BASE_DIRECTORY;
        List<SpaceDefinition> spaces = new ArrayList<>();
        for (Map.Entry<String, String> space : new TreeMap<>(properties.spaces()).entrySet()) {
            spaces.add(SpaceDefinition.function(space.getKey(), app, space.getValue()));
        }
        spaces.add(SpaceDefinition.temp(app, properties.tempSpace()));
        List<SharedSpaceDefinition> sharedSpaces = new ArrayList<>();
        for (Map.Entry<String, SharedSpaceProperties> shared : new TreeMap<>(properties.sharedSpaces()).entrySet()) {
            sharedSpaces.add(new SharedSpaceDefinition(shared.getKey(), app, shared.getValue().subPath(),
                    Set.copyOf(shared.getValue().functionIds())));
        }
        List<RunSpaceDefinition> runSpaces = new ArrayList<>();
        for (RunSpaceProperties run : properties.runSpaces()) {
            runSpaces.add(new RunSpaceDefinition(run.functionId(), run.runName(), app, run.subPath()));
        }
        List<TransferRule> transfers = new ArrayList<>();
        for (TransferProperties transfer : properties.transfers()) {
            transfers.add(new TransferRule(transfer.from(), transfer.to(), Set.copyOf(transfer.actions())));
        }
        return new FileSpacesConfig(
                List.of(new BaseDirectory(app, Path.of(properties.baseDirectory()))),
                spaces,
                transfers,
                sharedSpaces,
                runSpaces);
    }
}
