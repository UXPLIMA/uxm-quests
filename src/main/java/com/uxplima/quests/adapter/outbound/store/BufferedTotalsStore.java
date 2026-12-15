package com.uxplima.quests.adapter.outbound.store;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import com.uxplima.quests.application.port.TotalsStore;
import com.uxplima.quests.domain.Totals;
import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.storage.sync.DataSynchronizer;

public final class BufferedTotalsStore implements TotalsStore {

    private final TotalsStore delegate;

    private final Scheduler scheduler;

    private final Map<UUID, Totals> live = new ConcurrentHashMap<>();

    private final Set<UUID> loaded = ConcurrentHashMap.newKeySet();

    private final Set<UUID> dirty = ConcurrentHashMap.newKeySet();

    private final AtomicBoolean draining = new AtomicBoolean();

    private final AtomicBoolean marked = new AtomicBoolean();

    private final Notices notices;

    static final String CHANNEL = "uxmquests:totals";

    public BufferedTotalsStore(TotalsStore delegate, Scheduler scheduler, DataSynchronizer sync, Log log) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.notices = new Notices(sync, CHANNEL, log, this::heard);
    }

    public void load(UUID player) {
        Objects.requireNonNull(player, "player");
        live.put(player, delegate.find(player));
        loaded.add(player);
    }

    public void unload(UUID player) {
        Objects.requireNonNull(player, "player");
        loaded.remove(player);
        write(player);
        live.remove(player);
    }

    @Override
    public boolean ready(UUID player) {
        return loaded.contains(Objects.requireNonNull(player, "player"));
    }

    @Override
    public Totals find(UUID player) {
        Objects.requireNonNull(player, "player");
        Totals held = live.get(player);
        if (held != null) {
            return held;
        }
        Totals read = delegate.find(player);
        live.putIfAbsent(player, read);
        return read;
    }

    @Override
    public void save(UUID player, Totals totals) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(totals, "totals");
        live.compute(player, (key, held) -> {
            dirty.add(key);
            return totals;
        });
        wake();
    }

    @Override
    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        live.remove(player);
        dirty.remove(player);
        scheduler.async(() -> delegate.forget(player));
    }

    public void flush() {
        marked.set(false);
        for (UUID player : List.copyOf(dirty)) {
            write(player);
        }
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
                for (UUID player : List.copyOf(dirty)) {
                    write(player);
                }
            }
        } finally {
            draining.set(false);
        }
        if (marked.get() && draining.compareAndSet(false, true)) {
            scheduler.async(this::drain);
        }
    }

    private void write(UUID player) {
        if (!dirty.remove(player)) {
            return;
        }
        Totals totals = live.get(player);
        if (totals == null) {
            return;
        }
        try {
            delegate.save(player, totals);
        } catch (RuntimeException unwritable) {
            dirty.add(player);
            throw unwritable;
        }
        notices.tell(player.toString());
    }

    private void heard(String message) {
        UUID player = UUID.fromString(message);
        if (!loaded.contains(player) || dirty.contains(player)) {
            return;
        }
        Totals fresh = delegate.find(player);
        live.compute(player, (key, held) -> dirty.contains(key) ? held : fresh);
    }
}
