package com.uxplima.quests.application.port;

import java.util.Optional;
import java.util.UUID;

import com.uxplima.quests.domain.checked.Spot;

public interface PlayerFacts {

    int carrying(UUID player, String item);

    boolean permitted(UUID player, String node);

    String placeholder(UUID player, String text);

    Optional<Spot> where(UUID player);
}
