package com.uxplima.quests.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.UnaryOperator;

import com.uxplima.quests.domain.reset.ResetSchedule;

public record Board(
        QuestId group, Instant handedOutAt, List<Assignment> assignments, int rerollsUsed, boolean setPaid) {

    public sealed interface Reroll {

        record Rerolled(Board board) implements Reroll {}

        record NoneLeft(int allowance) implements Reroll {}

        record AlreadyFinished() implements Reroll {}

        record NotOnTheBoard() implements Reroll {}
    }

    public Board {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(handedOutAt, "handedOutAt");
        assignments = List.copyOf(Objects.requireNonNull(assignments, "assignments"));
        if (rerollsUsed < 0) {
            throw new IllegalArgumentException("rerollsUsed must not be negative, got: " + rerollsUsed);
        }
        Set<QuestId> quests = new LinkedHashSet<>();
        for (Assignment assignment : assignments) {
            if (!quests.add(assignment.quest())) {
                throw new IllegalArgumentException("the quest is on the board twice: " + assignment.quest());
            }
        }
    }

    public static Board of(QuestId group, Instant at, List<Assignment> assignments) {
        return new Board(group, at, assignments, 0, false);
    }

    public boolean stale(ResetSchedule reset, Instant now) {
        Objects.requireNonNull(reset, "reset");
        Objects.requireNonNull(now, "now");
        return reset.due(handedOutAt, now);
    }

    public Optional<Assignment> assignment(QuestId quest) {
        Objects.requireNonNull(quest, "quest");
        return assignments.stream()
                .filter(assignment -> assignment.quest().equals(quest))
                .findFirst();
    }

    public int finished() {
        return (int) assignments.stream().filter(Assignment::finished).count();
    }

    public boolean complete() {
        return !assignments.isEmpty() && finished() == assignments.size();
    }

    public Board advance(QuestId quest, QuestId task, int amount) {
        Objects.requireNonNull(quest, "quest");
        Objects.requireNonNull(task, "task");
        return replace(quest, held -> held.advance(task, amount));
    }

    public Board start(QuestId quest) {
        Objects.requireNonNull(quest, "quest");
        return replace(quest, Assignment::start);
    }

    public Board claim(QuestId quest, Instant at) {
        Objects.requireNonNull(quest, "quest");
        Objects.requireNonNull(at, "at");
        return replace(quest, assignment -> assignment.claim(at));
    }

    public Board put(Assignment replacement) {
        Objects.requireNonNull(replacement, "replacement");
        return replace(replacement.quest(), held -> replacement);
    }

    public Board finish(QuestId quest) {
        Objects.requireNonNull(quest, "quest");
        return replace(quest, Assignment::finishNow);
    }

    public Board claimSet() {
        return setPaid ? this : new Board(group, handedOutAt, assignments, rerollsUsed, true);
    }

    public Reroll reroll(QuestId quest, int allowance, Assignment replacement) {
        Objects.requireNonNull(quest, "quest");
        Objects.requireNonNull(replacement, "replacement");
        Optional<Assignment> held = assignment(quest);
        if (held.isEmpty()) {
            return new Reroll.NotOnTheBoard();
        }
        if (held.get().finished()) {
            return new Reroll.AlreadyFinished();
        }
        if (rerollsUsed >= allowance) {
            return new Reroll.NoneLeft(allowance);
        }
        List<Assignment> swapped = new ArrayList<>(assignments.size());
        for (Assignment assignment : assignments) {
            swapped.add(assignment.quest().equals(quest) ? replacement : assignment);
        }
        return new Reroll.Rerolled(new Board(group, handedOutAt, swapped, rerollsUsed + 1, setPaid));
    }

    private Board replace(QuestId quest, UnaryOperator<Assignment> change) {
        List<Assignment> next = new ArrayList<>(assignments.size());
        boolean moved = false;
        for (Assignment assignment : assignments) {
            if (!assignment.quest().equals(quest)) {
                next.add(assignment);
                continue;
            }
            Assignment changed = change.apply(assignment);
            moved |= !changed.equals(assignment);
            next.add(changed);
        }
        return moved ? new Board(group, handedOutAt, next, rerollsUsed, setPaid) : this;
    }
}
