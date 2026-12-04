package com.example.filespace;

/**
 * ファイル操作基盤が投げる非チェック例外の共通基底クラス（FR7.1）。
 *
 * <p>実行時のファイル操作の失敗はすべてこの系統で表す。設定の不正（起動時の設定ミス）は
 * この系統ではなく {@link IllegalArgumentException} で表す（FR7.5）。
 */
public class SpaceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * メッセージを指定して例外を作る。
     *
     * @param message 詳細メッセージ
     */
    public SpaceException(String message) {
        super(message);
    }

    /**
     * メッセージと原因を指定して例外を作る。
     *
     * @param message 詳細メッセージ
     * @param cause 原因
     */
    public SpaceException(String message, Throwable cause) {
        super(message, cause);
    }
}
