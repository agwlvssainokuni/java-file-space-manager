package cherry.filespace.archunit.samples;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/** 違反用サンプル（channel）：{@code FileChannel} を開く。取り込むだけで、実行しない。 */
public final class UsesFileChannel {

    private UsesFileChannel() {
    }

    public static FileChannel open(Path path) throws IOException {
        return FileChannel.open(path, StandardOpenOption.READ);
    }
}
