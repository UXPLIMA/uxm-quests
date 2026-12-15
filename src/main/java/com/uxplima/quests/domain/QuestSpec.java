package com.uxplima.quests.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;

import com.uxplima.quests.domain.reward.Reward;

public record QuestSpec(
        QuestId id,
        String rarity,
        List<TaskSpec> tasks,
        TaskRule rule,
        Reward reward,
        Wording words,
        Catalogue catalogue) {

    public QuestSpec(QuestId id, String rarity, List<TaskSpec> tasks, TaskRule rule, Reward reward, Wording words) {
        this(id, rarity, tasks, rule, reward, words, Catalogue.none());
    }

    public QuestSpec {
        Objects.requireNonNull(catalogue, "catalogue");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(rarity, "rarity");
        Objects.requireNonNull(rule, "rule");
        Objects.requireNonNull(reward, "reward");
        Objects.requireNonNull(words, "words");
        tasks = List.copyOf(Objects.requireNonNull(tasks, "tasks"));
        if (tasks.isEmpty()) {
            throw new IllegalArgumentException("a quest with no task can never be finished: " + id);
        }
        Set<QuestId> ids = new LinkedHashSet<>();
        for (TaskSpec task : tasks) {
            if (!ids.add(task.id())) {
                throw new IllegalArgumentException("the task is in the quest twice: " + task.id());
            }
        }
        if (rule.required() > tasks.size()) {
            throw new IllegalArgumentException(
                    "the rule asks for " + rule.required() + " of " + tasks.size() + " tasks: " + id);
        }
    }

    public static QuestSpec of(QuestId id, String rarity, List<TaskSpec> tasks) {
        return new QuestSpec(id, rarity, tasks, TaskRule.all(tasks.size()), Reward.nothing(), Wording.of(id));
    }

    public Optional<TaskSpec> task(QuestId task) {
        Objects.requireNonNull(task, "task");
        return tasks.stream().filter(held -> held.id().equals(task)).findFirst();
    }

    public Assignment assign(Instant at, RandomGenerator random, boolean started) {
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(random, "random");
        List<TaskState> states = new ArrayList<>(tasks.size());
        for (TaskSpec task : tasks) {
            states.add(task.resolve(random));
        }
        return started ? Assignment.started(id, at, states, rule) : Assignment.offered(id, at, states, rule);
    }
}
