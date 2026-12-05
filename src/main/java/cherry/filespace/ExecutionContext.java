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
