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

package cherry.filespace.example;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.stereotype.Component;

/**
 * 基底ディレクトリを、なければ作る（FR2.3）。
 *
 * <p>基盤の {@code FileSpaces#initialize} は、基底ディレクトリが既にあることを求める。そのディレクトリを起動時に用意するため、
 * この事例の中でこのクラスだけがファイル API（{@link Files}）を直接使う。
 *
 * <p>ArchUnit のテスト（{@code FileAccessArchTest}）では、独自の {@code ImportOption} でこのクラスだけを検査の対象から外す
 * （ADR-004）。除外したクラスにファイル操作を足してもルールでは検出されないので、このクラスは小さく保ち、
 * ネストした型やラムダを持たせない。
 */
@Component
public class BaseDirectoryInitializer {

    /**
     * ディレクトリを、なければ親も含めて作る。既にあれば何もしない。
     *
     * @param directory 作るディレクトリ
     * @return 作った（または既にあった）ディレクトリ
     * @throws IllegalStateException ディレクトリを作れない場合（起動の失敗になる）
     */
    public Path ensureExists(Path directory) {
        try {
            return Files.createDirectories(directory);
        } catch (IOException e) {
            throw new IllegalStateException("基底ディレクトリを作れません（sample.base-directory を確かめてください）: "
                    + directory.toAbsolutePath(), e);
        }
    }
}
