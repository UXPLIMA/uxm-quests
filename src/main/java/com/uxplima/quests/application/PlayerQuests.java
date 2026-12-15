package com.uxplima.quests.application;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

import com.uxplima.quests.application.port.Ranks;
import com.uxplima.quests.domain.Assignment;
import com.uxplima.quests.domain.Board;
import com.uxplima.quests.domain.GroupSpec;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.QuestSpec;
import org.jspecify.annotations.Nullable;

public final class PlayerQuests {

    private final Supplier<Collection<GroupSpec>> groups;

    private final Boards boards;

    private final ClaimQuest claims;

    private final Supplier<Instant> clock;

    private final Supplier<RandomGenerator> random;

    private final Ranks ranks;

    public PlayerQuests(
            Supplier<Collection<GroupSpec>> groups,
            Boards boards,
            ClaimQuest claims,
            Supplier<Instant> clock,
            Supplier<RandomGenerator> random) {
        this(groups, boards, claims, clock, random, Ranks.written());
    }

    public PlayerQuests(
            Supplier<Collection<GroupSpec>> groups,
            Boards boards,
            ClaimQuest claims,
            Supplier<Instant> clock,
            Supplier<RandomGenerator> random,
            Ranks ranks) {
        this.groups = Objects.requireNonNull(groups, "groups");
        this.boards = Objects.requireNonNull(boards, "boards");
        this.claims = Objects.requireNonNull(claims, "claims");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.random = Objects.requireNonNull(random, "random");
        this.ranks = Objects.requireNonNull(ranks, "ranks");
    }

    public record Held(GroupSpec group, Board board) {

        public Held {
            Objects.requireNonNull(group, "group");
            Objects.requireNonNull(board, "board");
        }
    }

    public List<Held> all(UUID player) {
        Objects.requireNonNull(player, "player");
        Instant now = clock.get();
        List<Held> held = new ArrayList<>();
        for (GroupSpec group : groups.get()) {
            held.add(new Held(group, boards.current(group.ownerOf(player), group, now, random.get())));
        }
        return List.copyOf(held);
    }

    public Optional<Held> held(UUID player, QuestId group) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(group, "group");
        return group(group)
                .map(spec -> new Held(spec, boards.current(spec.ownerOf(player), spec, clock.get(), random.get())));
    }

    public ClaimQuest.Outcome claim(UUID player, QuestId group, QuestId quest) {
        Objects.requireNonNull(quest, "quest");
        Optional<Held> held = held(player, group);
        if (held.isEmpty()) {
            return new ClaimQuest.Outcome.NotOnTheBoard();
        }
        GroupSpec spec = held.get().group();
        return claims.claim(spec.ownerOf(player), held.get().board(), spec, quest, random.get());
    }

    public sealed interface Start {

        record Started(Board board) implements Start {

            public Started {
                Objects.requireNonNull(board, "board");
            }
        }

        record AlreadyStarted() implements Start {}

        record NotOnTheBoard() implements Start {}

        record Locked(QuestId needed) implements Start {

            public Locked {
                Objects.requireNonNull(needed, "needed");
            }
        }

        record OnCooldown(Duration left) implements Start {

            public OnCooldown {
                Objects.requireNonNull(left, "left");
            }
        }
    }

    public Start start(UUID player, QuestId group, QuestId quest) {
        Objects.requireNonNull(quest, "quest");
        Optional<Held> found = held(player, group);
        if (found.isEmpty()) {
            return new Start.NotOnTheBoard();
        }
        Held held = found.get();
        Assignment row = held.board().assignment(quest).orElse(null);
        QuestSpec spec = held.group().quest(quest).orElse(null);
        if (row == null || spec == null) {
            return new Start.NotOnTheBoard();
        }
        Instant now = clock.get();
        Start refused = refuse(held.board(), spec, row, now);
        if (refused != null) {
            return refused;
        }
        Board started = takeItUp(held.board(), spec, row, now);
        if (started.equals(held.board())) {
            return new Start.AlreadyStarted();
        }
        boards.keep(held.group().ownerOf(player), started);
        return new Start.Started(started);
    }

    private @Nullable Start refuse(Board board, QuestSpec spec, Assignment row, Instant now) {
        for (QuestId needed : spec.catalogue().requires()) {
            if (!isDone(board, needed)) {
                return new Start.Locked(needed);
            }
        }
        if (row.phase() != Assignment.Phase.CLAIMED || !spec.catalogue().waits()) {
            return null;
        }
        Instant free =
                row.paidAt().orElse(row.assignedAt()).plus(spec.catalogue().cooldown());
        return now.isBefore(free) ? new Start.OnCooldown(Duration.between(now, free)) : null;
    }

    private Board takeItUp(Board board, QuestSpec spec, Assignment row, Instant now) {
        if (row.phase() == Assignment.Phase.CLAIMED) {
            return board.put(spec.assign(now, random.get(), true));
        }
        return board.start(spec.id());
    }

    private static boolean isDone(Board board, QuestId quest) {
        return board.assignment(quest).map(Assignment::finished).orElse(false);
    }

    public Board.Reroll reroll(UUID player, QuestId group, QuestId quest) {
        Objects.requireNonNull(quest, "quest");
        Optional<Held> found = held(player, group);
        if (found.isEmpty()) {
            return new Board.Reroll.NotOnTheBoard();
        }
        Held held = found.get();
        RandomGenerator source = random.get();
        Assignment replacement = replacementFor(held, quest, source);
        Board.Reroll outcome = held.board().reroll(quest, ranks.rerolls(player, held.group()), replacement);
        if (outcome instanceof Board.Reroll.Rerolled rerolled) {
            boards.keep(held.group().ownerOf(player), rerolled.board());
        }
        return outcome;
    }

    private Assignment replacementFor(Held held, QuestId quest, RandomGenerator random) {
        GroupSpec group = held.group();
        Instant now = clock.get();
        for (QuestId candidate : group.pool().draw(held.board().assignments().size() + 1, random)) {
            if (held.board().assignment(candidate).isEmpty()) {
                return assign(group, candidate, now, random);
            }
        }
        return assign(group, quest, now, random);
    }

    private static Assignment assign(GroupSpec group, QuestId quest, Instant now, RandomGenerator random) {
        QuestSpec spec = group.quest(quest)
                .orElseThrow(() -> new IllegalStateException("the pool offered a quest the group has not: " + quest));
        return spec.assign(now, random, group.startedOnHandout());
    }

    public Optional<GroupSpec> group(QuestId id) {
        Objects.requireNonNull(id, "id");
        return groups.get().stream().filter(group -> group.id().equals(id)).findFirst();
    }
}
