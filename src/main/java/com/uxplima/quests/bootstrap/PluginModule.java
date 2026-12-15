package com.uxplima.quests.bootstrap;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import com.uxplima.quests.adapter.inbound.command.AdminCommand;
import com.uxplima.quests.adapter.inbound.command.GroupSuggestions;
import com.uxplima.quests.adapter.inbound.command.LanguageOfAnotherPlayer;
import com.uxplima.quests.adapter.inbound.command.LanguageSuggestions;
import com.uxplima.quests.adapter.inbound.command.PlayerSuggestions;
import com.uxplima.quests.adapter.inbound.command.QuestCommand;
import com.uxplima.quests.adapter.inbound.gui.PassMenu;
import com.uxplima.quests.adapter.inbound.gui.QuestMenu;
import com.uxplima.quests.adapter.inbound.listener.AntiGlitch;
import com.uxplima.quests.adapter.inbound.listener.BlockHistory;
import com.uxplima.quests.adapter.inbound.listener.BlockListener;
import com.uxplima.quests.adapter.inbound.listener.CoreProtectHistory;
import com.uxplima.quests.adapter.inbound.listener.EntityListener;
import com.uxplima.quests.adapter.inbound.listener.ItemListener;
import com.uxplima.quests.adapter.inbound.listener.LanguageListener;
import com.uxplima.quests.adapter.inbound.listener.Objectives;
import com.uxplima.quests.adapter.inbound.listener.PlayerDataListener;
import com.uxplima.quests.adapter.inbound.listener.PlayerListener;
import com.uxplima.quests.adapter.inbound.listener.SampledObjectives;
import com.uxplima.quests.adapter.inbound.listener.ShopObjectives;
import com.uxplima.quests.adapter.inbound.listener.StaffBypass;
import com.uxplima.quests.adapter.outbound.ActionListRewards;
import com.uxplima.quests.adapter.outbound.GroupFiles;
import com.uxplima.quests.adapter.outbound.PassBoardHologram;
import com.uxplima.quests.adapter.outbound.PassFiles;
import com.uxplima.quests.adapter.outbound.PermissionPassRanks;
import com.uxplima.quests.adapter.outbound.PermissionRanks;
import com.uxplima.quests.adapter.outbound.PluginHealth;
import com.uxplima.quests.adapter.outbound.PluginSettings;
import com.uxplima.quests.adapter.outbound.PremiumNodes;
import com.uxplima.quests.adapter.outbound.QuestMoments;
import com.uxplima.quests.adapter.outbound.ServerPlayerFacts;
import com.uxplima.quests.adapter.outbound.ServerPlayerNames;
import com.uxplima.quests.adapter.outbound.Words;
import com.uxplima.quests.adapter.outbound.store.BufferedBoardStore;
import com.uxplima.quests.adapter.outbound.store.BufferedContributionStore;
import com.uxplima.quests.adapter.outbound.store.BufferedPassStore;
import com.uxplima.quests.adapter.outbound.store.BufferedTotalsStore;
import com.uxplima.quests.adapter.outbound.store.QuestsDatabase;
import com.uxplima.quests.adapter.outbound.store.SqlBoardStore;
import com.uxplima.quests.adapter.outbound.store.SqlContributionStore;
import com.uxplima.quests.adapter.outbound.store.SqlPassStore;
import com.uxplima.quests.adapter.outbound.store.SqlTotalsStore;
import com.uxplima.quests.application.ActivityExperience;
import com.uxplima.quests.application.Boards;
import com.uxplima.quests.application.CheckTasks;
import com.uxplima.quests.application.ClaimQuest;
import com.uxplima.quests.application.ConfigurationProblems;
import com.uxplima.quests.application.ObjectiveTypes;
import com.uxplima.quests.application.Passes;
import com.uxplima.quests.application.PayMilestones;
import com.uxplima.quests.application.PlayerQuests;
import com.uxplima.quests.application.QuestAdmin;
import com.uxplima.quests.application.QuestProgress;
import com.uxplima.quests.application.RecordProgress;
import com.uxplima.quests.application.TellThePlayer;
import com.uxplima.quests.application.message.Keys;
import com.uxplima.quests.application.port.FinishedQuests;
import com.uxplima.quests.application.port.Progress;
import com.uxplima.quests.application.port.Ranks;
import com.uxplima.quests.application.port.RewardActions;
import com.uxplima.quests.domain.GroupSpec;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.feedback.FeedbackBook;
import com.uxplima.uxmlib.advancement.Toasts;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.bedrock.BedrockScreen;
import com.uxplima.uxmlib.command.annotation.AnnotatedCommands;
import com.uxplima.uxmlib.command.annotation.CommandMessages;
import com.uxplima.uxmlib.command.annotation.ConfiguredCommands;
import com.uxplima.uxmlib.command.annotation.ParamResolvers;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.config.ClasspathFiles;
import com.uxplima.uxmlib.content.ContentHooks;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.gui.CatalogueWords;
import com.uxplima.uxmlib.gui.style.MenuSoundsFile;
import com.uxplima.uxmlib.hud.BossBarManager;
import com.uxplima.uxmlib.menu.MenuBasics;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.render.ItemRenderer;
import com.uxplima.uxmlib.menu.render.MenuRenderer;
import com.uxplima.uxmlib.menu.runtime.MenuListener;
import com.uxplima.uxmlib.packet.display.ServerHologramPackets;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import com.uxplima.uxmlib.storage.sync.DataSynchronizer;
import com.uxplima.uxmlib.storage.sync.DataSynchronizers;
import com.uxplima.uxmlib.text.language.FilePlayerLanguages;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageFileUpdates;
import com.uxplima.uxmlib.text.language.LanguageResolver;
import com.uxplima.uxmlib.text.language.LanguageServices;
import com.uxplima.uxmlib.text.language.Languages;
import com.uxplima.uxmlib.text.message.MessageCatalog;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import com.uxplima.uxmlib.text.style.Theme;
import com.uxplima.uxmlib.text.style.ThemeFiles;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;

