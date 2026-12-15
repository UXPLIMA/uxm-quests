package com.uxplima.quests.domain.checked;

import java.util.Objects;

public record Spot(String world, double x, double y, double z) {

    public Spot {
        Objects.requireNonNull(world, "world");
    }

    public double distanceTo(String otherWorld, double otherX, double otherY, double otherZ) {
        Objects.requireNonNull(otherWorld, "otherWorld");
        if (!world.equalsIgnoreCase(otherWorld)) {
            return Double.MAX_VALUE;
        }
        double dx = x - otherX;
        double dy = y - otherY;
        double dz = z - otherZ;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
