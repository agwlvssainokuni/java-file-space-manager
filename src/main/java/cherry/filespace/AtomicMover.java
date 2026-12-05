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
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * アトミックな移動の差し替え口（FR5.4）。
 *
 * <p>move の最初の試みと、copy の最終段（一時名から最終名への付け替え。FR2.3）の両方で使う。
 * PoC 環境では異なるマウントポイントを用意できないため、テストでは
 * {@link java.nio.file.AtomicMoveNotSupportedException} を投げる実装を渡して、別ファイルシステムの移動を模擬する。
 * また、付け替えの直前に最終名を作る実装を渡して、付け替え直前の割り込みを模擬する。
 */
@FunctionalInterface
interface AtomicMover {

    /** {@link Files#move} を {@link StandardCopyOption#ATOMIC_MOVE} 付きで呼ぶ標準の実装。 */
    AtomicMover DEFAULT = (source, target) -> Files.move(source, target, StandardCopyOption.ATOMIC_MOVE);

    /**
     * source を target へアトミックに移動する。
     *
     * @param source 移動元
     * @param target 移動先
     * @throws java.nio.file.AtomicMoveNotSupportedException アトミックに移動できない場合（別ファイルシステムなど）
     * @throws IOException そのほかの I/O エラー
     */
    void move(Path source, Path target) throws IOException;
}
