package com.example.filespace;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * アトミックな移動の差し替え口（FR5.4）。
 *
 * <p>PoC 環境では異なるマウントポイントを用意できないため、テストでは
 * {@link java.nio.file.AtomicMoveNotSupportedException} を投げる実装を渡して、別ファイルシステムの移動を模擬する。
 */
@FunctionalInterface
interface AtomicMover {

    /** {@link Files#move} を {@link StandardCopyOption#ATOMIC_MOVE} 付きで呼ぶ標準の実装。 */
    AtomicMover DEFAULT = (source, target) -> Files.move(source, target, StandardCopyOption.ATOMIC_MOVE);

    /**
     * source を target へアトミックに移動する。
     *
     * @param source 移動元
     * @param target 移動先
     * @throws java.nio.file.AtomicMoveNotSupportedException アトミックに移動できない場合（別ファイルシステムなど）
     * @throws IOException そのほかの I/O エラー
     */
    void move(Path source, Path target) throws IOException;
}
