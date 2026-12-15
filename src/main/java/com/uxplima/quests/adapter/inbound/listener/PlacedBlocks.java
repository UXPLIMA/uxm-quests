package com.uxplima.quests.adapter.inbound.listener;

import org.bukkit.block.Block;

public interface PlacedBlocks {

    boolean placedByAPlayer(Block block);

    void remember(Block block);

    void forget(Block block);
}
