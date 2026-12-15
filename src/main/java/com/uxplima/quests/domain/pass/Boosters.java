package com.uxplima.quests.domain.pass;

import java.time.Instant;
import java.util.Collection;
import java.util.Objects;

public record Boosters(Collection<Booster> running) {

    public Boosters {
        running = java.util.List.copyOf(Objects.requireNonNull(running, "running"));
    }

    public static Boosters none() {
        return new Boosters(java.util.List.of());
    }

    public record Booster(double multiplier, Instant until) {

        public Booster {
            Objects.requireNonNull(until, "until");
            if (multiplier <= 0) {
                throw new IllegalArgumentException("a booster multiplies by more than nothing, got: " + multiplier);
            }
        }

        public boolean runningAt(Instant now) {
            return Objects.requireNonNull(now, "now").isBefore(until);
        }
    }

    public double multiplierAt(Instant now) {
        Objects.requireNonNull(now, "now");
        double product = 1;
        for (Booster booster : running) {
            if (booster.runningAt(now)) {
                product *= booster.multiplier();
            }
        }
        return product;
    }

    public int applyTo(int earned, Instant now) {
        if (earned <= 0) {
            return earned;
        }
        double multiplied = earned * multiplierAt(now);
        return Math.max(1, (int) Math.floor(multiplied));
    }
}
