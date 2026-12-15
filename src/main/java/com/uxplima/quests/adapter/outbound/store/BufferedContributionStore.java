package com.uxplima.quests.adapter.outbound.store;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import com.uxplima.quests.application.port.ContributionStore;
import com.uxplima.quests.domain.Contributions;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.storage.sync.DataSynchronizer;

public final class BufferedContributionStore implements ContributionStore {

    private final ContributionStore delegate;

    private final Scheduler scheduler;

    private final Map<Key, Map<UUID, Integer>> mirror = new ConcurrentHashMap<>();

    private final Set<QuestId> loaded = ConcurrentHashMap.newKeySet();

    private final Queue<Change> pending = new ConcurrentLinkedQueue<>();

    private final AtomicBoolean draining = new AtomicBoolean();

    private final AtomicLong landed = new AtomicLong();

    private final Notices notices;

    static final String CHANNEL = "uxmquests:contribution";

    public BufferedContributionStore(ContributionStore delegate, Scheduler scheduler, DataSynchronizer sync, Log log) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.notices = new Notices(sync, CHANNEL, log, this::heard);
    }

    public void load(QuestId group) {
        loaded.add(Objects.requireNonNull(group, "group"));
    }

    @Override
    public Contributions find(QuestId group, QuestId quest) {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(quest, "quest");
        Map<UUID, Integer> held = mirror.get(new Key(group, quest));
        if (held != null) {
            return new Contributions(new LinkedHashMap<>(held));
        }
        if (loaded.contains(group)) {
            return Contributions.none();
        }
        Contributions read = delegate.find(group, quest);
        mirror.putIfAbsent(new Key(group, quest), new ConcurrentHashMap<>(read.amounts()));
        return read;
    }

    @Override
    public void add(QuestId group, QuestId quest, UUID player, int amount) {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(quest, "quest");
        Objects.requireNonNull(player, "player");
        if (amount <= 0) {
            return;
        }
        mirror.compute(new Key(group, quest), (key, held) -> {
            Map<UUID, Integer> counts = held == null ? new ConcurrentHashMap<>() : held;
            counts.merge(player, amount, Integer::sum);
            pending.add(new Change(group, quest, player, amount));
            return counts;
        });
        wake();
    }

    @Override
    public void clear(QuestId group) {
        Objects.requireNonNull(group, "group");
        mirror.keySet().removeIf(key -> key.group().equals(group));
        loaded.add(group);
        pending.removeIf(change -> change.group().equals(group));
        scheduler.async(() -> delegate.clear(group));
    }

    public void flush() {
        replay();
    }

    private void wake() {
        if (draining.compareAndSet(false, true)) {
            scheduler.async(this::drain);
        }
    }

    private void drain() {
        try {
            replay();
        } finally {
            draining.set(false);
        }
        if (!pending.isEmpty() && draining.compareAndSet(false, true)) {
            scheduler.async(this::drain);
        }
    }

    private void replay() {
        Set<Key> moved = new LinkedHashSet<>();
        try {
            Change change;
            while ((change = pending.peek()) != null) {
                delegate.add(change.group(), change.quest(), change.player(), change.amount());
                pending.remove(change);
                landed.incrementAndGet();
                moved.add(new Key(change.group(), change.quest()));
            }
        } finally {
            moved.forEach(
                    key -> notices.tell(key.group().value() + " " + key.quest().value()));
        }
    }

    private void heard(String message) {
        int space = message.indexOf(' ');
        Key key = new Key(new QuestId(message.substring(0, space)), new QuestId(message.substring(space + 1)));
        if (!loaded.contains(key.group())) {
            return;
        }
        long before = landed.get();
        Contributions stored = delegate.find(key.group(), key.quest());
        mirror.compute(key, (ignored, held) -> {
            if (landed.get() != before && held != null) {
                return held;
            }
            Map<UUID, Integer> counts = new ConcurrentHashMap<>(stored.amounts());
            for (Change waiting : pending) {
                if (waiting.group().equals(key.group()) && waiting.quest().equals(key.quest())) {
                    counts.merge(waiting.player(), waiting.amount(), Integer::sum);
                }
            }
            return counts;
        });
    }

    private record Key(QuestId group, QuestId quest) {}

    private record Change(QuestId group, QuestId quest, UUID player, int amount) {}
}
