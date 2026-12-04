package com.example.filespace;

import java.util.Optional;

/**
 * 領域と、その領域内の正規化済み相対パスの組を表す値オブジェクト（FR1）。
 *
 * <p>相対パスは {@code /} 区切りの要素列で、領域ルートは空文字で表す。{@code ..}・先頭 {@code /}・
 * {@code .} だけの要素・空要素・バックスラッシュ・NUL 文字を含むパスは作れない（FR1.2）。
 * 同じ領域と同じ相対パスを持つものは等しい（FR1.5）。
 */
public interface SpacePath {

    /**
     * 所属する領域を返す。
     *
     * @return 領域
     */
    Space space();

    /**
     * 領域ルートからの相対パスを返す。領域ルートは空文字。
     *
     * @return 相対パス
     */
    String relativePath();

    /**
     * 末尾の要素名を返す。領域ルートでは空文字。
     *
     * @return 末尾の要素名
     */
    String fileName();

    /**
     * 1 つ上のパスを返す。領域ルートでは空。
     *
     * @return 親パス
     */
    Optional<SpacePath> parent();

    /**
     * 子の相対パスを結合した新しいパスを返す（FR1.3）。
     *
     * @param childRelativePath 子の相対パス（{@link #of(Space, String)} と同じ規則で検証する）
     * @return 結合したパス
     * @throws InvalidSpacePathException 子の相対パスが規則に違反する場合
     */
    SpacePath resolve(String childRelativePath);

    /**
     * 領域ルートを表すパスを作る。
     *
     * @param space 領域
     * @return 領域ルート
     */
    static SpacePath root(Space space) {
        return of(space, "");
    }

    /**
     * 領域と相対パスからパスを作る。
     *
     * @param space 領域
     * @param relativePath 相対パス
     * @return 領域内パス
     * @throws InvalidSpacePathException 相対パスが規則に違反する場合
     */
    static SpacePath of(Space space, String relativePath) {
        return SpacePathSupport.create(space, relativePath);
    }
}
