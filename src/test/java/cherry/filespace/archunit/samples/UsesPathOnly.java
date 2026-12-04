package cherry.filespace.archunit.samples;

import java.nio.file.Path;

/**
 * 違反しないサンプル（allowed-path-only）：{@code Path.of} と {@code Path#resolve} だけを使い、{@code Path} 型の引数を持つ。
 * 取り込むだけで、実行しない。
 */
public final class UsesPathOnly {

    private UsesPathOnly() {
    }

    public static Path child(Path base, String name) {
        return base.resolve(name);
    }

    public static Path of(String first) {
        return Path.of(first);
    }
}
