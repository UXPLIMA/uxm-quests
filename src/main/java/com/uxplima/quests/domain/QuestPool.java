package com.uxplima.quests.domain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.random.RandomGenerator;

import org.jspecify.annotations.Nullable;

public final class QuestPool {

    public record Candidate(QuestId quest, Rarity rarity) {

        public Candidate {
            Objects.requireNonNull(quest, "quest");
            Objects.requireNonNull(rarity, "rarity");
        }
    }

    private final List<Candidate> candidates;

    private QuestPool(List<Candidate> candidates) {
        this.candidates = candidates;
    }

    public static QuestPool of(Collection<Candidate> candidates) {
        Objects.requireNonNull(candidates, "candidates");
        Set<QuestId> seen = new LinkedHashSet<>();
        for (Candidate candidate : candidates) {
            if (!seen.add(candidate.quest())) {
                throw new IllegalArgumentException("the quest is in the pool twice: " + candidate.quest());
            }
        }
        return new QuestPool(List.copyOf(candidates));
    }

    public int size() {
        return candidates.size();
    }

    public List<QuestId> draw(int count, RandomGenerator random) {
        Objects.requireNonNull(random, "random");
        if (count < 0) {
            throw new IllegalArgumentException("count must not be negative, got: " + count);
        }

        List<Candidate> left = new ArrayList<>(candidates);
        Map<String, Integer> taken = new LinkedHashMap<>();
        List<QuestId> chosen = new ArrayList<>();

        for (Rarity rarity : guarantees()) {
            while (chosen.size() < count && countOf(taken, rarity.name()) < rarity.least()) {
                if (!takeOne(left, taken, chosen, random, rarity.name())) {
                    break;
                }
            }
        }
        while (chosen.size() < count && takeOne(left, taken, chosen, random, null)) {}
        return List.copyOf(chosen);
    }

    private List<Rarity> guarantees() {
        Set<Rarity> owed = new LinkedHashSet<>();
        for (Candidate candidate : candidates) {
            if (candidate.rarity().guaranteed()) {
                owed.add(candidate.rarity());
            }
        }
        return List.copyOf(owed);
    }

    private boolean takeOne(
            List<Candidate> left,
            Map<String, Integer> taken,
            List<QuestId> chosen,
            RandomGenerator random,
            @Nullable String rarity) {
        List<Candidate> eligible = new ArrayList<>();
        for (Candidate candidate : left) {
            String name = candidate.rarity().name();
            if (rarity != null && !rarity.equals(name)) {
                continue;
            }
            if (countOf(taken, name) < candidate.rarity().most()) {
                eligible.add(candidate);
            }
        }
        if (eligible.isEmpty()) {
            return false;
        }
        Candidate drawn = weighted(eligible, random);
        left.remove(drawn);
        taken.merge(drawn.rarity().name(), 1, Integer::sum);
        chosen.add(drawn.quest());
        return true;
    }

    private static int countOf(Map<String, Integer> taken, String rarity) {
        return taken.getOrDefault(rarity, 0);
    }

    private static Candidate weighted(List<Candidate> eligible, RandomGenerator random) {
        double total = 0;
        for (Candidate candidate : eligible) {
            total += candidate.rarity().weight();
        }
        double point = random.nextDouble() * total;
        for (Candidate candidate : eligible) {
            point -= candidate.rarity().weight();
            if (point < 0) {
                return candidate;
            }
        }
        return eligible.get(eligible.size() - 1);
    }
}
