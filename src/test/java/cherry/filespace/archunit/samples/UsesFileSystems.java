package cherry.filespace.archunit.samples;

import java.nio.file.FileSystem;
import java.nio.file.FileSystems;

/** 違反用サンプル（file-system）：{@code FileSystems} を使う。取り込むだけで、実行しない。 */
public final class UsesFileSystems {

    private UsesFileSystems() {
    }

    public static FileSystem defaultFileSystem() {
        return FileSystems.getDefault();
    }
}
