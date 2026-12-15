package com.uxplima.quests.domain.pass;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.quests.domain.reward.Reward;

public record Ladder(List<Tier> tiers) {

    public Ladder {
        tiers = List.copyOf(Objects.requireNonNull(tiers, "tiers"));
        int last = 0;
        int number = 0;
        for (Tier tier : tiers) {
            if (tier.number() <= number) {
                throw new IllegalArgumentException("the tiers must climb, and " + tier.number() + " follows " + number);
            }
            if (tier.at() < last) {
                throw new IllegalArgumentException(
                        "tier " + tier.number() + " costs " + tier.at() + ", which is less than the tier below it");
            }
            number = tier.number();
            last = tier.at();
        }
    }

    public static Ladder none() {
        return new Ladder(List.of());
    }

    public record Tier(int number, int at, Reward free, Reward premium, Shown freeShown, Shown premiumShown) {

        public Tier(int number, int at, Reward free, Reward premium) {
            this(number, at, free, premium, Shown.NONE, Shown.NONE);
        }

        public Tier {
            Objects.requireNonNull(free, "free");
            Objects.requireNonNull(premium, "premium");
            Objects.requireNonNull(freeShown, "freeShown");
            Objects.requireNonNull(premiumShown, "premiumShown");
            if (number < 1) {
                throw new IllegalArgumentException("a tier is numbered from one, got: " + number);
            }
            if (at < 0) {
                throw new IllegalArgumentException("a tier cannot cost less than nothing, got: " + at);
            }
        }

        public Reward on(boolean premiumTrack) {
            return premiumTrack ? premium : free;
        }

        public Shown shown(boolean premiumTrack) {
            return premiumTrack ? premiumShown : freeShown;
        }
    }

    public record Shown(String icon, String text) {

        public static final Shown NONE = new Shown("", "");

        public Shown {
            icon = Objects.requireNonNull(icon, "icon").trim();
            text = Objects.requireNonNull(text, "text").trim();
        }
    }

    public int height() {
        return tiers.size();
    }

    public Optional<Tier> tier(int number) {
        return tiers.stream().filter(tier -> tier.number() == number).findFirst();
    }

    public int reachedWith(int experience) {
        int reached = 0;
        for (Tier tier : tiers) {
            if (experience >= tier.at()) {
                reached = tier.number();
            }
        }
        return reached;
    }

    public List<Tier> upTo(int number) {
        List<Tier> found = new ArrayList<>();
        for (Tier tier : tiers) {
            if (tier.number() <= number) {
                found.add(tier);
            }
        }
        return List.copyOf(found);
    }

    public Optional<Integer> nextAt(int reached) {
        return tiers.stream()
                .filter(tier -> tier.number() > reached)
                .map(Tier::at)
                .findFirst();
    }
}
