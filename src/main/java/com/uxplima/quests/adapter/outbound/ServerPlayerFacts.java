package com.uxplima.quests.adapter.outbound;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.quests.application.port.PlayerFacts;
import com.uxplima.quests.domain.checked.Spot;
import com.uxplima.uxmlib.hook.PlaceholderApi;
import org.jspecify.annotations.Nullable;

public final class ServerPlayerFacts implements PlayerFacts {

    private final Server server;

    public ServerPlayerFacts(Server server) {
        this.server = Objects.requireNonNull(server, "server");
    }

    @Override
    public int carrying(UUID player, String item) {
        Objects.requireNonNull(item, "item");
        Player online = online(player);
        Material material = Material.matchMaterial(item);
        if (online == null || material == null) {
            return 0;
        }
        int held = 0;
        for (ItemStack stack : online.getInventory().getContents()) {
            if (stack != null && stack.getType() == material) {
                held += stack.getAmount();
            }
        }
        return held;
    }

    @Override
    public boolean permitted(UUID player, String node) {
        Objects.requireNonNull(node, "node");
        Player online = online(player);
        return online != null && !node.isBlank() && online.hasPermission(node);
    }

    @Override
    public String placeholder(UUID player, String text) {
        Objects.requireNonNull(text, "text");
        Player online = online(player);
        return online == null ? "" : PlaceholderApi.apply(online, text);
    }

    @Override
    public Optional<Spot> where(UUID player) {
        Player online = online(player);
        if (online == null) {
            return Optional.empty();
        }
        return Optional.of(new Spot(
                online.getWorld().getName().toLowerCase(Locale.ROOT), online.getX(), online.getY(), online.getZ()));
    }

    private @Nullable Player online(UUID player) {
        return server.getPlayer(Objects.requireNonNull(player, "player"));
    }
}
