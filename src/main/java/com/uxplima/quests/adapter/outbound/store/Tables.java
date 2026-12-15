package com.uxplima.quests.adapter.outbound.store;

import java.util.regex.Pattern;

import com.uxplima.uxmlib.storage.sql.StorageSettings;

public record Tables(String prefix) {

    private static final Pattern ALLOWED = Pattern.compile("^[A-Za-z0-9_]{0,32}$");

    public Tables {
        if (prefix == null) {
            throw new IllegalArgumentException("prefix must not be null");
        }
        if (!ALLOWED.matcher(prefix).matches()) {
            throw new IllegalArgumentException("table prefix must match " + ALLOWED.pattern() + ", got: " + prefix);
        }
    }

    public static Tables of(StorageSettings storage) {
        return new Tables(storage.tablePrefix());
    }

    public String board() {
        return prefix + "board";
    }

    public String assignment() {
        return prefix + "assignment";
    }

    public String task() {
        return prefix + "task";
    }

    public String total() {
        return prefix + "total";
    }

    public String contribution() {
        return prefix + "contribution";
    }

    public String pass() {
        return prefix + "pass";
    }

    public String booster() {
        return prefix + "booster";
    }
}
