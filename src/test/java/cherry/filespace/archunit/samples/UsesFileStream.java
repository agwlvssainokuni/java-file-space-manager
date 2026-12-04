package cherry.filespace.archunit.samples;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

/** 違反用サンプル（java-io-file）：{@code FileInputStream} を生成する。取り込むだけで、実行しない。 */
public final class UsesFileStream {

    private UsesFileStream() {
    }

    public static InputStream open(String name) throws IOException {
        return new FileInputStream(name);
    }
}
