package com.uxplima.quests.application;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.quests.application.port.ContributionStore;
import com.uxplima.quests.application.port.TotalsStore;
import com.uxplima.quests.domain.Board;
import com.uxplima.quests.domain.GroupSpec;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.Totals;

public final class QuestAdmin {

    private final PlayerQuests quests;

    private final Boards boards;

    private final TotalsStore totals;

    private final ContributionStore contributions;

    private final TellThePlayer told;

    public QuestAdmin(PlayerQuests quests, Boards boards, TotalsStore totals, ContributionStore contributions) {
        this(quests, boards, totals, contributions, TellThePlayer.silent());
    }

    public QuestAdmin(
            PlayerQuests quests,
            Boards boards,
            TotalsStore totals,
            ContributionStore contributions,
            TellThePlayer told) {
        this.quests = Objects.requireNonNull(quests, "quests");
        this.boards = Objects.requireNonNull(boards, "boards");
        this.totals = Objects.requireNonNull(totals, "totals");
        this.contributions = Objects.requireNonNull(contributions, "contributions");
        this.told = Objects.requireNonNull(told, "told");
    }

    public boolean resetBoard(UUID player, QuestId group) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(group, "group");
        Optional<PlayerQuests.Held> held = quests.held(player, group);
        if (held.isEmpty()) {
            return false;
        }
        GroupSpec spec = held.get().group();
        boards.clear(spec.ownerOf(player), group);
        if (spec.sharing() == GroupSpec.Sharing.CONTRIBUTION) {
            contributions.clear(group);
        }
        return true;
    }

    public void resetTotals(UUID player) {
        Objects.requireNonNull(player, "player");
        totals.forget(player);
    }

    public Totals totalsOf(UUID player) {
        Objects.requireNonNull(player, "player");
        return totals.find(player);
    }

    public boolean finish(UUID player, QuestId group, QuestId quest) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(quest, "quest");
        Optional<PlayerQuests.Held> held = quests.held(player, group);
        if (held.isEmpty() || held.get().board().assignment(quest).isEmpty()) {
            return false;
        }
        GroupSpec spec = held.get().group();
        Board before = held.get().board();
        Board finished = before.finish(quest);
        boards.keep(spec.ownerOf(player), finished);
        told.about(player, spec, before, finished);
        return true;
    }
}
