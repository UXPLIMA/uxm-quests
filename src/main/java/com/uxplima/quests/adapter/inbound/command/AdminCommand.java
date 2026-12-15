package com.uxplima.quests.adapter.inbound.command;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.quests.adapter.inbound.listener.Objectives;
import com.uxplima.quests.adapter.outbound.PluginSettings;
import com.uxplima.quests.application.ConfigurationProblems;
import com.uxplima.quests.application.ObjectiveTypes;
import com.uxplima.quests.application.Passes;
import com.uxplima.quests.application.QuestAdmin;
import com.uxplima.quests.application.message.Keys;
import com.uxplima.quests.application.port.PassStore;
import com.uxplima.quests.application.port.PlayerNames;
import com.uxplima.quests.application.port.Progress;
import com.uxplima.quests.domain.GroupSpec;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.event.Occurrence;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.health.HealthCheck;
import com.uxplima.uxmlib.health.HealthReport;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import org.jspecify.annotations.Nullable;

@FromConfig(value = AdminCommand.KEY, fallbackName = "uxmquests", description = "Administer the plugin")
public final class AdminCommand {

    public static final String KEY = "uxmquests";

    private final PluginSettings settings;
    private final Messages messages;
    private final String version;
    private final QuestAdmin admin;
    private final PlayerNames players;
    private final ObjectiveTypes types;
    private final ConfigurationProblems problems;
    private final Progress progress;

    private final Passes passes;

    private static final String SERVER = "server";

    private final Scheduler scheduler;
    private final Supplier<List<HealthCheck>> health;
    private final LanguageOfAnotherPlayer another;

