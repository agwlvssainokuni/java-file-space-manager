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

import cherry.filespace.config.FileSpacesConfig;
import cherry.filespace.config.TransferAction;
import cherry.filespace.config.TransferRule;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * 明示の許可ルール（機能ID領域どうし）をまとめた、1 つの許可テーブル（FR6.5, FR1.6）。
 *
 * <p>許可テーブルは設定に書いた明示ルールだけを持つ。同じ {@code (送信元, 送信先)} のルールが複数あれば、
 * 操作の和集合にまとめる。一時領域（{@code @temp}）を含む自動生成ルールはない。一時領域どうし、
 * 一時領域と自機能ID領域の間の転送は、{@link FileSpaceManager} の実装がこの表を見ずに許可する（FR1.2）。
 * 一時領域と他の機能ID領域の間の転送は、一時領域を「現在の機能ID」に置き換えてこの表で判定する（FR1.3）。
 *
 * <p>このクラスは許可テーブルの判定だけを行う。「どちらかが自領域であること」などの前提条件は
 * {@link FileSpaceManager} の実装が判定する（FR3.3）。不変であり、スレッド間で共有できる。
 */
public final class TransferPolicy {

    private record Key(String from, String to) {
    }

    private final Map<Key, Set<TransferAction>> table;

    private TransferPolicy(Map<Key, Set<TransferAction>> table) {
        this.table = Map.copyOf(table);
    }

    /**
     * 設定から許可テーブルを作る。
     *
     * @param config 設定
     * @return 許可テーブル
     */
    public static TransferPolicy from(FileSpacesConfig config) {
        Objects.requireNonNull(config, "config");
        Map<Key, Set<TransferAction>> table = new HashMap<>();
        for (TransferRule rule : config.transfers()) {
            table.merge(new Key(rule.from(), rule.to()), rule.actions(), TransferPolicy::union);
        }
        return new TransferPolicy(table);
    }

    private static Set<TransferAction> union(Set<TransferAction> a, Set<TransferAction> b) {
        EnumSet<TransferAction> merged = EnumSet.copyOf(a);
        merged.addAll(b);
        return Set.copyOf(merged);
    }

    /**
     * {@code (送信元, 送信先, 操作)} の明示ルールがあるかを返す。
     *
     * <p>許可テーブルは明示ルールだけを持つため、{@code currentFunctionId} は判定に使わない。
     * 公開 API のシグネチャを変えないために引数として残している。
     *
     * @param fromId 送信元の機能ID
     * @param toId 送信先の機能ID
     * @param action 操作
     * @param currentFunctionId 現在の機能ID（判定には使わない）
     * @return 許可されていれば true
     */
    public boolean allows(String fromId, String toId, TransferAction action, @Nullable String currentFunctionId) {
        Objects.requireNonNull(action, "action");
        Set<TransferAction> actions = table.get(new Key(fromId, toId));
        return actions != null && actions.contains(action);
    }

    /**
     * 2 つの領域の間に、向きを問わず copy または move の明示ルールがあるかを返す（FR1.5 の listFiles 用）。
     *
     * <p>{@code currentFunctionId} は判定に使わない（{@link #allows} と同じ理由で残している）。
     *
     * @param a 機能ID
     * @param b 機能ID
     * @param currentFunctionId 現在の機能ID（判定には使わない）
     * @return どちらかの向きにルールがあれば true
     */
    public boolean hasAnyRule(String a, String b, @Nullable String currentFunctionId) {
        return table.containsKey(new Key(a, b)) || table.containsKey(new Key(b, a));
    }
}
