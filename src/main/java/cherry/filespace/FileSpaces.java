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

import cherry.filespace.config.BaseDirectory;
import cherry.filespace.config.FileSpacesConfig;
import cherry.filespace.config.SpaceDefinition;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * 設定から領域ルートを初期化し、{@link FileSpaceManager} を払い出す入口（FR6.6, FR2.4）。
 *
 * <p>アプリ起動時に 1 回 {@link #initialize(FileSpacesConfig)} で作り、アプリ全体で共有する。
 * 処理単位（1 リクエスト、1 バッチ処理）ごとに {@link #openManager()} で {@link FileSpaceManager} を作る。
 * このクラスは不変であり、スレッド間で共有できる。
 *
 * <pre>{@code
 * FileSpaces spaces = FileSpaces.initialize(config);
 * ScopedValue.where(ExecutionContext.FUNCTION_ID, "FUNC_INGEST").run(() -> {
 *     try (FileSpaceManager manager = spaces.openManager()) {
 *         ...
 *     }
 * });
 * }</pre>
 */
public final class FileSpaces {

    private final FileSpacesConfig config;
    private final TransferPolicy policy;
    private final Map<String, Path> functionRoots;
    /** 一時領域（{@code @temp}）のルートの実パス。定義されていなければ null。 */
    private final @Nullable Path tempRoot;

    private FileSpaces(FileSpacesConfig config, Map<String, Path> functionRoots, @Nullable Path tempRoot) {
        this.config = config;
        this.policy = TransferPolicy.from(config);
        this.functionRoots = Map.copyOf(functionRoots);
        this.tempRoot = tempRoot;
    }

    /**
     * 設定に従って領域ルートを初期化する。存在しない領域ルートは作る（FR6.6）。
     *
     * @param config 設定
     * @return 初期化済みの基盤
     * @throws IllegalArgumentException 基底ディレクトリが存在しない・ディレクトリでない場合、
     *     領域ルートがシンボリックリンクなどで基底ディレクトリの外に出る場合、領域ルートどうしが重なる場合
     * @throws SpaceIoException 領域ルートを作れなかった、または実パスを解決できなかった場合
     */
    public static FileSpaces initialize(FileSpacesConfig config) {
        Objects.requireNonNull(config, "config");
        Map<String, Path> baseReals = new HashMap<>();
        for (BaseDirectory base : config.baseDirectories()) {
            if (!Files.isDirectory(base.path())) {
                throw new IllegalArgumentException(
                        "基底ディレクトリ " + base.name() + " が存在しないか、ディレクトリではありません: " + base.path());
            }
            baseReals.put(base.name(), toRealPath(base.path()));
        }

        Map<String, Path> functionRoots = new HashMap<>();
        @Nullable Path tempRoot = null;
        List<Map.Entry<String, Path>> allRoots = new ArrayList<>();
        for (SpaceDefinition space : config.spaces()) {
            // FileSpacesConfig が、領域の参照する基底ディレクトリが定義済みであることを確かめているので、null にならない
            Path baseReal = Objects.requireNonNull(baseReals.get(space.baseDirectory()), "baseReal");
            Path root = space.subPath().isEmpty() ? baseReal : baseReal.resolve(space.subPath());
            try {
                Files.createDirectories(root);
            } catch (IOException e) {
                throw new SpaceIoException("領域 " + space.id() + " のルートを作れません: " + root, e);
            }
            Path rootReal = toRealPath(root);
            if (!rootReal.startsWith(baseReal)) {
                throw new IllegalArgumentException(
                        "領域 " + space.id() + " のルートが基底ディレクトリの外にあります: " + rootReal);
            }
            for (Map.Entry<String, Path> other : allRoots) {
                if (rootReal.startsWith(other.getValue()) || other.getValue().startsWith(rootReal)) {
                    throw new IllegalArgumentException(
                            "領域 " + space.id() + " と " + other.getKey() + " のルートが重なっています: " + rootReal);
                }
            }
            allRoots.add(Map.entry(space.id(), rootReal));
            if (space.ephemeral()) {
                tempRoot = rootReal;
            } else {
                functionRoots.put(space.id(), rootReal);
            }
        }
        return new FileSpaces(config, functionRoots, tempRoot);
    }

    /**
     * 処理単位ごとの {@link FileSpaceManager} を作る。使い終わったら必ず閉じる。
     *
     * @return 新しいマネージャ
     */
    public FileSpaceManager openManager() {
        return openManager(AtomicMover.DEFAULT, LinkCreator.DEFAULT);
    }

    /** テスト用：アトミックな移動を差し替えたマネージャを作る。 */
    FileSpaceManager openManager(AtomicMover mover) {
        return openManager(mover, LinkCreator.DEFAULT);
    }

    /** テスト用：アトミックな移動とハードリンクの作成を差し替えたマネージャを作る。 */
    FileSpaceManager openManager(AtomicMover mover, LinkCreator linkCreator) {
        return new DefaultFileSpaceManager(this, mover, linkCreator);
    }

    /**
     * 設定を返す。
     *
     * @return 設定
     */
    public FileSpacesConfig config() {
        return config;
    }

    /**
     * 許可テーブルを返す。
     *
     * @return 許可テーブル
     */
    public TransferPolicy policy() {
        return policy;
    }

    /** 機能ID領域のルートの実パス。未定義なら空。 */
    Optional<Path> functionRoot(String functionId) {
        return Optional.ofNullable(functionRoots.get(functionId));
    }

    /** 一時領域（{@code @temp}）のルートの実パス。定義されていなければ空。 */
    Optional<Path> tempRoot() {
        return Optional.ofNullable(tempRoot);
    }

    private static Path toRealPath(Path path) {
        try {
            return path.toRealPath();
        } catch (IOException e) {
            throw new SpaceIoException("実パスを解決できません: " + path, e);
        }
    }
}
