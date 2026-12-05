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
 * 処理単位ごとに払い出される一時領域。
 *
 * <p>{@link FileSpaceManager#createTempSpace()} で作る。{@link #id()} は {@code @temp} 領域の
 * ルート配下に作られた一意なディレクトリ名である。自領域かどうかは ID で決まり、その ID を払い出したインスタンスの
 * 中では、同じ ID で作った {@code TempSpace} も自領域として扱う。ほかのインスタンスは、自分が払い出していない ID の
 * 一時領域を自領域とみなさず、操作を拒否する。
 *
 * @param id 一時領域の一意な名前
 */
public record TempSpace(String id) implements Space {

    /**
     * 入力を検証する。
     *
     * @param id 一時領域の一意な名前（null・空文字不可）
     */
    public TempSpace {
        Objects.requireNonNull(id, "id");
        if (id.isEmpty()) {
            throw new IllegalArgumentException("一時領域の ID が空です");
        }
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
