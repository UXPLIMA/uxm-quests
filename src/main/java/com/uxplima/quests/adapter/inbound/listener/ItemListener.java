package com.uxplima.quests.adapter.inbound.listener;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.entity.Item;
import org.bukkit.entity.Piglin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PiglinBarterEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.FurnaceExtractEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerItemBreakEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.player.PlayerItemMendEvent;
import org.bukkit.inventory.BrewerInventory;
import org.bukkit.inventory.ItemStack;

import io.papermc.paper.event.player.PlayerTradeEvent;

import com.destroystokyo.paper.event.player.PlayerLaunchProjectileEvent;
import com.uxplima.quests.application.port.Progress;
import com.uxplima.quests.domain.event.Occurrence;

public final class ItemListener implements Listener {

    private static final int FIRST_POTION_SLOT = 0;

    private static final int LAST_POTION_SLOT = 2;

    private final Progress progress;

    private final Map<UUID, UUID> barterers = new ConcurrentHashMap<>();

    public ItemListener(Progress progress) {
        this.progress = Objects.requireNonNull(progress, "progress");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        ItemStack result = event.getRecipe().getResult();
        int made = event.getClick() == ClickType.SHIFT_LEFT || event.getClick() == ClickType.SHIFT_RIGHT
                ? shiftClicked(event, result)
                : result.getAmount();
        progress.record(
                player.getUniqueId(),
                new Occurrence(Objectives.CRAFT, facts(result.getType().name(), player), made));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH || !(event.getCaught() instanceof Item caught)) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack stack = caught.getItemStack();
        progress.record(
                player.getUniqueId(),
                new Occurrence(Objectives.FISH, facts(stack.getType().name(), player), stack.getAmount()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSmelt(FurnaceExtractEvent event) {
        Player player = event.getPlayer();
        progress.record(
                player.getUniqueId(),
                new Occurrence(Objectives.SMELT, facts(event.getItemType().name(), player), event.getItemAmount()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEnchant(EnchantItemEvent event) {
        Player player = event.getEnchanter();
        progress.record(
                player.getUniqueId(),
                Occurrence.of(
                        Objectives.ITEM_ENCHANT, facts(event.getItem().getType().name(), player)));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBrew(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)
                || !(event.getClickedInventory() instanceof BrewerInventory)
                || event.getSlot() < FIRST_POTION_SLOT
                || event.getSlot() > LAST_POTION_SLOT) {
            return;
        }
        ItemStack taken = event.getCurrentItem();
        if (taken == null || taken.getType().isAir()) {
            return;
        }
        progress.record(
                player.getUniqueId(),
                new Occurrence(Objectives.ITEM_BREW, facts(taken.getType().name(), player), taken.getAmount()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        progress.record(
                player.getUniqueId(),
                Occurrence.of(
                        Objectives.ITEM_CONSUME, facts(event.getItem().getType().name(), player)));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        ItemStack stack = event.getItem().getItemStack();
        if (event.getEntity() instanceof Piglin piglin) {
            rememberTheBarterer(piglin, event.getItem());
            return;
        }
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        progress.record(
                player.getUniqueId(),
                new Occurrence(Objectives.ITEM_PICKUP, facts(stack.getType().name(), player), stack.getAmount()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        ItemStack stack = event.getItemDrop().getItemStack();
        progress.record(
                player.getUniqueId(),
                new Occurrence(Objectives.ITEM_DROP, facts(stack.getType().name(), player), stack.getAmount()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onItemBreak(PlayerItemBreakEvent event) {
        Player player = event.getPlayer();
        progress.record(
                player.getUniqueId(),
                Occurrence.of(
                        Objectives.ITEM_BREAK,
                        facts(event.getBrokenItem().getType().name(), player)));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(PlayerItemDamageEvent event) {
        Player player = event.getPlayer();
        progress.record(
                player.getUniqueId(),
                new Occurrence(
                        Objectives.ITEM_DAMAGE, facts(event.getItem().getType().name(), player), event.getDamage()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMend(PlayerItemMendEvent event) {
        Player player = event.getPlayer();
        progress.record(
                player.getUniqueId(),
                new Occurrence(
                        Objectives.ITEM_MEND,
                        facts(event.getItem().getType().name(), player),
                        event.getRepairAmount()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLaunch(PlayerLaunchProjectileEvent event) {
        Player player = event.getPlayer();
        Map<String, String> facts = facts(event.getItemStack().getType().name(), player);
        facts.put("projectile", event.getProjectile().getType().name());
        progress.record(player.getUniqueId(), Occurrence.of(Objectives.ITEM_LAUNCH, facts));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTrade(PlayerTradeEvent event) {
        Player player = event.getPlayer();
        ItemStack result = event.getTrade().getResult();
        Map<String, String> facts = facts(result.getType().name(), player);
        facts.put("mob", event.getVillager().getType().name());
        progress.record(player.getUniqueId(), new Occurrence(Objectives.ITEM_TRADE, facts, result.getAmount()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBarter(PiglinBarterEvent event) {
        Piglin piglin = event.getEntity();
        UUID player = barterers.remove(piglin.getUniqueId());
        if (player == null) {
            return;
        }
        for (ItemStack stack : event.getOutcome()) {
            progress.record(
                    player,
                    new Occurrence(Objectives.ITEM_BARTER, Facts.item(stack, piglin.getWorld()), stack.getAmount()));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPiglinDeath(EntityDeathEvent event) {
        if (event.getEntity() instanceof Piglin piglin) {
            barterers.remove(piglin.getUniqueId());
        }
    }

    private void rememberTheBarterer(Piglin piglin, Item item) {
        UUID thrower = item.getThrower();
        if (thrower != null) {
            barterers.put(piglin.getUniqueId(), thrower);
        }
    }

    private static int shiftClicked(CraftItemEvent event, ItemStack result) {
        int batches = Integer.MAX_VALUE;
        for (ItemStack ingredient : event.getInventory().getMatrix()) {
            if (ingredient != null && !ingredient.getType().isAir()) {
                batches = Math.min(batches, ingredient.getAmount());
            }
        }
        return batches == Integer.MAX_VALUE ? result.getAmount() : batches * result.getAmount();
    }

    private static Map<String, String> facts(String item, Player player) {
        return Facts.of("item", item, player.getWorld());
    }
}
