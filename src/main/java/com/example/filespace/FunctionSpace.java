package com.example.filespace;

import java.util.Objects;

/**
 * 機能IDに紐づく領域（FR2）。同じ機能IDの処理間で共用され、{@link FileSpaceManager#close()} では削除されない。
 *
 * @param functionId 機能ID（= 領域ID）
 */
public record FunctionSpace(String functionId) implements Space {

    /**
     * 入力を検証する。
     *
     * @param functionId 機能ID（null・空文字不可）
     */
    public FunctionSpace {
        Objects.requireNonNull(functionId, "functionId");
        if (functionId.isEmpty()) {
            throw new IllegalArgumentException("機能ID が空です");
        }
    }

    @Override
    public String id() {
        return functionId;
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
