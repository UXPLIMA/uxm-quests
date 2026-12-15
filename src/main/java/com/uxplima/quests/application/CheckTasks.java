package com.uxplima.quests.application;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

import com.uxplima.quests.application.port.PlayerFacts;
import com.uxplima.quests.domain.Assignment;
import com.uxplima.quests.domain.Board;
import com.uxplima.quests.domain.GroupSpec;
import com.uxplima.quests.domain.QuestSpec;
import com.uxplima.quests.domain.TaskSpec;
import com.uxplima.quests.domain.TaskState;
import com.uxplima.quests.domain.checked.CheckedTask;

public final class CheckTasks {

    private final Supplier<Collection<GroupSpec>> groups;

    private final Boards boards;

    private final QuestProgress progress;

    private final PlayerFacts facts;

    private final Supplier<Instant> clock;

    private final Supplier<RandomGenerator> random;

    public CheckTasks(
            Supplier<Collection<GroupSpec>> groups,
            Boards boards,
            QuestProgress progress,
            PlayerFacts facts,
            Supplier<Instant> clock,
            Supplier<RandomGenerator> random) {
        this.groups = Objects.requireNonNull(groups, "groups");
        this.boards = Objects.requireNonNull(boards, "boards");
        this.progress = Objects.requireNonNull(progress, "progress");
        this.facts = Objects.requireNonNull(facts, "facts");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.random = Objects.requireNonNull(random, "random");
    }

    public void check(UUID player) {
        check(player, false);
    }

    public void checkPlaceholders(UUID player) {
        check(player, true);
    }

    private void check(UUID player, boolean placeholders) {
        Objects.requireNonNull(player, "player");
        Instant now = clock.get();
        for (GroupSpec group : groups.get()) {
            checkGroup(player, group, now, placeholders);
        }
    }

    private void checkGroup(UUID player, GroupSpec group, Instant now, boolean placeholders) {
        UUID owner = group.ownerOf(player);
        if (!boards.ready(owner)) {
            return;
        }
        RandomGenerator source = random.get();
        Board board = boards.current(owner, group, now, source);
        Board moved = board;
        for (Assignment assignment : board.assignments()) {
            moved = checkQuest(player, group, moved, assignment, placeholders);
        }
        progress.settle(player, group, board, moved, source);
    }

    private Board checkQuest(UUID player, GroupSpec group, Board board, Assignment assignment, boolean placeholders) {
        QuestSpec quest = group.quest(assignment.quest()).orElse(null);
        if (quest == null) {
            return board;
        }
        Board moved = board;
        for (TaskState state : assignment.tasks()) {
            if (!assignment.accepts(state.task()) || state.complete()) {
                continue;
            }
            TaskSpec spec = quest.task(state.task()).orElse(null);
            CheckedTask checked = spec == null ? null : CheckedTask.of(spec).orElse(null);
            if (checked == null || placeholders != checked instanceof CheckedTask.Placeholder) {
                continue;
            }
            int reached = reached(player, checked, state);
            int gained = reached - state.progress().done();
            if (gained > 0) {
                moved = moved.advance(assignment.quest(), state.task(), gained);
            }
        }
        return moved;
    }

    private int reached(UUID player, CheckedTask task, TaskState state) {
        int required = state.progress().required();
        return switch (task) {
            case CheckedTask.Holding holding -> Math.min(required, carrying(player, holding.items()));
            case CheckedTask.Standing standing -> standing.satisfiedBy(facts.where(player)) ? required : 0;
            case CheckedTask.Permitted permitted -> facts.permitted(player, permitted.node()) ? required : 0;
            case CheckedTask.Placeholder placeholder ->
                placeholder.satisfiedBy(facts.placeholder(player, placeholder.text())) ? required : 0;
        };
    }

    private int carrying(UUID player, List<String> items) {
        int held = 0;
        for (String item : items) {
            held += facts.carrying(player, item.toUpperCase(Locale.ROOT));
        }
        return held;
    }
}
