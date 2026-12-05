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
import cherry.filespace.config.SpaceDefinition;
import cherry.filespace.config.TransferRule;
import java.nio.file.Path;
import java.util.List;

/** テスト用の標準の構成（一時領域と 3 つの機能ID領域、3 つの基底ディレクトリ、許可ルール）を組み立てる。 */
public final class TestConfigs {

    public static final String FUNC_INGEST = "FUNC_INGEST";
    public static final String FUNC_SFTP_A_ROOT = "FUNC_SFTP_A_ROOT";
    public static final String FUNC_SFTP_B_OUT = "FUNC_SFTP_B_OUT";

    private TestConfigs() {
    }

    /** 標準の構成の領域定義。 */
    public static List<SpaceDefinition> specSpaces() {
        return List.of(
                SpaceDefinition.temp("app", "temp"),
                SpaceDefinition.function(FUNC_INGEST, "app", "functions/FUNC_INGEST"),
                SpaceDefinition.function(FUNC_SFTP_A_ROOT, "sftp-partner-a", ""),
                SpaceDefinition.function(FUNC_SFTP_B_OUT, "sftp-partner-b", "outbox"));
    }

    /** 標準の構成の許可ルール。 */
    public static List<TransferRule> specTransfers() {
        return List.of(
                TransferRule.of(FUNC_INGEST, FUNC_SFTP_A_ROOT, COPY, MOVE),
                TransferRule.of(FUNC_SFTP_A_ROOT, FUNC_INGEST, COPY, MOVE),
                TransferRule.of(FUNC_INGEST, FUNC_SFTP_B_OUT, COPY));
    }

    /** 3 つの基底ディレクトリ（パスは存在しなくてよい）。 */
    public static List<BaseDirectory> baseDirectories(Path root) {
        return List.of(
                new BaseDirectory("app", root.resolve("app")),
                new BaseDirectory("sftp-partner-a", root.resolve("sftp-partner-a")),
                new BaseDirectory("sftp-partner-b", root.resolve("sftp-partner-b")));
    }

    /** 標準の構成の設定。基底ディレクトリは作らない。 */
    public static FileSpacesConfig specConfig(Path root) {
        return new FileSpacesConfig(baseDirectories(root), specSpaces(), specTransfers());
    }
}
