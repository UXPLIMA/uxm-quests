package com.uxplima.quests.domain.reward;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.random.RandomGenerator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record Reward(List<String> lines) {

    private static final Pattern SPAN = Pattern.compile("\\{(\\d+)-(\\d+)}");

    public Reward {
        lines = List.copyOf(Objects.requireNonNull(lines, "lines"));
    }

    public static Reward nothing() {
        return new Reward(List.of());
    }

    public boolean empty() {
        return lines.isEmpty();
    }

    public List<String> resolve(RandomGenerator random) {
        Objects.requireNonNull(random, "random");
        Map<String, String> drawn = new LinkedHashMap<>();
        List<String> paid = new ArrayList<>(lines.size());
        for (String line : lines) {
            paid.add(draw(line, drawn, random));
        }
        return List.copyOf(paid);
    }

    private static String draw(String line, Map<String, String> drawn, RandomGenerator random) {
        Matcher matcher = SPAN.matcher(line);
        StringBuilder written = new StringBuilder();
        while (matcher.find()) {
            String span = matcher.group();
            String value = drawn.computeIfAbsent(span, key -> String.valueOf(between(matcher, random)));
            matcher.appendReplacement(written, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(written);
        return written.toString();
    }

    private static int between(Matcher matcher, RandomGenerator random) {
        int first = Integer.parseInt(matcher.group(1));
        int second = Integer.parseInt(matcher.group(2));
        int least = Math.min(first, second);
        int most = Math.max(first, second);
        return least == most ? least : random.nextInt(least, most + 1);
    }
}
