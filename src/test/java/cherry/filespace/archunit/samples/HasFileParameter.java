package cherry.filespace.archunit.samples;

import java.io.File;

/**
 * 違反用サンプル（java-io-file-param-only）：{@code java.io.File} 型の引数を持つだけで、{@code File} のメソッドは呼ばない。
 * 取り込むだけで、実行しない。
 */
public final class HasFileParameter {

    private HasFileParameter() {
    }

    public static String describe(File file) {
        return String.valueOf(file);
    }
}
