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

import cherry.filespace.FileSpaceManager;
import cherry.filespace.FileSpaces;
import cherry.filespace.RunSpace;
import cherry.filespace.SharedSpace;
import cherry.filespace.SpaceAccessDeniedException;
import cherry.filespace.SpaceEntry;
import cherry.filespace.SpacePath;
import cherry.filespace.TempSpace;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * 基盤の読み書き・一覧・一時領域の使い方を示す 4 つのエンドポイントと、共用領域の読み書き・一覧の 3 つの
 * エンドポイントと、別の機能ID の実行領域へ送る・実行領域から受け取る 2 つのエンドポイントと、自分の機能ID の領域・
 * 共用領域・実行領域を退避する 3 つのエンドポイント。
 *
 * <p>{@code {p}} は URL の接頭辞で、{@link FunctionIdFilter} が機能ID に変えて束縛する。コントローラは接頭辞を見ず、
 * 基盤の {@link FileSpaceManager#currentSpace()}（束縛された機能ID の領域）を操作する。共用領域のエンドポイントは
 * {@link FileSpaceManager#sharedSpace(String)} の共用領域を操作し、使えるかどうかは基盤が束縛された機能ID で判定する。
 * 実行領域のエンドポイントは {@link FileSpaceManager#runSpace(String, String)} の実行領域と、束縛された機能ID の領域の
 * あいだで copy し、許可されるかどうかは基盤が許可ルールで判定する。
 *
 * <p>どのメソッドでも、{@link FileSpaces#openManager()} でマネージャを開き、try-with-resources で閉じる。
 * マネージャはスレッドセーフではなく、閉じると払い出した一時領域を消すので、1 リクエストの中だけで使う。
 *
 * <p>{@code {*path}} は複数の階層（{@code a/b/c.txt}）を受け、Spring が URL をデコードした値を、先頭の {@code /} を
 * 取ってから基盤の {@link SpacePath} に渡す。パスの検証（{@code ..} の拒否など）は基盤に任せる。
 * 本文は {@code application/octet-stream} のバイト列で受け、ファイル API は直接使わない（{@code MultipartFile#transferTo}
 * も使わない。基盤を迂回するため）。本文全体をメモリに載せるので、大きなファイルは対象外とする。
 */
@RestController
public class FileController {

    private final FileSpaces fileSpaces;
    private final SampleProperties properties;

    /**
     * コントローラを作る。
     *
     * @param fileSpaces 基盤
     * @param properties 事例の設定（一時領域の例で許す拡張子）
     */
    public FileController(FileSpaces fileSpaces, SampleProperties properties) {
        this.fileSpaces = fileSpaces;
        this.properties = properties;
    }

    /**
     * ファイルを書く。
     *
     * @param path 領域の中の相対パス（先頭に {@code /} が付いた値）
     * @param overwrite 既にあるときに上書きするか（既定は {@code false}。上書きしなければ 409）
     * @param body ファイルの中身
     * @return 204
     */
    @PutMapping(path = "/{p}/files/{*path}", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public ResponseEntity<Void> write(
            @PathVariable String path,
            @RequestParam(defaultValue = "false") boolean overwrite,
            @RequestBody byte[] body) {
        try (FileSpaceManager manager = fileSpaces.openManager()) {
            manager.write(manager.currentSpace().path(stripLeadingSlash(path)), body, overwrite);
        }
        return ResponseEntity.noContent().build();
    }

    /**
     * ファイルを読む。
     *
     * @param path 領域の中の相対パス（先頭に {@code /} が付いた値）
     * @return ファイルの中身
     */
    @GetMapping(path = "/{p}/files/{*path}")
    public ResponseEntity<byte[]> read(@PathVariable String path) {
        byte[] content;
        try (FileSpaceManager manager = fileSpaces.openManager()) {
            content = manager.readAllBytes(manager.currentSpace().path(stripLeadingSlash(path)));
        }
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).body(content);
    }

    /**
     * ディレクトリの中を一覧する。
     *
     * @param dir 領域の中のディレクトリの相対パス（既定は領域のルート）
     * @return 要素ごとの名前（{@code name}）と種別（{@code type}：{@code FILE} または {@code DIRECTORY}）
     */
    @GetMapping(path = "/{p}/files", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<Map<String, String>> list(@RequestParam(defaultValue = "") String dir) {
        List<SpaceEntry> entries;
        try (FileSpaceManager manager = fileSpaces.openManager()) {
            entries = manager.listFiles(manager.currentSpace().path(dir));
        }
        return toItems(entries);
    }

    /**
     * 一時領域の使い方の例。本文を一時領域に書き、拡張子を確かめてから、機能ID の領域の {@code imports/{name}} へ移す。
     *
     * <p>一時領域は、払い出したマネージャの中だけで有効なので、1 リクエストの中で完結させる。
     * 一時領域と現在の機能ID の領域とのあいだの移動は、基盤の許可ルールを設定しなくても認められる。
     * マネージャを閉じると、一時領域は消える。
     *
     * @param name ファイル名
     * @param body ファイルの中身
     * @return 201
     */
    @PostMapping(path = "/{p}/imports/{name}", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public ResponseEntity<Void> importFile(@PathVariable String name, @RequestBody byte[] body) {
        try (FileSpaceManager manager = fileSpaces.openManager()) {
            TempSpace temp = manager.createTempSpace();
            SpacePath staged = temp.path(name);
            manager.write(staged, body, false);
            String extension = staged.extension().toLowerCase(Locale.ROOT);
            if (extension.isEmpty() || !properties.allowedExtensions().contains(extension)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "許可していない拡張子です");
            }
            manager.move(staged, manager.currentSpace().path("imports").resolve(name));
        }
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    // ---- 共用領域 ----

    /**
     * 共用領域にファイルを書く。動きは {@link #write} と同じ。
     *
     * @param sharedId 共用領域の ID
     * @param path 共用領域の中の相対パス（先頭に {@code /} が付いた値）
     * @param overwrite 既にあるときに上書きするか（既定は {@code false}。上書きしなければ 409）
     * @param body ファイルの中身
     * @return 204。共用領域が設定にない場合は 404、現在の機能ID に許可されていない場合は 403
     */
    @PutMapping(path = "/{p}/shared/{sharedId}/files/{*path}", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public ResponseEntity<Void> writeShared(
            @PathVariable String sharedId,
            @PathVariable String path,
            @RequestParam(defaultValue = "false") boolean overwrite,
            @RequestBody byte[] body) {
        try (FileSpaceManager manager = fileSpaces.openManager()) {
            manager.write(sharedSpace(manager, sharedId).path(stripLeadingSlash(path)), body, overwrite);
        }
        return ResponseEntity.noContent().build();
    }

    /**
     * 共用領域のファイルを読む。動きは {@link #read} と同じ。
     *
     * @param sharedId 共用領域の ID
     * @param path 共用領域の中の相対パス（先頭に {@code /} が付いた値）
     * @return ファイルの中身。共用領域が設定にない場合は 404、現在の機能ID に許可されていない場合は 403
     */
    @GetMapping(path = "/{p}/shared/{sharedId}/files/{*path}")
    public ResponseEntity<byte[]> readShared(@PathVariable String sharedId, @PathVariable String path) {
        byte[] content;
        try (FileSpaceManager manager = fileSpaces.openManager()) {
            content = manager.readAllBytes(sharedSpace(manager, sharedId).path(stripLeadingSlash(path)));
        }
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).body(content);
    }

    /**
     * 共用領域のディレクトリの中を一覧する。動きは {@link #list} と同じ。
     *
     * @param sharedId 共用領域の ID
     * @param dir 共用領域の中のディレクトリの相対パス（既定は共用領域のルート）
     * @return 要素ごとの名前（{@code name}）と種別（{@code type}）。共用領域が設定にない場合は 404、
     *     現在の機能ID に許可されていない場合は 403
     */
    @GetMapping(path = "/{p}/shared/{sharedId}/files", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<Map<String, String>> listShared(
            @PathVariable String sharedId, @RequestParam(defaultValue = "") String dir) {
        List<SpaceEntry> entries;
        try (FileSpaceManager manager = fileSpaces.openManager()) {
            entries = manager.listFiles(sharedSpace(manager, sharedId).path(dir));
        }
        return toItems(entries);
    }

    /**
     * 共用領域のハンドルを取る。設定にない共用領域（{@link FileSpaceManager#sharedSpace} の拒否）は 404 にする。
     * ハンドルを取った後の操作の拒否（許可されていない機能ID）は、{@link ApiExceptionHandler}
     * が 403 にする。
     *
     * <p>このため、許可されていない機能ID にも、共用領域の ID があるかどうか（404 か 403 か）は分かる。ID は秘密の
     * 情報ではないので受け入れる。ID の有無も隠したいアプリでは、両方を同じ状態コードにすればよい。
     */
    private static SharedSpace sharedSpace(FileSpaceManager manager, String sharedId) {
        try {
            return manager.sharedSpace(sharedId);
        } catch (SpaceAccessDeniedException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "共用領域がありません", e);
        }
    }

    // ---- 実行領域（送る・受け取る） ----

    /**
     * 自分の機能ID の領域にあるファイルを、別の機能ID の実行領域の同じ相対パスへ送る（copy）。
     *
     * <p>バッチの実行ごとの入力を、Web の処理が実行領域に置く例。実行領域のハンドルは
     * {@link FileSpaceManager#runSpace(String, String)} で取る。送れるかどうかは、基盤が自分の機能ID から
     * 実行領域の持ち主の機能ID への許可ルール（{@code COPY}）で判定する。送信元は残る。
     *
     * @param functionId 実行領域の持ち主の機能ID
     * @param runName 実行識別名
     * @param path 両方の領域の中の相対パス（先頭に {@code /} が付いた値）
     * @return 201。実行領域が設定にない場合は 404、許可ルールがない場合は 403、送信元がない場合は 404、
     *     送信先が既にある場合は 409、パスが規則に合わない場合は 400
     */
    @PostMapping(path = "/{p}/runs/{functionId}/{runName}/send/{*path}")
    public ResponseEntity<Void> sendToRun(
            @PathVariable String functionId, @PathVariable String runName, @PathVariable String path) {
        try (FileSpaceManager manager = fileSpaces.openManager()) {
            RunSpace run = runSpace(manager, functionId, runName);
            String relative = stripLeadingSlash(path);
            manager.copy(manager.currentSpace().path(relative), run.path(relative));
        }
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    /**
     * 別の機能ID の実行領域にあるファイルを、自分の機能ID の領域の同じ相対パスへ受け取る（copy）。
     *
     * <p>バッチの実行ごとの結果を、Web の処理が受け取る例。受け取れるかどうかは、基盤が実行領域の持ち主の機能ID から
     * 自分の機能ID への許可ルール（{@code COPY}）で判定する。実行領域のファイルは残る。
     *
     * @param functionId 実行領域の持ち主の機能ID
     * @param runName 実行識別名
     * @param path 両方の領域の中の相対パス（先頭に {@code /} が付いた値）
     * @return 201。状態コードは {@link #sendToRun} と同じ
     */
    @PostMapping(path = "/{p}/runs/{functionId}/{runName}/receive/{*path}")
    public ResponseEntity<Void> receiveFromRun(
            @PathVariable String functionId, @PathVariable String runName, @PathVariable String path) {
        try (FileSpaceManager manager = fileSpaces.openManager()) {
            RunSpace run = runSpace(manager, functionId, runName);
            String relative = stripLeadingSlash(path);
            manager.copy(run.path(relative), manager.currentSpace().path(relative));
        }
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    /**
     * 実行領域のハンドルを取る。設定にない実行領域（{@link FileSpaceManager#runSpace} の拒否）は 404 にする。
     * ハンドルを取った後の操作の拒否（許可ルールがない）は、{@link ApiExceptionHandler} が 403 にする。
     */
    private static RunSpace runSpace(FileSpaceManager manager, String functionId, String runName) {
        try {
            return manager.runSpace(functionId, runName);
        } catch (SpaceAccessDeniedException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "実行領域がありません", e);
        }
    }

    // ---- 退避 ----

    /**
     * 自分の機能ID の領域の中身を、領域の直下の {@code backup/<日時>/} へ退避する。
     *
     * <p>ファイルは同じ相対パスで退避先へ移り、ディレクトリは元にも残る。状態コードは、拒否が 403、退避先が既にある
     * （同じ時刻の 2 回目）が 409、領域の直下の {@code backup} がディレクトリでないが 400。途中の失敗は
     * {@link ApiExceptionHandler} が原因の型で決める（移している最中に別の主体が項目を消せば 404 など）ので、500 とは限らない。
     *
     * @return 201。本文は {@code {"backup": "backup/<日時>"}}（退避先の、領域のルートからの相対パス）
     */
    @PostMapping(path = "/{p}/backup", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, String>> backup() {
        SpacePath destination;
        try (FileSpaceManager manager = fileSpaces.openManager()) {
            destination = manager.backup(manager.currentSpace());
        }
        return backupCreated(destination);
    }

    /**
     * 共用領域の中身を退避する。動きは {@link #backup()} と同じ。
     *
     * @param sharedId 共用領域の ID
     * @return 201。本文は {@link #backup()} と同じ。共用領域が設定にない場合は 404、現在の機能ID に許可されていない
     *     場合は 403、ほかは {@link #backup()} と同じ
     */
    @PostMapping(path = "/{p}/shared/{sharedId}/backup", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, String>> backupShared(@PathVariable String sharedId) {
        SpacePath destination;
        try (FileSpaceManager manager = fileSpaces.openManager()) {
            destination = manager.backup(sharedSpace(manager, sharedId));
        }
        return backupCreated(destination);
    }

    /**
     * 実行領域の中身を退避する。動きは {@link #backup()} と同じ。
     *
     * <p>運用の担当が、次の実行の前にバッチの実行領域を退避する例（{@code /batch/runs/func-batch/run-1/backup}）。
     * 退避できるのは、自分の機能ID の実行領域だけで、許可ルールは見ない。
     *
     * @param functionId 実行領域の持ち主の機能ID
     * @param runName 実行識別名
     * @return 201。本文は {@link #backup()} と同じ。実行領域が設定にない場合は 404、自分の機能ID の実行領域でない
     *     場合は 403、ほかは {@link #backup()} と同じ
     */
    @PostMapping(path = "/{p}/runs/{functionId}/{runName}/backup", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, String>> backupRun(@PathVariable String functionId, @PathVariable String runName) {
        SpacePath destination;
        try (FileSpaceManager manager = fileSpaces.openManager()) {
            destination = manager.backup(runSpace(manager, functionId, runName));
        }
        return backupCreated(destination);
    }

    /** 退避の応答（201、本文は退避先の相対パス）を作る。 */
    private static ResponseEntity<Map<String, String>> backupCreated(SpacePath destination) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("backup", destination.relativePath()));
    }

    /** 一覧の要素を、名前と種別の対応表にする。 */
    private static List<Map<String, String>> toItems(List<SpaceEntry> entries) {
        List<Map<String, String>> result = new ArrayList<>();
        for (SpaceEntry entry : entries) {
            Map<String, String> item = new LinkedHashMap<>();
            item.put("name", entry.path().fileName());
            item.put("type", entry.type().name());
            result.add(item);
        }
        return result;
    }

    /** {@code {*path}} の値の先頭の {@code /} を取る。 */
    private static String stripLeadingSlash(String path) {
        return path.startsWith("/") ? path.substring(1) : path;
    }
}
