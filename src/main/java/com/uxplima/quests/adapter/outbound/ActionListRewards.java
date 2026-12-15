package com.uxplima.quests.adapter.outbound;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.quests.application.port.RewardActions;
import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.condition.Wallet;
import com.uxplima.uxmlib.condition.action.ActionContext;
import com.uxplima.uxmlib.condition.action.ActionCostException;
import com.uxplima.uxmlib.condition.action.ActionList;
import com.uxplima.uxmlib.condition.action.NameFill;
import com.uxplima.uxmlib.condition.wallet.BridgedWallet;
import com.uxplima.uxmlib.condition.wallet.Economies;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.style.Styler;

public final class ActionListRewards implements RewardActions {

    private final Server server;

    private final Scheduler scheduler;

    private final Words words;

    private final Wallet wallet;
    private final Styler styler;

    public ActionListRewards(Server server, Scheduler scheduler, Words words, Styler styler) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.words = Objects.requireNonNull(words, "words");
        this.wallet = BridgedWallet.ofServer(Economies.vault(), System.getLogger("uxmQuests"));
        this.styler = Objects.requireNonNull(styler, "styler");
    }

    @Override
    public void give(UUID player, List<String> lines) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(lines, "lines");
        Player online = server.getPlayer(player);
        if (online == null || lines.isEmpty()) {
            return;
        }
        List<String> written = List.copyOf(lines);
        scheduler.entity(online, () -> {
            ActionContext context = contextFor(online);
            for (String line : written) {
                fill(line, online).ifPresent(named -> runOne(named, context));
            }
        });
    }

    private void runOne(String line, ActionContext context) {
        try {
            ActionList.parse(List.of(line)).run(context);
        } catch (IllegalArgumentException unreadable) {
            server.getLogger()
                    .warning("This line cannot be read, so it did nothing: " + line + " (" + unreadable.getMessage()
                            + ")");
        } catch (ActionCostException unaffordable) {
            server.getLogger()
                    .fine("This line asked for a cost the player could not pay: " + line + " ("
                            + unaffordable.getMessage() + ")");
        }
    }

    private Optional<String> fill(String line, Player player) {
        Optional<String> named = NameFill.into(line, player.getName());
        if (named.isEmpty()) {
            server.getLogger()
                    .warning(player.getName() + " is not a name an account can have, so this reward line was skipped: "
                            + line);
        }
        return named;
    }

    private ActionContext contextFor(Player player) {
        return ActionContext.builder(Operands.standard())
                .player(player)
                .style(line -> styler.tokens(line, words.localeOf(player)))
                .words(path -> words.coloured(player, "@" + path))
                .perReader(
                        (each, path) -> words.coloured(each instanceof Player one ? one : player, "@" + path),
                        (each, line) -> styler.tokens(line, words.localeOf(each instanceof Player one ? one : player)))
                .itemStore(ItemStore.inventory())
                .wallet(wallet)
                .broadcast(server)
                .consoleSink(line -> scheduler.global(() -> server.dispatchCommand(server.getConsoleSender(), line)))
                .barShown((reader, bar) -> {})
                .playerSink(line -> server.dispatchCommand(player, line))
                .later(takesTheBarDown(player))
                .build();
    }

    private BiConsumer<Duration, Runnable> takesTheBarDown(Player subject) {
        return (delay, what) -> scheduler.entityLater(subject, delay, what);
    }
}
