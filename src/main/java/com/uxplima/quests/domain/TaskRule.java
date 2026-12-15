package com.uxplima.quests.domain;

public record TaskRule(int required, boolean sequential) {

    public TaskRule {
        if (required < 1) {
            throw new IllegalArgumentException("required must be at least 1, got: " + required);
        }
    }

    public static TaskRule all(int tasks) {
        return new TaskRule(tasks, false);
    }

    public static TaskRule inOrder(int tasks) {
        return new TaskRule(tasks, true);
    }

    public static TaskRule anyOf(int required) {
        return new TaskRule(required, false);
    }
}