final class PluginModule {

    private static final String MESSAGES = "messages";

    private static final String GROUPS = "groups";

    private static final String MENUS = "menus";

    private static final String THEME_FOLDER = "uxmTheme";

    private static final Duration SAVE_PERIOD = Duration.ofMinutes(5);

    private final JavaPlugin plugin;
    private final PluginSettings settings;

    private @Nullable Styler styler;

    private @Nullable Messages messages;

    private volatile Languages languages;

    private @Nullable FilePlayerLanguages store;

    private @Nullable TaskHandle saveTask;

    private @Nullable QuestsDatabase database;

    private @Nullable DataSynchronizer sync;

    private @Nullable BufferedBoardStore boardStore;

    private @Nullable BufferedTotalsStore totalsStore;

    private @Nullable BufferedContributionStore contributionStore;

    private @Nullable BufferedPassStore passStore;

    private @Nullable Passes passes;

    private @Nullable PlayerQuests quests;

    private @Nullable RewardActions rewards;

    private @Nullable QuestMenu menu;

    private @Nullable PassMenu passWindow;

    private @Nullable PassBoardHologram passBoard;

    private @Nullable Menus menus;

    private @Nullable MenuListener menuClicks;

    private @Nullable QuestAdmin admin;

    private @Nullable QuestProgress progress;

    private @Nullable BossBarManager bossBars;

    private @Nullable SampledObjectives sampled;

    private volatile GroupFiles.Loaded groups;

    private volatile PassFiles.Loaded passFiles = PassFiles.Loaded.none();

    private final ConfigurationProblems problems = new ConfigurationProblems();

    PluginModule(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        Path dataFolder = plugin.getDataFolder().toPath();
        extractDefaults(dataFolder);
        this.settings = new PluginSettings(dataFolder.resolve("config.conf"));
        this.languages = readLanguages();
        this.groups = GroupFiles.load(dataFolder.resolve(GROUPS));
        this.passFiles = PassFiles.load(dataFolder.resolve(PassFiles.FOLDER));
        PremiumNodes.declare(
                plugin.getServer().getPluginManager(), passFiles.passes().values());
    }

