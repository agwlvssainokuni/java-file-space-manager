package com.example.filespace;

/**
 * 操作が許可されないことを表す例外（FR7.3）。
 *
 * <p>権限違反（FR3）、シンボリックリンクなどによる領域外への到達（FR8）、領域ルートの削除・move、
 * 閉じたインスタンスの操作、未定義の機能IDの指定で投げる。
 */
public class SpaceAccessDeniedException extends SpaceException {

    private static final long serialVersionUID = 1L;

    /**
     * メッセージを指定して例外を作る。
     *
     * @param message 詳細メッセージ
     */
    public SpaceAccessDeniedException(String message) {
        super(message);
    }
}