    public AdminCommand(
            PluginSettings settings,
            Messages messages,
            String version,
            QuestAdmin admin,
            PlayerNames players,
            ObjectiveTypes types,
            ConfigurationProblems problems,
            Progress progress,
            Passes passes,
            Scheduler scheduler,
            Supplier<List<HealthCheck>> health,
            LanguageOfAnotherPlayer another) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.version = Objects.requireNonNull(version, "version");
        this.admin = Objects.requireNonNull(admin, "admin");
        this.players = Objects.requireNonNull(players, "players");
        this.types = Objects.requireNonNull(types, "types");
        this.problems = Objects.requireNonNull(problems, "problems");
        this.progress = Objects.requireNonNull(progress, "progress");
        this.passes = Objects.requireNonNull(passes, "passes");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.health = Objects.requireNonNull(health, "health");
        this.another = Objects.requireNonNull(another, "another");
    }

    @FromConfig(value = "pass-xp", fallbackName = "pass xp", description = "Give a player pass experience by hand")
    @Permission("uxmquests.admin.pass")
    public void passXp(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String player,
            @Arg("amount") int amount) {
        UUID id = uuidOf(sender, player);
        if (id == null) {
            return;
        }
        passes.earn(id, Math.max(1, amount));
        messages.send(
                sender.bukkit(),
                Keys.ADMIN_PASS_XP,
                Text.placeholder("player", player),
                Text.placeholder("amount", String.valueOf(Math.max(1, amount))));
    }

    @FromConfig(
            value = "pass-booster",
            fallbackName = "pass booster",
            description = "Start a booster, for one player or for the whole server")
    @Permission("uxmquests.admin.pass")
    public void passBooster(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String player,
            @Arg("multiplier") double multiplier,
            @Arg("time") String time) {
        Duration span;
        try {
            span = Durations.parse(time);
        } catch (RuntimeException notADuration) {
            messages.send(sender.bukkit(), Keys.COMMAND_BAD_ARGUMENT);
            return;
        }
        UUID id = SERVER.equalsIgnoreCase(player) ? GroupSpec.SHARED : uuidOf(sender, player);
        if (id == null) {
            return;
        }
        passes.boost(id, multiplier, span);
        messages.send(
                sender.bukkit(),
                Keys.ADMIN_PASS_BOOSTER,
                Text.placeholder("multiplier", String.valueOf(multiplier)),
                Text.placeholder("time", Durations.approximate(span)));
    }

    @FromConfig(value = "pass-top", fallbackName = "pass top", description = "The top of a pass")
    @Permission("uxmquests.admin.inspect")
    public void passTop(Sender sender, @Arg("pass") String pass, @Arg("season") int season) {
        QuestId id = questId(sender, pass);
        if (id == null) {
            return;
        }
        List<PassStore.Standing> top =
                passes.top(id, season, settings.passSettings().leaderboardSize());
        if (top.isEmpty()) {
            messages.send(sender.bukkit(), Keys.PASS_TOP_EMPTY);
            return;
        }
        messages.send(sender.bukkit(), Keys.PASS_TOP_HEADER, Text.placeholder("pass", pass));
        int place = 0;
        for (PassStore.Standing standing : top) {
            place++;
            messages.send(
                    sender.bukkit(),
                    Keys.PASS_TOP_LINE,
                    Text.placeholder("place", String.valueOf(place)),
                    Text.placeholder(
                            "player",
                            players.nameOf(standing.player())
                                    .orElse(standing.player().toString())),
                    Text.placeholder("amount", String.valueOf(standing.amount())));
        }
    }

    @FromConfig(value = "trigger", fallbackName = "trigger", description = "Advance a trigger objective by command")
    @Permission("uxmquests.admin.trigger")
    public void trigger(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String player,
            @Arg("trigger") String trigger,
            @Arg("amount") int amount) {
        UUID id = uuidOf(sender, player);
        if (id == null) {
            return;
        }
        int counted = Math.max(1, amount);
        progress.record(id, new Occurrence(Objectives.TRIGGER, Map.of("name", trigger), counted));
        messages.send(
                sender.bukkit(),
                Keys.ADMIN_TRIGGERED,
                Text.placeholder("player", player),
                Text.placeholder("trigger", trigger),
                Text.placeholder("amount", String.valueOf(counted)));
    }

    @FromConfig(
            value = "types",
            fallbackName = "types",
            description = "Every name a group file may write as a task type")
    @Permission("uxmquests.admin.inspect")
    public void types(Sender sender) {
        List<String> names = types.names();
        messages.send(
                sender.bukkit(), Keys.ADMIN_TYPES_HEADER, Text.placeholder("count", String.valueOf(names.size())));
        for (String name : names) {
            messages.send(sender.bukkit(), Keys.ADMIN_TYPES_LINE, Text.placeholder("type", name));
        }
    }

    @FromConfig(
            value = "problems",
            fallbackName = "problems",
            description = "What the last load of the files could not read")
    @Permission("uxmquests.admin.inspect")
    public void problems(Sender sender) {
        List<String> found = problems.all();
        if (found.isEmpty()) {
            messages.send(sender.bukkit(), Keys.ADMIN_PROBLEMS_NONE);
            return;
        }
        messages.send(
                sender.bukkit(), Keys.ADMIN_PROBLEMS_HEADER, Text.placeholder("count", String.valueOf(found.size())));
        for (String problem : found) {
            messages.send(sender.bukkit(), Keys.ADMIN_PROBLEMS_LINE, Text.placeholder("problem", problem));
        }
    }

    @FromConfig(
            value = "reset-board",
            fallbackName = "reset board",
            description = "Throw a player's board away, so their next look draws a new one")
    @Permission("uxmquests.admin.reset")
    public void resetBoard(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String player,
            @Arg("group") @SuggestUsing(GroupSuggestions.KEY) String group) {
        UUID id = uuidOf(sender, player);
        QuestId groupId = id == null ? null : questId(sender, group);
        if (id == null || groupId == null) {
            return;
        }
        if (!admin.resetBoard(id, groupId)) {
            messages.send(sender.bukkit(), Keys.GROUP_UNKNOWN, Text.placeholder("group", group));
            return;
        }
        messages.send(
                sender.bukkit(),
                Keys.ADMIN_BOARD_RESET,
                Text.placeholder("player", player),
                Text.placeholder("group", group));
    }

    @FromConfig(
            value = "reset-totals",
            fallbackName = "reset totals",
            description = "Forget everything a player has ever finished")
    @Permission("uxmquests.admin.reset")
    public void resetTotals(Sender sender, @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String player) {
        UUID id = uuidOf(sender, player);
        if (id == null) {
            return;
        }
        admin.resetTotals(id);
        messages.send(sender.bukkit(), Keys.ADMIN_TOTALS_RESET, Text.placeholder("player", player));
    }

    @FromConfig(value = "totals", fallbackName = "totals", description = "How many quests a player has ever finished")
    @Permission("uxmquests.admin.inspect")
    public void totals(Sender sender, @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String player) {
        UUID id = uuidOf(sender, player);
        if (id == null) {
            return;
        }
        messages.send(
                sender.bukkit(),
                Keys.ADMIN_TOTALS,
                Text.placeholder("player", player),
                Text.placeholder("total", String.valueOf(admin.totalsOf(id).overall())));
    }

    @FromConfig(value = "finish", fallbackName = "finish", description = "Finish one quest of a player's board at once")
    @Permission("uxmquests.admin.finish")
    public void finish(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String player,
            @Arg("group") @SuggestUsing(GroupSuggestions.KEY) String group,
            @Arg("quest") String quest) {
        UUID id = uuidOf(sender, player);
        QuestId groupId = id == null ? null : questId(sender, group);
        QuestId questIdentifier = groupId == null ? null : questId(sender, quest);
        if (id == null || groupId == null || questIdentifier == null) {
            return;
        }
        if (!admin.finish(id, groupId, questIdentifier)) {
            messages.send(
                    sender.bukkit(),
                    Keys.ADMIN_NOT_ON_THE_BOARD,
                    Text.placeholder("player", player),
                    Text.placeholder("quest", quest));
            return;
        }
        messages.send(
                sender.bukkit(),
                Keys.ADMIN_FINISHED,
                Text.placeholder("player", player),
                Text.placeholder("quest", quest));
    }

    private @Nullable UUID uuidOf(Sender sender, String name) {
        Optional<UUID> found = players.find(name);
        if (found.isPresent()) {
            return found.get();
        }
        messages.send(sender.bukkit(), Keys.ADMIN_UNKNOWN_PLAYER, Text.placeholder("player", name));
        return null;
    }

    private @Nullable QuestId questId(Sender sender, String typed) {
        try {
            return new QuestId(typed);
        } catch (IllegalArgumentException notAnId) {
            messages.send(sender.bukkit(), Keys.INVALID_NAME);
            return null;
        }
    }

    @Subcommand("")
    @Permission("uxmquests.admin.version")
    public void root(Sender sender) {
        messages.send(sender.bukkit(), Keys.USAGE);
    }

    @FromConfig(
            value = "lang-set-player",
            fallbackName = "lang set-player",
            description = "Set the language another player reads")
    @Permission("uxmquests.admin.language")
    public void setLanguageOf(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String name,
            @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String language) {
        another.set(sender.bukkit(), name, language);
    }

    @FromConfig(
            value = "lang-reset-player",
            fallbackName = "lang reset-player",
            description = "Clear the language another player chose")
    @Permission("uxmquests.admin.language")
    public void resetLanguageOf(Sender sender, @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String name) {
        another.reset(sender.bukkit(), name);
    }

    @FromConfig(value = "reload", fallbackName = "reload", description = "Read the configuration and the content again")
    @Permission("uxmquests.admin.reload")
    public void reload(Sender sender) {
        long startedAt = System.nanoTime();
        try {
            settings.reload();
        } catch (RuntimeException reloadFailed) {
            messages.send(sender.bukkit(), Keys.RELOAD_FAILED);
            throw reloadFailed;
        }
        long millis = (System.nanoTime() - startedAt) / 1_000_000L;
        messages.send(sender.bukkit(), Keys.RELOADED, Text.placeholder("ms", String.valueOf(millis)));
        if (problems.groupsKept()) {
            messages.send(sender.bukkit(), Keys.ADMIN_GROUPS_KEPT);
        }
    }

    @FromConfig(value = "version", fallbackName = "version", description = "Read the version this server runs")
    @Permission("uxmquests.admin.version")
    public void version(Sender sender) {
        messages.send(sender.bukkit(), Keys.VERSION, Text.placeholder("version", version));
    }

    @FromConfig(value = "doctor", fallbackName = "doctor", description = "Say how this plugin is")
    @Permission("uxmquests.admin.doctor")
    public void doctor(Sender sender) {
        messages.send(sender.bukkit(), Keys.DOCTOR_HEADER);
        scheduler.async(() -> say(sender, HealthReport.run(health.get())));
    }

    private void say(Sender sender, HealthReport report) {
        for (HealthReport.Entry entry : report.entries()) {
            messages.send(
                    sender.bukkit(),
                    switch (entry.result().status()) {
                        case OK -> Keys.DOCTOR_OK;
                        case WARN -> Keys.DOCTOR_WARN;
                        case FAIL -> Keys.DOCTOR_FAIL;
                    },
                    Text.placeholder("check", entry.name()),
                    Text.placeholder("said", entry.result().message()));
        }
        messages.send(sender.bukkit(), report.hasFailure() ? Keys.DOCTOR_UNWELL : Keys.DOCTOR_WELL);
    }
}
