package com.uxplima.quests.adapter.inbound.listener;

import java.util.Map;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Goat;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.ZombieVillager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.EntityTameEvent;
import org.bukkit.event.player.PlayerBucketEntityEvent;
import org.bukkit.event.player.PlayerEggThrowEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerShearEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import com.uxplima.quests.application.port.Progress;
import com.uxplima.quests.domain.event.Occurrence;
import com.uxplima.uxmlib.text.Text;
import org.jspecify.annotations.Nullable;

public final class EntityListener implements Listener {

    private final Progress progress;

    private final StaffBypass bypass;

    public EntityListener(Progress progress) {
        this(progress, StaffBypass.none());
    }

    public EntityListener(Progress progress, StaffBypass bypass) {
        this.progress = Objects.requireNonNull(progress, "progress");
        this.bypass = Objects.requireNonNull(bypass, "bypass");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        LivingEntity dead = event.getEntity();
        Player killer = dead.getKiller();
        if (killer == null) {
            return;
        }
        Map<String, String> facts = killFacts(dead, killer);
        if (bypass.allows(killer)) {
            facts.remove("spawn-reason");
        }
        progress.record(killer.getUniqueId(), Occurrence.of(Objectives.MOB_KILL, facts));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreed(EntityBreedEvent event) {
        LivingEntity breeder = event.getBreeder();
        if (!(breeder instanceof Player player)) {
            return;
        }
        progress.record(player.getUniqueId(), Occurrence.of(Objectives.ENTITY_BREED, Facts.mob(event.getEntity())));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTame(EntityTameEvent event) {
        if (!(event.getOwner() instanceof Player player)) {
            return;
        }
        progress.record(player.getUniqueId(), Occurrence.of(Objectives.ENTITY_TAME, Facts.mob(event.getEntity())));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShear(PlayerShearEntityEvent event) {
        progress.record(
                event.getPlayer().getUniqueId(), Occurrence.of(Objectives.ENTITY_SHEAR, Facts.mob(event.getEntity())));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBucket(PlayerBucketEntityEvent event) {
        Map<String, String> facts = Facts.mob(event.getEntity());
        facts.put("item", event.getEntityBucket().getType().name());
        progress.record(event.getPlayer().getUniqueId(), Occurrence.of(Objectives.ENTITY_BUCKET, facts));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFishEntity(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_ENTITY || event.getCaught() == null) {
            return;
        }
        progress.record(
                event.getPlayer().getUniqueId(), Occurrence.of(Objectives.ENTITY_FISH, Facts.mob(event.getCaught())));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Player player = event.getPlayer();
        Material held = player.getInventory().getItemInMainHand().getType();
        if (held == Material.BUCKET
                && (event.getRightClicked() instanceof Cow || event.getRightClicked() instanceof Goat)) {
            Map<String, String> facts = Facts.mob(event.getRightClicked());
            facts.put("item", Material.MILK_BUCKET.name());
            progress.record(player.getUniqueId(), Occurrence.of(Objectives.ENTITY_MILK, facts));
            return;
        }
        if (held == Material.GOLDEN_APPLE && event.getRightClicked() instanceof ZombieVillager) {
            progress.record(
                    player.getUniqueId(), Occurrence.of(Objectives.ENTITY_CURE, Facts.mob(event.getRightClicked())));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEgg(PlayerEggThrowEvent event) {
        if (!event.isHatching()) {
            return;
        }
        Player player = event.getPlayer();
        progress.record(
                player.getUniqueId(),
                new Occurrence(
                        Objectives.ENTITY_HATCH,
                        Facts.of("mob", event.getHatchingType().name(), player.getWorld()),
                        Math.max(1, event.getNumHatches())));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamageDealt(EntityDamageByEntityEvent event) {
        Player player = attacker(event);
        if (player == null) {
            return;
        }
        Map<String, String> facts = Facts.mob(event.getEntity());
        facts.put("cause", event.getCause().name());
        progress.record(player.getUniqueId(), new Occurrence(Objectives.ENTITY_DAMAGE_DEAL, facts, halfHearts(event)));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamageTaken(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        Map<String, String> facts = Facts.world(player.getWorld());
        facts.put("cause", event.getCause().name());
        progress.record(player.getUniqueId(), new Occurrence(Objectives.ENTITY_DAMAGE_TAKE, facts, halfHearts(event)));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onResurrect(EntityResurrectEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        progress.record(player.getUniqueId(), Occurrence.of(Objectives.ENTITY_TOTEM, Facts.world(player.getWorld())));
    }

    private static Map<String, String> killFacts(LivingEntity dead, Player killer) {
        Map<String, String> facts = Facts.mob(dead);
        facts.put("spawn-reason", dead.getEntitySpawnReason().name());
        facts.put("name", dead.customName() == null ? "" : Text.plain(dead.customName()));
        facts.put("hostile", String.valueOf(dead instanceof Monster));
        ItemStack weapon = killer.getInventory().getItemInMainHand();
        facts.put("weapon", weapon.getType().name());
        EntityDamageEvent last = dead.getLastDamageCause();
        facts.put(
                "projectile",
                last instanceof EntityDamageByEntityEvent by && by.getDamager() instanceof Projectile shot
                        ? shot.getType().name()
                        : "");
        return facts;
    }

    private static @Nullable Player attacker(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player direct) {
            return direct;
        }
        if (event.getDamager() instanceof Projectile shot && shot.getShooter() instanceof Player archer) {
            return archer;
        }
        return null;
    }

    private static int halfHearts(EntityDamageEvent event) {
        return Math.max(1, (int) Math.round(event.getFinalDamage()));
    }
}
