package com.uxplima.quests.adapter.outbound.store;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.quests.application.port.BoardStore;
import com.uxplima.quests.domain.Assignment;
import com.uxplima.quests.domain.Board;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.TaskProgress;
import com.uxplima.quests.domain.TaskRule;
import com.uxplima.quests.domain.TaskState;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;

public final class SqlBoardStore implements BoardStore {

    private final Database database;

    private final Sql sql;

    private final Tables tables;

    public SqlBoardStore(Database database, Tables tables) {
        this.database = Objects.requireNonNull(database, "database");
        this.sql = new Sql(database);
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public Optional<Board> find(UUID player, QuestId group) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(group, "group");
        String key = player.toString();
        Optional<Header> header = sql.queryFirst(
                "SELECT handed_out_at, rerolls_used, set_paid FROM " + tables.board()
                        + " WHERE player = ? AND quest_group = ?",
                bind -> {
                    bind.setString(1, key);
                    bind.setString(2, group.value());
                },
                row -> new Header(
                        row.getLong("handed_out_at"), row.getInt("rerolls_used"), row.getInt("set_paid") != 0));
        if (header.isEmpty()) {
            return Optional.empty();
        }
        Map<QuestId, List<TaskState>> tasks = tasksOf(key, group);
        List<Assignment> assignments = sql.query(
                "SELECT quest, assigned_at, phase, required, sequential, claimed_at FROM " + tables.assignment()
                        + " WHERE player = ? AND quest_group = ? ORDER BY position",
                bind -> {
                    bind.setString(1, key);
                    bind.setString(2, group.value());
                },
                row -> {
                    QuestId quest = new QuestId(row.getString("quest"));
                    long claimedAt = row.getLong("claimed_at");
                    return new Assignment(
                            quest,
                            Instant.ofEpochMilli(row.getLong("assigned_at")),
                            tasks.getOrDefault(quest, List.of()),
                            new TaskRule(row.getInt("required"), row.getInt("sequential") != 0),
                            Assignment.Phase.valueOf(row.getString("phase")),
                            claimedAt == 0 ? null : Instant.ofEpochMilli(claimedAt));
                });
        Header found = header.get();
        return Optional.of(new Board(
                group, Instant.ofEpochMilli(found.handedOutAt()), assignments, found.rerollsUsed(), found.setPaid()));
    }

    @Override
    public void save(UUID player, Board board) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(board, "board");
        String key = player.toString();
        String group = board.group().value();
        database.inTransaction(tx -> {
            delete(tx::update, key, group);
            tx.update(
                    "INSERT INTO " + tables.board()
                            + " (player, quest_group, handed_out_at, rerolls_used, set_paid) VALUES (?, ?, ?, ?, ?)",
                    bind -> {
                        bind.setString(1, key);
                        bind.setString(2, group);
                        bind.setLong(3, board.handedOutAt().toEpochMilli());
                        bind.setInt(4, board.rerollsUsed());
                        bind.setInt(5, board.setPaid() ? 1 : 0);
                    });
            int position = 0;
            for (Assignment assignment : board.assignments()) {
                int at = position++;
                tx.update(
                        "INSERT INTO " + tables.assignment()
                                + " (player, quest_group, quest, position, assigned_at, phase, required,"
                                + " sequential, claimed_at)"
                                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                        bind -> {
                            bind.setString(1, key);
                            bind.setString(2, group);
                            bind.setString(3, assignment.quest().value());
                            bind.setInt(4, at);
                            bind.setLong(5, assignment.assignedAt().toEpochMilli());
                            bind.setString(6, assignment.phase().name());
                            bind.setInt(7, assignment.rule().required());
                            bind.setInt(8, assignment.rule().sequential() ? 1 : 0);
                            bind.setLong(
                                    9,
                                    assignment
                                            .paidAt()
                                            .map(Instant::toEpochMilli)
                                            .orElse(0L));
                        });
                int order = 0;
                for (TaskState task : assignment.tasks()) {
                    int taskAt = order++;
                    tx.update(
                            "INSERT INTO " + tables.task()
                                    + " (player, quest_group, quest, task, position, done, needed, targets)"
                                    + " VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                            bind -> {
                                bind.setString(1, key);
                                bind.setString(2, group);
                                bind.setString(3, assignment.quest().value());
                                bind.setString(4, task.task().value());
                                bind.setInt(5, taskAt);
                                bind.setInt(6, task.progress().done());
                                bind.setInt(7, task.progress().required());
                                bind.setString(8, Targets.write(task.targets()));
                            });
                }
            }
        });
    }

    @Override
    public void forget(UUID player, QuestId group) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(group, "group");
        database.inTransaction(tx -> delete(tx::update, player.toString(), group.value()));
    }

    @Override
    public void close() {
        database.close();
    }

    private Map<QuestId, List<TaskState>> tasksOf(String player, QuestId group) {
        Map<QuestId, List<TaskState>> tasks = new LinkedHashMap<>();
        sql.query(
                "SELECT quest, task, done, needed, targets FROM " + tables.task()
                        + " WHERE player = ? AND quest_group = ? ORDER BY quest, position",
                bind -> {
                    bind.setString(1, player);
                    bind.setString(2, group.value());
                },
                row -> {
                    QuestId quest = new QuestId(row.getString("quest"));
                    TaskState state = new TaskState(
                            new QuestId(row.getString("task")),
                            new TaskProgress(row.getInt("done"), row.getInt("needed")),
                            Targets.read(row.getString("targets")));
                    tasks.computeIfAbsent(quest, ignored -> new ArrayList<>()).add(state);
                    return quest;
                });
        return tasks;
    }

    private void delete(Updater updater, String player, String group) {
        for (String table : List.of(tables.task(), tables.assignment(), tables.board())) {
            updater.run("DELETE FROM " + table + " WHERE player = ? AND quest_group = ?", bind -> {
                bind.setString(1, player);
                bind.setString(2, group);
            });
        }
    }

    @FunctionalInterface
    private interface Updater {
        int run(String statement, com.uxplima.uxmlib.storage.sql.StatementBinder binder);
    }

    private record Header(long handedOutAt, int rerollsUsed, boolean setPaid) {}
}
