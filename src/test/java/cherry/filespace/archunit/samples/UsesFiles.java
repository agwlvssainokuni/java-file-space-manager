package cherry.filespace.archunit.samples;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** 違反用サンプル（files）：{@code Files} のメソッドを呼ぶ。取り込むだけで、実行しない。 */
public final class UsesFiles {

    private UsesFiles() {
    }

    public static byte[] read(Path path) throws IOException {
        return Files.readAllBytes(path);
    }
}
