package com.uxplima.quests.domain;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public record Totals(Map<QuestId, Integer> byGroup) {

    public Totals {
        Objects.requireNonNull(byGroup, "byGroup");
        Map<QuestId, Integer> kept = new LinkedHashMap<>();
        byGroup.forEach((group, count) -> {
            Objects.requireNonNull(group, "group");
            if (count == null || count < 0) {
                throw new IllegalArgumentException("a total must not be negative, got: " + count + " for " + group);
            }
            if (count > 0) {
                kept.put(group, count);
            }
        });
        byGroup = Map.copyOf(kept);
    }

    public static Totals none() {
        return new Totals(Map.of());
    }

    public int in(QuestId group) {
        Objects.requireNonNull(group, "group");
        return byGroup.getOrDefault(group, 0);
    }

    public int overall() {
        return byGroup.values().stream().mapToInt(Integer::intValue).sum();
    }

    public Totals plus(QuestId group, int quests) {
        Objects.requireNonNull(group, "group");
        if (quests < 0) {
            throw new IllegalArgumentException("a total only grows, got: " + quests);
        }
        if (quests == 0) {
            return this;
        }
        Map<QuestId, Integer> next = new LinkedHashMap<>(byGroup);
        next.merge(group, quests, Integer::sum);
        return new Totals(next);
    }
}
