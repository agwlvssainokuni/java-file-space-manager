package com.example.filespace;

import java.util.Objects;

/**
 * {@link FileSpaceManager#listFiles(SpacePath)} の返却要素（FR4.1）。
 *
 * @param path 要素の領域内パス
 * @param type 種別
 * @param size バイト数（ディレクトリは 0）
 */
public record SpaceEntry(
        SpacePath path,
        EntryType type,
        long size
) {

    /**
     * 入力を検証する。
     *
     * @param path 要素の領域内パス（null 不可）
     * @param type 種別（null 不可）
     * @param size バイト数（負数不可）
     */
    public SpaceEntry {
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(type, "type");
        if (size < 0) {
            throw new IllegalArgumentException("size が負です: " + size);
        }
    }

    /** 要素の種別。 */
    public enum EntryType {
        /** 通常のファイル。 */
        FILE,
        /** ディレクトリ。 */
        DIRECTORY
    }
}
