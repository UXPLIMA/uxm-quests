package com.uxplima.quests.adapter.inbound.listener;

import java.util.Objects;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

public final class StaffBypass {

    private final Supplier<String> node;

    public StaffBypass(Supplier<String> node) {
        this.node = Objects.requireNonNull(node, "node");
    }

    public static StaffBypass none() {
        return new StaffBypass(() -> "");
    }

    public boolean allows(Player player) {
        Objects.requireNonNull(player, "player");
        String permission = node.get();
        return !permission.isBlank() && player.hasPermission(permission);
    }
}
