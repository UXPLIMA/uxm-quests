package com.uxplima.quests.application;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

import com.uxplima.quests.application.port.Progress;
import com.uxplima.quests.domain.event.Occurrence;
import com.uxplima.quests.domain.pass.ActivityValues;

public final class ActivityExperience implements Progress {

    private static final String BLOCK_BREAK = "block-break";

    private static final String MOB_KILL = "mob-kill";

    private final Progress delegate;

    private final Passes passes;

    private final Supplier<ActivityValues> values;

    private final Supplier<RandomGenerator> random;

    public ActivityExperience(
            Progress delegate, Passes passes, Supplier<ActivityValues> values, Supplier<RandomGenerator> random) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.passes = Objects.requireNonNull(passes, "passes");
        this.values = Objects.requireNonNull(values, "values");
        this.random = Objects.requireNonNull(random, "random");
    }

    @Override
    public void record(UUID player, Occurrence occurrence) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(occurrence, "occurrence");
        delegate.record(player, occurrence);
        ActivityValues worth = values.get();
        if (!worth.enabled() || occurrence.amount() <= 0) {
            return;
        }
        int earned = earnedFrom(occurrence, worth);
        if (earned > 0) {
            passes.earn(player, earned);
        }
    }

    private int earnedFrom(Occurrence occurrence, ActivityValues worth) {
        RandomGenerator source = random.get();
        return switch (occurrence.type()) {
            case BLOCK_BREAK -> worth.forBlock(occurrence.fact("block"), source);
            case MOB_KILL -> worth.forMob(occurrence.fact("mob"), source);
            default -> 0;
        };
    }
}
