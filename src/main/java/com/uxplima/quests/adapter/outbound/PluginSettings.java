package com.uxplima.quests.adapter.outbound;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import com.uxplima.quests.adapter.inbound.listener.AntiGlitch;
import com.uxplima.quests.adapter.inbound.listener.SampledObjectives;
import com.uxplima.quests.domain.Assignment;
import com.uxplima.quests.domain.PhaseDisplay;
import com.uxplima.quests.domain.feedback.Feedback;
import com.uxplima.quests.domain.pass.ActivityValues;
import com.uxplima.quests.domain.reward.Milestones;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.storage.sync.DataSynchronizers;
import com.uxplima.uxmlib.text.language.LanguageSettings;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;

public final class PluginSettings {

    private static final String[] OPERATOR_LISTS = {
        "battlepass.sources.activity.blocks", "battlepass.sources.activity.mobs"
    };

    public static boolean bringUpToDate(Path file, ClassLoader resources) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(resources, "resources");
        if (!Files.isRegularFile(file)) {
            return false;
        }
        return HoconConfig.load(file).mergeDefaults("config.conf", resources, OPERATOR_LISTS);
    }

    public record Snapshot(
            LanguageSettings language,
            Milestones milestones,
            StorageSettings database,
            Duration syncEvery,
            AntiGlitch.Settings antiGlitch,
            PermissionRanks.Settings ranks,
            Duration joinLoadDelay,
            SampledObjectives.Settings sampling,
            Feedback feedback,
            String toastIcon,
            String toastFrame,
            String bypassPermission,
            PhaseDisplay phases,
            List<String> loreAppendix,
            PassSettings pass) {

        public Snapshot {
            Objects.requireNonNull(language, "language");
            Objects.requireNonNull(milestones, "milestones");
            Objects.requireNonNull(database, "database");
            Objects.requireNonNull(syncEvery, "syncEvery");
            Objects.requireNonNull(antiGlitch, "antiGlitch");
            Objects.requireNonNull(ranks, "ranks");
            Objects.requireNonNull(joinLoadDelay, "joinLoadDelay");
            Objects.requireNonNull(sampling, "sampling");
            Objects.requireNonNull(feedback, "feedback");
            Objects.requireNonNull(toastIcon, "toastIcon");
            Objects.requireNonNull(toastFrame, "toastFrame");
            Objects.requireNonNull(bypassPermission, "bypassPermission");
            Objects.requireNonNull(phases, "phases");
            loreAppendix = List.copyOf(Objects.requireNonNull(loreAppendix, "loreAppendix"));
            Objects.requireNonNull(pass, "pass");
        }

        public Milestones overallMilestones() {
            return milestones;
        }

        public StorageSettings databaseSettings() {
            return database;
        }

        public Locale defaultLocale() {
            return language.defaultLocale();
        }
    }

    private final Path file;

    private volatile Snapshot current;

    public PluginSettings(Path file) {
        this.file = Objects.requireNonNull(file, "file");
        this.current = read();
    }

    public Snapshot current() {
        return current;
    }

    private final List<Runnable> afterReload = new ArrayList<>();

    public void afterReload(Runnable action) {
        afterReload.add(Objects.requireNonNull(action, "action"));
    }

    public void reload() {
        this.current = read();
        for (Runnable action : afterReload) {
            action.run();
        }
    }

    private Snapshot read() {
        HoconConfig config = HoconConfig.load(file);
        return new Snapshot(
                language(config),
                RewardNodes.milestones(config.nodeAt("rewards", "milestones")),
                database(config),
                DataSynchronizers.every(config, "storage"),
                antiGlitch(config),
                ranks(config),
                joinLoadDelay(config),
                sampling(config),
                FeedbackNodes.read(config.nodeAt("feedback")),
                config.getString("feedback.toast-icon", "BOOK"),
                config.getString("feedback.toast-frame", "TASK"),
                config.getString("anti-glitch.bypass-permission", "uxmquests.bypass"),
                phases(config),
                config.getList("menu.lore-appendix", String.class),
                pass(config));
    }

    private static AntiGlitch.Settings antiGlitch(HoconConfig config) {
        AntiGlitch.Settings shipped = AntiGlitch.Settings.defaults();
        return new AntiGlitch.Settings(
                config.getBoolean("anti-glitch.session", shipped.session()),
                Math.max(1, config.getInt("anti-glitch.remembered-blocks", shipped.rememberedBlocks())),
                config.getBoolean("anti-glitch.coreprotect", shipped.coreProtect()),
                Math.max(1, config.getInt("anti-glitch.history-days", shipped.historyDays())));
    }

    private static SampledObjectives.Settings sampling(HoconConfig config) {
        SampledObjectives.Settings shipped = SampledObjectives.Settings.defaults();
        return new SampledObjectives.Settings(
                ticks(config, "objectives.sample-interval-ticks", shipped.interval()),
                ticks(config, "objectives.placeholder-interval-ticks", shipped.placeholderInterval()),
                Math.max(1, config.getInt("objectives.look-distance", shipped.lookDistance())),
                config.getBoolean("objectives.sampling", shipped.enabled()));
    }

    private static Duration ticks(HoconConfig config, String path, Duration shipped) {
        int written = config.getInt(path, (int) (shipped.toMillis() / 50L));
        return Duration.ofMillis(Math.max(1, written) * 50L);
    }

    public SampledObjectives.Settings samplingSettings() {
        return current.sampling();
    }

    private static PhaseDisplay phases(HoconConfig config) {
        String base = config.getString("menu.phase-display.base", "PAPER");
        Map<Assignment.Phase, String> materials = new EnumMap<>(Assignment.Phase.class);
        for (Assignment.Phase phase : Assignment.Phase.values()) {
            String key = phase.name().toLowerCase(Locale.ROOT).replace('_', '-');
            materials.put(phase, config.getString("menu.phase-display." + key, ""));
        }
        return new PhaseDisplay(base, materials);
    }

    private static PassSettings pass(HoconConfig config) {
        PassSettings shipped = PassSettings.off();
        return new PassSettings(
                config.getBoolean("battlepass.enabled", shipped.enabled()),
                config.getBoolean("battlepass.sources.tasks", shipped.fromTasks()),
                activity(config),
                Math.max(1, config.getInt("battlepass.leaderboard-size", shipped.leaderboardSize())),
                board(config));
    }

    private static PassSettings.BoardHologram board(HoconConfig config) {
        PassSettings.BoardHologram none = PassSettings.BoardHologram.none();
        return new PassSettings.BoardHologram(
                config.getBoolean("battlepass.board.enabled", none.enabled()),
                config.getString("battlepass.board.pass", none.pass()),
                config.getString("battlepass.board.world", none.world()),
                config.getDouble("battlepass.board.x", none.x()),
                config.getDouble("battlepass.board.y", none.y()),
                config.getDouble("battlepass.board.z", none.z()),
                java.time.Duration.ofSeconds(Math.max(1, config.getInt("battlepass.board.refresh-seconds", 30))));
    }

    private static ActivityValues activity(HoconConfig config) {
        return new ActivityValues(
                config.getBoolean("battlepass.sources.activity.enabled", false),
                worths(config, "battlepass.sources.activity.blocks"),
                worths(config, "battlepass.sources.activity.mobs"),
                worth(config, "battlepass.sources.activity.any-block"),
                worth(config, "battlepass.sources.activity.any-mob"));
    }

    private static Map<String, ActivityValues.Worth> worths(HoconConfig config, String path) {
        Map<String, ActivityValues.Worth> written = new LinkedHashMap<>();
        ConfigurationNode node = config.nodeAt((Object[]) path.split("\\."));
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                node.childrenMap().entrySet()) {
            written.put(
                    String.valueOf(entry.getKey()),
                    new ActivityValues.Worth(
                            entry.getValue().node("xp").getInt(0),
                            clamped(entry.getValue().node("chance").getDouble(1))));
        }
        return written;
    }

    private static ActivityValues.Worth worth(HoconConfig config, String path) {
        return new ActivityValues.Worth(config.getInt(path + ".xp", 0), clamped(config.getDouble(path + ".chance", 1)));
    }

    private static double clamped(double chance) {
        return Math.max(0, Math.min(1, chance));
    }

    public PassSettings passSettings() {
        return current.pass();
    }

    public PhaseDisplay phaseDisplay() {
        return current.phases();
    }

    public List<String> loreAppendix() {
        return current.loreAppendix();
    }

    public String bypassPermission() {
        return current.bypassPermission();
    }

    public Feedback feedbackDefaults() {
        return current.feedback();
    }

    private static Duration joinLoadDelay(HoconConfig config) {
        return Duration.ofMillis(Math.max(0, config.getInt("storage.join-delay-ticks", 0)) * 50L);
    }

    private static PermissionRanks.Settings ranks(HoconConfig config) {
        PermissionRanks.Settings shipped = PermissionRanks.Settings.defaults();
        return new PermissionRanks.Settings(
                config.getString("ranks.board-size", shipped.boardSize()),
                config.getString("ranks.rerolls", shipped.rerolls()));
    }

    public PermissionRanks.Settings rankSettings() {
        return current.ranks();
    }

    public AntiGlitch.Settings antiGlitchSettings() {
        return current.antiGlitch();
    }

    private static StorageSettings database(HoconConfig config) {
        return StorageSettings.read(config, "storage", "quests.db", "quests_");
    }

    private static LanguageSettings language(HoconConfig config) {
        return new LanguageSettings(
                localeOf(config.getString("language.default", "en"), Locale.ENGLISH),
                config.getBoolean("language.follow-client", true),
                forcedLocale(config.getString("language.force", "")));
    }

    private static @Nullable Locale forcedLocale(String tag) {
        return tag.isBlank() ? null : localeOf(tag, Locale.ENGLISH);
    }

    private static Locale localeOf(String tag, Locale fallback) {
        Locale locale = Locale.forLanguageTag(tag.trim().replace('_', '-'));
        return locale.getLanguage().isEmpty() ? fallback : locale;
    }
}
