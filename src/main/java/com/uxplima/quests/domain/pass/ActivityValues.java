package com.uxplima.quests.domain.pass;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

public record ActivityValues(
        boolean enabled, Map<String, Worth> blocks, Map<String, Worth> mobs, Worth anyBlock, Worth anyMob) {

    public ActivityValues {
        blocks = upperCased(Objects.requireNonNull(blocks, "blocks"));
        mobs = upperCased(Objects.requireNonNull(mobs, "mobs"));
        Objects.requireNonNull(anyBlock, "anyBlock");
        Objects.requireNonNull(anyMob, "anyMob");
    }

    public static ActivityValues off() {
        return new ActivityValues(false, Map.of(), Map.of(), Worth.nothing(), Worth.nothing());
    }

    public record Worth(int experience, double chance) {

        public Worth {
            if (experience < 0) {
                throw new IllegalArgumentException("nothing is worth less than nothing, got: " + experience);
            }
            if (chance < 0 || chance > 1) {
                throw new IllegalArgumentException("a chance is between nothing and one, got: " + chance);
            }
        }

        public static Worth nothing() {
            return new Worth(0, 0);
        }

        public int drawnWith(RandomGenerator random) {
            Objects.requireNonNull(random, "random");
            if (experience <= 0 || chance <= 0) {
                return 0;
            }
            return chance >= 1 || random.nextDouble() < chance ? experience : 0;
        }
    }

    public int forBlock(String block, RandomGenerator random) {
        return worth(blocks, block, anyBlock).drawnWith(random);
    }

    public int forMob(String mob, RandomGenerator random) {
        return worth(mobs, mob, anyMob).drawnWith(random);
    }

    private static Worth worth(Map<String, Worth> written, String name, Worth otherwise) {
        return Optional.ofNullable(
                        written.get(Objects.requireNonNull(name, "name").toUpperCase(Locale.ROOT)))
                .orElse(otherwise);
    }

    private static Map<String, Worth> upperCased(Map<String, Worth> written) {
        Map<String, Worth> upper = new java.util.LinkedHashMap<>(written.size());
        written.forEach((name, worth) -> upper.put(name.trim().toUpperCase(Locale.ROOT), worth));
        return Map.copyOf(upper);
    }
}
