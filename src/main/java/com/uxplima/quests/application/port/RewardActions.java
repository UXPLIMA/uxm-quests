package com.uxplima.quests.application.port;

import java.util.List;
import java.util.UUID;

public interface RewardActions {

    void give(UUID player, List<String> lines);
}
