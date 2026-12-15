package com.uxplima.quests.adapter.inbound.listener;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.block.Block;

import com.uxplima.uxmlib.scheduler.Scheduler;
import org.jspecify.annotations.Nullable;

public final class AntiGlitch {

    private final @Nullable PlacedBlocks session;

    private final @Nullable BlockHistory history;

    private final Scheduler scheduler;

    public AntiGlitch(@Nullable PlacedBlocks session, @Nullable BlockHistory history, Scheduler scheduler) {
        this.session = session;
        this.history = history;
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    public static AntiGlitch off(Scheduler scheduler) {
        return new AntiGlitch(null, null, scheduler);
    }

    public void ifNatural(Block block, Runnable counted) {
        Objects.requireNonNull(block, "block");
        Objects.requireNonNull(counted, "counted");
        PlacedBlocks placed = session;
        if (placed != null && placed.placedByAPlayer(block)) {
            return;
        }
        BlockHistory asked = history;
        if (asked == null) {
            counted.run();
            return;
        }
        scheduler.async(() -> {
            if (!asked.placedByAPlayer(block)) {
                counted.run();
            }
        });
    }

    public void remember(Block block) {
        PlacedBlocks placed = session;
        if (placed != null) {
            placed.remember(block);
        }
    }

    public void forget(Block block) {
        PlacedBlocks placed = session;
        if (placed != null) {
            placed.forget(block);
        }
    }

    public static AntiGlitch from(Settings settings, Optional<BlockHistory> history, Scheduler scheduler) {
        Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(history, "history");
        return new AntiGlitch(
                settings.session() ? new SessionPlacedBlocks(settings.rememberedBlocks()) : null,
                settings.coreProtect() ? history.orElse(null) : null,
                scheduler);
    }

    public record Settings(boolean session, int rememberedBlocks, boolean coreProtect, int historyDays) {

        public Settings {
            if (rememberedBlocks < 1) {
                throw new IllegalArgumentException("remembered-blocks must be at least one, got: " + rememberedBlocks);
            }
            if (historyDays < 1) {
                throw new IllegalArgumentException("history-days must be at least one, got: " + historyDays);
            }
        }

        public static Settings defaults() {
            return new Settings(true, 100_000, false, 30);
        }
    }
}
