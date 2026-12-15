package com.uxplima.quests.domain;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.random.RandomGenerator;

public sealed interface TaskOption {

    List<String> values();

    List<String> resolve(RandomGenerator random);

    boolean drawn();

    record Fixed(String value) implements TaskOption {

        public Fixed {
            Objects.requireNonNull(value, "value");
            if (value.isBlank()) {
                throw new IllegalArgumentException("value must not be blank");
            }
            value = value.trim().toUpperCase(Locale.ROOT);
        }

        @Override
        public List<String> values() {
            return List.of(value);
        }

        @Override
        public List<String> resolve(RandomGenerator random) {
            return values();
        }

        @Override
        public boolean drawn() {
            return false;
        }
    }

    record AnyOf(List<String> values) implements TaskOption {

        public AnyOf {
            values = normalise(values);
        }

        @Override
        public List<String> resolve(RandomGenerator random) {
            return values;
        }

        @Override
        public boolean drawn() {
            return false;
        }
    }

    record Raw(String value) implements TaskOption {

        public Raw {
            Objects.requireNonNull(value, "value");
            value = value.trim();
        }

        @Override
        public List<String> values() {
            return List.of(value);
        }

        @Override
        public List<String> resolve(RandomGenerator random) {
            return values();
        }

        @Override
        public boolean drawn() {
            return false;
        }
    }

    record OneOf(List<String> values) implements TaskOption {

        public OneOf {
            values = normalise(values);
        }

        @Override
        public List<String> resolve(RandomGenerator random) {
            Objects.requireNonNull(random, "random");
            return List.of(values.get(random.nextInt(values.size())));
        }

        @Override
        public boolean drawn() {
            return true;
        }
    }

    private static List<String> normalise(List<String> values) {
        Objects.requireNonNull(values, "values");
        List<String> kept = values.stream()
                .map(value -> value.trim().toUpperCase(Locale.ROOT))
                .filter(value -> !value.isEmpty())
                .distinct()
                .toList();
        if (kept.isEmpty()) {
            throw new IllegalArgumentException("the option holds no value");
        }
        return kept;
    }
}
