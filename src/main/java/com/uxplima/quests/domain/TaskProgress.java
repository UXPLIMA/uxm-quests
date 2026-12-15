package com.uxplima.quests.domain;

public record TaskProgress(int done, int required) {

    public TaskProgress {
        if (required < 1) {
            throw new IllegalArgumentException("required must be at least 1, got: " + required);
        }
        if (done < 0) {
            throw new IllegalArgumentException("done must not be negative, got: " + done);
        }
    }

    public static TaskProgress none(int required) {
        return new TaskProgress(0, required);
    }

    public boolean complete() {
        return done >= required;
    }

    public int remaining() {
        return Math.max(0, required - done);
    }

    public double share() {
        return Math.min(1.0, (double) done / required);
    }

    public TaskProgress plus(int amount) {
        return new TaskProgress(Math.max(0, done + amount), required);
    }
}
