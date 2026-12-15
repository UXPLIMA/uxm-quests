package com.uxplima.quests.domain.feedback;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public enum Channel {
    TITLE,
    SUBTITLE,
    ACTION_BAR,
    BOSS_BAR,
    TOAST,
    CHAT,
    SOUND;

    public String key() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public String pathAt(Feedback.Moment moment) {
        Objects.requireNonNull(moment, "moment");
        return "feedback." + moment.key() + "." + key();
    }

    public static Optional<Channel> named(String written) {
        Objects.requireNonNull(written, "written");
        for (Channel channel : values()) {
            if (channel.key().equalsIgnoreCase(written.trim())) {
                return Optional.of(channel);
            }
        }
        return Optional.empty();
    }
}
