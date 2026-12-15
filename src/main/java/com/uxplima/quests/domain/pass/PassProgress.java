package com.uxplima.quests.domain.pass;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

import com.uxplima.quests.domain.QuestId;

public record PassProgress(
        QuestId pass, int season, int experience, long allTime, Set<Integer> claimedFree, Set<Integer> claimedPremium) {

    public PassProgress {
        Objects.requireNonNull(pass, "pass");
        claimedFree = Set.copyOf(Objects.requireNonNull(claimedFree, "claimedFree"));
        claimedPremium = Set.copyOf(Objects.requireNonNull(claimedPremium, "claimedPremium"));
        if (season < 1) {
            throw new IllegalArgumentException("a season is numbered from one, got: " + season);
        }
        if (experience < 0 || allTime < 0) {
            throw new IllegalArgumentException("experience cannot be negative");
        }
    }

    public static PassProgress fresh(QuestId pass, int season) {
        return new PassProgress(pass, season, 0, 0, Set.of(), Set.of());
    }

    public PassProgress inSeason(int now) {
        return now == season ? this : new PassProgress(pass, now, 0, allTime, Set.of(), Set.of());
    }

    public PassProgress plus(int earned) {
        if (earned <= 0) {
            return this;
        }
        return new PassProgress(pass, season, experience + earned, allTime + earned, claimedFree, claimedPremium);
    }

    public boolean claimed(int tier, boolean premium) {
        return (premium ? claimedPremium : claimedFree).contains(tier);
    }

    public PassProgress claim(int tier, boolean premium) {
        Set<Integer> taken = new LinkedHashSet<>(premium ? claimedPremium : claimedFree);
        taken.add(tier);
        return premium
                ? new PassProgress(pass, season, experience, allTime, claimedFree, taken)
                : new PassProgress(pass, season, experience, allTime, taken, claimedPremium);
    }

    public int reached(Ladder ladder) {
        Objects.requireNonNull(ladder, "ladder");
        return ladder.reachedWith(experience);
    }
}
