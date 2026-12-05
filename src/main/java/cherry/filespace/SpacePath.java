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

import java.util.Optional;

/**
 * 領域と、その領域内の正規化済み相対パスの組を表す値オブジェクト（FR1）。
 *
 * <p>相対パスは {@code /} 区切りの要素列で、領域ルートは空文字で表す。{@code ..}・先頭 {@code /}・
 * {@code .} だけの要素・空要素・バックスラッシュ・NUL 文字を含むパスは作れない（FR1.2）。
 * 同じ領域と同じ相対パスを持つものは等しい（FR1.5）。
 *
 * <p>この型は {@code sealed} で、実装は {@link SpacePathSupport} の中の 1 つに限る。利用側が独自に実装して、
 * 検証を経ない相対パス（{@code ..} など）を渡すことはできない（レビュー指摘 R-01）。
 */
public sealed interface SpacePath permits SpacePathSupport.DefaultSpacePath {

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
     * 末尾の要素名（{@link #fileName()}）の拡張子を、ドットを含めずに返す。拡張子がなければ空文字。
     *
     * <p>拡張子は、要素名の最後のドットより後ろの文字列とする。ただし、次の場合は拡張子なし（空文字）とする。
     * <ul>
     *   <li>ドットがない（{@code README}）
     *   <li>最後のドットが先頭にある（{@code .hidden}）
     *   <li>最後のドットが末尾にある（{@code a.}、{@code c...}）
     *   <li>領域ルート（要素名が空文字）
     * </ul>
     *
     * <p>大文字と小文字は変えずに返す。例：{@code report.csv} → {@code csv}、{@code archive.tar.gz} → {@code gz}、
     * {@code IMAGE.PNG} → {@code PNG}、{@code .hidden.txt} → {@code txt}、{@code a..b} → {@code b}。
     *
     * @return 拡張子（ドットを含まない）。拡張子がなければ空文字
     */
    default String extension() {
        String name = fileName();
        int dot = name.lastIndexOf('.');
        if (dot <= 0 || dot == name.length() - 1) {
            return "";
        }
        return name.substring(dot + 1);
    }

    /**
     * 末尾の要素名（{@link #fileName()}）から、拡張子とその前のドットを除いた文字列を返す。
     *
     * <p>拡張子（{@link #extension()}）が空文字なら、{@link #fileName()} と同じ値を返す。拡張子があるときは、
     * {@code baseName() + "." + extension()} が {@link #fileName()} と等しい。
     * 例：{@code report.csv} → {@code report}、{@code archive.tar.gz} → {@code archive.tar}、
     * {@code .hidden} → {@code .hidden}、{@code .hidden.txt} → {@code .hidden}、{@code a.} → {@code a.}、
     * {@code a..b} → {@code a.}。領域ルートでは空文字。
     *
     * @return 拡張子を除いた要素名
     */
    default String baseName() {
        String name = fileName();
        String extension = extension();
        if (extension.isEmpty()) {
            return name;
        }
        return name.substring(0, name.length() - extension.length() - 1);
    }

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
