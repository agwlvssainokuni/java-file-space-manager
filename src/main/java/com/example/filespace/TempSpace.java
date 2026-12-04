package com.example.filespace;

import java.util.Objects;

/**
 * 処理単位ごとに払い出される一時領域（FR2.4）。
 *
 * <p>{@link FileSpaceManager#createTempSpace()} で作る。{@link #id()} は {@code @temp} 領域の
 * ルート配下に作られた一意なディレクトリ名である。払い出したインスタンス以外からは操作できず、
 * 同じ ID で手作りした {@code TempSpace} も自領域とはみなされない（FR3）。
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
