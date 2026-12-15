package com.uxplima.quests.adapter.inbound.gui;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.quests.adapter.outbound.PluginSettings;
import com.uxplima.quests.adapter.outbound.Words;
import com.uxplima.quests.application.ClaimQuest;
import com.uxplima.quests.application.PlayerQuests;
import com.uxplima.quests.application.message.Keys;
import com.uxplima.quests.application.port.RewardActions;
import com.uxplima.quests.domain.Assignment;
import com.uxplima.quests.domain.Board;
import com.uxplima.quests.domain.GroupSpec;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.TaskState;
import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpec;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import org.jspecify.annotations.Nullable;

public final class QuestMenu {

    public static final String GROUPS = "quests";

    public static final String BOARD = "board";

    private static final String GROUPS_FILE = "menus/quests.conf";

    private static final String BOARD_FILE = "menus/board.conf";

    private static final String GROUP_LIST = "quests:groups";

    private static final String BOARD_LIST = "quests:board";

    public record Shown(GroupSpec group, Assignment assignment) {

        public Shown {
            Objects.requireNonNull(group, "group");
            Objects.requireNonNull(assignment, "assignment");
        }
    }

    private final Messages messages;

    private final PlayerQuests quests;

    private final RewardActions rewards;

    private final Words words;

    private final Menus menus;

    private final Path dataFolder;

    private final Log log;

    private final PluginSettings settings;

    public QuestMenu(
            MenuBindings bindings,
            Menus menus,
            Path dataFolder,
            Log log,
            Messages messages,
            Words words,
            PlayerQuests quests,
            RewardActions rewards,
            PluginSettings settings) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
        this.log = Objects.requireNonNull(log, "log");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.words = Objects.requireNonNull(words, "words");
        this.quests = Objects.requireNonNull(quests, "quests");
        this.rewards = Objects.requireNonNull(rewards, "rewards");
        this.settings = Objects.requireNonNull(settings, "settings");

        Objects.requireNonNull(bindings, "bindings");
        bindings.action("quests:open", this::openBoard);
        bindings.action("quests:start", this::start);
        bindings.action("quests:claim", this::claim);
        bindings.action("quests:reroll", this::reroll);
        bindings.action("quests:back", ctx -> open(ctx.player()));

        bindings.list(GROUP_LIST, this::groupRows);
        bindings.list(BOARD_LIST, this::boardRows);

        bindings.placeholder("group", this::group);
        bindings.placeholder("name", this::name);
        bindings.placeholder("description", this::description);
        bindings.placeholder("quest", ctx -> shown(ctx).assignment().quest().value());
        bindings.placeholder("done", this::done);
        bindings.placeholder(
                "total", ctx -> String.valueOf(held(ctx).board().assignments().size()));
        bindings.placeholder("needed", ctx -> String.valueOf(needed(shown(ctx).assignment())));
        bindings.placeholder(
                "state", ctx -> plain(ctx.viewer(), stateOf(shown(ctx).assignment())));
        bindings.placeholder("objectives", this::objectives);
        bindings.placeholder("phase", ctx -> phaseKey(shown(ctx).assignment()));
        bindings.placeholder(
                "phase_material",
                ctx -> settings.phaseDisplay()
                        .materialFor(shown(ctx).assignment().phase()));
        bindings.placeholder("appendix", this::appendix);
        bindings.condition(
                "quests:phase",
                (ctx, args) -> phaseKey(shown(ctx).assignment())
                        .equalsIgnoreCase(String.valueOf(args.getOrDefault("phase", ""))));

