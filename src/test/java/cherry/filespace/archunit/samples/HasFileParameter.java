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
