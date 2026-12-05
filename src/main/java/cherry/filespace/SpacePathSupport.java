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
import java.util.Optional;

/**
 * 相対パスの検証（FR1.2）と {@link SpacePath} の実装を提供する。
 *
 * <p>方針は「正規化して通す」ではなく「疑わしい表記は一律に拒否する」である（RA-Q1）。
 * {@code a/../b} のように領域内に収まる {@code ..} も拒否する。
 */
public final class SpacePathSupport {

    /**
     * 基盤が copy の作業中に使う名前の予約接頭辞（FR2.1, FR2.7）。
     * この接頭辞で始まる要素を含む相対パスは拒否し、{@code listFiles} の一覧にも含めない。
     */
    static final String RESERVED_PREFIX = ".filespace-tmp-";

    private SpacePathSupport() {
    }

    /**
     * 相対パスを検証して {@link SpacePath} を作る。
     *
     * @param space 領域（null 不可）
     * @param relativePath 相対パス
     * @return 領域内パス
     * @throws InvalidSpacePathException 相対パスが規則に違反する場合
     */
    public static SpacePath create(Space space, String relativePath) {
        Objects.requireNonNull(space, "space");
        validate(relativePath);
        return new DefaultSpacePath(space, relativePath);
    }

    /**
     * 相対パスを FR1.2 の規則で検証する。空文字（領域ルート）は受理する。
     *
     * <p>次のいずれかに当たると拒否する：null、{@code ..} の要素、先頭 {@code /}、{@code .} だけの要素、
     * 空要素（{@code a//b}、末尾 {@code /}）、バックスラッシュ、NUL 文字、予約接頭辞 {@code .filespace-tmp-}
     * で始まる要素（FR2.7。大文字小文字は区別しない）。
     *
     * @param relativePath 相対パス
     * @throws InvalidSpacePathException 規則に違反する場合
     */
    public static void validate(String relativePath) {
        if (relativePath == null) {
            throw new InvalidSpacePathException("相対パスが null です");
        }
        if (relativePath.isEmpty()) {
            return;
        }
        if (relativePath.indexOf('\\') >= 0) {
            throw new InvalidSpacePathException("バックスラッシュを含む相対パスは使えません: " + printable(relativePath));
        }
        if (relativePath.indexOf('\0') >= 0) {
            throw new InvalidSpacePathException("NUL 文字を含む相対パスは使えません: " + printable(relativePath));
        }
        if (relativePath.startsWith("/")) {
            throw new InvalidSpacePathException("先頭が / の相対パスは使えません: " + relativePath);
        }
        for (String segment : relativePath.split("/", -1)) {
            if (segment.isEmpty()) {
                throw new InvalidSpacePathException("空の要素を含む相対パスは使えません: " + relativePath);
            }
            if (segment.equals(".")) {
                throw new InvalidSpacePathException(". の要素を含む相対パスは使えません: " + relativePath);
            }
            if (segment.equals("..")) {
                throw new InvalidSpacePathException(".. の要素を含む相対パスは使えません: " + relativePath);
            }
            if (isReservedName(segment)) {
                throw new InvalidSpacePathException(
                        "予約接頭辞 " + RESERVED_PREFIX + " で始まる要素を含む相対パスは使えません: " + relativePath);
            }
        }
    }

    /**
     * 名前（1 要素）が予約接頭辞で始まるか。大文字小文字は区別しない（レビュー指摘 R-03）。
     *
     * <p>macOS の APFS や Windows の NTFS のように大文字小文字を区別しないファイルシステムでは、
     * {@code .FILESPACE-TMP-x} は作業中の一時名と同じ名前空間に入るため、同じく予約名として扱う。
     * 相対パスの検証、{@code listFiles} の除外、copy / move の送信元の検査は、すべてこの判定を使う。
     */
    static boolean isReservedName(String name) {
        return name.regionMatches(true, 0, RESERVED_PREFIX, 0, RESERVED_PREFIX.length());
    }

    private static String printable(String value) {
        return value.replace("\0", "\\0");
    }

    /**
     * {@link SpacePath} の唯一の実装。値オブジェクトとして record で表す。
     *
     * <p>{@code sealed} の {@code permits} に挙げるため、パッケージ内からは見える。コンストラクタは相対パスを
     * 検証しないので、パッケージの外に出る値は必ず {@link SpacePathSupport#create(Space, String)} などの
     * 検証済みの経路で作る。検証を経ない値は、R-01 の回帰テストが同じパッケージから作るだけである。
     */
    record DefaultSpacePath(Space space, String relativePath) implements SpacePath {

        DefaultSpacePath {
            Objects.requireNonNull(space, "space");
            Objects.requireNonNull(relativePath, "relativePath");
        }

        @Override
        public String fileName() {
            int slash = relativePath.lastIndexOf('/');
            return slash < 0 ? relativePath : relativePath.substring(slash + 1);
        }

        @Override
        public Optional<SpacePath> parent() {
            if (relativePath.isEmpty()) {
                return Optional.empty();
            }
            int slash = relativePath.lastIndexOf('/');
            String parent = slash < 0 ? "" : relativePath.substring(0, slash);
            return Optional.of(new DefaultSpacePath(space, parent));
        }

        @Override
        public SpacePath resolve(String childRelativePath) {
            validate(childRelativePath);
            if (childRelativePath.isEmpty()) {
                return this;
            }
            if (relativePath.isEmpty()) {
                return new DefaultSpacePath(space, childRelativePath);
            }
            return new DefaultSpacePath(space, relativePath + "/" + childRelativePath);
        }

        @Override
        public String toString() {
            return space.id() + ":/" + relativePath;
        }
    }
}
