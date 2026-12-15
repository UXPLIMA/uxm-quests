package com.uxplima.quests.adapter.outbound.store;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

import com.uxplima.quests.application.port.PassStore;
import com.uxplima.quests.domain.GroupSpec;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.pass.Boosters;
import com.uxplima.quests.domain.pass.PassProgress;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;

public final class SqlPassStore implements PassStore {

    private static final Pattern COMMA = Pattern.compile(",");

    private final Database database;

    private final Sql sql;

    private final Tables tables;

    public SqlPassStore(Database database, Tables tables) {
        this.database = Objects.requireNonNull(database, "database");
        this.sql = new Sql(database);
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public Optional<PassProgress> find(UUID player, QuestId pass) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(pass, "pass");
        return sql.queryFirst(
                "SELECT season, experience, all_time, claimed_free, claimed_premium FROM " + tables.pass()
                        + " WHERE player = ? AND pass = ?",
                bind -> {
                    bind.setString(1, player.toString());
                    bind.setString(2, pass.value());
                },
                row -> new PassProgress(
                        pass,
                        Math.max(1, row.getInt("season")),
                        row.getInt("experience"),
                        row.getLong("all_time"),
                        numbers(row.getString("claimed_free")),
                        numbers(row.getString("claimed_premium"))));
    }

    @Override
    public void save(UUID player, PassProgress progress) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(progress, "progress");
        String key = player.toString();
        database.inTransaction(tx -> {
            tx.update("DELETE FROM " + tables.pass() + " WHERE player = ? AND pass = ?", bind -> {
                bind.setString(1, key);
                bind.setString(2, progress.pass().value());
            });
            tx.update(
                    "INSERT INTO " + tables.pass()
                            + " (player, pass, season, experience, all_time, claimed_free, claimed_premium)"
                            + " VALUES (?, ?, ?, ?, ?, ?, ?)",
                    bind -> {
                        bind.setString(1, key);
                        bind.setString(2, progress.pass().value());
                        bind.setInt(3, progress.season());
                        bind.setInt(4, progress.experience());
                        bind.setLong(5, progress.allTime());
                        bind.setString(6, written(progress.claimedFree()));
                        bind.setString(7, written(progress.claimedPremium()));
                    });
        });
    }

    @Override
    public List<Standing> top(QuestId pass, int season, int count) {
        Objects.requireNonNull(pass, "pass");
        String column = season <= 0 ? "all_time" : "experience";
        String where = season <= 0 ? "" : " AND season = ?";
        List<Standing> standings = new ArrayList<>();
        sql.query(
                "SELECT player, " + column + " AS amount FROM " + tables.pass() + " WHERE pass = ?" + where + " AND "
                        + column + " > 0 ORDER BY amount DESC, player LIMIT " + Math.max(1, count),
                bind -> {
                    bind.setString(1, pass.value());
                    if (season > 0) {
                        bind.setInt(2, season);
                    }
                },
                row -> {
                    Standing standing = new Standing(UUID.fromString(row.getString("player")), row.getLong("amount"));
                    standings.add(standing);
                    return standing;
                });
        return List.copyOf(standings);
    }

    @Override
    public Boosters boostersFor(UUID player) {
        Objects.requireNonNull(player, "player");
        List<Boosters.Booster> running = new ArrayList<>(read(player).running());
        running.addAll(read(GroupSpec.SHARED).running());
        return new Boosters(running);
    }

    @Override
    public Boosters serverBoosters() {
        return read(GroupSpec.SHARED);
    }

    @Override
    public void addBooster(UUID player, Boosters.Booster booster) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(booster, "booster");
        database.inTransaction(tx ->
                tx.update("INSERT INTO " + tables.booster() + " (player, multiplier, until) VALUES (?, ?, ?)", bind -> {
                    bind.setString(1, player.toString());
                    bind.setDouble(2, booster.multiplier());
                    bind.setLong(3, booster.until().toEpochMilli());
                }));
    }

    @Override
    public void forgetExpiredBoosters() {
        database.inTransaction(tx -> tx.update(
                "DELETE FROM " + tables.booster() + " WHERE until <= ?",
                bind -> bind.setLong(1, System.currentTimeMillis())));
    }

    private Boosters read(UUID player) {
        List<Boosters.Booster> running = new ArrayList<>();
        sql.query(
                "SELECT multiplier, until FROM " + tables.booster() + " WHERE player = ? AND until > ?",
                bind -> {
                    bind.setString(1, player.toString());
                    bind.setLong(2, System.currentTimeMillis());
                },
                row -> {
                    Boosters.Booster booster = new Boosters.Booster(
                            row.getDouble("multiplier"), Instant.ofEpochMilli(row.getLong("until")));
                    running.add(booster);
                    return booster;
                });
        return new Boosters(running);
    }

    private static Set<Integer> numbers(String written) {
        Set<Integer> numbers = new LinkedHashSet<>();
        COMMA.splitAsStream(written)
                .map(String::trim)
                .filter(part -> !part.isEmpty())
                .forEach(part -> numbers.add(Integer.parseInt(part)));
        return numbers;
    }

    private static String written(Set<Integer> numbers) {
        StringBuilder line = new StringBuilder();
        for (Integer number : numbers) {
            if (line.length() > 0) {
                line.append(',');
            }
            line.append(number);
        }
        return line.toString();
    }
}
