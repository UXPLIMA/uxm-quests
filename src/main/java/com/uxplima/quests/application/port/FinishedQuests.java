package com.uxplima.quests.application.port;

import java.util.UUID;

import com.uxplima.quests.domain.QuestId;

@FunctionalInterface
public interface FinishedQuests {

    void finished(UUID player, QuestId group, int howMany);

    static FinishedQuests nobody() {
        return (player, group, howMany) -> {};
    }
}
