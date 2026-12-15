package com.uxplima.quests.application;

import java.util.Objects;

import com.uxplima.quests.domain.Assignment;
import com.uxplima.quests.domain.Board;
import com.uxplima.quests.domain.GroupSpec;
import com.uxplima.quests.domain.QuestSpec;
import com.uxplima.quests.domain.TaskSpec;
import com.uxplima.quests.domain.TaskState;
import com.uxplima.quests.domain.event.Occurrence;

public final class RecordProgress {

    public Board apply(Board board, GroupSpec group, Occurrence occurrence) {
        Objects.requireNonNull(board, "board");
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(occurrence, "occurrence");

        Board moved = board;
        for (Assignment assignment : board.assignments()) {
            QuestSpec quest = group.quest(assignment.quest()).orElse(null);
            if (quest == null) {
                continue;
            }
            moved = advance(moved, assignment, quest, occurrence);
        }
        return moved;
    }

    private static Board advance(Board board, Assignment assignment, QuestSpec quest, Occurrence occurrence) {
        Board moved = board;
        for (TaskState state : assignment.tasks()) {
            if (!assignment.accepts(state.task())) {
                continue;
            }
            TaskSpec spec = quest.task(state.task()).orElse(null);
            if (spec == null || !spec.accepts(occurrence, state.targets())) {
                continue;
            }
            moved = moved.advance(assignment.quest(), state.task(), occurrence.amount());
        }
        return moved;
    }
}
