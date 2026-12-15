package com.uxplima.quests.adapter.inbound.listener;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDispenseLootEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.block.BlockFertilizeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.player.PlayerHarvestBlockEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import io.papermc.paper.event.block.PlayerShearBlockEvent;
import io.papermc.paper.event.entity.EntityCompostItemEvent;

import com.uxplima.quests.application.port.Progress;
import com.uxplima.quests.domain.event.Occurrence;

public final class BlockListener implements Listener {

    private final Progress progress;

    private final AntiGlitch antiGlitch;

    private final StaffBypass bypass;

    public BlockListener(Progress progress, AntiGlitch antiGlitch) {
        this(progress, antiGlitch, StaffBypass.none());
    }

    public BlockListener(Progress progress, AntiGlitch antiGlitch, StaffBypass bypass) {
        this.progress = Objects.requireNonNull(progress, "progress");
        this.antiGlitch = Objects.requireNonNull(antiGlitch, "antiGlitch");
        this.bypass = Objects.requireNonNull(bypass, "bypass");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        UUID player = event.getPlayer().getUniqueId();
        Block block = event.getBlock();
        Occurrence broke = broke(block);
        if (bypass.allows(event.getPlayer())) {
            progress.record(player, broke);
        } else {
            antiGlitch.ifNatural(block, () -> progress.record(player, broke));
        }
        if (isRipeCrop(block)) {
            progress.record(player, Occurrence.of(Objectives.BLOCK_HARVEST, facts(block)));
        }
        antiGlitch.forget(block);
    }

    private static boolean isRipeCrop(Block block) {
        Material type = block.getType();
        if (!org.bukkit.Tag.CROPS.isTagged(type) && type != Material.NETHER_WART && type != Material.COCOA) {
            return false;
        }
        return block.getBlockData() instanceof org.bukkit.block.data.Ageable grown
                && grown.getAge() == grown.getMaximumAge();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        Block block = event.getBlock();
        antiGlitch.remember(block);
        progress.record(player.getUniqueId(), Occurrence.of(Objectives.BLOCK_PLACE, facts(block)));
        progress.record(player.getUniqueId(), broke(block).reversed());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChange(EntityChangeBlockEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        Map<String, String> facts = facts(event.getBlock());
        facts.put("to", event.getTo().name());
        progress.record(player.getUniqueId(), Occurrence.of(Objectives.BLOCK_CHANGE, facts));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFertilize(BlockFertilizeEvent event) {
        Player player = event.getPlayer();
        if (player == null) {
            return;
        }
        progress.record(player.getUniqueId(), Occurrence.of(Objectives.BLOCK_FERTILIZE, facts(event.getBlock())));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrop(BlockDropItemEvent event) {
        UUID player = event.getPlayer().getUniqueId();
        for (Item dropped : event.getItems()) {
            ItemStack stack = dropped.getItemStack();
            Map<String, String> facts = facts(event.getBlock());
            facts.put("item", stack.getType().name());
            progress.record(player, new Occurrence(Objectives.BLOCK_DROP, facts, stack.getAmount()));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLoot(BlockDispenseLootEvent event) {
        Player player = event.getPlayer();
        if (player == null) {
            return;
        }
        for (ItemStack stack : event.getDispensedLoot()) {
            progress.record(
                    player.getUniqueId(),
                    new Occurrence(
                            Objectives.BLOCK_LOOT,
                            Facts.item(stack, event.getBlock().getWorld()),
                            stack.getAmount()));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShear(PlayerShearBlockEvent event) {
        progress.record(
                event.getPlayer().getUniqueId(), Occurrence.of(Objectives.BLOCK_SHEAR, facts(event.getBlock())));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCompost(EntityCompostItemEvent event) {
        if (!(event.getEntity() instanceof Player player) || !event.willRaiseLevel()) {
            return;
        }
        ItemStack item = event.getItem();
        progress.record(
                player.getUniqueId(),
                Occurrence.of(
                        Objectives.BLOCK_COMPOST,
                        Facts.item(item, event.getBlock().getWorld())));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHarvest(PlayerHarvestBlockEvent event) {
        progress.record(
                event.getPlayer().getUniqueId(),
                Occurrence.of(Objectives.BLOCK_HARVEST, facts(event.getHarvestedBlock())));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK
                || block == null
                || event.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) {
            return;
        }
        Map<String, String> facts = facts(block);
        ItemStack held = event.getItem();
        facts.put("item", held == null ? "AIR" : held.getType().name());
        progress.record(event.getPlayer().getUniqueId(), Occurrence.of(Objectives.BLOCK_INTERACT, facts));
    }

    private static Occurrence broke(Block block) {
        return Occurrence.of(Objectives.BLOCK_BREAK, facts(block));
    }

    private static Map<String, String> facts(Block block) {
        return Facts.block(block);
    }
}
