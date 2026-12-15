package com.uxplima.quests.application.port;

import java.util.Optional;
import java.util.UUID;

import com.uxplima.quests.domain.Board;
import com.uxplima.quests.domain.QuestId;

public interface BoardStore {

    Optional<Board> find(UUID player, QuestId group);

    default boolean ready(UUID player) {
        return true;
    }

    void save(UUID player, Board board);

    void forget(UUID player, QuestId group);

    void close();
}