    void wire() {
        Operands.readingSkills(ContentHooks.skillLevels(plugin.getServer()));
        Scheduler scheduler = new PaperScheduler(plugin);
        reportLanguageProblems();

        FilePlayerLanguages chosen =
                FilePlayerLanguages.loadedFrom(plugin.getDataFolder().toPath().resolve("languages.conf"));
        this.store = chosen;

        LanguageResolver resolver =
                new LanguageResolver(() -> settings.current().language(), chosen, LanguageServices::registered);

        Messages messages = new Messages(styledCatalog(), resolver);
        this.messages = messages;
        settings.afterReload(this::reload);

        LanguageChoices choices = new LanguageChoices(
                this::foundLocales, resolver, settings.current().language());

        plugin.getServer().getPluginManager().registerEvents(new LanguageListener(resolver), plugin);
        this.saveTask = scheduler.asyncTimer(SAVE_PERIOD, SAVE_PERIOD, handle -> saveChoices());

        Words words = new Words(messages);
        registerQuests(scheduler, words);
        MenuBindings bindings = new MenuBindings();
        MenuRenderer menuRenderer = new MenuRenderer(
                new ItemRenderer(
                        new CatalogueWords(messages, styler()), () -> styler().theme(), bindings.placeholders()),
                bindings.conditions());
        Menus engine = Menus.builder(menuRenderer, scheduler, bindings.lists())
                .openRegistries(bindings.actions(), bindings.conditions())
                // pair every open falls through to a chest and a Bedrock player is left with a
                .bedrock(BedrockDetector.forServer(plugin.getServer()), BedrockScreen.forServer(plugin.getServer()))
                .build();
        this.menus = engine;
        MenuBasics.register(bindings, engine);
        MenuSoundsFile menuSounds =
                MenuSoundsFile.read(plugin.getDataFolder().toPath().resolve("config.conf"), "menu.sounds");
        settings.afterReload(menuSounds::reload);
        MenuListener clicks = MenuListener.builder(
                        menuRenderer, bindings.actions(), bindings.conditions(), scheduler, plugin)
                .feedback(menuSounds)
                .build();
        clicks.install();
        this.menuClicks = clicks;

        QuestMenu window = new QuestMenu(
                bindings,
                engine,
                plugin.getDataFolder().toPath(),
                Log.of(plugin.getLogger()),
                messages,
                words,
                requireQuests(),
                requireRewards(),
                settings);
        this.menu = window;
        PassMenu ladder = new PassMenu(
                bindings,
                engine,
                plugin.getDataFolder().toPath(),
                Log.of(plugin.getLogger()),
                messages,
                words,
                requirePasses(),
                Instant::now);
        this.passWindow = ladder;
        for (String unanswered : window.problems(bindings)) {
            plugin.getSLF4JLogger().warn("A quest window names '{}', and nothing answers it.", unanswered);
        }

        PassBoardHologram board = new PassBoardHologram(
                plugin.getServer(),
                scheduler,
                ServerHologramPackets.orNone(plugin),
                messages,
                PassBoardHologram.Top.of(requirePasses()),
                () -> settings.current().pass(),
                Log.of(plugin.getLogger()));
        board.ensure();
        this.passBoard = board;

        registerCommands(scheduler, messages, choices, words);
    }

