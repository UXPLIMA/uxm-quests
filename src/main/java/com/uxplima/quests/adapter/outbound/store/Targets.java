package com.uxplima.quests.adapter.outbound.store;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

final class Targets {

    private static final char PAIRS = ';';

    private static final char VALUE = '=';

    private static final char ESCAPE = '%';

    private Targets() {}

    static String write(Map<String, String> targets) {
        Objects.requireNonNull(targets, "targets");
        StringBuilder written = new StringBuilder();
        targets.forEach((name, value) -> {
            if (written.length() > 0) {
                written.append(PAIRS);
            }
            written.append(escape(name)).append(VALUE).append(escape(value));
        });
        return written.toString();
    }

    static Map<String, String> read(String column) {
        Objects.requireNonNull(column, "column");
        Map<String, String> targets = new LinkedHashMap<>();
        if (column.isEmpty()) {
            return targets;
        }
        for (String pair : split(column, PAIRS)) {
            int split = indexOf(pair, VALUE);
            if (split < 0) {
                continue;
            }
            targets.put(unescape(pair.substring(0, split)), unescape(pair.substring(split + 1)));
        }
        return targets;
    }

    private static java.util.List<String> split(String text, char separator) {
        java.util.List<String> parts = new java.util.ArrayList<>();
        StringBuilder part = new StringBuilder();
        boolean escaped = false;
        for (int index = 0; index < text.length(); index++) {
            char letter = text.charAt(index);
            if (escaped) {
                part.append(ESCAPE).append(letter);
                escaped = false;
                continue;
            }
            if (letter == ESCAPE) {
                escaped = true;
                continue;
            }
            if (letter == separator) {
                parts.add(part.toString());
                part.setLength(0);
                continue;
            }
            part.append(letter);
        }
        if (escaped) {
            part.append(ESCAPE);
        }
        parts.add(part.toString());
        return parts;
    }

    private static int indexOf(String text, char wanted) {
        boolean escaped = false;
        for (int index = 0; index < text.length(); index++) {
            char letter = text.charAt(index);
            if (escaped) {
                escaped = false;
                continue;
            }
            if (letter == ESCAPE) {
                escaped = true;
                continue;
            }
            if (letter == wanted) {
                return index;
            }
        }
        return -1;
    }

    private static String escape(String text) {
        StringBuilder written = new StringBuilder(text.length());
        for (int index = 0; index < text.length(); index++) {
            char letter = text.charAt(index);
            if (letter == ESCAPE || letter == PAIRS || letter == VALUE) {
                written.append(ESCAPE);
            }
            written.append(letter);
        }
        return written.toString();
    }

    private static String unescape(String text) {
        StringBuilder written = new StringBuilder(text.length());
        for (int index = 0; index < text.length(); index++) {
            char letter = text.charAt(index);
            if (letter == ESCAPE && index + 1 < text.length()) {
                written.append(text.charAt(++index));
                continue;
            }
            written.append(letter);
        }
        return written.toString();
    }
}
