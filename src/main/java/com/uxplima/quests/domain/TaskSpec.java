package com.uxplima.quests.domain;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.random.RandomGenerator;

import com.uxplima.quests.domain.event.Occurrence;

public record TaskSpec(
        QuestId id, String type, AmountRange amount, Map<String, TaskOption> options, String description) {

    public TaskSpec(QuestId id, String type, AmountRange amount, Map<String, TaskOption> options) {
        this(id, type, amount, options, "");
    }

    public static final String REVERSE = "reverse";

    public TaskSpec {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(type, "type");
        type = type.trim().toLowerCase(Locale.ROOT);
        if (type.isEmpty()) {
            throw new IllegalArgumentException("a task must name a type: " + id);
        }
        options = Map.copyOf(Objects.requireNonNull(options, "options"));
        description = Objects.requireNonNull(description, "description").trim();
    }

    public boolean describes() {
        return !description.isEmpty();
    }

    public static TaskSpec of(QuestId id, String type, AmountRange amount) {
        return new TaskSpec(id, type, amount, Map.of());
    }

    public boolean reversing() {
        return option(REVERSE).contains("TRUE");
    }

    public List<String> option(String name) {
        TaskOption held = options.get(Objects.requireNonNull(name, "name"));
        return held == null ? List.of() : held.values();
    }

    public boolean accepts(Occurrence occurrence, Map<String, String> drawn) {
        Objects.requireNonNull(occurrence, "occurrence");
        Objects.requireNonNull(drawn, "drawn");
        if (!type.equals(occurrence.type())) {
            return false;
        }
        if (occurrence.amount() < 0 && !reversing()) {
            return false;
        }
        for (Map.Entry<String, String> fact : occurrence.facts().entrySet()) {
            if (!accepts(fact.getKey(), fact.getValue(), drawn)) {
                return false;
            }
        }
        return true;
    }

    private boolean accepts(String name, String value, Map<String, String> drawn) {
        String target = drawn.get(name);
        if (target != null) {
            return target.equals(value);
        }
        TaskOption option = options.get(name);
        return option == null || option.drawn() || option.values().contains(value);
    }

    public TaskState resolve(RandomGenerator random) {
        Objects.requireNonNull(random, "random");
        Map<String, String> targets = new LinkedHashMap<>();
        for (Map.Entry<String, TaskOption> entry : options.entrySet()) {
            TaskOption option = entry.getValue();
            if (option.drawn()) {
                targets.put(entry.getKey(), option.resolve(random).get(0));
            }
        }
        return new TaskState(id, TaskProgress.none(amount.draw(random)), targets);
    }
}