    private void registerQuests(Scheduler scheduler, Words words) {
        reportGroupProblems(List.of(), false);
        QuestsDatabase opened = QuestsDatabase.open(
                settings.current().databaseSettings(),
                plugin.getDataFolder().toPath(),
                SchemaMigrations.load(getClass().getClassLoader()));
        this.database = opened;
        DataSynchronizer sync = DataSynchronizers.forStore(
                settings.current().databaseSettings(),
                opened.database(),
                scheduler,
                settings.current().syncEvery());
        this.sync = sync;
        Log storeLog = Log.of(plugin.getLogger());

        BufferedContributionStore contributions = new BufferedContributionStore(
                new SqlContributionStore(opened.database(), opened.tables()), scheduler, sync, storeLog);
        this.contributionStore = contributions;
        Ranks ranks = new PermissionRanks(plugin.getServer(), settings::rankSettings);
        BufferedBoardStore boardStore = new BufferedBoardStore(
                new SqlBoardStore(opened.database(), opened.tables()), scheduler, sync, storeLog);
        this.boardStore = boardStore;
        Boards boards = new Boards(boardStore, (owner, group, board) -> contributions.clear(group.id()), ranks);
        ClaimQuest claims = new ClaimQuest(boards);
        ActionListRewards actions = new ActionListRewards(plugin.getServer(), scheduler, words, styler());
        this.rewards = actions;
        PlayerQuests playerQuests = new PlayerQuests(
                () -> groups.groups().values(), boards, claims, Instant::now, ThreadLocalRandom::current, ranks);
        this.quests = playerQuests;
        BufferedTotalsStore totals = new BufferedTotalsStore(
                new SqlTotalsStore(opened.database(), opened.tables()), scheduler, sync, storeLog);
        this.totalsStore = totals;
        this.admin = new QuestAdmin(
                playerQuests,
                boards,
                totals,
                contributions,
                new TellThePlayer(channels(scheduler, requireMessages()), this::feedbackBook));

        BufferedPassStore passes =
                new BufferedPassStore(new SqlPassStore(opened.database(), opened.tables()), scheduler, sync, storeLog);
        this.passStore = passes;
        Passes pass = new Passes(
                () -> settings.passSettings().enabled() ? passFiles.passes().values() : List.of(),
                passes,
                new PermissionPassRanks(plugin.getServer()),
                actions,
                Instant::now,
                ThreadLocalRandom::current);
        this.passes = pass;

        QuestProgress progress = new QuestProgress(
                () -> groups.groups().values(),
                () -> settings.current().overallMilestones(),
                boards,
                new RecordProgress(),
                claims,
                new PayMilestones(totals),
                actions,
                contributions,
                Instant::now,
                ThreadLocalRandom::current,
                new TellThePlayer(channels(scheduler, requireMessages()), this::feedbackBook),
                questsFeedThePass(pass));

        this.progress = progress;

        AntiGlitch.Settings levels = settings.current().antiGlitch();
        AntiGlitch antiGlitch = AntiGlitch.from(levels, blockHistory(levels), scheduler);

        PluginManager events = plugin.getServer().getPluginManager();
        events.registerEvents(
                new PlayerDataListener(
                        boardStore,
                        totals,
                        passes,
                        scheduler,
                        () -> groups.groups().keySet(),
                        () -> passFiles.passes().keySet(),
                        () -> settings.current().joinLoadDelay()),
                plugin);
        StaffBypass bypass = new StaffBypass(settings::bypassPermission);
        Progress counted = new ActivityExperience(
                progress, pass, () -> settings.passSettings().activity(), ThreadLocalRandom::current);
        events.registerEvents(new BlockListener(counted, antiGlitch, bypass), plugin);
        events.registerEvents(new EntityListener(counted, bypass), plugin);
        events.registerEvents(new ItemListener(counted), plugin);
        events.registerEvents(new PlayerListener(counted), plugin);
        CheckTasks checks = new CheckTasks(
                () -> groups.groups().values(),
                boards,
                progress,
                new ServerPlayerFacts(plugin.getServer()),
                Instant::now,
                ThreadLocalRandom::current);
        SampledObjectives sampled = new SampledObjectives(progress, checks, scheduler, settings::samplingSettings);
        this.sampled = sampled;
        events.registerEvents(sampled, plugin);
        plugin.getServer().getOnlinePlayers().forEach(sampled::start);
        wakeTheShop(counted);
        loadTheSharedBoards(boardStore, scheduler);
        scheduler.async(passes::loadServerBoosters);
    }

    private void loadTheSharedBoards(BufferedBoardStore store, Scheduler scheduler) {
        List<QuestId> shared = groups.groups().values().stream()
                .filter(group -> group.sharing() == GroupSpec.Sharing.CONTRIBUTION)
                .map(GroupSpec::id)
                .toList();
        scheduler.async(() -> store.load(GroupSpec.SHARED, shared));
    }

