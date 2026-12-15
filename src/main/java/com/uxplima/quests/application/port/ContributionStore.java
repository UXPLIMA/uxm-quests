package com.uxplima.quests.application.port;

import java.util.UUID;

import com.uxplima.quests.domain.Contributions;
import com.uxplima.quests.domain.QuestId;

public interface ContributionStore {

    Contributions find(QuestId group, QuestId quest);

    void add(QuestId group, QuestId quest, UUID player, int amount);

    void clear(QuestId group);
}
