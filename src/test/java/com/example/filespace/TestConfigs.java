package com.example.filespace;

import static com.example.filespace.config.TransferAction.COPY;
import static com.example.filespace.config.TransferAction.MOVE;

import com.example.filespace.config.BaseDirectory;
import com.example.filespace.config.FileSpacesConfig;
import com.example.filespace.config.SpaceDefinition;
import com.example.filespace.config.TransferRule;
import java.nio.file.Path;
import java.util.List;

/** テスト用の設定。仕様書 4.2 と同じ構成を組み立てる。 */
public final class TestConfigs {

    public static final String FUNC_INGEST = "FUNC_INGEST";
    public static final String FUNC_SFTP_A_ROOT = "FUNC_SFTP_A_ROOT";
    public static final String FUNC_SFTP_B_OUT = "FUNC_SFTP_B_OUT";

    private TestConfigs() {
    }

    /** 仕様書 4.2 の領域定義。 */
    public static List<SpaceDefinition> specSpaces() {
        return List.of(
                SpaceDefinition.temp("app", "temp"),
                SpaceDefinition.function(FUNC_INGEST, "app", "functions/FUNC_INGEST"),
                SpaceDefinition.function(FUNC_SFTP_A_ROOT, "sftp-partner-a", ""),
                SpaceDefinition.function(FUNC_SFTP_B_OUT, "sftp-partner-b", "outbox"));
    }

    /** 仕様書 4.2 の許可ルール。 */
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

    /** 仕様書 4.2 の設定。基底ディレクトリは作らない。 */
    public static FileSpacesConfig specConfig(Path root) {
        return new FileSpacesConfig(baseDirectories(root), specSpaces(), specTransfers());
    }
}
