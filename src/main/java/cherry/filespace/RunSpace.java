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

import java.util.Objects;

/**
 * 機能ID の実行ごとの実行領域。設定で、機能ID と実行識別名の組ごとに宣言する。{@link FileSpaceManager#close()} では
 * 削除されない。
 *
 * <p>ハンドルは組を持つだけで、権限を与えない。{@code new RunSpace(functionId, runName)} で作ったハンドルも使えるが、
 * 操作の可否は {@link FileSpaceManager} が操作時に判定する。設定にあるかどうかも、ここでは見ない。
 *
 * <p>領域ID は {@code <機能ID>/<実行識別名>}。機能ID・共用領域の ID・{@code @temp} は {@code /} を含まないので、
 * ほかの領域の ID とぶつからない。copy / move の許可判定では、持ち主の機能ID（{@link #functionId()}）の領域として
 * 扱い、この ID は使わない。
 *
 * @param functionId 持ち主の機能ID
 * @param runName 実行識別名
 */
public record RunSpace(String functionId, String runName) implements Space {

    /**
     * 入力を検証する。
     *
     * @param functionId 持ち主の機能ID（null・空文字不可）
     * @param runName 実行識別名（null・空文字・{@code /} を含むものは不可）
     * @throws NullPointerException {@code functionId} または {@code runName} が null の場合
     * @throws IllegalArgumentException 空文字、または実行識別名が {@code /} を含む場合
     */
    public RunSpace {
        Objects.requireNonNull(functionId, "functionId");
        Objects.requireNonNull(runName, "runName");
        if (functionId.isEmpty()) {
            throw new IllegalArgumentException("機能ID が空です");
        }
        if (runName.isEmpty()) {
            throw new IllegalArgumentException("実行識別名が空です");
        }
        if (runName.indexOf('/') >= 0) {
            throw new IllegalArgumentException("実行識別名に / は使えません: " + runName);
        }
    }

    /**
     * 領域ID（{@code <機能ID>/<実行識別名>}）を返す。
     *
     * @return 領域ID
     */
    @Override
    public String id() {
        return functionId + "/" + runName;
    }

    @Override
    public SpacePath rootPath() {
        return SpacePath.root(this);
    }

    @Override
    public SpacePath path(String relativePath) {
        return SpacePath.of(this, relativePath);
    }
}
