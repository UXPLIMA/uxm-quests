package com.uxplima.quests.domain;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public record Contributions(Map<UUID, Integer> amounts) {

    public Contributions {
        Objects.requireNonNull(amounts, "amounts");
        Map<UUID, Integer> kept = new LinkedHashMap<>();
        amounts.forEach((player, amount) -> {
            Objects.requireNonNull(player, "player");
            if (amount == null || amount < 0) {
                throw new IllegalArgumentException("a contribution must not be negative, got: " + amount);
            }
            if (amount > 0) {
                kept.put(player, amount);
            }
        });
        amounts = Map.copyOf(kept);
    }

    public static Contributions none() {
        return new Contributions(Map.of());
    }

    public int by(UUID player) {
        Objects.requireNonNull(player, "player");
        return amounts.getOrDefault(player, 0);
    }

    public int total() {
        return amounts.values().stream().mapToInt(Integer::intValue).sum();
    }

    public Set<UUID> contributors() {
        return amounts.keySet();
    }

    public Contributions plus(UUID player, int amount) {
        Objects.requireNonNull(player, "player");
        if (amount <= 0) {
            return this;
        }
        Map<UUID, Integer> next = new LinkedHashMap<>(amounts);
        next.merge(player, amount, Integer::sum);
        return new Contributions(next);
    }
}
