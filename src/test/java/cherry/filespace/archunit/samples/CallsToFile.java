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
