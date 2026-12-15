package com.uxplima.quests.domain;

import java.util.random.RandomGenerator;

public record AmountRange(int least, int most) {

    public AmountRange {
        if (least < 1) {
            throw new IllegalArgumentException("least must be at least 1, got: " + least);
        }
        if (most < least) {
            throw new IllegalArgumentException("most must not be below least, got: " + most + " < " + least);
        }
    }

    public static AmountRange exactly(int amount) {
        return new AmountRange(amount, amount);
    }

    public boolean fixed() {
        return least == most;
    }

    public int draw(RandomGenerator random) {
        return fixed() ? least : random.nextInt(least, most + 1);
    }
}
