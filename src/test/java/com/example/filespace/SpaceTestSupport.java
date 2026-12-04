package com.example.filespace;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Set;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

/**
 * 基盤のテストの共通部分。
 *
 * <p>各テストは {@code @TempDir} の下に {@code app}、{@code sftp-partner-a}、{@code sftp-partner-b} の
 * 3 つの基底ディレクトリと、領域外の置き場 {@code outside} を作り、仕様書 4.2 と同じ構成で初期化する。
 */
abstract class SpaceTestSupport {

    @TempDir
    Path tempDir;

    FileSpaces spaces;
    Path outside;

    @BeforeEach
    void setUpSpaces() throws IOException {
        Files.createDirectories(tempDir.resolve("app"));
        Files.createDirectories(tempDir.resolve("sftp-partner-a"));
        Files.createDirectories(tempDir.resolve("sftp-partner-b"));
        outside = Files.createDirectories(tempDir.resolve("outside"));
        spaces = FileSpaces.initialize(TestConfigs.specConfig(tempDir));
    }

    /** 機能ID領域のルートのディレクトリ。 */
    Path functionDir(String functionId) {
        return switch (functionId) {
            case TestConfigs.FUNC_INGEST -> tempDir.resolve("app/functions/FUNC_INGEST");
            case TestConfigs.FUNC_SFTP_A_ROOT -> tempDir.resolve("sftp-partner-a");
            case TestConfigs.FUNC_SFTP_B_OUT -> tempDir.resolve("sftp-partner-b/outbox");
            default -> throw new IllegalArgumentException(functionId);
        };
    }

    /** 一時領域（@temp）のルートのディレクトリ。 */
    Path tempRootDir() {
        return tempDir.resolve("app/temp");
    }

    static void runAs(String functionId, Runnable action) {
        ScopedValue.where(ExecutionContext.FUNCTION_ID, functionId).run(action);
    }

    static <T> T callAs(String functionId, Supplier<T> action) {
        return ScopedValue.where(ExecutionContext.FUNCTION_ID, functionId).call(action::get);
    }

    static void write(FileSpaceManager manager, SpacePath file, String content) {
        try (OutputStream out = manager.newOutputStream(file, false)) {
            out.write(content.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static String read(FileSpaceManager manager, SpacePath file) {
        try (InputStream in = manager.newInputStream(file)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static void writeRaw(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    /** POSIX の権限を変える。テストの後片付けで元に戻すこと。 */
    static void chmod(Path path, String permissions) throws IOException {
        Set<PosixFilePermission> perms = PosixFilePermissions.fromString(permissions);
        Files.setPosixFilePermissions(path, perms);
    }

    static boolean isPosix(Path path) {
        return path.getFileSystem().supportedFileAttributeViews().contains("posix");
    }
}
