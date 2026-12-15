package com.uxplima.quests.adapter.inbound.listener;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Server;
import org.bukkit.block.Block;
import org.bukkit.plugin.Plugin;

import net.coreprotect.CoreProtect;
import net.coreprotect.CoreProtectAPI;

public final class CoreProtectHistory implements BlockHistory {

    public static final String PLUGIN = "CoreProtect";

    private static final int NEEDED = 9;

    private static final int PLACED = 1;

    private final CoreProtectAPI api;

    private final int seconds;

    private CoreProtectHistory(CoreProtectAPI api, int seconds) {
        this.api = api;
        this.seconds = seconds;
    }

    public static Optional<BlockHistory> on(Server server, int days) {
        Objects.requireNonNull(server, "server");
        Plugin found = server.getPluginManager().getPlugin(PLUGIN);
        if (!(found instanceof CoreProtect coreProtect)) {
            return Optional.empty();
        }
        CoreProtectAPI api = coreProtect.getAPI();
        if (!api.isEnabled() || api.APIVersion() < NEEDED) {
            return Optional.empty();
        }
        return Optional.of(new CoreProtectHistory(api, Math.max(1, days) * 86_400));
    }

    @Override
    public boolean placedByAPlayer(Block block) {
        Objects.requireNonNull(block, "block");
        List<String[]> rows = api.blockLookup(block, seconds);
        if (rows == null || rows.isEmpty()) {
            return false;
        }
        CoreProtectAPI.ParseResult newest = api.parseResult(rows.get(0));
        return newest != null && newest.getActionId() == PLACED;
    }
}
