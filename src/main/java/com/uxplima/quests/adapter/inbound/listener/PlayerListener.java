package com.uxplima.quests.adapter.inbound.listener;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Player;
import org.bukkit.entity.Vehicle;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerExpChangeEvent;
import org.bukkit.event.player.PlayerLevelChangeEvent;

import io.papermc.paper.event.player.AsyncChatEvent;

import com.uxplima.quests.application.port.Progress;
import com.uxplima.quests.domain.event.Occurrence;

public final class PlayerListener implements Listener {

    private final Progress progress;

    public PlayerListener(Progress progress) {
        this.progress = Objects.requireNonNull(progress, "progress");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        Map<String, String> facts = Facts.world(player.getWorld());
        EntityDamageEvent last = player.getLastDamageCause();
        facts.put("cause", last == null ? "UNKNOWN" : last.getCause().name());
        progress.record(player.getUniqueId(), Occurrence.of(Objectives.PLAYER_DEATH, facts));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onExperience(PlayerExpChangeEvent event) {
        if (event.getAmount() <= 0) {
            return;
        }
        Player player = event.getPlayer();
        progress.record(
                player.getUniqueId(),
                new Occurrence(Objectives.PLAYER_XP, Facts.world(player.getWorld()), event.getAmount()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLevel(PlayerLevelChangeEvent event) {
        int gained = event.getNewLevel() - event.getOldLevel();
        if (gained <= 0) {
            return;
        }
        Player player = event.getPlayer();
        progress.record(
                player.getUniqueId(), new Occurrence(Objectives.PLAYER_LEVEL, Facts.world(player.getWorld()), gained));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMount(EntityMountEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (!(event.getMount() instanceof Vehicle) && !(event.getMount() instanceof AbstractHorse)) {
            return;
        }
        progress.record(
                player.getUniqueId(),
                Occurrence.of(
                        Objectives.PLAYER_RIDE,
                        Facts.of("vehicle", event.getMount().getType().name(), player.getWorld())));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        progress.record(player.getUniqueId(), Occurrence.of(Objectives.PLAYER_CHAT, Facts.world(player.getWorld())));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        String typed = event.getMessage().substring(1).trim();
        int space = typed.indexOf(' ');
        String name = space < 0 ? typed : typed.substring(0, space);
        Map<String, String> facts = Facts.world(player.getWorld());
        facts.put("command", name.toLowerCase(Locale.ROOT));
        progress.record(player.getUniqueId(), Occurrence.of(Objectives.PLAYER_COMMAND, facts));
    }
}
