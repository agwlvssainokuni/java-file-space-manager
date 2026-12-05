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
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * 実パスによる境界検証（FR8）。
 *
 * <p>すべての解決は、領域ルートの実パス（{@code toRealPath()} 済み）を基準に行う。相対パスは
 * {@link SpacePathSupport#validate(String)} で検証済みである前提（{@code ..} などを含まない）。
 */
final class PathGuard {

    private PathGuard() {
    }

    /**
     * 対象を、シンボリックリンクをたどった実パスに解決し、領域ルート配下にあることを検証する（FR8.1〜FR8.3）。
     *
     * <p>対象が存在しない場合は、存在する最も近い祖先（シンボリックリンク自体も「存在する」とみなす）までを
     * 実パスに解決し、残りの要素を結合してから検証する（FR8.2）。リンク先が存在しないシンボリックリンクは、
     * 書き込み時にリンク先（領域外かもしれない）にファイルが作られてしまうため拒否する。
     *
     * @param rootReal 領域ルートの実パス
     * @param relativePath 検証済みの相対パス
     * @return 領域ルート配下にある、解決済みのパス
     * @throws SpaceAccessDeniedException 領域外に到達する、またはリンク先のないリンクを含む場合
     * @throws SpaceIoException 実パスを解決できなかった場合
     */
    static Path resolveFollowing(Path rootReal, String relativePath) {
        Path target = relativePath.isEmpty() ? rootReal : rootReal.resolve(relativePath);
        Deque<String> rest = new ArrayDeque<>();
        Path existing = target;
        while (!Files.exists(existing, LinkOption.NOFOLLOW_LINKS)) {
            Path name = existing.getFileName();
            Path parent = existing.getParent();
            if (name == null || parent == null || !existing.startsWith(rootReal) || existing.equals(rootReal)) {
                throw new SpaceIoException("領域ルートが存在しません: " + rootReal,
                        new NoSuchFileException(rootReal.toString()));
            }
            rest.push(name.toString());
            existing = parent;
        }
        Path real;
        try {
            real = existing.toRealPath();
        } catch (NoSuchFileException e) {
            throw new SpaceAccessDeniedException("リンク先が存在しないシンボリックリンクは使えません: " + relativePath);
        } catch (IOException e) {
            throw new SpaceIoException("実パスを解決できません: " + relativePath, e);
        }
        Path resolved = real;
        for (String segment : rest) {
            resolved = resolved.resolve(segment);
        }
        checkInside(rootReal, resolved, relativePath);
        return resolved;
    }

    /**
     * 対象自体（末尾の要素がシンボリックリンクならリンク自体）を指すパスに解決する。親ディレクトリは実パスに
     * 解決して、領域ルート配下にあることを検証する。delete と copy / move の送信元で使う（R-07 の方針）。
     *
     * <p>多重の防御として、末尾の要素が {@code .} または {@code ..} なら拒否する（レビュー指摘 R-01）。
     * {@code a/..} のような末尾の要素は、{@code Path#resolve} では正規化されずに残り、{@code startsWith} の
     * 検証を通ったまま領域ルートそのもの（またはその親）を指してしまうためである。
     *
     * @param rootReal 領域ルートの実パス
     * @param relativePath 検証済みの相対パス
     * @return 対象自体を指すパス（領域ルートなら {@code rootReal}）
     * @throws InvalidSpacePathException 末尾の要素が {@code .} または {@code ..} の場合
     * @throws SpaceAccessDeniedException 親ディレクトリが領域外に到達する場合
     * @throws SpaceIoException 実パスを解決できなかった場合
     */
    static Path resolveEntry(Path rootReal, String relativePath) {
        if (relativePath.isEmpty()) {
            return rootReal;
        }
        int slash = relativePath.lastIndexOf('/');
        String parent = slash < 0 ? "" : relativePath.substring(0, slash);
        String name = relativePath.substring(slash + 1);
        if (name.equals(".") || name.equals("..")) {
            throw new InvalidSpacePathException("末尾が . または .. のパスは使えません: " + relativePath);
        }
        Path entry = resolveFollowing(rootReal, parent).resolve(name);
        checkInside(rootReal, entry, relativePath);
        return entry;
    }

    /**
     * パス自体がシンボリックリンクかを、リンクをたどらずに調べる。
     *
     * @param path 対象
     * @return シンボリックリンクなら true
     */
    static boolean isSymbolicLink(Path path) {
        return Files.isSymbolicLink(path);
    }

    private static void checkInside(Path rootReal, Path resolved, String relativePath) {
        if (!resolved.startsWith(rootReal)) {
            throw new SpaceAccessDeniedException("領域外に到達するパスです: " + relativePath);
        }
    }
}
