package com.uxplima.quests.application.port;

import java.util.UUID;

import com.uxplima.quests.domain.event.Occurrence;

public interface Progress {

    void record(UUID player, Occurrence occurrence);
}
