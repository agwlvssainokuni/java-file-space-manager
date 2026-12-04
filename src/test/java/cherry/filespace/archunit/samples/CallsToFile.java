package cherry.filespace.archunit.samples;

import java.nio.file.Path;

/**
 * 違反用サンプル（path-escape）：{@code Path#toFile} を呼ぶ。
 * 戻り値を {@code Object} で返し、{@code java.io.File} 型への依存ではなく、メソッドの呼び出しで検出されることを確かめる。
 * 取り込むだけで、実行しない。
 */
public final class CallsToFile {

    private CallsToFile() {
    }

    public static Object escape(Path path) {
        return path.toFile();
    }
}
