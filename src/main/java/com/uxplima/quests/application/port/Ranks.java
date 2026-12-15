package com.uxplima.quests.application.port;

import java.util.UUID;

import com.uxplima.quests.domain.GroupSpec;

public interface Ranks {

    int boardSize(UUID player, GroupSpec group);

    int rerolls(UUID player, GroupSpec group);

    static Ranks written() {
        return new Ranks() {

            @Override
            public int boardSize(UUID player, GroupSpec group) {
                return group.boardSize();
            }

            @Override
            public int rerolls(UUID player, GroupSpec group) {
                return group.rerolls();
            }
        };
    }
}
