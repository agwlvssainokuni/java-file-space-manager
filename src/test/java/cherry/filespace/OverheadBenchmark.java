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

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * オーバーヘッドの計測。基盤経由と素の {@link Files} で、同じ操作を同じ条件で繰り返して比べる。
 *
 * <p>テストではない（合否を判定しない）。{@code ./gradlew benchmark} で実行し、結果を設計メモ（docs/design-notes.md の 8 章）に記録する。
 * 引数：作業ディレクトリ [計測回数 [ウォームアップ回数 [ラウンド数]]]
 */
public final class OverheadBenchmark {

    private static final int FILE_SIZE = 1024;
    private static final int FILES_IN_SET = 100;
    private static final int FILES_IN_LIST_DIR = 20;

    private final int iterations;
    private final int warmup;
    private final int rounds;
    private final byte[] payload = new byte[FILE_SIZE];

    private OverheadBenchmark(int iterations, int warmup, int rounds) {
        this.iterations = iterations;
        this.warmup = warmup;
        this.rounds = rounds;
        for (int i = 0; i < payload.length; i++) {
            payload[i] = (byte) ('a' + i % 26);
        }
    }

    /** 計測する 1 操作。引数は繰り返しの通し番号。 */
    @FunctionalInterface
    private interface Operation {
        void run(int index) throws IOException;
    }

