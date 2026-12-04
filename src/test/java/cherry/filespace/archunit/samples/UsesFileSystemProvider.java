package cherry.filespace.archunit.samples;

import java.nio.file.spi.FileSystemProvider;
import java.util.List;

/** 違反用サンプル（file-system）：{@code FileSystemProvider} を使う。取り込むだけで、実行しない。 */
public final class UsesFileSystemProvider {

    private UsesFileSystemProvider() {
    }

    public static List<FileSystemProvider> providers() {
        return FileSystemProvider.installedProviders();
    }
}
