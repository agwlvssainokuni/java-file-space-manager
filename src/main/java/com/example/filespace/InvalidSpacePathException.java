package com.example.filespace;

/**
 * 領域内の相対パスが規則に違反したことを表す例外（FR7.2）。
 *
 * <p>{@code ..} や先頭 {@code /} を含むパス、自分自身の配下への copy / move などで投げる。
 */
public class InvalidSpacePathException extends SpaceException {

    private static final long serialVersionUID = 1L;

    /**
     * メッセージを指定して例外を作る。
     *
     * @param message 詳細メッセージ
     */
    public InvalidSpacePathException(String message) {
        super(message);
    }
}
