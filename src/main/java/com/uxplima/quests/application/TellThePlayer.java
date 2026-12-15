package com.uxplima.quests.application;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.quests.application.port.QuestFeedback;
import com.uxplima.quests.domain.Assignment;
import com.uxplima.quests.domain.Board;
import com.uxplima.quests.domain.GroupSpec;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.QuestSpec;
import com.uxplima.quests.domain.feedback.Feedback;
import com.uxplima.quests.domain.feedback.FeedbackBook;
import org.jspecify.annotations.Nullable;

public final class TellThePlayer {

    private final QuestFeedback feedback;

    private final Supplier<FeedbackBook> book;

    public TellThePlayer(QuestFeedback feedback, Supplier<FeedbackBook> book) {
        this.feedback = Objects.requireNonNull(feedback, "feedback");
        this.book = Objects.requireNonNull(book, "book");
    }

    public static TellThePlayer silent() {
        return new TellThePlayer((player, moment, lines, about) -> {}, FeedbackBook::empty);
    }

    public void about(UUID player, GroupSpec group, Board before, Board after) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(before, "before");
        Objects.requireNonNull(after, "after");
        for (Assignment moved : after.assignments()) {
            Assignment was = before.assignment(moved.quest()).orElse(null);
            about(player, group, was, moved);
        }
    }

    private void about(UUID player, GroupSpec group, @Nullable Assignment was, Assignment now) {
        if (was == null) {
            tell(player, group, Feedback.Moment.STARTED, now, null);
            return;
        }
        if (was.phase() != Assignment.Phase.IN_PROGRESS && now.phase() == Assignment.Phase.IN_PROGRESS) {
            tell(player, group, Feedback.Moment.STARTED, now, null);
        }
        QuestId moved = whichTaskMoved(was, now);
        if (moved != null) {
            tell(player, group, Feedback.Moment.PROGRESSED, now, moved);
        }
        if (!was.finished() && now.finished()) {
            tell(player, group, Feedback.Moment.COMPLETED, now, null);
        }
        if (was.phase() != Assignment.Phase.CLAIMED && now.phase() == Assignment.Phase.CLAIMED) {
            tell(player, group, Feedback.Moment.PAID, now, null);
        }
    }

    private static @Nullable QuestId whichTaskMoved(Assignment was, Assignment now) {
        for (int index = 0; index < now.tasks().size() && index < was.tasks().size(); index++) {
            if (now.tasks().get(index).progress().done()
                    > was.tasks().get(index).progress().done()) {
                return now.tasks().get(index).task();
            }
        }
        return null;
    }

    private void tell(
            UUID player, GroupSpec group, Feedback.Moment moment, Assignment assignment, @Nullable QuestId task) {
        Optional<List<String>> lines = book.get().at(moment, group.id(), assignment.quest(), task);
        if (lines.isEmpty() || lines.get().isEmpty()) {
            return;
        }
        feedback.tell(
                player,
                moment,
                lines.get(),
                new QuestFeedback.About(
                        group.id(),
                        assignment.quest(),
                        nameOf(group, assignment.quest()),
                        assignment.done(),
                        assignment.rule().required()));
    }

    private static String nameOf(GroupSpec group, QuestId quest) {
        return group.quest(quest)
                .map(QuestSpec::words)
                .map(words -> words.name())
                .orElse(quest.value());
    }
}
