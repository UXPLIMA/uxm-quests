package com.uxplima.quests.application;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.random.RandomGenerator;

import com.uxplima.quests.application.port.BoardStore;
import com.uxplima.quests.application.port.Ranks;
import com.uxplima.quests.domain.Assignment;
import com.uxplima.quests.domain.Board;
import com.uxplima.quests.domain.GroupSpec;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.QuestSpec;

public final class Boards {

    private final BoardStore store;

    private final HandOut onHandOut;

    private final Ranks ranks;

    @FunctionalInterface
    public interface HandOut {

        void drawn(UUID owner, GroupSpec group, Board board);
    }

    public Boards(BoardStore store) {
        this(store, (owner, group, board) -> {}, Ranks.written());
    }

    public Boards(BoardStore store, HandOut onHandOut) {
        this(store, onHandOut, Ranks.written());
    }

    public Boards(BoardStore store, HandOut onHandOut, Ranks ranks) {
        this.store = Objects.requireNonNull(store, "store");
        this.onHandOut = Objects.requireNonNull(onHandOut, "onHandOut");
        this.ranks = Objects.requireNonNull(ranks, "ranks");
    }

    public Board current(UUID player, GroupSpec group, Instant now, RandomGenerator random) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(random, "random");

        Optional<Board> held = store.find(player, group.id());
        if (held.isPresent() && !held.get().stale(group.reset(), now)) {
            return held.get();
        }
        Board fresh = handOut(group, ranks.boardSize(player, group), now, random);
        store.save(player, fresh);
        onHandOut.drawn(player, group, fresh);
        return fresh;
    }

    public boolean ready(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        return store.ready(owner);
    }

    public void keep(UUID player, Board board) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(board, "board");
        store.save(player, board);
    }

    public void clear(UUID player, QuestId group) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(group, "group");
        store.forget(player, group);
    }

    public Board handOut(GroupSpec group, Instant now, RandomGenerator random) {
        return handOut(group, group.boardSize(), now, random);
    }

    public Board handOut(GroupSpec group, int size, Instant now, RandomGenerator random) {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(random, "random");

        List<QuestId> chosen = group.mode() == GroupSpec.Mode.CATALOGUE
                ? group.quests().stream().map(QuestSpec::id).toList()
                : group.pool().draw(size, random);

        List<Assignment> assignments = new ArrayList<>(chosen.size());
        for (QuestId quest : chosen) {
            group.quest(quest)
                    .map(spec -> spec.assign(now, random, group.startedOnHandout()))
                    .ifPresent(assignments::add);
        }
        return Board.of(group.id(), now, assignments);
    }
}
