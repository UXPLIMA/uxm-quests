package com.uxplima.quests.adapter.outbound.store;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import com.uxplima.quests.application.port.BoardStore;
import com.uxplima.quests.domain.Board;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.storage.sync.DataSynchronizer;

/**
 * The boards a player is working on, held in memory, written off the thread that moved them.
 *
 * <p>This is the answer to the worst defect this estate has found. Every block a player placed used to run a
 * multi statement transaction on the thread that fired the event, so a player mining a vein of coal opened
 * one transaction per block on the region that owns the block. The whole of {@link SqlBoardStore} still does
 * exactly what it did; it is simply never called from an event any more.
 *
 * <p>Three rules make that safe, and each one is a decision:
 *
 * <ul>
 *   <li><b>A read is a snapshot.</b> {@link #ready} says whether a player's boards are in memory. The
 *       progress path asks first and counts nothing for a player who is still loading, because the
 *       alternative is a blocking read on the event thread, which is the defect wearing a different hat. A
 *       player is loaded before they can break a block: the load is handed over the moment they join and the
 *       client is still drawing the terrain.
 *   <li><b>A write is a hand over.</b> {@link #save} puts the board in memory and marks it, and the disk is
 *       reached by an async task. The caller returns in the time of a map write.
 *   <li><b>One writer, newest state.</b> A drain runs alone and always writes what the board is at the
 *       moment it writes it, so two saves for one player cannot reach the database out of order, and a
 *       player who moves forty blocks in a second costs one write and not forty.
 * </ul>
 *
 * <p>A read for a player nobody loaded still falls through to the database. That path is an operator command
 * against an offline player, and it is not on any event.
 */
public final class BufferedBoardStore implements BoardStore {

    private final BoardStore delegate;

    private final Scheduler scheduler;

    private final Map<Key, Board> live = new ConcurrentHashMap<>();

    private final Set<UUID> loaded = ConcurrentHashMap.newKeySet();

    private final Set<Key> dirty = ConcurrentHashMap.newKeySet();

    private final AtomicBoolean draining = new AtomicBoolean();

    private final AtomicBoolean marked = new AtomicBoolean();

    private final Notices notices;

    static final String CHANNEL = "uxmquests:board";

    public BufferedBoardStore(BoardStore delegate, Scheduler scheduler, DataSynchronizer sync, Log log) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.notices = new Notices(sync, CHANNEL, log, this::heard);
    }

    @Override
    public boolean ready(UUID player) {
        return loaded.contains(Objects.requireNonNull(player, "player"));
    }

    public void load(UUID player, Collection<QuestId> groups) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(groups, "groups");
        for (QuestId group : groups) {
            delegate.find(player, group).ifPresent(board -> live.put(new Key(player, group), board));
        }
        loaded.add(player);
    }

    public void unload(UUID player) {
        Objects.requireNonNull(player, "player");
        loaded.remove(player);
        for (Key key : List.copyOf(dirty)) {
            if (key.player().equals(player)) {
                write(key);
            }
        }
        live.keySet().removeIf(key -> key.player().equals(player));
    }

    @Override
    public Optional<Board> find(UUID player, QuestId group) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(group, "group");
        Key key = new Key(player, group);
        Board held = live.get(key);
        if (held != null) {
            return Optional.of(held);
        }
        if (loaded.contains(player)) {
            return Optional.empty();
        }
        Optional<Board> read = delegate.find(player, group);
        read.ifPresent(board -> live.putIfAbsent(key, board));
        return read;
    }

    @Override
    public void save(UUID player, Board board) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(board, "board");
        live.compute(new Key(player, board.group()), (key, held) -> {
            dirty.add(key);
            return board;
        });
        wake();
    }

    @Override
    public void forget(UUID player, QuestId group) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(group, "group");
        Key key = new Key(player, group);
        live.remove(key);
        dirty.remove(key);
        scheduler.async(() -> delegate.forget(player, group));
    }

    @Override
    public void close() {
        flush();
        delegate.close();
    }

    public void flush() {
        marked.set(false);
        for (Key key : List.copyOf(dirty)) {
            write(key);
        }
    }

    public int waiting() {
        return dirty.size();
    }

    private void wake() {
        marked.set(true);
        if (draining.compareAndSet(false, true)) {
            scheduler.async(this::drain);
        }
    }

    private void drain() {
        try {
            while (marked.getAndSet(false)) {
                for (Key key : List.copyOf(dirty)) {
                    write(key);
                }
            }
        } finally {
            draining.set(false);
        }
        if (marked.get() && draining.compareAndSet(false, true)) {
            scheduler.async(this::drain);
        }
    }

    private void write(Key key) {
        dirty.remove(key);
        Board board = live.get(key);
        if (board == null) {
            return;
        }
        try {
            delegate.save(key.player(), board);
        } catch (RuntimeException unwritable) {
            dirty.add(key);
            throw unwritable;
        }
        notices.tell(key.player() + " " + key.group().value());
    }

    private void heard(String message) {
        Key key = keyOf(message);
        if (!loaded.contains(key.player()) || dirty.contains(key)) {
            return;
        }
        Optional<Board> fresh = delegate.find(key.player(), key.group());
        live.compute(key, (ignored, held) -> dirty.contains(key) ? held : fresh.orElse(null));
    }

    private static Key keyOf(String message) {
        int space = message.indexOf(' ');
        return new Key(UUID.fromString(message.substring(0, space)), new QuestId(message.substring(space + 1)));
    }

    public List<String> pending() {
        List<String> rows = new ArrayList<>();
        for (Key key : dirty) {
            rows.add(key.player() + " " + key.group().value());
        }
        return List.copyOf(rows);
    }

    private record Key(UUID player, QuestId group) {}
}
