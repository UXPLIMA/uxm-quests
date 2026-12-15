package com.uxplima.quests.domain;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.quests.domain.reset.ResetSchedule;
import com.uxplima.quests.domain.reward.GroupRewards;

public record GroupSpec(
        QuestId id,
        GroupSpec.Mode mode,
        ResetSchedule reset,
        int count,
        GroupSpec.Claim claim,
        GroupSpec.Sharing sharing,
        int rerolls,
        List<QuestSpec> quests,
        List<Rarity> rarities,
        GroupRewards rewards,
        Wording words) {

    public static final UUID SHARED = new UUID(0, 0);

    public enum Mode {
        CYCLE,
        CATALOGUE
    }

    public enum Claim {
        AUTOMATIC,
        MANUAL
    }

    public enum Sharing {
        SOLO,
        CONTRIBUTION
    }

    public GroupSpec {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(reset, "reset");
        Objects.requireNonNull(rewards, "rewards");
        Objects.requireNonNull(words, "words");
        Objects.requireNonNull(claim, "claim");
        Objects.requireNonNull(sharing, "sharing");
        quests = List.copyOf(Objects.requireNonNull(quests, "quests"));
        rarities = List.copyOf(Objects.requireNonNull(rarities, "rarities"));
        if (quests.isEmpty()) {
            throw new IllegalArgumentException("a group with no quest has nothing to hand out: " + id);
        }
        Set<QuestId> seen = new LinkedHashSet<>();
        for (QuestSpec quest : quests) {
            if (!seen.add(quest.id())) {
                throw new IllegalArgumentException("the quest is in the group twice: " + quest.id());
            }
        }
        Set<String> names = new LinkedHashSet<>();
        for (Rarity rarity : rarities) {
            if (!names.add(rarity.name())) {
                throw new IllegalArgumentException("the rarity is in the group twice: " + rarity.name());
            }
        }
        if (mode == Mode.CYCLE && count < 1) {
            throw new IllegalArgumentException("a board of nothing is not a board, got: " + count);
        }
        if (rerolls < 0) {
            throw new IllegalArgumentException("rerolls must not be negative, got: " + rerolls);
        }
        for (QuestSpec quest : quests) {
            if (!names.contains(quest.rarity().toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("the quest " + quest.id() + " names the rarity " + quest.rarity()
                        + ", which the group " + id + " does not have");
            }
        }
    }

    public Optional<QuestSpec> quest(QuestId quest) {
        Objects.requireNonNull(quest, "quest");
        return quests.stream().filter(held -> held.id().equals(quest)).findFirst();
    }

    public int boardSize() {
        return mode == Mode.CATALOGUE ? quests.size() : count;
    }

    public boolean startedOnHandout() {
        return mode == Mode.CYCLE;
    }

    public UUID ownerOf(UUID player) {
        Objects.requireNonNull(player, "player");
        return sharing == Sharing.CONTRIBUTION ? SHARED : player;
    }

    public QuestPool pool() {
        List<QuestPool.Candidate> candidates = new ArrayList<>(quests.size());
        for (QuestSpec quest : quests) {
            candidates.add(new QuestPool.Candidate(quest.id(), rarity(quest.rarity())));
        }
        return QuestPool.of(candidates);
    }

    public Rarity rarity(String name) {
        Objects.requireNonNull(name, "name");
        String wanted = name.toLowerCase(Locale.ROOT);
        return rarities.stream()
                .filter(held -> held.name().equals(wanted))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("the group " + id + " has no rarity called " + name));
    }
}
