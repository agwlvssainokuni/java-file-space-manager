package com.example.filespace;

/**
 * 実行コンテキスト。現在の機能IDを {@link ScopedValue} で保持する（FR2.1）。
 *
 * <p>Web ではリクエストごと、バッチでは処理ごとに
 * {@code ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_X").run(...)} のように束縛してから
 * 基盤を呼び出す。束縛は同じスレッド内の呼び出しにだけ伝わる。
 */
public final class ExecutionContext {

    /** 現在の機能ID。 */
    public static final ScopedValue<String> FUNCTION_ID = ScopedValue.newInstance();

    private ExecutionContext() {
    }
}
