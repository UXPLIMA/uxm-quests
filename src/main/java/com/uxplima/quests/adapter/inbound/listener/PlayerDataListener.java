package com.uxplima.quests.adapter.inbound.listener;

import java.time.Duration;
import java.util.Collection;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.quests.adapter.outbound.store.BufferedBoardStore;
import com.uxplima.quests.adapter.outbound.store.BufferedPassStore;
import com.uxplima.quests.adapter.outbound.store.BufferedTotalsStore;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class PlayerDataListener implements Listener {

    private final BufferedBoardStore boards;

    private final BufferedTotalsStore totals;

    private final BufferedPassStore passes;

    private final Scheduler scheduler;

    private final Supplier<Collection<QuestId>> groups;

    private final Supplier<Collection<QuestId>> passIds;

    private final Supplier<Duration> delay;

    public PlayerDataListener(
            BufferedBoardStore boards,
            BufferedTotalsStore totals,
            BufferedPassStore passes,
            Scheduler scheduler,
            Supplier<Collection<QuestId>> groups,
            Supplier<Collection<QuestId>> passIds,
            Supplier<Duration> delay) {
        this.boards = Objects.requireNonNull(boards, "boards");
        this.totals = Objects.requireNonNull(totals, "totals");
        this.passes = Objects.requireNonNull(passes, "passes");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.groups = Objects.requireNonNull(groups, "groups");
        this.passIds = Objects.requireNonNull(passIds, "passIds");
        this.delay = Objects.requireNonNull(delay, "delay");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        UUID player = event.getPlayer().getUniqueId();
        Collection<QuestId> wanted = groups.get();
        Collection<QuestId> wantedPasses = passIds.get();
        Duration wait = delay.get();
        Runnable load = () -> {
            totals.load(player);
            passes.load(player, wantedPasses);
            boards.load(player, wanted);
        };
        if (wait.isZero() || wait.isNegative()) {
            scheduler.async(load);
            return;
        }
        scheduler.asyncLater(wait, load);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        UUID player = event.getPlayer().getUniqueId();
        scheduler.async(() -> {
            boards.unload(player);
            totals.unload(player);
            passes.unload(player);
        });
    }
}