    private FeedbackBook feedbackBook() {
        return groups.feedback().withGlobal(settings.feedbackDefaults());
    }

    private QuestMoments channels(Scheduler scheduler, Messages messages) {
        BossBarManager boss = new BossBarManager(scheduler, plugin.getServer());
        this.bossBars = boss;
        return new QuestMoments(
                plugin.getServer(),
                scheduler,
                messages,
                boss,
                new Toasts(plugin, scheduler),
                settings.current().toastIcon(),
                settings.current().toastFrame(),
                styler());
    }

    private void wakeTheShop(Progress progress) {
        ShopObjectives.subscribe(plugin.getServer(), progress)
                .ifPresent(sink ->
                        plugin.getSLF4JLogger().info("The shop objectives are awake: a shop answered on this server."));
    }

    private Optional<BlockHistory> blockHistory(AntiGlitch.Settings levels) {
        if (!levels.coreProtect()) {
            return Optional.empty();
        }
        Optional<BlockHistory> found = CoreProtectHistory.on(plugin.getServer(), levels.historyDays());
        if (found.isEmpty()) {
            plugin.getSLF4JLogger()
                    .warn(
                            "anti-glitch.coreprotect is on and {} is not on this server. The level is off.",
                            CoreProtectHistory.PLUGIN);
        }
        return found;
    }

    private void reportGroupProblems(List<String> extra, boolean groupsKept) {
        List<String> found = new ArrayList<>(extra);
        found.addAll(groups.problems());
        ObjectiveTypes known = ObjectiveTypes.of(Objectives.all());
        for (GroupSpec group : groups.groups().values()) {
            found.addAll(known.problemsIn(group));
        }
        problems.replace(new ConfigurationProblems.Report(found, groupsKept));
        for (String problem : found) {
            plugin.getSLF4JLogger().warn(problem);
        }
    }

    private java.util.List<com.uxplima.uxmlib.health.HealthCheck> healthChecks() {
        QuestsDatabase opened = this.database;
        QuestMenu questWindows = this.menu;
        PassMenu passWindows = this.passWindow;
        return java.util.List.of(
                PluginHealth.storage(
                        () -> opened != null && opened.database().ping(),
                        () -> opened == null ? "not open" : opened.describe()),
                PluginHealth.windows(() -> (questWindows == null ? 0 : questWindows.registered())
                        + (passWindows == null ? 0 : passWindows.registered())));
    }

    void shutdown() {
        Operands.forgetEverything();
        if (passBoard != null) {
            passBoard.close();
            passBoard = null;
        }
        if (bossBars != null) {
            bossBars.close();
            bossBars = null;
        }
        if (sampled != null) {
            sampled.stopAll();
            sampled = null;
        }
        if (menuClicks != null) {
            menuClicks.uninstall();
            menuClicks = null;
        }
        if (menus != null) {
            menus.shutdown();
            menus = null;
        }
        if (saveTask != null) {
            saveTask.cancel();
            saveTask = null;
        }
        saveChoices();
        store = null;
        if (boardStore != null) {
            boardStore.flush();
            boardStore = null;
        }
        if (totalsStore != null) {
            totalsStore.flush();
            totalsStore = null;
        }
        if (contributionStore != null) {
            contributionStore.flush();
            contributionStore = null;
        }
        if (passStore != null) {
            passStore.flush();
            passStore = null;
        }
        passes = null;
        if (sync != null) {
            sync.close();
            sync = null;
        }
        if (database != null) {
            database.close();
            database = null;
        }
    }

    private void saveChoices() {
        FilePlayerLanguages open = store;
        if (open == null || !open.dirty()) {
            return;
        }
        try {
            open.save();
        } catch (RuntimeException unwritable) {
            plugin.getSLF4JLogger().warn("Cannot write the language store.", unwritable);
        }
    }

