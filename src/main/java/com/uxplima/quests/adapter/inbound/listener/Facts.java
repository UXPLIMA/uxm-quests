package com.uxplima.quests.adapter.inbound.listener;

import java.util.LinkedHashMap;
import java.util.Map;

import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.ItemStack;

final class Facts {

    static Map<String, String> of(String name, String value, World world) {
        Map<String, String> facts = new LinkedHashMap<>(4);
        facts.put(name, value);
        facts.put("world", world.getName());
        return facts;
    }

    static Map<String, String> block(Block block) {
        return of("block", block.getType().name(), block.getWorld());
    }

    static Map<String, String> item(ItemStack item, World world) {
        return of("item", item.getType().name(), world);
    }

    static Map<String, String> mob(Entity entity) {
        return of("mob", entity.getType().name(), entity.getWorld());
    }

    static Map<String, String> world(World world) {
        Map<String, String> facts = new LinkedHashMap<>(2);
        facts.put("world", world.getName());
        return facts;
    }

    private Facts() {}
}