    /** 1 種類の操作の、基盤経由と素の Files の組。 */
    private record Case(String name, Operation framework, Operation raw) {
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 1) {
            throw new IllegalArgumentException("作業ディレクトリを指定してください");
        }
        Path workDir = Path.of(args[0]).toAbsolutePath();
        int iterations = args.length > 1 ? Integer.parseInt(args[1]) : 2000;
        int warmup = args.length > 2 ? Integer.parseInt(args[2]) : 2000;
        int rounds = args.length > 3 ? Integer.parseInt(args[3]) : 5;
        new OverheadBenchmark(iterations, warmup, rounds).run(workDir);
    }

    private void run(Path workDir) throws IOException {
        deleteTree(workDir);
        Files.createDirectories(workDir.resolve("app"));
        Files.createDirectories(workDir.resolve("sftp-partner-a"));
        Files.createDirectories(workDir.resolve("sftp-partner-b"));
        Path rawRoot = Files.createDirectories(workDir.resolve("raw")).toRealPath();
        FileSpaces spaces = FileSpaces.initialize(TestConfigs.specConfig(workDir));

        List<String[]> rows = ScopedValue.where(ExecutionContext.FUNCTION_ID, TestConfigs.FUNC_INGEST).call(() -> {
            try (FileSpaceManager manager = spaces.openManager()) {
                return measureAll(manager, manager.currentSpace(), rawRoot);
            }
        });

        printReport(workDir, rows);
        deleteTree(workDir);
    }

    private List<String[]> measureAll(FileSpaceManager manager, FunctionSpace own, Path raw) {
        try {
            prepare(manager, own, raw);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        List<Case> cases = List.of(
                new Case("write (1 KiB, 上書き)",
                        i -> writeFramework(manager, own.path("set/f" + (i % FILES_IN_SET))),
                        i -> writeRaw(raw.resolve("set/f" + (i % FILES_IN_SET)))),
                new Case("read (1 KiB)",
                        i -> readFramework(manager, own.path("set/f" + (i % FILES_IN_SET))),
                        i -> readRaw(raw.resolve("set/f" + (i % FILES_IN_SET)))),
                new Case("list (" + FILES_IN_LIST_DIR + " 件のディレクトリ)",
                        i -> manager.listFiles(own.path("list")),
                        i -> listRaw(raw.resolve("list"))),
                new Case("copy (1 KiB, 新規の宛先)",
                        i -> manager.copy(own.path("set/f" + (i % FILES_IN_SET)), own.path("copies/c" + i)),
                        i -> Files.copy(raw.resolve("set/f" + (i % FILES_IN_SET)), raw.resolve("copies/c" + i))));

        List<String[]> rows = new ArrayList<>();
        for (Case c : cases) {
            try {
                rows.add(measure(c, manager, own, raw));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return rows;
    }

    private void prepare(FileSpaceManager manager, FunctionSpace own, Path raw) throws IOException {
        for (int i = 0; i < FILES_IN_SET; i++) {
            writeFramework(manager, own.path("set/f" + i));
            writeRaw(raw.resolve("set/f" + i));
        }
        for (int i = 0; i < FILES_IN_LIST_DIR; i++) {
            writeFramework(manager, own.path("list/e" + i));
            writeRaw(raw.resolve("list/e" + i));
        }
        manager.createDirectories(own.path("copies"));
        Files.createDirectories(raw.resolve("copies"));
    }

    /** ウォームアップの後、基盤経由と素の Files をラウンドごとに交互に計測する。 */
    private String[] measure(Case c, FileSpaceManager manager, FunctionSpace own, Path raw) throws IOException {
        int index = 0;
        for (int i = 0; i < warmup; i++, index++) {
            c.framework().run(index);
            c.raw().run(index);
        }
        long frameworkNanos = 0;
        long rawNanos = 0;
        for (int r = 0; r < rounds; r++) {
            long start = System.nanoTime();
            for (int i = 0; i < iterations; i++) {
                c.framework().run(index + i);
            }
            frameworkNanos += System.nanoTime() - start;

            start = System.nanoTime();
            for (int i = 0; i < iterations; i++) {
                c.raw().run(index + i);
            }
            rawNanos += System.nanoTime() - start;
            index += iterations;
        }
        resetCopies(manager, own, raw);
        long ops = (long) iterations * rounds;
        double frameworkMicros = frameworkNanos / 1_000.0 / ops;
        double rawMicros = rawNanos / 1_000.0 / ops;
        return new String[] {
            c.name(),
            String.format(Locale.ROOT, "%.2f", frameworkMicros),
            String.format(Locale.ROOT, "%.2f", rawMicros),
            String.format(Locale.ROOT, "%.2f", frameworkMicros / rawMicros)
        };
    }

    private void resetCopies(FileSpaceManager manager, FunctionSpace own, Path raw) throws IOException {
        manager.delete(own.path("copies"));
        manager.createDirectories(own.path("copies"));
        deleteTree(raw.resolve("copies"));
        Files.createDirectories(raw.resolve("copies"));
    }

    private void writeFramework(FileSpaceManager manager, SpacePath file) throws IOException {
        try (OutputStream out = manager.newOutputStream(file, true)) {
            out.write(payload);
        }
    }

    private void writeRaw(Path file) throws IOException {
        Files.createDirectories(file.getParent());
        try (OutputStream out = Files.newOutputStream(file, StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            out.write(payload);
        }
    }

    private static void readFramework(FileSpaceManager manager, SpacePath file) throws IOException {
        try (InputStream in = manager.newInputStream(file)) {
            if (in.readAllBytes().length != FILE_SIZE) {
                throw new IllegalStateException("読み込んだサイズが違います: " + file);
            }
        }
    }

    private static void readRaw(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            if (in.readAllBytes().length != FILE_SIZE) {
                throw new IllegalStateException("読み込んだサイズが違います: " + file);
            }
        }
    }

    /** 基盤の listFiles と同じ内容（属性の取得・リンクの除外・名前順）を素の Files で行う。 */
    private static void listRaw(Path dir) throws IOException {
        List<Path> entries = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            for (Path child : stream) {
                BasicFileAttributes attrs =
                        Files.readAttributes(child, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
                if (attrs.isRegularFile() || attrs.isDirectory()) {
                    entries.add(child);
                }
            }
        }
        entries.sort(Comparator.comparing(p -> p.getFileName().toString()));
        if (entries.size() != FILES_IN_LIST_DIR) {
            throw new IllegalStateException("一覧の件数が違います: " + entries.size());
        }
    }

    private void printReport(Path workDir, List<String[]> rows) {
        System.out.println("== オーバーヘッド計測 ==");
        System.out.printf("Java: %s (%s)%n", System.getProperty("java.version"), System.getProperty("java.vm.name"));
        System.out.printf("OS: %s %s (%s), CPU: %d%n", System.getProperty("os.name"), System.getProperty("os.version"),
                System.getProperty("os.arch"), Runtime.getRuntime().availableProcessors());
        System.out.printf("作業ディレクトリ: %s%n", workDir);
        System.out.printf("ファイルサイズ: %d バイト, 計測: %d 回 × %d ラウンド, ウォームアップ: %d 回%n",
                FILE_SIZE, iterations, rounds, warmup);
        System.out.println();
        System.out.println("| 操作 | 基盤経由 (µs/op) | 素の Files (µs/op) | 比率 |");
        System.out.println("|------|-----------------:|-------------------:|-----:|");
        for (String[] row : rows) {
            System.out.printf("| %s | %s | %s | %s |%n", (Object[]) row);
        }
    }

    private static void deleteTree(Path path) throws IOException {
        if (!Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
            return;
        }
        Files.walkFileTree(path, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                if (exc != null) {
                    throw exc;
                }
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