        reload();
    }

    public void reload() {
        read(GROUPS, GROUPS_FILE, 3);
        read(BOARD, BOARD_FILE, 4);
    }

    public List<String> problems(MenuBindings bindings) {
        Objects.requireNonNull(bindings, "bindings");
        List<MenuSpec> specs = new ArrayList<>();
        menus.registeredSpec(GROUPS).ifPresent(specs::add);
        menus.registeredSpec(BOARD).ifPresent(specs::add);
        return bindings.validate(specs);
    }

    public void open(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        show(viewer, GROUPS, null);
    }

    public boolean exists() {
        return menus.registeredSpec(GROUPS).isPresent();
    }

    public int registered() {
        return (menus.registeredSpec(GROUPS).isPresent() ? 1 : 0)
                + (menus.registeredSpec(BOARD).isPresent() ? 1 : 0);
    }

    private void read(String id, String resource, int rows) {
        if (!Files.isRegularFile(dataFolder.resolve(resource))) {
            menus.unregisterSpec(id);
            return;
        }
        menus.registerSpec(id, MenuSpecs.loadOrBundled(resource, dataFolder, rows, log));
    }

    private void show(Player viewer, String menu, @Nullable Object subject) {
        if (menus.registeredSpec(menu).isEmpty()) {
            messages.send(viewer, Keys.MENU_MISSING, Text.placeholder("menu", menu));
            return;
        }
        menus.open(viewer, menu, subject);
    }

    private List<PlayerQuests.Held> groupRows(MenuContext ctx) {
        return quests.all(ctx.viewer().getUniqueId());
    }

    private List<Shown> boardRows(MenuContext ctx) {
        Optional<PlayerQuests.Held> held = quests.held(ctx.viewer().getUniqueId(), ctx.subject(QuestId.class));
        if (held.isEmpty()) {
            return List.of();
        }
        List<Shown> rows = new ArrayList<>();
        for (Assignment assignment : held.get().board().assignments()) {
            rows.add(new Shown(held.get().group(), assignment));
        }
        return rows;
    }

    private void openBoard(MenuActionContext ctx) {
        show(ctx.player(), BOARD, held(ctx.context()).group().id());
    }

    private void start(MenuActionContext ctx) {
        act(ctx, (group, quest) -> {
            switch (quests.start(ctx.player().getUniqueId(), group, quest)) {
                case PlayerQuests.Start.Started ignored -> say(ctx, Keys.START_DONE, quest);
                case PlayerQuests.Start.AlreadyStarted ignored -> say(ctx, Keys.START_ALREADY, quest);
                case PlayerQuests.Start.NotOnTheBoard ignored -> say(ctx, Keys.START_NOT_YOURS, quest);
                case PlayerQuests.Start.Locked locked ->
                    messages.send(
                            ctx.player(),
                            Keys.START_LOCKED,
                            Text.placeholder("needed", locked.needed().value()));
                case PlayerQuests.Start.OnCooldown waiting ->
                    messages.send(
                            ctx.player(),
                            Keys.START_COOLDOWN,
                            Text.placeholder("quest", quest.value()),
                            Text.placeholder("time", Durations.approximate(waiting.left())));
            }
        });
    }

    private void claim(MenuActionContext ctx) {
        if (shown(ctx.context()).assignment().phase() == Assignment.Phase.NOT_STARTED) {
            start(ctx);
            return;
        }
        act(ctx, (group, quest) -> {
            ClaimQuest.Outcome outcome = quests.claim(ctx.player().getUniqueId(), group, quest);
            switch (outcome) {
                case ClaimQuest.Outcome.Paid paid -> {
                    say(ctx, Keys.CLAIM_PAID, quest);
                    rewards.give(ctx.player().getUniqueId(), paid.lines());
                }
                case ClaimQuest.Outcome.NotFinished ignored -> say(ctx, Keys.CLAIM_NOT_FINISHED, quest);
                case ClaimQuest.Outcome.AlreadyClaimed ignored -> say(ctx, Keys.CLAIM_ALREADY, quest);
                case ClaimQuest.Outcome.NotOnTheBoard ignored -> say(ctx, Keys.CLAIM_NOT_YOURS, quest);
            }
        });
    }

    private void reroll(MenuActionContext ctx) {
        act(ctx, (group, quest) -> {
            switch (quests.reroll(ctx.player().getUniqueId(), group, quest)) {
                case Board.Reroll.Rerolled ignored ->
                    messages.send(
                            ctx.player(),
                            Keys.REROLL_DONE,
                            Text.placeholder("quest", quest.value()),
                            Text.placeholder("replacement", quest.value()));
                case Board.Reroll.NoneLeft none ->
                    messages.send(
                            ctx.player(),
                            Keys.REROLL_NONE_LEFT,
                            Text.placeholder("allowance", String.valueOf(none.allowance())));
                case Board.Reroll.AlreadyFinished ignored -> messages.send(ctx.player(), Keys.REROLL_FINISHED);
                case Board.Reroll.NotOnTheBoard ignored -> say(ctx, Keys.REROLL_NOT_YOURS, quest);
            }
        });
    }

    private void act(MenuActionContext ctx, BiConsumer<QuestId, QuestId> click) {
        QuestId group = ctx.context().subject(QuestId.class);
        click.accept(group, shown(ctx.context()).assignment().quest());
        show(ctx.player(), BOARD, group);
    }

    private void say(MenuActionContext ctx, Keys key, QuestId quest) {
        messages.send(ctx.player(), key, Text.placeholder("quest", quest.value()));
    }

    private String group(MenuContext ctx) {
        return ctx.entry()
                .filter(PlayerQuests.Held.class::isInstance)
                .map(entry -> ((PlayerQuests.Held) entry).group().id().value())
                .orElseGet(() -> ctx.subject(QuestId.class).value());
    }

    private String name(MenuContext ctx) {
        return of(
                ctx,
                held -> words.nameOf(ctx.viewer(), held.group()),
                shown -> words.nameOf(
                        ctx.viewer(), shown.group(), shown.assignment().quest()),
                group -> words.nameOf(ctx.viewer(), group));
    }

    private String description(MenuContext ctx) {
        return of(
                ctx,
                held -> words.descriptionOf(ctx.viewer(), held.group()),
                shown -> words.descriptionOf(
                        ctx.viewer(), shown.group(), shown.assignment().quest()),
                group -> words.descriptionOf(ctx.viewer(), group));
    }

    private String objectives(MenuContext ctx) {
        Shown shown = shown(ctx);
        List<String> written = new ArrayList<>();
        for (TaskState state : shown.assignment().tasks()) {
            shown.group()
                    .quest(shown.assignment().quest())
                    .flatMap(quest -> quest.task(state.task()))
                    .ifPresent(task -> written.add(words.objectiveLine(ctx.viewer(), task, state)));
        }
        return String.join(", ", written);
    }

    private String appendix(MenuContext ctx) {
        List<String> lines = new ArrayList<>();
        for (String line : settings.loreAppendix()) {
            lines.add(words.of(ctx.viewer(), line));
        }
        return String.join("\n", lines);
    }

    private static String phaseKey(Assignment assignment) {
        return assignment.phase().name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private String done(MenuContext ctx) {
        return of(
                ctx,
                held -> String.valueOf(held.board().finished()),
                shown -> String.valueOf(done(shown.assignment())),
                group -> {
                    throw new IllegalStateException("a count is read from a row: " + group.id());
                });
    }

    private String of(
            MenuContext ctx,
            Function<PlayerQuests.Held, String> ofGroup,
            Function<Shown, String> ofQuest,
            Function<GroupSpec, String> ofSubject) {
        Object entry = ctx.entry().orElse(null);
        if (entry instanceof PlayerQuests.Held held) {
            return ofGroup.apply(held);
        }
        if (entry instanceof Shown shown) {
            return ofQuest.apply(shown);
        }
        if (entry != null) {
            throw new IllegalStateException("the row is neither a group nor a quest");
        }
        return quests.group(ctx.subject(QuestId.class))
                .map(ofSubject)
                .orElseThrow(() -> new IllegalStateException("no row is being drawn and no group is open"));
    }

    private PlayerQuests.Held held(MenuContext ctx) {
        return ctx.entry(PlayerQuests.Held.class);
    }

    private Shown shown(MenuContext ctx) {
        return ctx.entry(Shown.class);
    }

    private static int done(Assignment assignment) {
        return assignment.tasks().stream()
                .mapToInt(task -> task.progress().done())
                .sum();
    }

    private static int needed(Assignment assignment) {
        return assignment.tasks().stream()
                .mapToInt(task -> task.progress().required())
                .sum();
    }

    private static Keys stateOf(Assignment assignment) {
        if (assignment.phase() == Assignment.Phase.CLAIMED) {
            return Keys.MENU_STATE_CLAIMED;
        }
        if (assignment.phase() == Assignment.Phase.NOT_STARTED) {
            return Keys.MENU_STATE_OFFERED;
        }
        return assignment.finished() ? Keys.MENU_STATE_DONE : Keys.MENU_STATE_OPEN;
    }

    private String plain(Player viewer, Keys key) {
        return PlainTextComponentSerializer.plainText().serialize(messages.render(viewer, key));
    }
}
