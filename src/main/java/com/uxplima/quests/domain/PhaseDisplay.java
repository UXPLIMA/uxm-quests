package com.uxplima.quests.domain;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

public record PhaseDisplay(String base, Map<Assignment.Phase, String> materials) {

    private static final String SHIPPED = "PAPER";

    public PhaseDisplay {
        base = Objects.requireNonNull(base, "base").trim();
        Objects.requireNonNull(materials, "materials");
        Map<Assignment.Phase, String> copy = new EnumMap<>(Assignment.Phase.class);
        materials.forEach((phase, material) -> {
            if (!material.isBlank()) {
                copy.put(phase, material.trim());
            }
        });
        materials = Map.copyOf(copy);
        if (base.isEmpty()) {
            base = SHIPPED;
        }
    }

    public static PhaseDisplay plain() {
        return new PhaseDisplay(SHIPPED, Map.of());
    }

    public String materialFor(Assignment.Phase phase) {
        Objects.requireNonNull(phase, "phase");
        return materials.getOrDefault(phase, base);
    }
}
