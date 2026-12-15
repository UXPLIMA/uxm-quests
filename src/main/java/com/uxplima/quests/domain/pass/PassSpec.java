package com.uxplima.quests.domain.pass;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.Wording;

public record PassSpec(
        QuestId id,
        Wording words,
        Ladder ladder,
        Season season,
        String premium,
        Unclaimed unclaimed,
        List<QuestId> taskGroups,
        int perQuest,
        Icons icons) {

    public PassSpec {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(words, "words");
        Objects.requireNonNull(ladder, "ladder");
        Objects.requireNonNull(season, "season");
        premium = Objects.requireNonNull(premium, "premium").trim();
        Objects.requireNonNull(unclaimed, "unclaimed");
        taskGroups = List.copyOf(Objects.requireNonNull(taskGroups, "taskGroups"));
        if (perQuest < 0) {
            throw new IllegalArgumentException("a quest cannot be worth less than nothing, got: " + perQuest);
        }
        Objects.requireNonNull(icons, "icons");
    }

    public boolean fedBy(QuestId group) {
        Objects.requireNonNull(group, "group");
        return taskGroups.contains(group);
    }

    public boolean sellsPremium() {
        return !premium.isEmpty();
    }

    public record Season(Instant startedAt, Duration length) {

        public Season {
            Objects.requireNonNull(startedAt, "startedAt");
            Objects.requireNonNull(length, "length");
            if (length.isNegative()) {
                throw new IllegalArgumentException("a season cannot be shorter than nothing, got: " + length);
            }
        }

        public boolean ends() {
            return !length.isZero();
        }

        public int numberAt(Instant now) {
            Objects.requireNonNull(now, "now");
            if (!ends() || now.isBefore(startedAt)) {
                return 1;
            }
            return (int) (Duration.between(startedAt, now).toMillis() / length.toMillis()) + 1;
        }

        public Instant closesAfter(Instant now) {
            Objects.requireNonNull(now, "now");
            if (!ends()) {
                return Instant.MAX;
            }
            return startedAt.plus(length.multipliedBy(numberAt(now)));
        }
    }

    public sealed interface Unclaimed {

        record Pay() implements Unclaimed {}

        record HoldFor(Duration span) implements Unclaimed {

            public HoldFor {
                Objects.requireNonNull(span, "span");
                if (span.isNegative() || span.isZero()) {
                    throw new IllegalArgumentException("a hold must be longer than nothing, got: " + span);
                }
            }
        }

        record Lose() implements Unclaimed {}
    }

    public record Icons(String locked, String ready, String claimed) {

        public static final Icons SHIPPED = new Icons("FURNACE_MINECART", "CHEST_MINECART", "MINECART");

        public Icons {
            locked = Objects.requireNonNull(locked, "locked").trim();
            ready = Objects.requireNonNull(ready, "ready").trim();
            claimed = Objects.requireNonNull(claimed, "claimed").trim();
        }
    }
}
