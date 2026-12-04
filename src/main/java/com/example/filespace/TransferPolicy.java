package com.example.filespace;

import com.example.filespace.config.FileSpacesConfig;
import com.example.filespace.config.SpaceDefinition;
import com.example.filespace.config.TransferAction;
import com.example.filespace.config.TransferRule;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 明示の許可ルールと自動生成した標準ルールをまとめた、1 つの許可テーブル（FR6.5, FR3.4, FR3.5）。
 *
 * <p>構築時に次の標準ルールを自動生成し、明示ルールとまとめる。同じ {@code (送信元, 送信先)} に明示ルールが
 * あれば、明示ルールを優先する（自動ルールは追加しない）。
 * <ul>
 *   <li>{@code @temp} ⇔ {@code @temp} の copy / move（無条件）</li>
 *   <li>{@code @temp} ⇔ 各機能ID領域 の copy / move。その機能ID領域が現在の機能IDと一致するときだけ有効</li>
 * </ul>
 *
 * <p>このクラスは許可テーブルの判定だけを行う。「どちらかが自領域であること」などの前提条件は
 * {@link FileSpaceManager} の実装が判定する（FR3.3）。不変であり、スレッド間で共有できる。
 */
public final class TransferPolicy {

    /**
     * テーブルの 1 行。
     *
     * @param actions 許可する操作
     * @param requiredFunctionId この機能IDが現在の機能IDのときだけ有効（null なら常に有効）
     */
    private record Entry(Set<TransferAction> actions, String requiredFunctionId) {
    }

    private record Key(String from, String to) {
    }

    private final Map<Key, Entry> table;

    private TransferPolicy(Map<Key, Entry> table) {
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
        Map<Key, Entry> table = new HashMap<>();
        for (TransferRule rule : config.transfers()) {
            table.merge(new Key(rule.from(), rule.to()), new Entry(rule.actions(), null), TransferPolicy::union);
        }
        Set<TransferAction> all = Set.copyOf(EnumSet.allOf(TransferAction.class));
        String temp = SpaceDefinition.TEMP_ID;
        if (config.tempSpace().isPresent()) {
            table.putIfAbsent(new Key(temp, temp), new Entry(all, null));
            for (SpaceDefinition space : config.spaces()) {
                if (space.ephemeral()) {
                    continue;
                }
                table.putIfAbsent(new Key(temp, space.id()), new Entry(all, space.id()));
                table.putIfAbsent(new Key(space.id(), temp), new Entry(all, space.id()));
            }
        }
        return new TransferPolicy(table);
    }

    private static Entry union(Entry a, Entry b) {
        EnumSet<TransferAction> merged = EnumSet.copyOf(a.actions());
        merged.addAll(b.actions());
        return new Entry(Set.copyOf(merged), null);
    }

    /**
     * {@code (送信元, 送信先, 操作)} が許可されているかを返す。
     *
     * @param fromId 送信元の領域ID（一時領域は {@code @temp}）
     * @param toId 送信先の領域ID（一時領域は {@code @temp}）
     * @param action 操作
     * @param currentFunctionId 現在の機能ID（束縛されていなければ null）
     * @return 許可されていれば true
     */
    public boolean allows(String fromId, String toId, TransferAction action, String currentFunctionId) {
        Objects.requireNonNull(action, "action");
        Entry entry = activeEntry(fromId, toId, currentFunctionId);
        return entry != null && entry.actions().contains(action);
    }

    /**
     * 2 つの領域の間に、向きを問わず有効な copy または move のルールがあるかを返す（FR3.2 の listFiles 用）。
     *
     * @param a 領域ID
     * @param b 領域ID
     * @param currentFunctionId 現在の機能ID（束縛されていなければ null）
     * @return どちらかの向きに有効なルールがあれば true
     */
    public boolean hasAnyRule(String a, String b, String currentFunctionId) {
        return activeEntry(a, b, currentFunctionId) != null || activeEntry(b, a, currentFunctionId) != null;
    }

    private Entry activeEntry(String fromId, String toId, String currentFunctionId) {
        Entry entry = table.get(new Key(fromId, toId));
        if (entry == null) {
            return null;
        }
        if (entry.requiredFunctionId() != null && !entry.requiredFunctionId().equals(currentFunctionId)) {
            return null;
        }
        return entry;
    }
}
