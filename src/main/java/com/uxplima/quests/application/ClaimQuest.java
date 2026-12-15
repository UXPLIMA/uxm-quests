package com.uxplima.quests.application;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

import com.uxplima.quests.domain.Assignment;
import com.uxplima.quests.domain.Board;
import com.uxplima.quests.domain.GroupSpec;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.QuestSpec;

public final class ClaimQuest {

    private final Boards boards;

    private final Supplier<Instant> clock;

    public ClaimQuest(Boards boards) {
        this(boards, Instant::now);
    }

    public ClaimQuest(Boards boards, Supplier<Instant> clock) {
        this.boards = Objects.requireNonNull(boards, "boards");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public sealed interface Outcome {

        record Paid(Board board, List<String> lines) implements Outcome {}

        record NotFinished() implements Outcome {}

        record AlreadyClaimed() implements Outcome {}

        record NotOnTheBoard() implements Outcome {}
    }

    public Outcome claim(UUID player, Board board, GroupSpec group, QuestId quest, RandomGenerator random) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(board, "board");
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(quest, "quest");
        Objects.requireNonNull(random, "random");
        Optional<Assignment> held = board.assignment(quest);
        if (held.isEmpty()) {
            return new Outcome.NotOnTheBoard();
        }
        Assignment assignment = held.get();
        if (assignment.phase() == Assignment.Phase.CLAIMED) {
            return new Outcome.AlreadyClaimed();
        }
        if (!assignment.finished()) {
            return new Outcome.NotFinished();
        }
        Optional<QuestSpec> spec = group.quest(quest);
        if (spec.isEmpty()) {
            return new Outcome.NotOnTheBoard();
        }
        Board claimed = board.claim(quest, clock.get());
        List<String> lines = new ArrayList<>(spec.get().reward().resolve(random));
        Board withSet = payTheSet(claimed, group, lines, random);
        boards.keep(player, withSet);
        return new Outcome.Paid(withSet, List.copyOf(lines));
    }

    public Outcome.Paid settle(UUID player, Board board, GroupSpec group, RandomGenerator random) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(board, "board");
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(random, "random");
        Board paid = board;
        Instant now = clock.get();
        List<String> lines = new ArrayList<>();
        if (group.claim() == GroupSpec.Claim.AUTOMATIC) {
            for (Assignment assignment : board.assignments()) {
                if (assignment.phase() != Assignment.Phase.COMPLETE_UNCLAIMED) {
                    continue;
                }
                Optional<QuestSpec> spec = group.quest(assignment.quest());
                if (spec.isEmpty()) {
                    continue;
                }
                paid = paid.claim(assignment.quest(), now);
                lines.addAll(spec.get().reward().resolve(random));
            }
        }
        paid = payTheSet(paid, group, lines, random);
        if (!paid.equals(board)) {
            boards.keep(player, paid);
        }
        return new Outcome.Paid(paid, List.copyOf(lines));
    }

    private static Board payTheSet(Board board, GroupSpec group, List<String> lines, RandomGenerator random) {
        if (board.setPaid() || !board.complete() || !group.rewards().paysASet()) {
            return board;
        }
        lines.addAll(group.rewards().set().resolve(random));
        return board.claimSet();
    }
}