    private void registerCommands(Scheduler scheduler, Messages messages, LanguageChoices choices, Words words) {
        ConfiguredCommands commands =
                ConfiguredCommands.load(plugin.getDataFolder().toPath().resolve("commands.conf"));
        ParamResolvers resolvers = ParamResolvers.withDefaults()
                .messages(CommandMessages.fromCatalogue(messages))
                .replacer(FromConfig.class, commands.replacer())
                .suggestions(PlayerSuggestions.KEY, new PlayerSuggestions(plugin.getServer()))
                .suggestions(LanguageSuggestions.KEY, new LanguageSuggestions(choices))
                .suggestions(
                        GroupSuggestions.KEY,
                        new GroupSuggestions(() -> groups.groups().values()));

        if (commands.isEnabled(QuestCommand.KEY, "quests")) {
            AnnotatedCommands.register(
                    plugin,
                    new QuestCommand(
                            messages,
                            choices,
                            settings,
                            words,
                            requireQuests(),
                            requireRewards(),
                            requireMenu(),
                            requirePasses(),
                            () -> passWindow),
                    resolvers,
                    scheduler);
        }
        if (commands.isEnabled(AdminCommand.KEY, "uxmquests")) {
            AnnotatedCommands.register(
                    plugin,
                    new AdminCommand(
                            settings,
                            messages,
                            plugin.getPluginMeta().getVersion(),
                            requireAdmin(),
                            new ServerPlayerNames(plugin.getServer()),
                            ObjectiveTypes.of(Objectives.all()),
                            problems,
                            requireProgress(),
                            requirePasses(),
                            scheduler,
                            this::healthChecks,
                            new LanguageOfAnotherPlayer(
                                    messages,
                                    choices,
                                    () -> settings.current().language().forcedLocale())),
                    resolvers,
                    scheduler);
        }
    }

    private QuestProgress requireProgress() {
        QuestProgress built = progress;
        if (built == null) {
            throw new IllegalStateException("the progress path was not wired before the commands");
        }
        return built;
    }

    private Messages requireMessages() {
        Messages built = messages;
        if (built == null) {
            throw new IllegalStateException("the words were not built before the feedback channels");
        }
        return built;
    }

    private Passes requirePasses() {
        Passes built = passes;
        if (built == null) {
            throw new IllegalStateException("the passes were not wired before the commands");
        }
        return built;
    }

    private QuestAdmin requireAdmin() {
        QuestAdmin built = admin;
        if (built == null) {
            throw new IllegalStateException("the operator surface was not wired before the commands");
        }
        return built;
    }

    private QuestMenu requireMenu() {
        QuestMenu built = menu;
        if (built == null) {
            throw new IllegalStateException("the menu was not wired before the commands");
        }
        return built;
    }

    private PlayerQuests requireQuests() {
        PlayerQuests built = quests;
        if (built == null) {
            throw new IllegalStateException("the quests were not wired before the commands");
        }
        return built;
    }

    private RewardActions requireRewards() {
        RewardActions built = rewards;
        if (built == null) {
            throw new IllegalStateException("the rewards were not wired before the commands");
        }
        return built;
    }

    private Set<Locale> foundLocales() {
        return languages.locales();
    }

    private Languages readLanguages() {
        return Languages.load(
                plugin.getDataFolder().toPath().resolve(MESSAGES),
                settings.current().defaultLocale(),
                getClass().getClassLoader(),
                MESSAGES);
    }

    private void reportLanguageProblems() {
        for (String problem : languages.problems()) {
            plugin.getSLF4JLogger().warn(problem);
        }
    }

    private Styler styler() {
        if (styler == null) {
            styler = new Styler(loadTheme());
        }
        return styler;
    }

    private Theme loadTheme() {
        Path dataFolder = plugin.getDataFolder().toPath();
        try {
            return ThemeFiles.load(ThemeFiles.shared(dataFolder, THEME_FOLDER), ThemeFiles.own(dataFolder));
        } catch (ConfigurateException | IllegalArgumentException unreadableTheme) {
            plugin.getSLF4JLogger().warn("Cannot read theme.conf. The shipped palette is used.", unreadableTheme);
            return Theme.defaults();
        }
    }

