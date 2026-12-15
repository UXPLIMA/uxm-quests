package com.uxplima.quests.adapter.outbound;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;

import com.uxplima.quests.application.port.Ranks;
import com.uxplima.quests.domain.GroupSpec;

public final class PermissionRanks implements Ranks {

    public record Settings(String boardSize, String rerolls) {

        public Settings {
            boardSize = requireEnding(boardSize, "boardSize");
            rerolls = requireEnding(rerolls, "rerolls");
        }

        public static Settings defaults() {
            return new Settings("uxmquests.count.", "uxmquests.rerolls.");
        }

        private static String requireEnding(String prefix, String name) {
            String trimmed = Objects.requireNonNull(prefix, name).trim();
            if (trimmed.isEmpty()) {
                throw new IllegalArgumentException(name + " must not be empty");
            }
            return trimmed.endsWith(".") ? trimmed : trimmed + ".";
        }
    }

    private final Server server;

    private final Supplier<Settings> settings;

    public PermissionRanks(Server server, Supplier<Settings> settings) {
        this.server = Objects.requireNonNull(server, "server");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    @Override
    public int boardSize(UUID player, GroupSpec group) {
        return highest(player, group, settings.get().boardSize(), group.boardSize());
    }

    @Override
    public int rerolls(UUID player, GroupSpec group) {
        return highest(player, group, settings.get().rerolls(), group.rerolls());
    }

    private int highest(UUID player, GroupSpec group, String prefix, int written) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(group, "group");
        Player online = server.getPlayer(player);
        if (online == null) {
            return written;
        }
        String forThisGroup = prefix + group.id().value() + ".";
        int best = written;
        for (PermissionAttachmentInfo held : online.getEffectivePermissions()) {
            if (!held.getValue()) {
                continue;
            }
            String node = held.getPermission();
            if (node.startsWith(forThisGroup)) {
                best = Math.max(best, numberIn(node.substring(forThisGroup.length())));
            } else if (node.startsWith(prefix)) {
                best = Math.max(best, numberIn(node.substring(prefix.length())));
            }
        }
        return best;
    }

    private static int numberIn(String tail) {
        if (tail.isEmpty()) {
            return Integer.MIN_VALUE;
        }
        for (int at = 0; at < tail.length(); at++) {
            if (tail.charAt(at) < '0' || tail.charAt(at) > '9') {
                return Integer.MIN_VALUE;
            }
        }
        try {
            return Integer.parseInt(tail);
        } catch (NumberFormatException tooLong) {
            return Integer.MIN_VALUE;
        }
    }
}
