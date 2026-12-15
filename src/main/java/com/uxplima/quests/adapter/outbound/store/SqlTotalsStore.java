package com.uxplima.quests.adapter.outbound.store;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.quests.application.port.TotalsStore;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.Totals;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;

public final class SqlTotalsStore implements TotalsStore {

    private final Database database;

    private final Sql sql;

    private final Tables tables;

    public SqlTotalsStore(Database database, Tables tables) {
        this.database = Objects.requireNonNull(database, "database");
        this.sql = new Sql(database);
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public Totals find(UUID player) {
        Objects.requireNonNull(player, "player");
        Map<QuestId, Integer> byGroup = new LinkedHashMap<>();
        sql.query(
                "SELECT quest_group, finished FROM " + tables.total() + " WHERE player = ? ORDER BY quest_group",
                bind -> bind.setString(1, player.toString()),
                row -> {
                    QuestId group = new QuestId(row.getString("quest_group"));
                    byGroup.put(group, row.getInt("finished"));
                    return group;
                });
        return new Totals(byGroup);
    }

    @Override
    public void save(UUID player, Totals totals) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(totals, "totals");
        String key = player.toString();
        database.inTransaction(tx -> {
            tx.update("DELETE FROM " + tables.total() + " WHERE player = ?", bind -> bind.setString(1, key));
            totals.byGroup()
                    .forEach((group, finished) -> tx.update(
                            "INSERT INTO " + tables.total() + " (player, quest_group, finished) VALUES (?, ?, ?)",
                            bind -> {
                                bind.setString(1, key);
                                bind.setString(2, group.value());
                                bind.setInt(3, finished);
                            }));
        });
    }

    @Override
    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        database.inTransaction(tx -> tx.update(
                "DELETE FROM " + tables.total() + " WHERE player = ?", bind -> bind.setString(1, key(player))));
    }

    private static String key(UUID player) {
        return player.toString();
    }
}
