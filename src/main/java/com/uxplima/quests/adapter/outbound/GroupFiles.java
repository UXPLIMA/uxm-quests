package com.uxplima.quests.adapter.outbound;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import com.uxplima.quests.domain.AmountRange;
import com.uxplima.quests.domain.Catalogue;
import com.uxplima.quests.domain.GroupSpec;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.QuestSpec;
import com.uxplima.quests.domain.Rarity;
import com.uxplima.quests.domain.TaskOption;
import com.uxplima.quests.domain.TaskRule;
import com.uxplima.quests.domain.TaskSpec;
import com.uxplima.quests.domain.Wording;
import com.uxplima.quests.domain.feedback.Feedback;
import com.uxplima.quests.domain.feedback.FeedbackBook;
import com.uxplima.quests.domain.reset.ResetSchedule;
import com.uxplima.quests.domain.reward.GroupRewards;
import com.uxplima.uxmlib.common.Durations;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class GroupFiles {

    public static final String FOLDER = "groups";

    private static final String SUFFIX = ".conf";

    private static final List<String> RESERVED = List.of("id", "type", "amount", "description", "feedback");

    private static final List<String> VERBATIM = List.of("placeholder", "permission", "value");

    private GroupFiles() {}

    public record Loaded(Map<QuestId, GroupSpec> groups, List<String> problems, FeedbackBook feedback) {

        public Loaded {
            groups = java.util.Collections.unmodifiableMap(
                    new LinkedHashMap<>(Objects.requireNonNull(groups, "groups")));
            problems = List.copyOf(Objects.requireNonNull(problems, "problems"));
            Objects.requireNonNull(feedback, "feedback");
        }

        public boolean clean() {
            return problems.isEmpty();
        }

        public Optional<GroupSpec> group(QuestId id) {
            return Optional.ofNullable(groups.get(Objects.requireNonNull(id, "id")));
        }
    }

    public record Reload(Loaded groups, List<String> problems, boolean kept) {

        public Reload {
            Objects.requireNonNull(groups, "groups");
            problems = List.copyOf(Objects.requireNonNull(problems, "problems"));
        }
    }

    public static Reload reload(Loaded running, Loaded read) {
        Objects.requireNonNull(running, "running");
        Objects.requireNonNull(read, "read");
        if (read.clean()) {
            return new Reload(read, List.of(), false);
        }
        List<String> problems = new ArrayList<>(read.problems());
        problems.add("The group files were not loaded. The server keeps the "
                + running.groups().size() + " group(s) it was already running.");
        return new Reload(running, problems, true);
    }

    public static Loaded load(Path folder) {
        Objects.requireNonNull(folder, "folder");
        if (!Files.isDirectory(folder)) {
            return new Loaded(Map.of(), List.of(), FeedbackBook.empty());
        }
        Map<QuestId, GroupSpec> groups = new LinkedHashMap<>();
        List<String> problems = new ArrayList<>();
        Map<QuestId, Feedback> groupFeedback = new LinkedHashMap<>();
        Map<FeedbackBook.At, Feedback> questFeedback = new LinkedHashMap<>();
        Map<FeedbackBook.At, Feedback> taskFeedback = new LinkedHashMap<>();
        for (Path file : filesIn(folder)) {
            String name = file.getFileName().toString();
            String id = name.substring(0, name.length() - SUFFIX.length());
            try {
                QuestId groupId = new QuestId(id);
                ConfigurationNode root =
                        HoconConfigurationLoader.builder().path(file).build().load();
                GroupSpec group = read(groupId, root);
                if (groups.put(group.id(), group) != null) {
                    problems.add("Two files describe the group " + id + ". The later one is used.");
                }
                readFeedback(groupId, root, groupFeedback, questFeedback, taskFeedback);
            } catch (RuntimeException | ConfigurateException broken) {
                problems.add("Cannot read the group " + id + " in " + name + ": " + broken.getMessage());
            }
        }
        return new Loaded(
                groups, problems, new FeedbackBook(Feedback.none(), groupFeedback, questFeedback, taskFeedback));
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

    private static void readFeedback(
            QuestId group,
            ConfigurationNode root,
            Map<QuestId, Feedback> groups,
            Map<FeedbackBook.At, Feedback> quests,
            Map<FeedbackBook.At, Feedback> tasks) {
        Feedback ofTheGroup = FeedbackNodes.read(root.node("group", "feedback"));
        if (ofTheGroup.answersForAnything()) {
            groups.put(group, ofTheGroup);
        }
        for (ConfigurationNode quest : root.node("quests").childrenList()) {
            QuestId questId = new QuestId(quest.node("id").getString(""));
            Feedback ofTheQuest = FeedbackNodes.read(quest.node("feedback"));
            if (ofTheQuest.answersForAnything()) {
                quests.put(new FeedbackBook.At(group, questId, null), ofTheQuest);
            }
            for (ConfigurationNode task : quest.node("tasks").childrenList()) {
                Feedback ofTheTask = FeedbackNodes.read(task.node("feedback"));
                if (ofTheTask.answersForAnything()) {
                    tasks.put(
                            new FeedbackBook.At(
                                    group, questId, new QuestId(task.node("id").getString(""))),
                            ofTheTask);
                }
            }
        }
    }

    private static GroupSpec read(QuestId id, ConfigurationNode root) {
        ConfigurationNode group = root.node("group");

        List<Rarity> rarities = rarities(root.node("rarities"));
        List<QuestSpec> quests = quests(root.node("quests"), group);

        return new GroupSpec(
                id,
                enumeration(group.node("mode").getString("cycle"), GroupSpec.Mode.class),
                reset(group.node("reset")),
                group.node("count").getInt(4),
                enumeration(group.node("claim").getString("automatic"), GroupSpec.Claim.class),
                enumeration(group.node("sharing").getString("solo"), GroupSpec.Sharing.class),
                group.node("rerolls").getInt(0),
                quests,
                rarities,
                groupRewards(root.node("rewards")),
                words(group, id));
    }

    private static List<Rarity> rarities(ConfigurationNode node) {
        List<Rarity> rarities = new ArrayList<>();
        for (ConfigurationNode value : node.childrenList()) {
            rarities.add(new Rarity(
                    value.node("name").getString(""),
                    value.node("weight").getDouble(1),
                    value.node("least").getInt(0),
                    value.node("most").getInt(Rarity.NO_CEILING)));
        }
        return rarities.isEmpty() ? List.of(Rarity.weighing("common", 1)) : rarities;
    }

    private static List<QuestSpec> quests(ConfigurationNode node, ConfigurationNode group) {
        List<QuestSpec> quests = new ArrayList<>();
        for (ConfigurationNode quest : node.childrenList()) {
            QuestId id = new QuestId(quest.node("id").getString(""));
            List<TaskSpec> tasks = tasks(quest.node("tasks"));
            quests.add(new QuestSpec(
                    id,
                    quest.node("rarity").getString("common"),
                    tasks,
                    rule(quest, group, tasks),
                    RewardNodes.reward(quest.node("rewards")),
                    words(quest, id),
                    catalogue(quest)));
        }
        return quests;
    }

    private static Catalogue catalogue(ConfigurationNode quest) {
        List<QuestId> requires = new ArrayList<>();
        for (String needed : strings(quest.node("requires"))) {
            if (!needed.isBlank()) {
                requires.add(new QuestId(needed));
            }
        }
        String cooldown = quest.node("cooldown").getString("").trim();
        return new Catalogue(
                quest.node("category").getString(""),
                requires,
                cooldown.isEmpty() ? Duration.ZERO : Durations.parse(cooldown));
    }

    private static Wording words(ConfigurationNode node, QuestId id) {
        String name = node.node("name").getString("").trim();
        String description = node.node("description").getString("").trim();
        return name.isEmpty() ? new Wording(id.value(), description) : new Wording(name, description);
    }

    private static GroupRewards groupRewards(ConfigurationNode node) {
        return new GroupRewards(RewardNodes.reward(node.node("set")), RewardNodes.milestones(node.node("milestones")));
    }

    private static TaskRule rule(ConfigurationNode quest, ConfigurationNode group, List<TaskSpec> tasks) {
        ConfigurationNode fromTheGroup = group.node("rule");
        ConfigurationNode node = quest.node("rule");
        int required =
                node.node("required").getInt(fromTheGroup.node("required").getInt(tasks.size()));
        String order = node.node("order").getString(fromTheGroup.node("order").getString("any"));
        return new TaskRule(Math.min(required, tasks.size()), "in-order".equalsIgnoreCase(order));
    }

    private static List<TaskSpec> tasks(ConfigurationNode node) {
        List<TaskSpec> tasks = new ArrayList<>();
        for (ConfigurationNode task : node.childrenList()) {
            QuestId id = new QuestId(task.node("id").getString(""));
            tasks.add(new TaskSpec(
                    id,
                    task.node("type").getString(""),
                    amount(task.node("amount")),
                    options(task),
                    task.node("description").getString("").trim()));
        }
        return tasks;
    }

    private static AmountRange amount(ConfigurationNode node) {
        if (node.isMap()) {
            int least = node.node("least").getInt(1);
            return new AmountRange(least, node.node("most").getInt(least));
        }
        String text = node.getString("");
        if (text.isBlank()) {
            throw new IllegalArgumentException("a task must say how much it asks for");
        }
        int hyphen = text.indexOf('-', 1);
        if (hyphen < 0) {
            return AmountRange.exactly(number(text));
        }
        return new AmountRange(number(text.substring(0, hyphen)), number(text.substring(hyphen + 1)));
    }

    private static int number(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException notANumber) {
            throw new IllegalArgumentException("not an amount: " + text, notANumber);
        }
    }

    private static Map<String, TaskOption> options(ConfigurationNode task) {
        Map<String, TaskOption> options = new LinkedHashMap<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                task.childrenMap().entrySet()) {
            String name = String.valueOf(entry.getKey());
            if (RESERVED.contains(name)) {
                continue;
            }
            options.put(name, VERBATIM.contains(name) ? verbatim(entry.getValue()) : option(entry.getValue()));
        }
        return options;
    }

    private static TaskOption option(ConfigurationNode node) {
        if (node.isList()) {
            return new TaskOption.AnyOf(strings(node));
        }
        if (node.isMap()) {
            ConfigurationNode drawn = node.node("one-of");
            if (!drawn.virtual()) {
                return new TaskOption.OneOf(strings(drawn));
            }
            ConfigurationNode filter = node.node("any-of");
            if (!filter.virtual()) {
                return new TaskOption.AnyOf(strings(filter));
            }
            throw new IllegalArgumentException("an option written as a block must hold one-of or any-of");
        }
        return new TaskOption.Fixed(node.getString(""));
    }

    private static TaskOption verbatim(ConfigurationNode node) {
        return new TaskOption.Raw(node.getString(""));
    }

    private static List<String> strings(ConfigurationNode node) {
        if (!node.isList()) {
            return List.of(node.getString(""));
        }
        return node.childrenList().stream().map(child -> child.getString("")).toList();
    }

    private static ResetSchedule reset(ConfigurationNode node) {
        String type = node.node("type").getString("wall-clock").trim().toLowerCase(Locale.ROOT);
        return switch (type) {
            case "wall-clock" ->
                new ResetSchedule.WallClock(LocalTime.parse(node.node("at").getString("04:00")), zone(node));
            case "rolling" -> new ResetSchedule.Rolling(rolling(node));
            case "cron" -> ResetSchedule.Cron.of(node.node("cron").getString("0 4 * * *"), zone(node));
            case "never" -> new ResetSchedule.Never();
            default ->
                throw new IllegalArgumentException("a reset is wall-clock, rolling, cron or never, got: " + type);
        };
    }

    private static Duration rolling(ConfigurationNode node) {
        String every = node.node("every").getString("24h");
        return Durations.tryParse(every)
                .orElseThrow(() -> new IllegalArgumentException("not a span of time: " + every));
    }

    private static ZoneId zone(ConfigurationNode node) {
        String zone = node.node("zone").getString("Europe/Istanbul");
        try {
            return ZoneId.of(zone);
        } catch (RuntimeException unknownZone) {
            throw new IllegalArgumentException("not a timezone: " + zone, unknownZone);
        }
    }

    private static <E extends Enum<E>> E enumeration(String value, Class<E> type) {
        String wanted = value.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        for (E constant : type.getEnumConstants()) {
            if (constant.name().equals(wanted)) {
                return constant;
            }
        }
        throw new IllegalArgumentException("not one of " + List.of(type.getEnumConstants()) + ": " + value);
    }
}
