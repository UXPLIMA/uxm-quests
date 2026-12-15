package com.uxplima.quests.adapter.outbound.store;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.quests.application.port.ContributionStore;
import com.uxplima.quests.domain.Contributions;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;

public final class SqlContributionStore implements ContributionStore {

    private final Database database;

    private final Sql sql;

    private final Tables tables;

    public SqlContributionStore(Database database, Tables tables) {
        this.database = Objects.requireNonNull(database, "database");
        this.sql = new Sql(database);
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public Contributions find(QuestId group, QuestId quest) {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(quest, "quest");
        Map<UUID, Integer> amounts = new LinkedHashMap<>();
        sql.query(
                "SELECT player, amount FROM " + tables.contribution()
                        + " WHERE quest_group = ? AND quest = ? ORDER BY amount DESC, player",
                bind -> {
                    bind.setString(1, group.value());
                    bind.setString(2, quest.value());
                },
                row -> {
                    UUID player = UUID.fromString(row.getString("player"));
                    amounts.put(player, row.getInt("amount"));
                    return player;
                });
        return new Contributions(amounts);
    }

    @Override
    public void add(QuestId group, QuestId quest, UUID player, int amount) {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(quest, "quest");
        Objects.requireNonNull(player, "player");
        if (amount <= 0) {
            return;
        }
        database.inTransaction(tx -> {
            int changed = tx.update(
                    "UPDATE " + tables.contribution()
                            + " SET amount = amount + ? WHERE quest_group = ? AND quest = ? AND player = ?",
                    bind -> {
                        bind.setInt(1, amount);
                        bind.setString(2, group.value());
                        bind.setString(3, quest.value());
                        bind.setString(4, player.toString());
                    });
            if (changed == 0) {
                tx.update(
                        "INSERT INTO " + tables.contribution()
                                + " (quest_group, quest, player, amount) VALUES (?, ?, ?, ?)",
                        bind -> {
                            bind.setString(1, group.value());
                            bind.setString(2, quest.value());
                            bind.setString(3, player.toString());
                            bind.setInt(4, amount);
                        });
            }
        });
    }

    @Override
    public void clear(QuestId group) {
        Objects.requireNonNull(group, "group");
        database.inTransaction(tx -> tx.update(
                "DELETE FROM " + tables.contribution() + " WHERE quest_group = ?",
                bind -> bind.setString(1, group.value())));
    }
}
