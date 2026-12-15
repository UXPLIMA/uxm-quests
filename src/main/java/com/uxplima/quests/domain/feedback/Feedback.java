package com.uxplima.quests.domain.feedback;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public record Feedback(Map<Moment, List<String>> events) {

    private static final Feedback SILENT = new Feedback(Map.of());

    public Feedback {
        Objects.requireNonNull(events, "events");
        Map<Moment, List<String>> copy = new EnumMap<>(Moment.class);
        events.forEach((moment, lines) -> copy.put(moment, List.copyOf(lines)));
        events = Map.copyOf(copy);
    }

    public static Feedback none() {
        return SILENT;
    }

    public boolean answersForAnything() {
        return !events.isEmpty();
    }

    public boolean answersFor(Moment moment) {
        return events.containsKey(Objects.requireNonNull(moment, "moment"));
    }

    public Optional<List<String>> at(Moment moment) {
        return Optional.ofNullable(events.get(Objects.requireNonNull(moment, "moment")));
    }

    public static Optional<List<String>> resolve(Moment moment, List<Feedback> levels) {
        Objects.requireNonNull(moment, "moment");
        Objects.requireNonNull(levels, "levels");
        for (Feedback level : levels) {
            Optional<List<String>> found = level.at(moment);
            if (found.isPresent()) {
                return found;
            }
        }
        return Optional.empty();
    }

    public enum Moment {
        STARTED,
        PROGRESSED,
        COMPLETED,
        PAID;

        public String key() {
            return name().toLowerCase(Locale.ROOT).replace('_', '-');
        }

        public static Optional<Moment> named(String written) {
            Objects.requireNonNull(written, "written");
            for (Moment moment : values()) {
                if (moment.key().equalsIgnoreCase(written.trim())) {
                    return Optional.of(moment);
                }
            }
            return Optional.empty();
        }
    }
}
