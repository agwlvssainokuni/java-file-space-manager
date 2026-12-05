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

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * Web / バッチの検証（FR9）で使う、1 回分の処理。
 *
 * <p>現在の機能IDは {@link ExecutionContext#FUNCTION_ID} から読む（呼び出し側が束縛しておく）。
 * 1 回の処理で一時領域を 2 つ作り、その間でファイルを受け渡してから、自分の機能ID領域に結果を置く。
 */
final class PropagationWorkload {

    private PropagationWorkload() {
    }

    /**
     * 1 回分の処理を行い、処理中に見えていた機能IDを返す。
     *
     * @param spaces 基盤
     * @param requestId 処理の識別子（結果のファイル名に使う）
     * @param tempIds 払い出された一時領域の ID を記録する集合（スレッドセーフであること）
     * @return 処理中の機能ID
     */
    static String process(FileSpaces spaces, String requestId, Set<String> tempIds) {
        try (FileSpaceManager manager = spaces.openManager()) {
            FunctionSpace own = manager.currentSpace();
            TempSpace work = manager.createTempSpace();
            TempSpace staging = manager.createTempSpace();
            tempIds.add(work.id());
            tempIds.add(staging.id());

            String body = own.functionId() + ":" + requestId;
            try (OutputStream out = manager.newOutputStream(work.path("in/data.txt"), false)) {
                out.write(body.getBytes(StandardCharsets.UTF_8));
            }
            Thread.sleep(5); // 他の処理と重なりやすくする
            manager.copy(work.path("in/data.txt"), staging.path("data.txt"));
            manager.move(staging.path("data.txt"), own.path("results/" + requestId + ".txt"));

            try (InputStream in = manager.newInputStream(own.path("results/" + requestId + ".txt"))) {
                String written = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                if (!written.equals(body)) {
                    throw new IllegalStateException("書いた内容と読んだ内容が違います: " + written);
                }
            }
            // 処理の途中で機能IDが変わっていないこと
            return ExecutionContext.FUNCTION_ID.get().equals(own.functionId())
                    ? own.functionId()
                    : "MISMATCH:" + ExecutionContext.FUNCTION_ID.get();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
