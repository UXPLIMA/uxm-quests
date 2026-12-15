package com.uxplima.quests.application;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

import com.uxplima.quests.application.port.ContributionStore;
import com.uxplima.quests.application.port.FinishedQuests;
import com.uxplima.quests.application.port.Progress;
import com.uxplima.quests.application.port.RewardActions;
import com.uxplima.quests.domain.Assignment;
import com.uxplima.quests.domain.Board;
import com.uxplima.quests.domain.GroupSpec;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.QuestSpec;
import com.uxplima.quests.domain.event.Occurrence;
import com.uxplima.quests.domain.reward.Milestones;

public final class QuestProgress implements Progress {

    private final Supplier<Collection<GroupSpec>> groups;

    private final Supplier<Milestones> overall;

    private final Boards boards;

    private final RecordProgress rules;

    private final ClaimQuest claims;

    private final PayMilestones milestones;

    private final RewardActions rewards;

    private final ContributionStore contributions;

    private final Supplier<Instant> clock;

    private final Supplier<RandomGenerator> random;

    private final TellThePlayer told;

    private final FinishedQuests finished;

    public QuestProgress(
            Supplier<Collection<GroupSpec>> groups,
            Supplier<Milestones> overall,
            Boards boards,
            RecordProgress rules,
            ClaimQuest claims,
            PayMilestones milestones,
            RewardActions rewards,
            ContributionStore contributions,
            Supplier<Instant> clock,
            Supplier<RandomGenerator> random) {
        this(
                groups,
                overall,
                boards,
                rules,
                claims,
                milestones,
                rewards,
                contributions,
                clock,
                random,
                TellThePlayer.silent(),
                FinishedQuests.nobody());
    }

    public QuestProgress(
            Supplier<Collection<GroupSpec>> groups,
            Supplier<Milestones> overall,
            Boards boards,
            RecordProgress rules,
            ClaimQuest claims,
            PayMilestones milestones,
            RewardActions rewards,
            ContributionStore contributions,
            Supplier<Instant> clock,
            Supplier<RandomGenerator> random,
            TellThePlayer told,
            FinishedQuests finished) {
        this.told = Objects.requireNonNull(told, "told");
        this.finished = Objects.requireNonNull(finished, "finished");
        this.groups = Objects.requireNonNull(groups, "groups");
        this.overall = Objects.requireNonNull(overall, "overall");
        this.boards = Objects.requireNonNull(boards, "boards");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.claims = Objects.requireNonNull(claims, "claims");
        this.milestones = Objects.requireNonNull(milestones, "milestones");
        this.rewards = Objects.requireNonNull(rewards, "rewards");
        this.contributions = Objects.requireNonNull(contributions, "contributions");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.random = Objects.requireNonNull(random, "random");
    }

    @Override
    public void record(UUID player, Occurrence occurrence) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(occurrence, "occurrence");
        Instant now = clock.get();
        for (GroupSpec group : groups.get()) {
            advance(player, group, occurrence, now);
        }
    }

    private void advance(UUID player, GroupSpec group, Occurrence occurrence, Instant now) {
        RandomGenerator source = random.get();
        UUID owner = group.ownerOf(player);
        if (!boards.ready(owner)) {
            return;
        }
        Board board = boards.current(owner, group, now, source);
        Board moved = rules.apply(board, group, occurrence);
        settle(player, group, board, moved, source);
    }

    public void settle(UUID player, GroupSpec group, Board board, Board moved, RandomGenerator source) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(board, "board");
        Objects.requireNonNull(moved, "moved");
        Objects.requireNonNull(source, "source");
        if (moved.equals(board)) {
            return;
        }
        UUID owner = group.ownerOf(player);
        boolean shared = group.sharing() == GroupSpec.Sharing.CONTRIBUTION;
        if (shared) {
            countTheWork(player, group, board, moved);
        }
        int before = board.finished();
        int after = moved.finished();

        ClaimQuest.Outcome.Paid paid = claims.settle(owner, moved, group, source);
        if (paid.board().equals(moved)) {
            boards.keep(owner, moved);
        }
        told.about(player, group, board, paid.board());
        if (shared) {
            payTheContributors(group, board, paid.board(), source);
            return;
        }

        finished.finished(player, group.id(), after - before);
        List<String> lines = new ArrayList<>(paid.lines());
        lines.addAll(milestones.count(
                player, group.id(), after - before, group.rewards().milestones(), overall.get(), source));
        if (!lines.isEmpty()) {
            rewards.give(player, lines);
        }
    }

    private void countTheWork(UUID player, GroupSpec group, Board before, Board after) {
        for (Assignment moved : after.assignments()) {
            int done = doneIn(after, moved.quest()) - doneIn(before, moved.quest());
            if (done > 0) {
                contributions.add(group.id(), moved.quest(), player, done);
            }
        }
    }

    private void payTheContributors(GroupSpec group, Board before, Board after, RandomGenerator random) {
        for (Assignment assignment : after.assignments()) {
            if (!assignment.finished() || finishedIn(before, assignment.quest())) {
                continue;
            }
            Optional<QuestSpec> spec = group.quest(assignment.quest());
            if (spec.isEmpty()) {
                continue;
            }
            for (UUID worker :
                    contributions.find(group.id(), assignment.quest()).contributors()) {
                List<String> lines = new ArrayList<>(spec.get().reward().resolve(random));
                lines.addAll(
                        milestones.count(worker, group.id(), 1, group.rewards().milestones(), overall.get(), random));
                if (!lines.isEmpty()) {
                    rewards.give(worker, lines);
                }
            }
        }
    }

    private static int doneIn(Board board, QuestId quest) {
        return board.assignment(quest)
                .map(assignment -> assignment.tasks().stream()
                        .mapToInt(task -> task.progress().done())
                        .sum())
                .orElse(0);
    }

    private static boolean finishedIn(Board board, QuestId quest) {
        return board.assignment(quest).map(Assignment::finished).orElse(false);
    }
}
