package com.uxplima.quests.domain;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

public record Catalogue(String category, List<QuestId> requires, Duration cooldown) {

    private static final Catalogue NONE = new Catalogue("", List.of(), Duration.ZERO);

    public Catalogue {
        category = Objects.requireNonNull(category, "category").trim();
        requires = List.copyOf(Objects.requireNonNull(requires, "requires"));
        Objects.requireNonNull(cooldown, "cooldown");
        if (cooldown.isNegative()) {
            throw new IllegalArgumentException("a cooldown must not be negative, got: " + cooldown);
        }
    }

    public static Catalogue none() {
        return NONE;
    }

    public boolean sorted() {
        return !category.isEmpty();
    }

    public boolean waits() {
        return !cooldown.isZero();
    }
}