    private MessageCatalog styledCatalog() {
        Map<Locale, Map<String, String>> entries = languages.entries();
        return styler().style(
                        languages.catalog(),
                        List.of(Keys.values()),
                        entries,
                        settings.current().defaultLocale());
    }

    private void reload() {
        if (messages == null) {
            return;
        }
        this.languages = readLanguages();
        reportLanguageProblems();
        GroupFiles.Reload decided = swapTheGroups();
        List<String> found = new ArrayList<>(decided.problems());
        PassFiles.Loaded readPasses = PassFiles.reload(
                passFiles, PassFiles.load(plugin.getDataFolder().toPath().resolve(PassFiles.FOLDER)));
        this.passFiles = readPasses;
        PremiumNodes.declare(
                plugin.getServer().getPluginManager(), readPasses.passes().values());
        found.addAll(readPasses.problems());
        reportGroupProblems(found, decided.kept());
        styler().reload(loadTheme());
        messages.reload(styledCatalog());
        if (menu != null) {
            menu.reload();
        }
        if (passWindow != null) {
            passWindow.reload();
        }
        if (passBoard != null) {
            passBoard.ensure();
        }
    }

    private FinishedQuests questsFeedThePass(Passes pass) {
        return (player, group, howMany) -> {
            if (settings.passSettings().enabled() && settings.passSettings().fromTasks()) {
                pass.earnedFromQuests(player, group, howMany);
            }
        };
    }

    private GroupFiles.Reload swapTheGroups() {
        GroupFiles.Reload decided = GroupFiles.reload(
                groups, GroupFiles.load(plugin.getDataFolder().toPath().resolve(GROUPS)));
        this.groups = decided.groups();
        return decided;
    }

    private void mergeShippedConfig(Path dataFolder) {
        Path file = dataFolder.resolve("config.conf");
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            if (PluginSettings.bringUpToDate(file, getClass().getClassLoader())) {
                plugin.getSLF4JLogger()
                        .info("config.conf has the keys this release adds. Nothing you wrote changed, and the"
                                + " file as it was is in backups/.");
            }
        } catch (RuntimeException unreadable) {
            plugin.getSLF4JLogger().warn("config.conf could not be brought up to date: {}", unreadable.getMessage());
        }
    }

    private void extractDefaults(Path dataFolder) {
        saveIfAbsent(dataFolder, "config.conf");
        mergeShippedConfig(dataFolder);
        saveIfAbsent(dataFolder, "commands.conf");
        saveIfAbsent(dataFolder, GROUPS + "/daily.conf");
        saveIfAbsent(dataFolder, GROUPS + "/catalogue.conf");
        saveIfAbsent(dataFolder, PassFiles.FOLDER + "/season.conf");
        for (String window : ClasspathFiles.list(getClass().getClassLoader(), MENUS)) {
            saveIfAbsent(dataFolder, MENUS + "/" + window);
        }
        saveSharedTheme(dataFolder);
        reportCorrectedLines(
                LanguageFileUpdates.bringUpToDate(getClass().getClassLoader(), MESSAGES, dataFolder.resolve(MESSAGES)));
    }

    private void saveSharedTheme(Path dataFolder) {
        Path shared = ThemeFiles.shared(dataFolder, THEME_FOLDER);
        if (Files.isRegularFile(shared)) {
            return;
        }
        try (InputStream shipped = plugin.getResource("theme.conf")) {
            if (shipped == null) {
                return;
            }
            Path folder = shared.getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
            Files.copy(shipped, shared);
        } catch (IOException unwritable) {
            plugin.getSLF4JLogger()
                    .warn("Cannot write the theme to {}. The shipped palette is used.", shared, unwritable);
        }
    }

    private void saveIfAbsent(Path dataFolder, String resource) {
        if (Files.isRegularFile(dataFolder.resolve(resource))) {
            return;
        }
        plugin.saveResource(resource, false);
    }

    private void reportCorrectedLines(LanguageFileUpdates.Report report) {
        if (!report.updated().isEmpty()) {
            plugin.getSLF4JLogger()
                    .info(
                            "Corrected {} language lines nobody had changed: {}",
                            report.updated().size(),
                            report.updated());
        }
    }
}
