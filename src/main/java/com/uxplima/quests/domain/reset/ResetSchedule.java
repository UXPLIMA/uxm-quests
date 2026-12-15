package com.uxplima.quests.domain.reset;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Objects;

public sealed interface ResetSchedule {

    Instant nextAfter(Instant anchor);

    default boolean due(Instant anchor, Instant now) {
        return !now.isBefore(nextAfter(anchor));
    }

    record WallClock(LocalTime at, ZoneId zone) implements ResetSchedule {

        public WallClock {
            Objects.requireNonNull(at, "at");
            Objects.requireNonNull(zone, "zone");
        }

        @Override
        public Instant nextAfter(Instant anchor) {
            Objects.requireNonNull(anchor, "anchor");
            ZonedDateTime from = anchor.atZone(zone);
            ZonedDateTime today = from.toLocalDate().atTime(at).atZone(zone);
            return today.toInstant().isAfter(anchor)
                    ? today.toInstant()
                    : from.toLocalDate().plusDays(1).atTime(at).atZone(zone).toInstant();
        }
    }

    record Rolling(Duration every) implements ResetSchedule {

        public Rolling {
            Objects.requireNonNull(every, "every");
            if (every.isZero() || every.isNegative()) {
                throw new IllegalArgumentException("every must be above zero, got: " + every);
            }
        }

        @Override
        public Instant nextAfter(Instant anchor) {
            Objects.requireNonNull(anchor, "anchor");
            return anchor.plus(every);
        }
    }

    record Never() implements ResetSchedule {

        @Override
        public Instant nextAfter(Instant anchor) {
            Objects.requireNonNull(anchor, "anchor");
            return Instant.MAX;
        }

        @Override
        public boolean due(Instant anchor, Instant now) {
            Objects.requireNonNull(anchor, "anchor");
            Objects.requireNonNull(now, "now");
            return false;
        }
    }

    record Cron(CronExpression expression, ZoneId zone) implements ResetSchedule {

        public Cron {
            Objects.requireNonNull(expression, "expression");
            Objects.requireNonNull(zone, "zone");
        }

        public static Cron of(String expression, ZoneId zone) {
            return new Cron(CronExpression.parse(expression), zone);
        }

        @Override
        public Instant nextAfter(Instant anchor) {
            Objects.requireNonNull(anchor, "anchor");
            return expression.nextFrom(anchor.atZone(zone).plusMinutes(1)).toInstant();
        }
    }
}
