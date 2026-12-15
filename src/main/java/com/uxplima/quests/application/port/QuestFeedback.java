package com.uxplima.quests.application.port;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.feedback.Feedback;

public interface QuestFeedback {

    void tell(UUID player, Feedback.Moment moment, List<String> lines, About about);

    record About(QuestId group, QuestId quest, String questName, int done, int required) {

        public About {
            Objects.requireNonNull(group, "group");
            Objects.requireNonNull(quest, "quest");
            Objects.requireNonNull(questName, "questName");
        }

        public float share() {
            return required <= 0 ? 1f : Math.min(1f, (float) done / required);
        }

        public int percent() {
            return Math.round(share() * 100);
        }
    }
}
