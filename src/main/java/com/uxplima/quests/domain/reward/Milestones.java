package com.uxplima.quests.domain.reward;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record Milestones(List<Milestone> steps) {

    public Milestones {
        List<Milestone> sorted = new ArrayList<>(Objects.requireNonNull(steps, "steps"));
        sorted.sort(null);
        for (int index = 1; index < sorted.size(); index++) {
            if (sorted.get(index).at() == sorted.get(index - 1).at()) {
                throw new IllegalArgumentException("two milestones are written at the same total: "
                        + sorted.get(index).at());
            }
        }
        steps = List.copyOf(sorted);
    }

    public static Milestones none() {
        return new Milestones(List.of());
    }

    public boolean empty() {
        return steps.isEmpty();
    }

    public List<Milestone> reached(int before, int after) {
        List<Milestone> crossed = new ArrayList<>();
        for (Milestone milestone : steps) {
            if (milestone.crossedBy(before, after)) {
                crossed.add(milestone);
            }
        }
        return List.copyOf(crossed);
    }

    public List<String> pay(int before, int after, java.util.random.RandomGenerator random) {
        Objects.requireNonNull(random, "random");
        List<String> lines = new ArrayList<>();
        for (Milestone milestone : reached(before, after)) {
            lines.addAll(milestone.reward().resolve(random));
        }
        return List.copyOf(lines);
    }
}
