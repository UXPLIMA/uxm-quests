package com.uxplima.quests.adapter.outbound;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.quests.application.port.PlayerNames;

public final class ServerPlayerNames implements PlayerNames {

    private final Server server;

    public ServerPlayerNames(Server server) {
        this.server = Objects.requireNonNull(server, "server");
    }

    @Override
    public Optional<UUID> find(String name) {
        Objects.requireNonNull(name, "name");
        Player online = server.getPlayer(name);
        if (online != null) {
            return Optional.of(online.getUniqueId());
        }
        OfflinePlayer known = server.getOfflinePlayer(name);
        return known.hasPlayedBefore() ? Optional.of(known.getUniqueId()) : Optional.empty();
    }

    @Override
    public Optional<String> nameOf(UUID player) {
        Objects.requireNonNull(player, "player");
        Player online = server.getPlayer(player);
        if (online != null) {
            return Optional.of(online.getName());
        }
        return Optional.ofNullable(server.getOfflinePlayer(player).getName());
    }
}
