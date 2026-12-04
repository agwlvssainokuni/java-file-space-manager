package com.example.filespace.config;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * 領域間の copy / move の許可ルール（FR6.1）。向きを持つ（送信元 → 送信先）。
 *
 * @param from 送信元の領域ID
 * @param to 送信先の領域ID
 * @param actions 許可する操作の集合（空不可）
 */
public record TransferRule(String from, String to, Set<TransferAction> actions) {

    /**
     * 入力を検証し、操作の集合を変更不可にする。
     *
     * @param from 送信元の領域ID（null・空文字不可）
     * @param to 送信先の領域ID（null・空文字不可）
     * @param actions 許可する操作の集合（null・空不可）
     * @throws IllegalArgumentException 入力が不正な場合
     */
    public TransferRule {
        if (from == null || from.isEmpty()) {
            throw new IllegalArgumentException("許可ルールの送信元が空です");
        }
        if (to == null || to.isEmpty()) {
            throw new IllegalArgumentException("許可ルールの送信先が空です");
        }
        if (actions == null || actions.isEmpty()) {
            throw new IllegalArgumentException("許可ルール " + from + " -> " + to + " の操作が空です");
        }
        if (actions.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("許可ルール " + from + " -> " + to + " の操作に null が含まれています");
        }
        actions = Set.copyOf(EnumSet.copyOf(actions));
    }

    /**
     * 許可ルールを作る。
     *
     * @param from 送信元の領域ID
     * @param to 送信先の領域ID
     * @param actions 許可する操作
     * @return 許可ルール
     */
    public static TransferRule of(String from, String to, TransferAction... actions) {
        return new TransferRule(from, to, new HashSet<>(Arrays.asList(actions)));
    }
}
