package com.uxplima.quests.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.random.RandomGenerator;

import com.uxplima.quests.application.port.TotalsStore;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.Totals;
import com.uxplima.quests.domain.reward.Milestones;

public final class PayMilestones {

    private final TotalsStore totals;

    public PayMilestones(TotalsStore totals) {
        this.totals = Objects.requireNonNull(totals, "totals");
    }

    public List<String> count(
            UUID player, QuestId group, int quests, Milestones ofTheGroup, Milestones overall, RandomGenerator random) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(ofTheGroup, "ofTheGroup");
        Objects.requireNonNull(overall, "overall");
        Objects.requireNonNull(random, "random");
        if (quests <= 0) {
            return List.of();
        }
        if (!totals.ready(player)) {
            return List.of();
        }
        Totals before = totals.find(player);
        Totals after = before.plus(group, quests);
        totals.save(player, after);

        List<String> lines = new ArrayList<>(ofTheGroup.pay(before.in(group), after.in(group), random));
        lines.addAll(overall.pay(before.overall(), after.overall(), random));
        return List.copyOf(lines);
    }
}
