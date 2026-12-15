package com.uxplima.quests.adapter.inbound.listener;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import org.bukkit.Server;
import org.bukkit.plugin.RegisteredServiceProvider;

import com.uxplima.quests.application.port.Progress;
import com.uxplima.quests.domain.event.Occurrence;
import org.jspecify.annotations.Nullable;

public final class ShopObjectives implements Consumer<Map<String, String>> {

    public static final String SUBSCRIPTION = "uxmshop:subscribe";

    public static final String SINK = "uxmquests:shop-sink";

    private static final String PLAYER = "player";

    private static final String ACTION = "action";

    private final Progress progress;

    private ShopObjectives(Progress progress) {
        this.progress = progress;
    }

    @SuppressWarnings("rawtypes")
    public static Optional<ShopObjectives> subscribe(Server server, Progress progress) {
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(progress, "progress");
        for (RegisteredServiceProvider<Consumer> registered :
                server.getServicesManager().getRegistrations(Consumer.class)) {
            Consumer<?> provider = registered.getProvider();
            if (!SUBSCRIPTION.equals(String.valueOf(provider))) {
                continue;
            }
            ShopObjectives sink = new ShopObjectives(progress);
            @SuppressWarnings("unchecked")
            Consumer<Object> point = (Consumer<Object>) provider;
            point.accept(sink);
            return Optional.of(sink);
        }
        return Optional.empty();
    }

    @Override
    public void accept(@Nullable Map<String, String> row) {
        if (row == null) {
            return;
        }
        UUID player = playerIn(row);
        String action = row.getOrDefault(ACTION, "");
        if (player == null) {
            return;
        }
        String type =
                switch (action.toLowerCase(Locale.ROOT)) {
                    case "buy" -> Objectives.SHOP_BUY;
                    case "sell" -> Objectives.SHOP_SELL;
                    default -> "";
                };
        if (type.isEmpty()) {
            return;
        }
        Map<String, String> facts = new LinkedHashMap<>();
        facts.put("item", row.getOrDefault("item", ""));
        facts.put("shop", row.getOrDefault("shop", ""));
        progress.record(player, new Occurrence(type, facts, amountIn(row)));
    }

    @Override
    public String toString() {
        return SINK;
    }

    private static @Nullable UUID playerIn(Map<String, String> row) {
        try {
            return UUID.fromString(row.getOrDefault(PLAYER, ""));
        } catch (IllegalArgumentException notAUuid) {
            return null;
        }
    }

    private static int amountIn(Map<String, String> row) {
        try {
            return Math.max(1, Integer.parseInt(row.getOrDefault("amount", "1").trim()));
        } catch (NumberFormatException notANumber) {
            return 1;
        }
    }
}
