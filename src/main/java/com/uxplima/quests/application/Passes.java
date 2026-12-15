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

import com.uxplima.quests.application.port.PassRanks;
import com.uxplima.quests.application.port.PassStore;
import com.uxplima.quests.application.port.RewardActions;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.pass.Boosters;
import com.uxplima.quests.domain.pass.Ladder;
import com.uxplima.quests.domain.pass.PassProgress;
import com.uxplima.quests.domain.pass.PassSpec;

public final class Passes {

    private final Supplier<Collection<PassSpec>> passes;

    private final PassStore store;

    private final PassRanks ranks;

    private final RewardActions rewards;

    private final Supplier<Instant> clock;

    private final Supplier<RandomGenerator> random;

    public Passes(
            Supplier<Collection<PassSpec>> passes,
            PassStore store,
            PassRanks ranks,
            RewardActions rewards,
            Supplier<Instant> clock,
            Supplier<RandomGenerator> random) {
        this.passes = Objects.requireNonNull(passes, "passes");
        this.store = Objects.requireNonNull(store, "store");
        this.ranks = Objects.requireNonNull(ranks, "ranks");
        this.rewards = Objects.requireNonNull(rewards, "rewards");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.random = Objects.requireNonNull(random, "random");
    }

    public record Held(PassSpec pass, PassProgress progress, boolean premium) {

        public Held {
            Objects.requireNonNull(pass, "pass");
            Objects.requireNonNull(progress, "progress");
        }

        public int reached() {
            return progress.reached(pass.ladder());
        }

        public float share() {
            Optional<Integer> next = pass.ladder().nextAt(reached());
            if (next.isEmpty() || next.get() <= 0) {
                return 1f;
            }
            return Math.min(1f, (float) progress.experience() / next.get());
        }
    }

    public List<Held> all(UUID player) {
        Objects.requireNonNull(player, "player");
        List<Held> held = new ArrayList<>();
        for (PassSpec pass : passes.get()) {
            held.add(held(player, pass));
        }
        return List.copyOf(held);
    }

    public Optional<Held> held(UUID player, QuestId pass) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(pass, "pass");
        return passes.get().stream()
                .filter(spec -> spec.id().equals(pass))
                .findFirst()
                .map(spec -> held(player, spec));
    }

    public void earn(UUID player, int earned) {
        Objects.requireNonNull(player, "player");
        if (earned <= 0) {
            return;
        }
        if (!store.ready(player)) {
            return;
        }
        Instant now = clock.get();
        int given = store.boostersFor(player).applyTo(earned, now);
        for (PassSpec pass : passes.get()) {
            store.save(player, currentOf(player, pass, now).plus(given));
        }
    }

    public void earnedFromQuests(UUID player, QuestId group, int finished) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(group, "group");
        if (finished <= 0) {
            return;
        }
        if (!store.ready(player)) {
            return;
        }
        Instant now = clock.get();
        for (PassSpec pass : passes.get()) {
            if (!pass.fedBy(group) || pass.perQuest() <= 0) {
                continue;
            }
            int given = store.boostersFor(player).applyTo(pass.perQuest() * finished, now);
            store.save(player, currentOf(player, pass, now).plus(given));
        }
    }

    public sealed interface Claim {

        record Paid(List<String> lines, int tiers) implements Claim {

            public Paid {
                lines = List.copyOf(Objects.requireNonNull(lines, "lines"));
            }
        }

        record NoSuchPass() implements Claim {}

        record NothingOwed() implements Claim {}
    }

    public Claim claim(UUID player, QuestId pass) {
        Objects.requireNonNull(player, "player");
        Optional<Held> found = held(player, Objects.requireNonNull(pass, "pass"));
        if (found.isEmpty()) {
            return new Claim.NoSuchPass();
        }
        Held held = found.get();
        PassProgress taken = held.progress();
        List<String> lines = new ArrayList<>();
        int tiers = 0;
        RandomGenerator source = random.get();
        for (Ladder.Tier tier : held.pass().ladder().upTo(held.reached())) {
            for (boolean premium : new boolean[] {false, true}) {
                if (premium && !held.premium()) {
                    continue;
                }
                if (taken.claimed(tier.number(), premium) || tier.on(premium).empty()) {
                    continue;
                }
                taken = taken.claim(tier.number(), premium);
                lines.addAll(tier.on(premium).resolve(source));
                tiers++;
            }
        }
        if (tiers == 0) {
            return new Claim.NothingOwed();
        }
        store.save(player, taken);
        rewards.give(player, lines);
        return new Claim.Paid(lines, tiers);
    }

    public List<String> closeSeason(UUID player, PassSpec pass) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(pass, "pass");
        Instant now = clock.get();
        PassProgress stored = store.find(player, pass.id()).orElse(null);
        int running = pass.season().numberAt(now);
        if (stored == null || stored.season() >= running) {
            return List.of();
        }
        boolean premium = pass.sellsPremium() && ranks.holds(player, pass.premium());
        List<String> owed = owedUnder(pass, stored, now, premium);
        store.save(player, stored.inSeason(running));
        if (!owed.isEmpty()) {
            rewards.give(player, owed);
        }
        return owed;
    }

    private List<String> owedUnder(PassSpec pass, PassProgress stored, Instant now, boolean premiumTrack) {
        boolean pays =
                switch (pass.unclaimed()) {
                    case PassSpec.Unclaimed.Pay ignored -> true;
                    case PassSpec.Unclaimed.Lose ignored -> false;
                    case PassSpec.Unclaimed.HoldFor held ->
                        now.isBefore(pass.season()
                                .startedAt()
                                .plus(pass.season().length().multipliedBy(stored.season()))
                                .plus(held.span()));
                };
        if (!pays) {
            return List.of();
        }
        List<String> lines = new ArrayList<>();
        RandomGenerator source = random.get();
        for (Ladder.Tier tier : pass.ladder().upTo(stored.reached(pass.ladder()))) {
            for (boolean premium : new boolean[] {false, true}) {
                if (premium && !premiumTrack) {
                    continue;
                }
                if (!stored.claimed(tier.number(), premium) && !tier.on(premium).empty()) {
                    lines.addAll(tier.on(premium).resolve(source));
                }
            }
        }
        return List.copyOf(lines);
    }

    public Optional<Integer> seasonOf(QuestId pass) {
        Objects.requireNonNull(pass, "pass");
        Instant now = clock.get();
        return passes.get().stream()
                .filter(spec -> spec.id().equals(pass))
                .findFirst()
                .map(spec -> spec.season().numberAt(now));
    }

    public Boosters boostersOf(UUID player) {
        Objects.requireNonNull(player, "player");
        return store.boostersFor(player);
    }

    public void boost(UUID owner, double multiplier, Duration span) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(span, "span");
        store.addBooster(owner, new Boosters.Booster(multiplier, clock.get().plus(span)));
    }

    public List<PassStore.Standing> top(QuestId pass, int season, int count) {
        Objects.requireNonNull(pass, "pass");
        return store.top(pass, season, Math.max(1, count));
    }

    private Held held(UUID player, PassSpec pass) {
        Instant now = clock.get();
        PassProgress current = currentOf(player, pass, now);
        boolean premium = pass.sellsPremium() && ranks.holds(player, pass.premium());
        return new Held(pass, current, premium);
    }

    private PassProgress currentOf(UUID player, PassSpec pass, Instant now) {
        int season = pass.season().numberAt(now);
        return store.find(player, pass.id())
                .map(stored -> stored.inSeason(season))
                .orElseGet(() -> PassProgress.fresh(pass.id(), season));
    }
}
