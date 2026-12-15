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

import com.uxplima.quests.application.port.PassStore;
import com.uxplima.quests.domain.GroupSpec;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.pass.Boosters;
import com.uxplima.quests.domain.pass.PassProgress;
import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.storage.sync.DataSynchronizer;

public final class BufferedPassStore implements PassStore {

    private final PassStore delegate;

    private final Scheduler scheduler;

    private final Map<Key, PassProgress> live = new ConcurrentHashMap<>();

    private final Map<UUID, Boosters> boosters = new ConcurrentHashMap<>();

    private final Set<UUID> loaded = ConcurrentHashMap.newKeySet();

    private final Set<Key> dirty = ConcurrentHashMap.newKeySet();

    private final AtomicBoolean draining = new AtomicBoolean();

    private final AtomicBoolean marked = new AtomicBoolean();

    private final Notices notices;

    static final String CHANNEL = "uxmquests:pass";

    public BufferedPassStore(PassStore delegate, Scheduler scheduler, DataSynchronizer sync, Log log) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.notices = new Notices(sync, CHANNEL, log, this::heard);
    }

    public void load(UUID player, Collection<QuestId> passes) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(passes, "passes");
        for (QuestId pass : passes) {
            delegate.find(player, pass).ifPresent(found -> live.put(new Key(player, pass), found));
        }
        boosters.put(player, delegate.boostersFor(player));
        loaded.add(player);
    }

    public void loadServerBoosters() {
        boosters.put(GroupSpec.SHARED, delegate.serverBoosters());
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
        boosters.remove(player);
    }

    @Override
    public boolean ready(UUID player) {
        return loaded.contains(Objects.requireNonNull(player, "player"));
    }

    @Override
    public Optional<PassProgress> find(UUID player, QuestId pass) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(pass, "pass");
        Key key = new Key(player, pass);
        PassProgress held = live.get(key);
        if (held != null) {
            return Optional.of(held);
        }
        if (loaded.contains(player)) {
            return Optional.empty();
        }
        Optional<PassProgress> read = delegate.find(player, pass);
        read.ifPresent(found -> live.putIfAbsent(key, found));
        return read;
    }

    @Override
    public void save(UUID player, PassProgress progress) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(progress, "progress");
        live.compute(new Key(player, progress.pass()), (key, held) -> {
            dirty.add(key);
            return progress;
        });
        wake();
    }

    @Override
    public List<Standing> top(QuestId pass, int season, int count) {
        flush();
        return delegate.top(pass, season, count);
    }

    @Override
    public Boosters boostersFor(UUID player) {
        Objects.requireNonNull(player, "player");
        List<Boosters.Booster> running =
                new ArrayList<>(boosters.getOrDefault(player, Boosters.none()).running());
        running.addAll(boosters.getOrDefault(GroupSpec.SHARED, Boosters.none()).running());
        return new Boosters(running);
    }

    @Override
    public Boosters serverBoosters() {
        return boosters.getOrDefault(GroupSpec.SHARED, Boosters.none());
    }

    @Override
    public void addBooster(UUID player, Boosters.Booster booster) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(booster, "booster");
        boosters.compute(player, (key, held) -> {
            List<Boosters.Booster> running = new ArrayList<>(held == null ? List.of() : held.running());
            running.add(booster);
            return new Boosters(running);
        });
        scheduler.async(() -> delegate.addBooster(player, booster));
    }

    @Override
    public void forgetExpiredBoosters() {
        scheduler.async(delegate::forgetExpiredBoosters);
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
        if (!dirty.remove(key)) {
            return;
        }
        PassProgress progress = live.get(key);
        if (progress == null) {
            return;
        }
        try {
            delegate.save(key.player(), progress);
        } catch (RuntimeException unwritable) {
            dirty.add(key);
            throw unwritable;
        }
        notices.tell(key.player() + " " + key.pass().value());
    }

    private void heard(String message) {
        int space = message.indexOf(' ');
        Key key = new Key(UUID.fromString(message.substring(0, space)), new QuestId(message.substring(space + 1)));
        if (!loaded.contains(key.player()) || dirty.contains(key)) {
            return;
        }
        Optional<PassProgress> fresh = delegate.find(key.player(), key.pass());
        live.compute(key, (ignored, held) -> dirty.contains(key) ? held : fresh.orElse(null));
    }

    private record Key(UUID player, QuestId pass) {}
}
