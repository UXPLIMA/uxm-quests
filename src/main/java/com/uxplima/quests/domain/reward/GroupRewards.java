package com.uxplima.quests.domain.reward;

import java.util.Objects;

public record GroupRewards(Reward set, Milestones milestones) {

    public GroupRewards {
        Objects.requireNonNull(set, "set");
        Objects.requireNonNull(milestones, "milestones");
    }

    public static GroupRewards none() {
        return new GroupRewards(Reward.nothing(), Milestones.none());
    }

    public boolean paysASet() {
        return !set.empty();
    }
}
