package com.uxplima.quests.adapter.outbound;

import java.util.Objects;

import com.uxplima.quests.domain.pass.ActivityValues;

public record PassSettings(
        boolean enabled, boolean fromTasks, ActivityValues activity, int leaderboardSize, BoardHologram board) {

    public PassSettings {
        Objects.requireNonNull(activity, "activity");
        Objects.requireNonNull(board, "board");
        if (leaderboardSize < 1) {
            throw new IllegalArgumentException("a leaderboard shows at least one row, got: " + leaderboardSize);
        }
    }

    public static PassSettings off() {
        return new PassSettings(false, true, ActivityValues.off(), 10, BoardHologram.none());
    }

    public record BoardHologram(
            boolean enabled, String pass, String world, double x, double y, double z, java.time.Duration refresh) {

        public BoardHologram {
            Objects.requireNonNull(pass, "pass");
            Objects.requireNonNull(world, "world");
            Objects.requireNonNull(refresh, "refresh");
            if (refresh.isNegative() || refresh.isZero()) {
                throw new IllegalArgumentException("a board is drawn again every so often, got: " + refresh);
            }
        }

        public static BoardHologram none() {
            return new BoardHologram(false, "", "", 0, 0, 0, java.time.Duration.ofSeconds(30));
        }
    }

    public boolean fromActivity() {
        return enabled && activity.enabled();
    }
}
