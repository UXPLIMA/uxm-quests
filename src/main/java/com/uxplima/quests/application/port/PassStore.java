package com.uxplima.quests.application.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.pass.Boosters;
import com.uxplima.quests.domain.pass.PassProgress;

public interface PassStore {

    default boolean ready(UUID player) {
        return true;
    }

    Optional<PassProgress> find(UUID player, QuestId pass);

    void save(UUID player, PassProgress progress);

    record Standing(UUID player, long amount) {

        public Standing {
            java.util.Objects.requireNonNull(player, "player");
        }
    }

    List<Standing> top(QuestId pass, int season, int count);

    Boosters boostersFor(UUID player);

    Boosters serverBoosters();

    void addBooster(UUID player, Boosters.Booster booster);

    void forgetExpiredBoosters();
}
