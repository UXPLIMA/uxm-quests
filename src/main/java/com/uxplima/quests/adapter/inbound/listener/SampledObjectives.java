package com.uxplima.quests.adapter.inbound.listener;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.quests.application.CheckTasks;
import com.uxplima.quests.application.port.Progress;
import com.uxplima.quests.domain.event.Occurrence;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;

public final class SampledObjectives implements Listener {

    public record Settings(Duration interval, Duration placeholderInterval, int lookDistance, boolean enabled) {

        public Settings {
            Objects.requireNonNull(interval, "interval");
            Objects.requireNonNull(placeholderInterval, "placeholderInterval");
            if (lookDistance < 1) {
                throw new IllegalArgumentException("a look distance must be at least one block");
            }
        }

        public static Settings defaults() {
            return new Settings(Duration.ofMillis(500), Duration.ofSeconds(2), 5, true);
        }
    }

    private final Progress progress;

    private final CheckTasks checks;

    private final Scheduler scheduler;

    private final Supplier<Settings> settings;

    private final Map<UUID, Sample> last = new ConcurrentHashMap<>();

    private final Map<UUID, TaskHandle> running = new ConcurrentHashMap<>();

    public SampledObjectives(Progress progress, CheckTasks checks, Scheduler scheduler, Supplier<Settings> settings) {
        this.progress = Objects.requireNonNull(progress, "progress");
        this.checks = Objects.requireNonNull(checks, "checks");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        start(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        stop(event.getPlayer().getUniqueId());
    }

    public void start(Player player) {
        Objects.requireNonNull(player, "player");
        Settings now = settings.get();
        if (!now.enabled()) {
            return;
        }
        UUID id = player.getUniqueId();
        stop(id);
        last.put(id, Sample.of(player));
        running.put(id, scheduler.entityTimer(player, now.interval(), now.interval(), handle -> sample(player)));
        running.put(
                placeholderKey(id),
                scheduler.entityTimer(
                        player,
                        now.placeholderInterval(),
                        now.placeholderInterval(),
                        handle -> checks.checkPlaceholders(id)));
    }

    public void stop(UUID player) {
        Objects.requireNonNull(player, "player");
        cancel(player);
        cancel(placeholderKey(player));
        last.remove(player);
    }

    public void stopAll() {
        for (UUID key : Map.copyOf(running).keySet()) {
            cancel(key);
        }
        last.clear();
    }

    private void sample(Player player) {
        UUID id = player.getUniqueId();
        Sample before = last.get(id);
        Sample now = Sample.of(player);
        if (before != null) {
            now = countMovement(player, before, now);
            countJump(player, before, now);
            now = countLook(player, before, now);
            countPlaytime(player, before, now);
        }
        last.put(id, now);
        checks.check(id);
    }

    private Sample countMovement(Player player, Sample before, Sample now) {
        if (!before.world().equals(now.world())) {
            return now;
        }
        double moved = now.distanceFrom(before) + before.remainder();
        int blocks = (int) Math.floor(moved);
        if (blocks > 0) {
            String type = now.swimming() ? Objectives.PLAYER_SWIM : Objectives.PLAYER_WALK;
            progress.record(player.getUniqueId(), new Occurrence(type, Facts.world(player.getWorld()), blocks));
        }
        return now.withRemainder(moved - blocks);
    }

    private void countJump(Player player, Sample before, Sample now) {
        if (!before.onGround() || now.onGround() || now.y() <= before.y()) {
            return;
        }
        progress.record(player.getUniqueId(), Occurrence.of(Objectives.PLAYER_JUMP, Facts.world(player.getWorld())));
    }

    private Sample countLook(Player player, Sample before, Sample now) {
        Block looked = player.getTargetBlockExact(settings.get().lookDistance());
        String at = looked == null ? "" : looked.getType().name();
        if (at.isEmpty() || at.equals(before.looking())) {
            return now.looking(at);
        }
        progress.record(player.getUniqueId(), Occurrence.of(Objectives.BLOCK_LOOK, Facts.block(looked)));
        return now.looking(at);
    }

    private void countPlaytime(Player player, Sample before, Sample now) {
        long seconds = (now.at() - before.at()) / 1000L;
        if (seconds <= 0) {
            return;
        }
        progress.record(
                player.getUniqueId(),
                new Occurrence(Objectives.PLAYER_PLAYTIME, Facts.world(player.getWorld()), (int) seconds));
    }

    private void cancel(UUID key) {
        TaskHandle held = running.remove(key);
        if (held != null) {
            held.cancel();
        }
    }

    private static UUID placeholderKey(UUID player) {
        return new UUID(player.getMostSignificantBits(), ~player.getLeastSignificantBits());
    }

    private record Sample(
            String world,
            double x,
            double y,
            double z,
            boolean onGround,
            boolean swimming,
            String looking,
            double remainder,
            long at) {

        private static boolean standingOnSomething(Player player) {
            return player.getWorld()
                    .getBlockAt((int) Math.floor(player.getX()), (int) Math.floor(player.getY() - 0.2), (int)
                            Math.floor(player.getZ()))
                    .getType()
                    .isSolid();
        }

        static Sample of(Player player) {
            return new Sample(
                    player.getWorld().getName(),
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    standingOnSomething(player),
                    player.isSwimming() || player.isInWater(),
                    "",
                    0,
                    System.currentTimeMillis());
        }

        double distanceFrom(Sample other) {
            double dx = x - other.x();
            double dy = y - other.y();
            double dz = z - other.z();
            return Math.sqrt(dx * dx + dy * dy + dz * dz);
        }

        Sample withRemainder(double kept) {
            return new Sample(world, x, y, z, onGround, swimming, looking, kept, at);
        }

        Sample looking(String block) {
            return new Sample(world, x, y, z, onGround, swimming, block, remainder, at);
        }
    }
}
