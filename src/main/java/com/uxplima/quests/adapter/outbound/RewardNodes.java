package com.uxplima.quests.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.uxplima.quests.domain.reward.Milestone;
import com.uxplima.quests.domain.reward.Milestones;
import com.uxplima.quests.domain.reward.Reward;
import org.spongepowered.configurate.ConfigurationNode;

final class RewardNodes {

    private RewardNodes() {}

    static Reward reward(ConfigurationNode node) {
        Objects.requireNonNull(node, "node");
        if (node.virtual() || node.empty()) {
            return Reward.nothing();
        }
        List<String> lines = lines(node).stream()
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .toList();
        return lines.isEmpty() ? Reward.nothing() : new Reward(lines);
    }

    static Milestones milestones(ConfigurationNode node) {
        Objects.requireNonNull(node, "node");
        List<Milestone> steps = new ArrayList<>();
        for (ConfigurationNode step : node.childrenList()) {
            steps.add(new Milestone(step.node("at").getInt(0), reward(step.node("rewards"))));
        }
        return steps.isEmpty() ? Milestones.none() : new Milestones(steps);
    }

    private static List<String> lines(ConfigurationNode node) {
        if (!node.isList()) {
            return List.of(node.getString(""));
        }
        return node.childrenList().stream().map(child -> child.getString("")).toList();
    }
}
