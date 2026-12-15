package com.uxplima.quests.adapter.outbound;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.quests.application.port.PassRanks;

public final class PermissionPassRanks implements PassRanks {

    private final Server server;

    public PermissionPassRanks(Server server) {
        this.server = Objects.requireNonNull(server, "server");
    }

    @Override
    public boolean holds(UUID player, String node) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(node, "node");
        if (node.isBlank()) {
            return false;
        }
        Player online = server.getPlayer(player);
        return online != null && online.hasPermission(node);
    }
}
