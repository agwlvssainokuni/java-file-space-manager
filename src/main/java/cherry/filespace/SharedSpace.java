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
 * 設定で許可した複数の機能ID が使える共用領域（shared-space FR2.1）。{@link FileSpaceManager#close()} では削除されない。
 *
 * <p>ハンドルは ID を持つだけで、権限を与えない。{@code new SharedSpace(id)} で作ったハンドルも使えるが、
 * 操作の可否は {@link FileSpaceManager} が操作時に、現在の機能ID がその共用領域で許可されているかで判定する。
 * 設定にあるかどうかも、ここでは見ない。
 *
 * @param sharedSpaceId 共用領域の ID（= 領域ID）
 */
public record SharedSpace(String sharedSpaceId) implements Space {

    /**
     * 入力を検証する。
     *
     * @param sharedSpaceId 共用領域の ID（null・空文字不可）
     */
    public SharedSpace {
        Objects.requireNonNull(sharedSpaceId, "sharedSpaceId");
        if (sharedSpaceId.isEmpty()) {
            throw new IllegalArgumentException("共用領域の ID が空です");
        }
    }

    @Override
    public String id() {
        return sharedSpaceId;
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
