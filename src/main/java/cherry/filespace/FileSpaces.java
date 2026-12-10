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
import cherry.filespace.config.RunSpaceDefinition;
import cherry.filespace.config.SharedSpaceDefinition;
import cherry.filespace.config.SpaceDefinition;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * 設定から領域ルートを初期化し、{@link FileSpaceManager} を払い出す入口。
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
    /** 共用領域の ID → ルートの実パス。 */
    private final Map<String, Path> sharedRoots;
    /** 共用領域の ID → 使ってよい機能ID の集合。集合は {@link SharedSpaceDefinition} が不変にしている。 */
    private final Map<String, Set<String>> sharedMembers;
    /** 実行領域（機能ID と実行識別名の組）→ ルートの実パス。 */
    private final Map<RunSpace, Path> runRoots;

    private FileSpaces(FileSpacesConfig config, Map<String, Path> functionRoots, @Nullable Path tempRoot,
            Map<String, Path> sharedRoots, Map<String, Set<String>> sharedMembers, Map<RunSpace, Path> runRoots) {
        this.config = config;
        this.policy = TransferPolicy.from(config);
        this.functionRoots = Map.copyOf(functionRoots);
        this.tempRoot = tempRoot;
        this.sharedRoots = Map.copyOf(sharedRoots);
        this.sharedMembers = Map.copyOf(sharedMembers);
        this.runRoots = Map.copyOf(runRoots);
    }

    /**
     * 設定に従って領域ルートを初期化する。存在しない領域ルートは作る。
     *
     * <p>共用領域と実行領域のルートも、領域の定義に続けて同じ手順で作り、検査する。重なりの検査は、
     * 共用領域と実行領域を含むすべての領域のルートについて、基底ディレクトリをまたいで実パスで行う。
     *
     * @param config 設定
     * @return 初期化済みの基盤
     * @throws IllegalArgumentException 基底ディレクトリが存在しない・ディレクトリでない場合、
     *     領域ルート（共用領域・実行領域を含む）がシンボリックリンクなどで基底ディレクトリの外に出る場合、
     *     領域ルートどうしが重なる場合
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
            Path rootReal = createRoot("領域 " + space.id(), space.id(), baseReal, space.subPath(), allRoots);
            if (space.ephemeral()) {
                tempRoot = rootReal;
            } else {
                functionRoots.put(space.id(), rootReal);
            }
        }

        // 共用領域も同じ手順で作り、それまでのすべての領域のルートと重ならないことを確かめる
        Map<String, Path> sharedRoots = new HashMap<>();
        Map<String, Set<String>> sharedMembers = new HashMap<>();
        for (SharedSpaceDefinition shared : config.sharedSpaces()) {
            // FileSpacesConfig が、基底ディレクトリが定義済みであることを確かめているので、null にならない
            Path baseReal = Objects.requireNonNull(baseReals.get(shared.baseDirectory()), "baseReal");
            Path rootReal = createRoot("共用領域 " + shared.id(), shared.id(), baseReal, shared.subPath(), allRoots);
            sharedRoots.put(shared.id(), rootReal);
            sharedMembers.put(shared.id(), shared.functionIds());
        }

        // 実行領域も同じ手順で作り、それまでのすべての領域のルートと重ならないことを確かめる
        Map<RunSpace, Path> runRoots = new HashMap<>();
        for (RunSpaceDefinition run : config.runSpaces()) {
            // FileSpacesConfig が、基底ディレクトリが定義済みであることを確かめているので、null にならない
            Path baseReal = Objects.requireNonNull(baseReals.get(run.baseDirectory()), "baseReal");
            Path rootReal = createRoot("実行領域 " + run.id(), run.id(), baseReal, run.subPath(), allRoots);
            runRoots.put(new RunSpace(run.functionId(), run.runName()), rootReal);
        }
        return new FileSpaces(config, functionRoots, tempRoot, sharedRoots, sharedMembers, runRoots);
    }

    /**
     * 領域ルートを作り、実パスに解決し、基底ディレクトリの配下であることと、それまでのすべての領域のルートと
     * （どちらの向きでも）重ならないことを確かめる。確かめたルートは {@code allRoots} に加える。
     *
     * @param label メッセージ用の領域の名前（例：「領域 FUNC_A」「共用領域 shared-a」）
     * @param id 領域ID（重なりのメッセージ用）
     * @param baseReal 基底ディレクトリの実パス
     * @param subPath サブパス（空文字なら基底ディレクトリ自体）
     * @param allRoots それまでに確かめた領域のルート（ID → 実パス）
     * @return 領域ルートの実パス
     */
    private static Path createRoot(String label, String id, Path baseReal, String subPath,
            List<Map.Entry<String, Path>> allRoots) {
        Path root = subPath.isEmpty() ? baseReal : baseReal.resolve(subPath);
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new SpaceIoException(label + " のルートを作れません: " + root, e);
        }
        Path rootReal = toRealPath(root);
        if (!rootReal.startsWith(baseReal)) {
            throw new IllegalArgumentException(label + " のルートが基底ディレクトリの外にあります: " + rootReal);
        }
        for (Map.Entry<String, Path> other : allRoots) {
            if (rootReal.startsWith(other.getValue()) || other.getValue().startsWith(rootReal)) {
                throw new IllegalArgumentException(
                        label + " と " + other.getKey() + " のルートが重なっています: " + rootReal);
            }
        }
        allRoots.add(Map.entry(id, rootReal));
        return rootReal;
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
        // 標準の時計：サーバーの既定のタイムゾーンの時計（Clock.systemDefaultZone() と同じもの）
        return openManager(mover, linkCreator, Clock.system(ZoneId.systemDefault()));
    }

    /** テスト用：退避（{@link FileSpaceManager#backup}）の時刻を取る時計を差し替えたマネージャを作る。 */
    FileSpaceManager openManager(Clock clock) {
        return openManager(AtomicMover.DEFAULT, LinkCreator.DEFAULT, clock);
    }

    /**
     * テスト用：アトミックな移動・ハードリンクの作成・退避の時計を差し替えたマネージャを作る。
     *
     * <p>標準の時計は、サーバーの既定のタイムゾーンの時計である。利用側から時計やタイムゾーンを選ぶ方法は設けない。
     */
    FileSpaceManager openManager(AtomicMover mover, LinkCreator linkCreator, Clock clock) {
        return new DefaultFileSpaceManager(this, mover, linkCreator, clock);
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

    /** 共用領域のルートの実パス。未定義なら空。 */
    Optional<Path> sharedRoot(String sharedSpaceId) {
        return Optional.ofNullable(sharedRoots.get(sharedSpaceId));
    }

    /** 機能ID が、共用領域の使ってよい機能ID に含まれるか。未定義の共用領域なら false。 */
    boolean isSharedMember(String sharedSpaceId, String functionId) {
        Set<String> members = sharedMembers.get(sharedSpaceId);
        return members != null && members.contains(functionId);
    }

    /** 実行領域のルートの実パス。設定にない組なら空。 */
    Optional<Path> runRoot(RunSpace run) {
        return Optional.ofNullable(runRoots.get(run));
    }

    /** 機能ID と実行識別名の組が、設定にある実行領域か。 */
    boolean isRunDefined(String functionId, String runName) {
        // RunSpace は空文字・/ を含む実行識別名を受け付けないので、先に見る
        if (functionId.isEmpty() || runName.isEmpty() || runName.indexOf('/') >= 0) {
            return false;
        }
        return runRoots.containsKey(new RunSpace(functionId, runName));
    }

    private static Path toRealPath(Path path) {
        try {
            return path.toRealPath();
        } catch (IOException e) {
            throw new SpaceIoException("実パスを解決できません: " + path, e);
        }
    }
}
