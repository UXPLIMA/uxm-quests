package com.uxplima.quests.application.port;

import java.util.UUID;

public interface PassRanks {

    boolean holds(UUID player, String node);

    static PassRanks nobody() {
        return (player, node) -> false;
    }
}
