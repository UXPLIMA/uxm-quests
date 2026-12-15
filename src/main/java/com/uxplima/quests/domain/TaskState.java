package com.uxplima.quests.domain;

import java.util.Map;
import java.util.Objects;

public record TaskState(QuestId task, TaskProgress progress, Map<String, String> targets) {

    public TaskState {
        Objects.requireNonNull(task, "task");
        Objects.requireNonNull(progress, "progress");
        targets = Map.copyOf(Objects.requireNonNull(targets, "targets"));
    }

    public static TaskState none(QuestId task, int required) {
        return new TaskState(task, TaskProgress.none(required), Map.of());
    }

    public boolean complete() {
        return progress.complete();
    }

    public TaskState plus(int amount) {
        return new TaskState(task, progress.plus(amount), targets);
    }
}
