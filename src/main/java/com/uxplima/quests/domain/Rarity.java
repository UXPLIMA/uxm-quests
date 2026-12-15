package com.uxplima.quests.domain;

import java.util.Locale;
import java.util.Objects;

public record Rarity(String name, double weight, int least, int most) {

    public static final int NO_CEILING = Integer.MAX_VALUE;

    public Rarity {
        Objects.requireNonNull(name, "name");
        name = name.toLowerCase(Locale.ROOT);
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (!(weight > 0)) {
            throw new IllegalArgumentException("weight must be above zero, got: " + weight);
        }
        if (least < 0) {
            throw new IllegalArgumentException("least must not be negative, got: " + least);
        }
        if (most < least) {
            throw new IllegalArgumentException("most must not be below least, got: " + most + " < " + least);
        }
    }

    public static Rarity weighing(String name, double weight) {
        return new Rarity(name, weight, 0, NO_CEILING);
    }

    public static Rarity bucket(String name, double weight, int size) {
        return new Rarity(name, weight, size, size);
    }

    public boolean guaranteed() {
        return least > 0;
    }
}
