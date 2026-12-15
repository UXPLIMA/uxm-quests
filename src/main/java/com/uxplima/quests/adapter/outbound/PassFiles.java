package com.uxplima.quests.adapter.outbound;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

import org.bukkit.Material;

import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.Wording;
import com.uxplima.quests.domain.pass.Ladder;
import com.uxplima.quests.domain.pass.PassSpec;
import com.uxplima.uxmlib.common.Durations;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class PassFiles {

    public static final String FOLDER = "passes";

    private static final String SUFFIX = ".conf";

    private PassFiles() {}

    public record Loaded(Map<QuestId, PassSpec> passes, List<String> problems) {

        public Loaded {
            passes = Map.copyOf(Objects.requireNonNull(passes, "passes"));
            problems = List.copyOf(Objects.requireNonNull(problems, "problems"));
        }

        public static Loaded none() {
            return new Loaded(Map.of(), List.of());
        }

        public boolean clean() {
            return problems.isEmpty();
        }
    }

    public static Loaded reload(Loaded running, Loaded read) {
        Objects.requireNonNull(running, "running");
        Objects.requireNonNull(read, "read");
        if (read.clean()) {
            return read;
        }
        List<String> problems = new ArrayList<>(read.problems());
        problems.add("The pass files were not loaded. The server keeps the "
                + running.passes().size() + " pass(es) it was already running.");
        return new Loaded(running.passes(), problems);
    }

    public static Loaded load(Path folder) {
        Objects.requireNonNull(folder, "folder");
        if (!Files.isDirectory(folder)) {
            return Loaded.none();
        }
        Map<QuestId, PassSpec> passes = new LinkedHashMap<>();
        List<String> problems = new ArrayList<>();
        for (Path file : filesIn(folder)) {
            String name = file.getFileName().toString();
            String id = name.substring(0, name.length() - SUFFIX.length());
            try {
                PassSpec pass = read(new QuestId(id), file);
                passes.put(pass.id(), pass);
            } catch (RuntimeException | ConfigurateException broken) {
                problems.add("Cannot read the pass " + id + " in " + name + ": " + broken.getMessage());
            }
        }
        return new Loaded(passes, problems);
    }

    private static List<Path> filesIn(Path folder) {
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(Files::isRegularFile)
                    .filter(file -> file.getFileName().toString().endsWith(SUFFIX))
                    .sorted()
                    .toList();
        } catch (IOException unreadable) {
            throw new UncheckedIOException("cannot list " + folder, unreadable);
        }
    }

    private static PassSpec read(QuestId id, Path file) throws ConfigurateException {
        ConfigurationNode root =
                HoconConfigurationLoader.builder().path(file).build().load();
        ConfigurationNode pass = root.node("pass");
        return new PassSpec(
                id,
                words(pass, id),
                ladder(root.node("tiers")),
                season(pass.node("season")),
                pass.node("premium").getString(""),
                unclaimed(pass.node("unclaimed")),
                groups(pass.node("tasks", "groups")),
                pass.node("tasks", "per-quest").getInt(0),
                icons(pass.node("icons")));
    }

    private static PassSpec.Icons icons(ConfigurationNode node) {
        PassSpec.Icons shipped = PassSpec.Icons.SHIPPED;
        return new PassSpec.Icons(
                item(node, "locked", shipped.locked()),
                item(node, "ready", shipped.ready()),
                item(node, "claimed", shipped.claimed()));
    }

    private static String item(ConfigurationNode node, String state, String fallback) {
        String written = node.node(state).getString("").trim();
        if (written.isEmpty()) {
            return fallback;
        }
        Material material = Material.matchMaterial(written);
        if (material == null || !material.isItem()) {
            throw new IllegalArgumentException("icons." + state + " names '" + written + "', which is not an item");
        }
        return material.name();
    }

    private static Wording words(ConfigurationNode pass, QuestId id) {
        String name = pass.node("name").getString("").trim();
        String description = pass.node("description").getString("").trim();
        return name.isEmpty() ? new Wording(id.value(), description) : new Wording(name, description);
    }

    private static Ladder ladder(ConfigurationNode node) {
        List<Ladder.Tier> tiers = new ArrayList<>();
        int number = 0;
        for (ConfigurationNode tier : node.childrenList()) {
            number = tier.node("tier").getInt(number + 1);
            tiers.add(new Ladder.Tier(
                    number,
                    tier.node("at").getInt(0),
                    RewardNodes.reward(tier.node("free")),
                    RewardNodes.reward(tier.node("premium")),
                    shown(tier, "free", number),
                    shown(tier, "premium", number)));
        }
        return new Ladder(tiers);
    }

    private static Ladder.Shown shown(ConfigurationNode tier, String track, int number) {
        String icon = tier.node(track + "-icon").getString("").trim();
        if (!icon.isEmpty()) {
            Material material = Material.matchMaterial(icon);
            if (material == null || !material.isItem()) {
                throw new IllegalArgumentException(
                        "tier " + number + " names " + track + "-icon '" + icon + "', which is not an item");
            }
            icon = material.name();
        }
        return new Ladder.Shown(icon, tier.node(track + "-text").getString(""));
    }

    private static PassSpec.Season season(ConfigurationNode node) {
        String started = node.node("started").getString("").trim();
        String length = node.node("length").getString("").trim();
        return new PassSpec.Season(
                started.isEmpty() ? Instant.EPOCH : Instant.parse(started),
                length.isEmpty() ? Duration.ZERO : Durations.parse(length));
    }

    private static PassSpec.Unclaimed unclaimed(ConfigurationNode node) {
        String rule = node.node("rule").getString("pay").trim().toLowerCase(Locale.ROOT);
        return switch (rule) {
            case "pay" -> new PassSpec.Unclaimed.Pay();
            case "lose" -> new PassSpec.Unclaimed.Lose();
            case "hold" ->
                new PassSpec.Unclaimed.HoldFor(Durations.parse(node.node("for").getString("7d")));
            default -> throw new IllegalArgumentException("an unclaimed rule is pay, hold or lose, got: " + rule);
        };
    }

    private static List<QuestId> groups(ConfigurationNode node) {
        List<QuestId> groups = new ArrayList<>();
        for (ConfigurationNode child : node.childrenList()) {
            String written = child.getString("").trim();
            if (!written.isEmpty()) {
                groups.add(new QuestId(written));
            }
        }
        return groups;
    }
}
