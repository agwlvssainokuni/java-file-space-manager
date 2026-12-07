/*
 * Copyright 2026 agwlvssainokuni
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package cherry.filespace;

/**
 * 実行コンテキスト。現在の機能IDと実行識別名を {@link ScopedValue} で保持する。
 *
 * <p>Web ではリクエストごと、バッチでは処理ごとに
 * {@code ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_X").run(...)} のように束縛してから
 * 基盤を呼び出す。束縛は同じスレッド内の呼び出しにだけ伝わる。
 *
 * <p>同じ機能ID の処理を並行に動かし、実行ごとに実行領域（{@link RunSpace}）を分けて使うときは、機能ID と並べて
 * 実行識別名も束縛する。
 *
 * <pre>{@code
 * ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_BATCH")
 *         .where(ExecutionContext.RUN_NAME, "run-1")
 *         .run(() -> { ... });
 * }</pre>
 */
public final class ExecutionContext {

    /** 現在の機能ID。 */
    public static final ScopedValue<String> FUNCTION_ID = ScopedValue.newInstance();

    /**
     * 現在の実行識別名。同じ機能ID の実行を区別する、機能ID ごとの名前。
     *
     * <p>束縛は任意で、束縛しなければ、その機能ID のすべての実行領域を自領域として扱う。束縛すれば、同じ機能ID の
     * 実行領域のうち、その実行識別名の実行領域だけを自領域として扱う。束縛は {@link #FUNCTION_ID} と同じく、
     * 束縛したスコープの中の、同じスレッドの呼び出しにだけ伝わり、スコープを抜けると消える。別のスレッドに処理を
     * 渡すときは、そのスレッドの中で束縛し直す。
     */
    public static final ScopedValue<String> RUN_NAME = ScopedValue.newInstance();

    private ExecutionContext() {
    }
}
