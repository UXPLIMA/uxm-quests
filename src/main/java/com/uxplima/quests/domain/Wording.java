package com.uxplima.quests.domain;

import java.util.Objects;

public record Wording(String name, String description) {

    public Wording {
        name = Objects.requireNonNull(name, "name").trim();
        description = Objects.requireNonNull(description, "description").trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("a quest is called by its id when it has no name of its own");
        }
    }

    public static Wording of(QuestId id) {
        Objects.requireNonNull(id, "id");
        return new Wording(id.value(), "");
    }

    public boolean hasDescription() {
        return !description.isEmpty();
    }
}
