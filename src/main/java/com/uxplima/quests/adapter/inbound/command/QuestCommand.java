package com.uxplima.quests.adapter.inbound.command;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.quests.adapter.inbound.gui.PassMenu;
import com.uxplima.quests.adapter.inbound.gui.QuestMenu;
import com.uxplima.quests.adapter.outbound.PluginSettings;
import com.uxplima.quests.adapter.outbound.Words;
import com.uxplima.quests.application.ClaimQuest;
import com.uxplima.quests.application.Passes;
import com.uxplima.quests.application.PlayerQuests;
import com.uxplima.quests.application.message.Keys;
import com.uxplima.quests.application.port.RewardActions;
import com.uxplima.quests.domain.Assignment;
import com.uxplima.quests.domain.Board;
import com.uxplima.quests.domain.GroupSpec;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageNames;
import com.uxplima.uxmlib.text.message.Messages;
import org.jspecify.annotations.Nullable;

@FromConfig(value = QuestCommand.KEY, fallbackName = "quests", description = "Open your quests")
public final class QuestCommand {

    public static final String KEY = "quests";

    private static final String USE = "uxmquests.use";

    private static final String REROLL = "uxmquests.reroll";

    private static final String LANGUAGE = "uxmquests.language";

    private final Messages messages;
    private final LanguageChoices choices;
    private final PluginSettings settings;
    private final Words words;

    private final PlayerQuests quests;
    private final RewardActions rewards;
    private final QuestMenu menu;

    private final Passes passes;
    private final Supplier<@Nullable PassMenu> passWindow;

