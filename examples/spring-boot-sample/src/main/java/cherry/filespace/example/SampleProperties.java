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

import cherry.filespace.config.TransferAction;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 事例の設定（{@code application.yml} の {@code sample.*}）。
 *
 * <p>省略された値には既定値を入れ、{@code null} を作らない。基盤の設定の record（{@code FileSpacesConfig} など）は
 * {@code null} を拒否するため、Spring のプロパティを直接割り当てずに、この record から組み立てる。
 * 値の整合（接頭辞の対応先の機能ID が領域にあるか、一時領域があるか）は、ここでは見ずに
 * {@link FileSpacesConfiguration} が起動時に検査する。
 *
 * <p>基底ディレクトリは、基盤が必須とする {@code app} の 1 つだけを持つ。領域はすべて {@code app} の中に置く。
 * 既定値では、機能ID の領域（{@code spaces}）を空にし、一時領域を {@code temp} に置くので、領域どうしは重ならない。
 *
 * @param baseDirectory 基底ディレクトリ {@code app} の実際のディレクトリ（既定は {@code build/sample-data/app}。
 *     相対パスは起動したときの作業ディレクトリから解決する）。なければ起動時に作る
 * @param spaces 機能ID の領域。キーは機能ID、値は基底ディレクトリからのサブパス（既定は空）
 * @param tempSpace 一時領域のサブパス（既定は {@code temp}）。空文字は「一時領域なし」とみなし、起動時の検査で失敗させる
 * @param prefixes URL の接頭辞と機能ID の対応。キーは接頭辞、値は機能ID（既定は空）
 * @param allowedExtensions 一時領域の例（{@code POST /{p}/imports/{name}}）で許す拡張子（既定は {@code csv} と {@code txt}）。
 *     比べるときに大文字と小文字を区別しないよう、受け取るときに小文字にそろえ、先頭のドットを取る
 *     （{@code CSV} や {@code .csv} と書いても {@code csv} として扱う）
 * @param sharedSpaces 共用領域。キーは共用領域の ID、値はサブパスと使ってよい機能ID（既定は空）。
 *     基底ディレクトリはいつも {@code app}。値の検証は基盤の設定の構築時の検査に任せる
 * @param runSpaces 実行領域。機能ID・実行識別名・サブパスの組の一覧（既定は空）。基底ディレクトリはいつも {@code app}。
 *     値の検証は基盤の設定の構築時の検査に任せる
 * @param transfers 機能ID どうしの copy / move の許可ルールの一覧（既定は空）。値の検証は基盤の設定の構築時の検査に任せる
 */
@ConfigurationProperties("sample")
public record SampleProperties(
        @DefaultValue("build/sample-data/app") String baseDirectory,
        @DefaultValue Map<String, String> spaces,
        @DefaultValue("temp") String tempSpace,
        @DefaultValue Map<String, String> prefixes,
        @DefaultValue({"csv", "txt"}) List<String> allowedExtensions,
        @DefaultValue Map<String, SharedSpaceProperties> sharedSpaces,
        @DefaultValue List<RunSpaceProperties> runSpaces,
        @DefaultValue List<TransferProperties> transfers
) {

    /**
     * 受け取った値を不変にする。
     *
     * @param baseDirectory 基底ディレクトリ {@code app} の実際のディレクトリ
     * @param spaces 機能ID の領域
     * @param tempSpace 一時領域のサブパス
     * @param prefixes URL の接頭辞と機能ID の対応
     * @param allowedExtensions 一時領域の例で許す拡張子
     * @param sharedSpaces 共用領域
     * @param runSpaces 実行領域
     * @param transfers 許可ルール
     */
    public SampleProperties {
        spaces = Map.copyOf(spaces);
        prefixes = Map.copyOf(prefixes);
        allowedExtensions = allowedExtensions.stream().map(SampleProperties::normalizeExtension).toList();
        sharedSpaces = Map.copyOf(sharedSpaces);
        runSpaces = List.copyOf(runSpaces);
        transfers = List.copyOf(transfers);
    }

    /**
     * 実行領域の 1 つ分の設定（{@code sample.run-spaces[n].*}）。
     *
     * <p>{@code function-id} には、URL の接頭辞ではなく機能ID（{@code func-batch}）を書く。どれかを省いた場合は、
     * 基盤の設定の検査で起動が失敗する。
     *
     * @param functionId 持ち主の機能ID（{@code sample.spaces} にある機能ID）
     * @param runName 実行識別名（{@code /} を含めない）
     * @param subPath 基底ディレクトリ {@code app} からのサブパス。ほかの領域と重ならないようにする
     */
    public record RunSpaceProperties(String functionId, String runName, String subPath) {
    }

    /**
     * 許可ルールの 1 つ分の設定（{@code sample.transfers[n].*}）。
     *
     * <p>{@code from}・{@code to} には機能ID を書く。共用領域の ID、一時領域、実行領域の ID（{@code 機能ID/実行識別名}）は
     * 書けない（基盤の設定の検査で起動が失敗する）。実行領域は、持ち主の機能ID のルールで判定する。
     *
     * @param from 送信元の機能ID
     * @param to 送信先の機能ID
     * @param actions 許可する操作（{@code copy}・{@code move}。既定は空で、空なら基盤の設定の検査で起動が失敗する）
     */
    public record TransferProperties(String from, String to, @DefaultValue List<TransferAction> actions) {

        /**
         * 受け取った値を不変にする。
         *
         * @param from 送信元の機能ID
         * @param to 送信先の機能ID
         * @param actions 許可する操作
         */
        public TransferProperties {
            actions = List.copyOf(actions);
        }
    }

    /**
     * 共用領域の 1 つ分の設定（{@code sample.shared-spaces.<id>.*}）。
     *
     * <p>{@code function-ids} には、URL の接頭辞（{@code ingest}）ではなく機能ID（{@code func-ingest}）を書く。
     * {@code sub-path} を省いた場合と {@code function-ids} を空にした場合は、基盤の設定の検査で起動が失敗する。
     *
     * @param subPath 基底ディレクトリ {@code app} からのサブパス。ほかの領域と重ならないようにする
     * @param functionIds 使ってよい機能ID（既定は空）
     */
    public record SharedSpaceProperties(String subPath, @DefaultValue List<String> functionIds) {

        /**
         * 受け取った値を不変にする。
         *
         * @param subPath 基底ディレクトリ {@code app} からのサブパス
         * @param functionIds 使ってよい機能ID
         */
        public SharedSpaceProperties {
            functionIds = List.copyOf(functionIds);
        }
    }

    /**
     * 拡張子の書き方をそろえる。前後の空白と先頭のドットを取り、小文字にする。
     *
     * @param extension 設定に書かれた拡張子
     * @return そろえた拡張子
     */
    static String normalizeExtension(String extension) {
        String trimmed = extension.strip();
        if (trimmed.startsWith(".")) {
            trimmed = trimmed.substring(1);
        }
        return trimmed.toLowerCase(Locale.ROOT);
    }
}
