package com.uxplima.quests.domain.feedback;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.quests.domain.QuestId;
import org.jspecify.annotations.Nullable;

public record FeedbackBook(
        Feedback global, Map<QuestId, Feedback> groups, Map<At, Feedback> quests, Map<At, Feedback> tasks) {

    public FeedbackBook {
        Objects.requireNonNull(global, "global");
        groups = Map.copyOf(Objects.requireNonNull(groups, "groups"));
        quests = Map.copyOf(Objects.requireNonNull(quests, "quests"));
        tasks = Map.copyOf(Objects.requireNonNull(tasks, "tasks"));
    }

    public static FeedbackBook empty() {
        return new FeedbackBook(Feedback.none(), Map.of(), Map.of(), Map.of());
    }

    public FeedbackBook withGlobal(Feedback replacement) {
        return new FeedbackBook(Objects.requireNonNull(replacement, "replacement"), groups, quests, tasks);
    }

    public Optional<List<String>> at(Feedback.Moment moment, QuestId group, QuestId quest, @Nullable QuestId task) {
        Objects.requireNonNull(moment, "moment");
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(quest, "quest");
        List<Feedback> levels = new ArrayList<>(4);
        if (task != null) {
            levels.add(tasks.getOrDefault(new At(group, quest, task), Feedback.none()));
        }
        levels.add(quests.getOrDefault(new At(group, quest, null), Feedback.none()));
        levels.add(groups.getOrDefault(group, Feedback.none()));
        levels.add(global);
        return Feedback.resolve(moment, levels);
    }

    public record At(QuestId group, QuestId quest, @Nullable QuestId task) {

        public At {
            Objects.requireNonNull(group, "group");
            Objects.requireNonNull(quest, "quest");
        }
    }
}
