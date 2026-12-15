package com.uxplima.quests.domain.event;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public record Occurrence(String type, Map<String, String> facts, int amount) {

    public Occurrence {
        Objects.requireNonNull(type, "type");
        type = type.trim().toLowerCase(Locale.ROOT);
        if (type.isEmpty()) {
            throw new IllegalArgumentException("an occurrence must name a type");
        }
        facts = normalise(Objects.requireNonNull(facts, "facts"));
    }

    public static Occurrence of(String type, Map<String, String> facts) {
        return new Occurrence(type, facts, 1);
    }

    public Occurrence reversed() {
        return new Occurrence(type, facts, -Math.abs(amount));
    }

    public String fact(String name) {
        return facts.getOrDefault(Objects.requireNonNull(name, "name"), "");
    }

    private static Map<String, String> normalise(Map<String, String> facts) {
        Map<String, String> upper = new LinkedHashMap<>(facts.size());
        for (Map.Entry<String, String> entry : facts.entrySet()) {
            upper.put(entry.getKey(), entry.getValue().trim().toUpperCase(Locale.ROOT));
        }
        return Map.copyOf(upper);
    }
}
