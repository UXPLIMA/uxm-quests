package com.uxplima.quests.adapter.inbound.gui;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

import com.uxplima.quests.adapter.outbound.Words;
import com.uxplima.quests.application.Passes;
import com.uxplima.quests.application.message.Keys;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.pass.Ladder;
import com.uxplima.quests.domain.pass.PassSpec;
import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class PassMenu {

    public static final String PASSES = "passes";

    public static final String PASS = "pass";

    private static final String PASSES_FILE = "menus/passes.conf";

    private static final String PASS_FILE = "menus/pass.conf";

    private static final String PASSES_LIST = "quests:passes";

    private static final String TIER_LIST = "quests:tiers";

    private static final String FREE_LIST = "quests:tier-free";

    private static final String PREMIUM_LIST = "quests:tier-premium";

    private enum State {
        CLAIMED,
        READY,
        LOCKED,
        PREMIUM,
        NOTHING
    }

    private enum Step {
        REACHED,
        NEXT,
        AHEAD
    }

    public record Prize(Rung rung, boolean premium) {

        public Prize {
            Objects.requireNonNull(rung, "rung");
        }
    }

    public record Rung(
            Passes.Held held,
            Ladder.Tier tier,
            boolean onPremiumTrack,
            boolean claimedFree,
            boolean claimedPremium,
            boolean reached,
            boolean next) {

        public Rung {
            Objects.requireNonNull(held, "held");
            Objects.requireNonNull(tier, "tier");
        }
    }

    private final Menus menus;
    private final Path dataFolder;
    private final Log log;
    private final Messages messages;
    private final Words words;
    private final Passes passes;
    private final Supplier<Instant> clock;

    public PassMenu(
            MenuBindings bindings,
            Menus menus,
            Path dataFolder,
            Log log,
            Messages messages,
            Words words,
            Passes passes,
            Supplier<Instant> clock) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
        this.log = Objects.requireNonNull(log, "log");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.words = Objects.requireNonNull(words, "words");
        this.passes = Objects.requireNonNull(passes, "passes");
        this.clock = Objects.requireNonNull(clock, "clock");

        Objects.requireNonNull(bindings, "bindings");
        bindings.action("quests:pass-open", this::openLadder);
        bindings.action("quests:pass-claim", this::claim);
        bindings.action("quests:pass-back", context -> open(context.player()));
        bindings.action("quests:passes", context -> enter(context.player()));
        bindings.condition(
                "quests:has-passes",
                (context, arguments) ->
                        !passes.all(context.viewer().getUniqueId()).isEmpty());

        bindings.list(PASSES_LIST, this::passRows);
        bindings.list(TIER_LIST, this::tierRows);
        bindings.list(FREE_LIST, context -> prizes(context, false));
        bindings.list(PREMIUM_LIST, context -> prizes(context, true));

        bindings.placeholder("pass", this::pass);
        bindings.placeholder("pass-name", this::passName);
        bindings.placeholder("tier", this::tier);
        bindings.placeholder("experience", this::experience);
        bindings.placeholder("track", this::track);
        bindings.placeholder("booster", this::booster);
        bindings.placeholder(
                "tier-at", context -> String.valueOf(rung(context).tier().at()));

        bindings.placeholder("reward-text", this::rewardText);
        bindings.placeholder(
                "reward-track",
                context -> plain(
                        context.viewer(),
                        prize(context).premium() ? Keys.MENU_PASS_TRACK_PREMIUM : Keys.MENU_PASS_TRACK_FREE));
        bindings.placeholder("reward-state", context -> stateWord(context, stateOf(prize(context))));
        bindings.placeholder(
                "reward_state", context -> stateOf(prize(context)).name().toLowerCase(java.util.Locale.ROOT));
        bindings.placeholder("reward_material", context -> rewardMaterial(prize(context)));
        bindings.placeholder("reward_glow", context -> String.valueOf(stateOf(prize(context)) == State.READY));

        bindings.placeholder(
                "step_state", context -> stepOf(rung(context)).name().toLowerCase(java.util.Locale.ROOT));
        bindings.placeholder("step_material", context -> switch (stepOf(rung(context))) {
            case REACHED -> "LIME_STAINED_GLASS_PANE";
            case NEXT -> "YELLOW_STAINED_GLASS_PANE";
            case AHEAD -> "GRAY_STAINED_GLASS_PANE";
        });

        reload();
    }

    public void open(Player player) {
        Objects.requireNonNull(player, "player");
        show(player, PASSES, passes.all(player.getUniqueId()));
    }

    public void enter(Player player) {
        Objects.requireNonNull(player, "player");
        List<Passes.Held> held = passes.all(player.getUniqueId());
        if (held.size() == 1 && menus.registeredSpec(PASS).isPresent()) {
            show(player, PASS, held.get(0).pass().id());
            return;
        }
        show(player, PASSES, held);
    }

    public void reload() {
        read(PASSES, PASSES_FILE, 3);
        read(PASS, PASS_FILE, 6);
    }

    public boolean exists() {
        return menus.registeredSpec(PASSES).isPresent();
    }

    public int registered() {
        return (menus.registeredSpec(PASSES).isPresent() ? 1 : 0)
                + (menus.registeredSpec(PASS).isPresent() ? 1 : 0);
    }

    private void read(String id, String resource, int rows) {
        if (!java.nio.file.Files.isRegularFile(dataFolder.resolve(resource))) {
            menus.unregisterSpec(id);
            return;
        }
        menus.registerSpec(id, com.uxplima.uxmlib.menu.spec.MenuSpecs.loadOrBundled(resource, dataFolder, rows, log));
    }

    private void show(Player viewer, String menu, Object subject) {
        if (menus.registeredSpec(menu).isEmpty()) {
            messages.send(viewer, Keys.MENU_MISSING, Text.placeholder("menu", menu));
            return;
        }
        menus.open(viewer, menu, subject);
    }

    private void openLadder(MenuActionContext context) {
        show(context.player(), PASS, context.entry(Passes.Held.class).pass().id());
    }

    private void claim(MenuActionContext context) {
        QuestId pass = context.subject(QuestId.class);
        Passes.Claim claim = passes.claim(context.player().getUniqueId(), pass);
        switch (claim) {
            case Passes.Claim.Paid paid ->
                messages.send(
                        context.player(),
                        Keys.PASS_CLAIMED,
                        Text.placeholder("tiers", String.valueOf(paid.tiers())),
                        Text.placeholder("pass", pass.value()));
            case Passes.Claim.NothingOwed ignored -> messages.send(context.player(), Keys.PASS_NOTHING_OWED);
            case Passes.Claim.NoSuchPass ignored ->
                messages.send(context.player(), Keys.PASS_UNKNOWN, Text.placeholder("pass", pass.value()));
        }
        show(context.player(), PASS, pass);
    }

    private List<Passes.Held> passRows(MenuContext context) {
        return passes.all(context.viewer().getUniqueId());
    }

    private List<Rung> tierRows(MenuContext context) {
        Optional<Passes.Held> found = passes.held(context.viewer().getUniqueId(), context.subject(QuestId.class));
        if (found.isEmpty()) {
            return List.of();
        }
        Passes.Held held = found.get();
        int reached = held.reached();
        List<Rung> rungs = new ArrayList<>();
        boolean nextFound = false;
        for (Ladder.Tier tier : held.pass().ladder().tiers()) {
            boolean climbed = tier.number() <= reached;
            boolean next = !climbed && !nextFound;
            nextFound |= next;
            rungs.add(new Rung(
                    held,
                    tier,
                    held.premium(),
                    held.progress().claimedFree().contains(tier.number()),
                    held.progress().claimedPremium().contains(tier.number()),
                    climbed,
                    next));
        }
        return List.copyOf(rungs);
    }

    private List<Prize> prizes(MenuContext context, boolean premium) {
        return tierRows(context).stream().map(rung -> new Prize(rung, premium)).toList();
    }

    private static State stateOf(Prize prize) {
        Rung rung = prize.rung();
        boolean premium = prize.premium();
        if (rung.tier().on(premium).empty()) {
            return State.NOTHING;
        }
        if (premium ? rung.claimedPremium() : rung.claimedFree()) {
            return State.CLAIMED;
        }
        if (premium && !rung.onPremiumTrack()) {
            return State.PREMIUM;
        }
        return rung.reached() ? State.READY : State.LOCKED;
    }

    private static Step stepOf(Rung rung) {
        if (rung.reached()) {
            return Step.REACHED;
        }
        return rung.next() ? Step.NEXT : Step.AHEAD;
    }

    private static String rewardMaterial(Prize prize) {
        PassSpec.Icons icons = prize.rung().held().pass().icons();
        return switch (stateOf(prize)) {
            case NOTHING -> "LIGHT_GRAY_STAINED_GLASS_PANE";
            case CLAIMED -> icons.claimed();
            case LOCKED, PREMIUM -> icons.locked();
            case READY -> {
                String own = prize.rung().tier().shown(prize.premium()).icon();
                yield own.isEmpty() ? icons.ready() : own;
            }
        };
    }

    private String rewardText(MenuContext context) {
        Prize prize = prize(context);
        if (stateOf(prize) == State.NOTHING) {
            return plain(context.viewer(), Keys.MENU_PASS_REWARD_NONE);
        }
        String text = prize.rung().tier().shown(prize.premium()).text();
        return text.isEmpty()
                ? plain(context.viewer(), Keys.MENU_PASS_REWARD_UNNAMED)
                : words.of(context.viewer(), text);
    }

    private String stateWord(MenuContext context, State state) {
        return plain(
                context.viewer(),
                switch (state) {
                    case CLAIMED -> Keys.MENU_PASS_STATE_CLAIMED;
                    case READY -> Keys.MENU_PASS_STATE_READY;
                    case LOCKED -> Keys.MENU_PASS_STATE_LOCKED;
                    case PREMIUM -> Keys.MENU_PASS_STATE_PREMIUM;
                    case NOTHING -> Keys.MENU_PASS_REWARD_NONE;
                });
    }

    private String pass(MenuContext context) {
        return held(context).pass().id().value();
    }

    private String passName(MenuContext context) {
        return words.of(context.viewer(), held(context).pass().words().name());
    }

    private String tier(MenuContext context) {
        Optional<Rung> rung = row(context);
        return rung.map(one -> String.valueOf(one.tier().number()))
                .orElseGet(() -> String.valueOf(held(context).reached()));
    }

    private String experience(MenuContext context) {
        Passes.Held one = held(context);
        Optional<Integer> next = one.pass().ladder().nextAt(one.reached());
        return next.map(at -> one.progress().experience() + "/" + at)
                .orElseGet(() -> String.valueOf(one.progress().experience()));
    }

    private String track(MenuContext context) {
        return plain(
                context.viewer(), held(context).premium() ? Keys.MENU_PASS_TRACK_PREMIUM : Keys.MENU_PASS_TRACK_FREE);
    }

    private String booster(MenuContext context) {
        double multiplier = passes.boostersOf(context.viewer().getUniqueId()).multiplierAt(clock.get());
        return multiplier <= 1
                ? plain(context.viewer(), Keys.MENU_PASS_BOOSTER_NONE)
                : String.format(java.util.Locale.ROOT, "%.2fx", multiplier);
    }

    private Passes.Held held(MenuContext context) {
        Optional<Rung> row = row(context);
        if (row.isPresent()) {
            return row.get().held();
        }
        Optional<Object> entry = context.entry();
        if (entry.filter(Passes.Held.class::isInstance).isPresent()) {
            return (Passes.Held) entry.orElseThrow();
        }
        return passes.held(context.viewer().getUniqueId(), context.subject(QuestId.class))
                .orElseThrow(() -> new IllegalStateException("this window is about a pass this server does not run"));
    }

    private Rung rung(MenuContext context) {
        return row(context).orElseThrow(() -> new IllegalStateException("this value is a tier's, and there is none"));
    }

    private Prize prize(MenuContext context) {
        return context.entry()
                .filter(Prize.class::isInstance)
                .map(Prize.class::cast)
                .orElseThrow(() -> new IllegalStateException("this value is a reward's, and there is none"));
    }

    private Optional<Rung> row(MenuContext context) {
        Optional<Object> entry = context.entry();
        if (entry.filter(Prize.class::isInstance).isPresent()) {
            return entry.map(Prize.class::cast).map(Prize::rung);
        }
        return entry.filter(Rung.class::isInstance).map(Rung.class::cast);
    }

    private String plain(Player viewer, Keys key) {
        return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(messages.render(viewer, key));
    }
}
