package com.uxplima.quests.application.port;

import java.util.UUID;

import com.uxplima.quests.domain.Totals;

public interface TotalsStore {

    default boolean ready(UUID player) {
        return true;
    }

    Totals find(UUID player);

    void save(UUID player, Totals totals);

    void forget(UUID player);
}
