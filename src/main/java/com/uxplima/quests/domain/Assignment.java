package com.uxplima.quests.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.jspecify.annotations.Nullable;

public record Assignment(
        QuestId quest,
        Instant assignedAt,
        List<TaskState> tasks,
        TaskRule rule,
        Assignment.Phase phase,
        @Nullable Instant claimedAt) {

    public Assignment(QuestId quest, Instant assignedAt, List<TaskState> tasks, TaskRule rule, Phase phase) {
        this(quest, assignedAt, tasks, rule, phase, null);
    }

    public enum Phase {
        NOT_STARTED,
        IN_PROGRESS,
        COMPLETE_UNCLAIMED,
        CLAIMED
    }

    public Assignment {
        Objects.requireNonNull(quest, "quest");
        Objects.requireNonNull(assignedAt, "assignedAt");
        Objects.requireNonNull(rule, "rule");
        Objects.requireNonNull(phase, "phase");
        tasks = List.copyOf(Objects.requireNonNull(tasks, "tasks"));
        if (tasks.isEmpty()) {
            throw new IllegalArgumentException("a quest with no task can never be finished: " + quest);
        }
        Set<QuestId> ids = new LinkedHashSet<>();
        for (TaskState task : tasks) {
            if (!ids.add(task.task())) {
                throw new IllegalArgumentException("the task is in the quest twice: " + task.task());
            }
        }
        if (rule.required() > tasks.size()) {
            throw new IllegalArgumentException(
                    "the rule asks for " + rule.required() + " of " + tasks.size() + " tasks: " + quest);
        }
    }

    public static Assignment started(QuestId quest, Instant at, List<TaskState> tasks, TaskRule rule) {
        return new Assignment(quest, at, tasks, rule, Phase.IN_PROGRESS);
    }

    public static Assignment offered(QuestId quest, Instant at, List<TaskState> tasks, TaskRule rule) {
        return new Assignment(quest, at, tasks, rule, Phase.NOT_STARTED);
    }

    public boolean finished() {
        return tasks.stream().filter(TaskState::complete).count() >= rule.required();
    }

    public int done() {
        return (int) Math.min(
                rule.required(), tasks.stream().filter(TaskState::complete).count());
    }

    public boolean accepts(QuestId task) {
        Objects.requireNonNull(task, "task");
        if (phase != Phase.IN_PROGRESS) {
            return false;
        }
        if (rule.sequential()) {
            return next().map(open -> open.task().equals(task)).orElse(false);
        }
        return tasks.stream().anyMatch(state -> state.task().equals(task) && !state.complete());
    }

    public Optional<TaskState> next() {
        return tasks.stream().filter(state -> !state.complete()).findFirst();
    }

    public Assignment advance(QuestId task, int amount) {
        Objects.requireNonNull(task, "task");
        if (!accepts(task)) {
            return this;
        }
        List<TaskState> moved = new ArrayList<>(tasks.size());
        for (TaskState state : tasks) {
            moved.add(state.task().equals(task) ? state.plus(amount) : state);
        }
        Assignment next = new Assignment(quest, assignedAt, moved, rule, phase, claimedAt);
        return next.finished() ? next.withPhase(Phase.COMPLETE_UNCLAIMED) : next;
    }

    public Assignment finishNow() {
        if (phase == Phase.CLAIMED) {
            return this;
        }
        List<TaskState> done = new ArrayList<>(tasks.size());
        for (TaskState state : tasks) {
            done.add(state.plus(state.progress().remaining()));
        }
        return new Assignment(quest, assignedAt, done, rule, Phase.COMPLETE_UNCLAIMED, claimedAt);
    }

    public Assignment start() {
        return phase == Phase.NOT_STARTED ? withPhase(Phase.IN_PROGRESS) : this;
    }

    public Assignment claim(Instant at) {
        Objects.requireNonNull(at, "at");
        if (phase != Phase.COMPLETE_UNCLAIMED) {
            throw new IllegalStateException("nothing is owed on " + quest + ", the phase is " + phase);
        }
        return new Assignment(quest, assignedAt, tasks, rule, Phase.CLAIMED, at);
    }

    public Optional<Instant> paidAt() {
        return Optional.ofNullable(claimedAt);
    }

    private Assignment withPhase(Phase next) {
        return new Assignment(quest, assignedAt, tasks, rule, next, claimedAt);
    }
}
