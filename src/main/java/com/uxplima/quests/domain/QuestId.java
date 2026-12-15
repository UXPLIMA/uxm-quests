package com.uxplima.quests.domain;

import java.util.Locale;
import java.util.regex.Pattern;

public record QuestId(String value) {

    private static final Pattern ALLOWED = Pattern.compile("^[a-z0-9_-]{1,48}$");

    public QuestId {
        if (value == null) {
            throw new IllegalArgumentException("value must not be null");
        }
        value = value.toLowerCase(Locale.ROOT);
        if (!ALLOWED.matcher(value).matches()) {
            throw new IllegalArgumentException("id must match " + ALLOWED.pattern() + ", got: " + value);
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
