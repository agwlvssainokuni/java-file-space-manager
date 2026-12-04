package probe;

/** NullAway の効き目の確認用。比較用と違反用の違いは {@link #value()} の戻り値だけ。 */
public final class Probe {

    private Probe() {
    }

    public static String value() {
        return null;
    }
}
