package com.uxplima.quests.adapter.outbound;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import com.uxplima.quests.domain.feedback.Channel;
import com.uxplima.quests.domain.feedback.Feedback;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;

public final class FeedbackNodes {

    private static final String ENABLED = "enabled";

    private static final int SHIPPED_FADE_IN = 10;

    private static final int SHIPPED_STAY = 40;
    private static final int SHIPPED_FADE_OUT = 10;

    private static final String SHIPPED_COLOUR = "BLUE";
    private static final String SHIPPED_STYLE = "SEGMENTED_10";
    private static final int SHIPPED_BAR_SECONDS = 5;

    private static final String SHIPPED_SOUND = "block.note_block.pling";
    private static final double SHIPPED_VOLUME = 0.6d;
    private static final double SHIPPED_PITCH = 1.5d;

    private FeedbackNodes() {}

    public static Feedback read(ConfigurationNode node) {
        Objects.requireNonNull(node, "node");
        if (node.virtual() || !node.isMap()) {
            return Feedback.none();
        }
        Map<Feedback.Moment, List<String>> events = new EnumMap<>(Feedback.Moment.class);
        for (Feedback.Moment moment : Feedback.Moment.values()) {
            ConfigurationNode at = node.node(moment.key());
            if (!at.virtual()) {
                events.put(moment, lines(at, moment));
            }
        }
        return new Feedback(events);
    }

    private static List<String> lines(ConfigurationNode node, Feedback.Moment moment) {
        if (node.isList()) {
            return written(node);
        }
        return node.isMap() ? folded(node, moment) : List.of();
    }

    private static List<String> written(ConfigurationNode node) {
        try {
            return List.copyOf(node.getList(String.class, List.of()));
        } catch (ConfigurateException unreadable) {
            return List.of();
        }
    }

    private static List<String> folded(ConfigurationNode node, Feedback.Moment moment) {
        List<String> lines = new ArrayList<>();
        boolean big = enabled(node.node(Channel.TITLE.key()));
        boolean small = enabled(node.node(Channel.SUBTITLE.key()));
        if (big || small) {
            lines.add(title(node.node(Channel.TITLE.key()), moment, big, small));
        }
        if (enabled(node.node(Channel.ACTION_BAR.key()))) {
            lines.add("[actionbar] @" + Channel.ACTION_BAR.pathAt(moment));
        }
        if (enabled(node.node(Channel.BOSS_BAR.key()))) {
            lines.add(bar(node.node(Channel.BOSS_BAR.key()), moment));
        }
        if (enabled(node.node(Channel.TOAST.key()))) {
            lines.add("[toast] @" + Channel.TOAST.pathAt(moment));
        }
        if (enabled(node.node(Channel.CHAT.key()))) {
            lines.add("[message] @" + Channel.CHAT.pathAt(moment));
        }
        if (enabled(node.node(Channel.SOUND.key()))) {
            lines.add(sound(node.node(Channel.SOUND.key())));
        }
        return List.copyOf(lines);
    }

    private static boolean enabled(ConfigurationNode node) {
        if (node.virtual()) {
            return false;
        }
        return node.isMap() ? node.node(ENABLED).getBoolean(false) : node.getBoolean(false);
    }

    private static String title(ConfigurationNode node, Feedback.Moment moment, boolean big, boolean small) {
        String head = big ? "@" + Channel.TITLE.pathAt(moment) : "";
        String under = small ? "@" + Channel.SUBTITLE.pathAt(moment) : "";
        return "[subtitle] " + head + " | " + under + " "
                + seconds(node, "fade-in", SHIPPED_FADE_IN) + " "
                + seconds(node, "stay", SHIPPED_STAY) + " "
                + seconds(node, "fade-out", SHIPPED_FADE_OUT);
    }

    private static String bar(ConfigurationNode node, Feedback.Moment moment) {
        int stay = node.isMap() ? Math.max(1, node.node("seconds").getInt(SHIPPED_BAR_SECONDS)) : SHIPPED_BAR_SECONDS;
        String colour = node.isMap() ? node.node("colour").getString(SHIPPED_COLOUR) : SHIPPED_COLOUR;
        String style = node.isMap() ? node.node("style").getString(SHIPPED_STYLE) : SHIPPED_STYLE;
        return "[questbar] " + stay + " " + colour + " " + style + " | @" + Channel.BOSS_BAR.pathAt(moment);
    }

    private static String sound(ConfigurationNode node) {
        if (!node.isMap()) {
            return "[sound] " + SHIPPED_SOUND + " " + SHIPPED_VOLUME + " " + SHIPPED_PITCH;
        }
        return "[sound] " + node.node("key").getString(SHIPPED_SOUND) + " "
                + node.node("volume").getDouble(SHIPPED_VOLUME) + " "
                + node.node("pitch").getDouble(SHIPPED_PITCH);
    }

    private static String seconds(ConfigurationNode node, String name, int shippedTicks) {
        int ticks = node.isMap() ? Math.max(0, node.node(name).getInt(shippedTicks)) : shippedTicks;
        double value = ticks / 20.0d;
        return value == Math.rint(value) ? String.valueOf((long) value) : String.format(Locale.ROOT, "%.2f", value);
    }
}
