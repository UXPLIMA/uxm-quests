package com.uxplima.quests.domain.reward;

import java.util.Objects;

public record Milestone(int at, Reward reward) implements Comparable<Milestone> {

    public Milestone {
        if (at <= 0) {
            throw new IllegalArgumentException("a milestone is reached at a positive total, got: " + at);
        }
        Objects.requireNonNull(reward, "reward");
    }

    public boolean crossedBy(int before, int after) {
        return before < at && after >= at;
    }

    @Override
    public int compareTo(Milestone other) {
        return Integer.compare(at, other.at);
    }
}
