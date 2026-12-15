package com.uxplima.quests.application.port;

import java.util.Optional;
import java.util.UUID;

public interface PlayerNames {

    Optional<UUID> find(String name);

    default Optional<String> nameOf(UUID player) {
        return Optional.empty();
    }
}
