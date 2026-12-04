package cherry.filespace.archunit.samples;

import java.io.IOException;
import java.nio.file.Path;

/** 違反用サンプル（path-escape）：{@code Path#toRealPath} を呼ぶ。取り込むだけで、実行しない。 */
public final class CallsToRealPath {

    private CallsToRealPath() {
    }

    public static Path real(Path path) throws IOException {
        return path.toRealPath();
    }
}