    public QuestCommand(
            Messages messages,
            LanguageChoices choices,
            PluginSettings settings,
            Words words,
            PlayerQuests quests,
            RewardActions rewards,
            QuestMenu menu,
            Passes passes,
            Supplier<@Nullable PassMenu> passWindow) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.choices = Objects.requireNonNull(choices, "choices");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.words = Objects.requireNonNull(words, "words");
        this.quests = Objects.requireNonNull(quests, "quests");
        this.rewards = Objects.requireNonNull(rewards, "rewards");
        this.menu = Objects.requireNonNull(menu, "menu");
        this.passes = Objects.requireNonNull(passes, "passes");
        this.passWindow = Objects.requireNonNull(passWindow, "passWindow");
    }

    @Permission(USE)
    @FromConfig(
            value = "pass",
            fallbackName = "pass",
            description = "Every pass this server runs, and where the player stands in each")
    @PlayerOnly
    public void pass(Sender sender) {
        Player player = player(sender);
        List<Passes.Held> held = passes.all(player.getUniqueId());
        if (held.isEmpty()) {
            messages.send(player, Keys.PASS_NONE);
            return;
        }
        PassMenu window = passWindow.get();
        if (window != null && window.exists()) {
            window.enter(player);
            return;
        }
        messages.send(player, Keys.PASS_HEADER);
        for (Passes.Held one : held) {
            messages.send(
                    player,
                    Keys.PASS_LINE,
                    Text.placeholder("pass", words.of(player, one.pass().words().name())),
                    Text.placeholder("tier", String.valueOf(one.reached())),
                    Text.placeholder("tiers", String.valueOf(one.pass().ladder().height())),
                    Text.placeholder("xp", String.valueOf(one.progress().experience())));
            messages.send(player, one.premium() ? Keys.PASS_TRACK_PREMIUM : Keys.PASS_TRACK_FREE);
        }
    }

    @Permission(USE)
    @FromConfig(
            value = "pass-claim",
            fallbackName = "pass claim",
            description = "Take every pass reward the player has reached and not yet taken")
    @PlayerOnly
    public void passClaim(Sender sender, @Arg("pass") String pass) {
        Player player = player(sender);
        QuestId id = questId(player, pass);
        if (id == null) {
            return;
        }
        switch (passes.claim(player.getUniqueId(), id)) {
            case Passes.Claim.Paid paid ->
                messages.send(
                        player,
                        Keys.PASS_CLAIMED,
                        Text.placeholder("pass", pass),
                        Text.placeholder("tiers", String.valueOf(paid.tiers())));
            case Passes.Claim.NothingOwed ignored -> messages.send(player, Keys.PASS_NOTHING_OWED);
            case Passes.Claim.NoSuchPass ignored ->
                messages.send(player, Keys.PASS_UNKNOWN, Text.placeholder("pass", pass));
        }
    }

    @Permission(USE)
    @Subcommand("")
    @PlayerOnly
    public void board(Sender sender) {
        Player player = player(sender);
        if (menu.exists()) {
            menu.open(player);
            return;
        }
        List<PlayerQuests.Held> held = quests.all(player.getUniqueId());
        if (held.isEmpty()) {
            messages.send(player, Keys.BOARD_EMPTY);
            return;
        }
        for (PlayerQuests.Held one : held) {
            write(player, one);
        }
    }

    @Permission(USE)
    @FromConfig(value = "start", fallbackName = "start", description = "Start a quest a catalogue offered")
    @PlayerOnly
    public void start(
            Sender sender, @Arg("group") @SuggestUsing(GroupSuggestions.KEY) String group, @Arg("quest") String quest) {
        Player player = player(sender);
        QuestId id = questId(player, quest);
        if (id == null) {
            return;
        }
        QuestId groupId = questId(player, group);
        if (groupId == null) {
            return;
        }
        switch (quests.start(player.getUniqueId(), groupId, id)) {
            case PlayerQuests.Start.Started ignored ->
                messages.send(player, Keys.START_DONE, Text.placeholder("quest", questName(player, groupId, id)));
            case PlayerQuests.Start.AlreadyStarted ignored ->
                messages.send(player, Keys.START_ALREADY, Text.placeholder("quest", questName(player, groupId, id)));
            case PlayerQuests.Start.NotOnTheBoard ignored ->
                messages.send(player, Keys.START_NOT_YOURS, Text.placeholder("quest", questName(player, groupId, id)));
            case PlayerQuests.Start.Locked locked ->
                messages.send(
                        player,
                        Keys.START_LOCKED,
                        Text.placeholder("needed", locked.needed().value()));
            case PlayerQuests.Start.OnCooldown waiting ->
                messages.send(
                        player,
                        Keys.START_COOLDOWN,
                        Text.placeholder("quest", questName(player, groupId, id)),
                        Text.placeholder("time", Durations.approximate(waiting.left())));
        }
    }

    private String questName(Player player, QuestId group, QuestId quest) {
        return quests.group(group)
                .map(spec -> words.nameOf(player, spec, quest))
                .orElse(quest.value());
    }

    @Permission(USE)
    @FromConfig(value = "claim", fallbackName = "claim", description = "Take the reward of a quest that is finished")
    @PlayerOnly
    public void claim(
            Sender sender, @Arg("group") @SuggestUsing(GroupSuggestions.KEY) String group, @Arg("quest") String quest) {
        Player player = player(sender);
        QuestId id = questId(player, quest);
        if (id == null) {
            return;
        }
        QuestId groupId = questId(player, group);
        if (groupId == null) {
            return;
        }
        ClaimQuest.Outcome outcome = quests.claim(player.getUniqueId(), groupId, id);
        switch (outcome) {
            case ClaimQuest.Outcome.Paid paid -> {
                messages.send(player, Keys.CLAIM_PAID, Text.placeholder("quest", questName(player, groupId, id)));
                rewards.give(player.getUniqueId(), paid.lines());
            }
            case ClaimQuest.Outcome.NotFinished ignored ->
                messages.send(
                        player, Keys.CLAIM_NOT_FINISHED, Text.placeholder("quest", questName(player, groupId, id)));
            case ClaimQuest.Outcome.AlreadyClaimed ignored ->
                messages.send(player, Keys.CLAIM_ALREADY, Text.placeholder("quest", questName(player, groupId, id)));
            case ClaimQuest.Outcome.NotOnTheBoard ignored ->
                messages.send(player, Keys.CLAIM_NOT_YOURS, Text.placeholder("quest", questName(player, groupId, id)));
        }
    }

    @Permission(REROLL)
    @FromConfig(
            value = "reroll",
            fallbackName = "reroll",
            description = "Swap one quest a player does not want for another one from the same pool")
    @PlayerOnly
    public void reroll(
            Sender sender, @Arg("group") @SuggestUsing(GroupSuggestions.KEY) String group, @Arg("quest") String quest) {
        Player player = player(sender);
        QuestId id = questId(player, quest);
        if (id == null) {
            return;
        }
        QuestId groupId = questId(player, group);
        if (groupId == null) {
            return;
        }
        switch (quests.reroll(player.getUniqueId(), groupId, id)) {
            case Board.Reroll.Rerolled rerolled ->
                messages.send(
                        player,
                        Keys.REROLL_DONE,
                        Text.placeholder("quest", quest),
                        Text.placeholder("replacement", replacementIn(rerolled)));
            case Board.Reroll.NoneLeft none ->
                messages.send(
                        player, Keys.REROLL_NONE_LEFT, Text.placeholder("allowance", String.valueOf(none.allowance())));
            case Board.Reroll.AlreadyFinished ignored -> messages.send(player, Keys.REROLL_FINISHED);
            case Board.Reroll.NotOnTheBoard ignored ->
                messages.send(player, Keys.REROLL_NOT_YOURS, Text.placeholder("quest", quest));
        }
    }

    private void write(Player player, PlayerQuests.Held held) {
        messages.send(
                player,
                Keys.BOARD_HEADER,
                Text.placeholder("group", held.group().id().value()),
                Text.placeholder("name", words.nameOf(player, held.group())));
        if (held.board().assignments().isEmpty()) {
            messages.send(player, Keys.BOARD_NOTHING);
            return;
        }
        for (Assignment assignment : held.board().assignments()) {
            write(player, held.group(), assignment);
        }
        Instant due = held.group().reset().nextAfter(held.board().handedOutAt());
        if (!due.equals(Instant.MAX)) {
            messages.send(
                    player,
                    Keys.BOARD_RESET,
                    Text.placeholder("time", Durations.approximate(Duration.between(Instant.now(), due))));
        }
    }

    private void write(Player player, GroupSpec group, Assignment assignment) {
        String quest = assignment.quest().value();
        TagResolver name = Text.placeholder("name", words.nameOf(player, group, assignment.quest()));
        if (assignment.phase() == Assignment.Phase.CLAIMED) {
            messages.send(player, Keys.BOARD_LINE_CLAIMED, Text.placeholder("quest", quest), name);
            return;
        }
        if (assignment.phase() == Assignment.Phase.NOT_STARTED) {
            messages.send(player, Keys.BOARD_LINE_OFFERED, Text.placeholder("quest", quest), name);
            return;
        }
        if (assignment.finished()) {
            messages.send(player, Keys.BOARD_LINE_DONE, Text.placeholder("quest", quest), name);
            return;
        }
        int done = assignment.tasks().stream()
                .mapToInt(task -> task.progress().done())
                .sum();
        int needed = assignment.tasks().stream()
                .mapToInt(task -> task.progress().required())
                .sum();
        messages.send(
                player,
                Keys.BOARD_LINE,
                Text.placeholder("quest", quest),
                name,
                Text.placeholder("done", String.valueOf(done)),
                Text.placeholder("needed", String.valueOf(needed)));
    }

    private static String replacementIn(Board.Reroll.Rerolled rerolled) {
        return rerolled.board().assignments().stream()
                .map(assignment -> assignment.quest().value())
                .reduce((first, second) -> second)
                .orElse("");
    }

    private @Nullable QuestId questId(Player player, String typed) {
        try {
            return new QuestId(typed);
        } catch (IllegalArgumentException notAnId) {
            messages.send(player, Keys.INVALID_NAME);
            return null;
        }
    }

    @Permission(LANGUAGE)
    @FromConfig(
            value = "lang",
            fallbackName = "lang",
            description = "Say what language this player reads, and what else this server has")
    @PlayerOnly
    public void language(Sender sender) {
        Player player = player(sender);
        messages.send(
                player,
                Keys.LANGUAGE_CURRENT,
                Text.placeholder("language", LanguageNames.of(messages.localeOf(player))));
        messages.send(player, Keys.LANGUAGE_CHOICES, Text.component("languages", available(player)));
    }

    @Permission(LANGUAGE)
    @FromConfig(
            value = "lang-set",
            fallbackName = "lang set",
            description = "Read this plugin in one language, whatever the client is set to")
    @PlayerOnly
    public void setLanguage(Sender sender, @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String language) {
        Player player = player(sender);
        if (refusedBecauseForced(player)) {
            return;
        }
        Optional<Locale> wanted = choices.parse(language);
        if (wanted.isEmpty()) {
            messages.send(
                    player,
                    Keys.LANGUAGE_UNKNOWN,
                    Text.placeholder("input", language),
                    Text.component("languages", available(player)));
            return;
        }
        Locale locale = wanted.get();
        if (locale.equals(messages.localeOf(player))) {
            messages.send(player, Keys.LANGUAGE_ALREADY, Text.placeholder("language", LanguageNames.of(locale)));
            return;
        }
        choices.choose(player.getUniqueId(), locale);
        messages.send(player, Keys.LANGUAGE_CHANGED, Text.placeholder("language", LanguageNames.of(locale)));
    }

    @Permission(LANGUAGE)
    @FromConfig(
            value = "lang-reset",
            fallbackName = "lang reset",
            description = "Follow the client again, as a player who never chose anything does")
    @PlayerOnly
    public void resetLanguage(Sender sender) {
        Player player = player(sender);
        if (refusedBecauseForced(player)) {
            return;
        }
        choices.reset(player.getUniqueId());
        messages.send(player, Keys.LANGUAGE_RESET);
    }

    private Component available(Player player) {
        Component separator = messages.render(player, Keys.LANGUAGE_SEPARATOR);
        return Component.join(
                JoinConfiguration.separator(separator),
                choices.available().stream()
                        .map(locale -> Component.text(LanguageNames.of(locale)))
                        .toList());
    }

    private boolean refusedBecauseForced(Player player) {
        Optional<Locale> forced = settings.current().language().forcedLocale();
        if (forced.isEmpty()) {
            return false;
        }
        messages.send(player, Keys.LANGUAGE_FORCED, Text.placeholder("language", LanguageNames.of(forced.get())));
        return true;
    }

    private Player player(Sender sender) {
        if (sender.bukkit() instanceof Player player) {
            return player;
        }
        throw new IllegalStateException(
                "a player-only command reached a " + sender.bukkit().getClass());
    }
}
