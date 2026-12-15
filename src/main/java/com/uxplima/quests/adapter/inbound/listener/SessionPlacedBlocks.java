package com.uxplima.quests.adapter.inbound.listener;

import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

import org.bukkit.block.Block;

public final class SessionPlacedBlocks implements PlacedBlocks {

    private record Where(String world, int x, int y, int z) {}

    private final Set<Where> placed = ConcurrentHashMap.newKeySet();

    private final Queue<Where> order = new ConcurrentLinkedQueue<>();

    private final AtomicInteger held = new AtomicInteger();

    private final int cap;

    public SessionPlacedBlocks(int cap) {
        if (cap < 1) {
            throw new IllegalArgumentException("the cap must be at least one block, got: " + cap);
        }
        this.cap = cap;
    }

    @Override
    public boolean placedByAPlayer(Block block) {
        return placed.contains(where(block));
    }

    @Override
    public void remember(Block block) {
        Where where = where(block);
        if (!placed.add(where)) {
            return;
        }
        order.add(where);
        if (held.incrementAndGet() <= cap) {
            return;
        }
        while (held.get() > cap) {
            Where oldest = order.poll();
            if (oldest == null) {
                break;
            }
            placed.remove(oldest);
            held.decrementAndGet();
        }
    }

    @Override
    public void forget(Block block) {
        Where where = where(block);
        if (placed.remove(where)) {
            order.remove(where);
            held.decrementAndGet();
        }
    }

    public int size() {
        return placed.size();
    }

    private static Where where(Block block) {
        Objects.requireNonNull(block, "block");
        return new Where(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
    }
}
