package com.uxplima.quests.adapter.outbound;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;

import com.uxplima.quests.application.Passes;
import com.uxplima.quests.application.message.Keys;
import com.uxplima.quests.application.port.PassStore;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.hologram.leaderboard.LeaderboardOptions;
import com.uxplima.uxmlib.hologram.leaderboard.LeaderboardRenderer;
import com.uxplima.uxmlib.packet.display.HologramAppearance;
import com.uxplima.uxmlib.packet.display.HologramPackets;
import com.uxplima.uxmlib.packet.display.PacketHologram;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import com.uxplima.uxmlib.text.message.Messages;
import org.jspecify.annotations.Nullable;

public final class PassBoardHologram implements AutoCloseable {

    @FunctionalInterface
    public interface Top {

        List<PassStore.Standing> of(QuestId pass, int count);

        static Top of(Passes passes) {
            Objects.requireNonNull(passes, "passes");
            return (pass, count) -> passes.top(pass, passes.seasonOf(pass).orElse(1), count);
        }
    }

    private final Server server;
    private final Scheduler scheduler;
    private final HologramPackets packets;
    private final Messages messages;
    private final Top top;
    private final Supplier<PassSettings> settings;
    private final Log log;
    private final AtomicReference<List<Component>> rows = new AtomicReference<>(List.of());

    private @Nullable PacketHologram hologram;
    private @Nullable TaskHandle pull;

    public PassBoardHologram(
            Server server,
            Scheduler scheduler,
            HologramPackets packets,
            Messages messages,
            Top top,
            Supplier<PassSettings> settings,
            Log log) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.packets = Objects.requireNonNull(packets, "packets");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.top = Objects.requireNonNull(top, "top");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.log = Objects.requireNonNull(log, "log");
    }

    public void ensure() {
        close();
        PassSettings pass = settings.get();
        PassSettings.BoardHologram wanted = pass.board();
        if (!pass.enabled() || !wanted.enabled()) {
            return;
        }
        World world = server.getWorld(wanted.world());
        if (world == null) {
            log.warn("The pass board names the world " + wanted.world()
                    + ", and this server has not loaded it. The board stays down.");
            return;
        }
        QuestId named = new QuestId(wanted.pass());
        LeaderboardRenderer renderer =
                new LeaderboardRenderer(LeaderboardOptions.topN(pass.leaderboardSize()), this::nameOf);
        this.pull = scheduler.asyncTimer(
                Duration.ZERO,
                wanted.refresh(),
                handle -> rows.set(List.copyOf(renderer.render(scores(named, pass.leaderboardSize())))));
        this.hologram = PacketHologram.show(
                packets,
                scheduler,
                new Location(world, wanted.x(), wanted.y(), wanted.z()),
                HologramAppearance.defaults(),
                viewer -> List.of(boardFor(viewer)));
    }

    @Override
    public void close() {
        if (pull != null) {
            pull.cancel();
            pull = null;
        }
        if (hologram != null) {
            hologram.remove();
            hologram = null;
        }
        rows.set(List.of());
    }

    private Component boardFor(Player viewer) {
        List<Component> lines = new ArrayList<>();
        lines.add(messages.render(viewer, Keys.PASS_HEADER));
        lines.addAll(rows.get());
        return Component.join(JoinConfiguration.newlines(), lines);
    }

    private Map<UUID, Double> scores(QuestId pass, int count) {
        Map<UUID, Double> scores = new LinkedHashMap<>();
        for (PassStore.Standing standing : top.of(pass, count)) {
            scores.put(standing.player(), (double) standing.amount());
        }
        return scores;
    }

    private String nameOf(UUID player) {
        String name = server.getOfflinePlayer(player).getName();
        return name == null ? player.toString().substring(0, 8) : name;
    }
}
