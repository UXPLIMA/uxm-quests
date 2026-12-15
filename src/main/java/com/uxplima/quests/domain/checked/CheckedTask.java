package com.uxplima.quests.domain.checked;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.quests.domain.TaskSpec;

public sealed interface CheckedTask {

    String RADIUS = "radius";

    record Holding(List<String> items) implements CheckedTask {

        public Holding {
            items = List.copyOf(Objects.requireNonNull(items, "items"));
        }
    }

    record Standing(String world, double x, double y, double z, double radius, boolean away) implements CheckedTask {

        public Standing {
            Objects.requireNonNull(world, "world");
            if (radius <= 0) {
                throw new IllegalArgumentException("a radius must be above zero, got: " + radius);
            }
        }

        public boolean satisfiedBy(Optional<Spot> spot) {
            Objects.requireNonNull(spot, "spot");
            if (spot.isEmpty()) {
                return false;
            }
            boolean inside = spot.get().distanceTo(world, x, y, z) <= radius;
            return away != inside;
        }
    }

    record Permitted(String node) implements CheckedTask {

        public Permitted {
            Objects.requireNonNull(node, "node");
        }
    }

    record Placeholder(String text, Comparison operator, String wanted) implements CheckedTask {

        public Placeholder {
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(operator, "operator");
            Objects.requireNonNull(wanted, "wanted");
        }

        public boolean satisfiedBy(String read) {
            return operator.holds(Objects.requireNonNull(read, "read"), wanted);
        }
    }

    enum Comparison {
        EQUALS,
        CONTAINS,
        STARTS_WITH,
        ABOVE,
        BELOW;

        public boolean holds(String read, String wanted) {
            return switch (this) {
                case EQUALS -> read.equalsIgnoreCase(wanted);
                case CONTAINS -> read.toLowerCase(Locale.ROOT).contains(wanted.toLowerCase(Locale.ROOT));
                case STARTS_WITH -> read.toLowerCase(Locale.ROOT).startsWith(wanted.toLowerCase(Locale.ROOT));
                case ABOVE -> compare(read, wanted) > 0;
                case BELOW -> compare(read, wanted) < 0;
            };
        }

        private static int compare(String read, String wanted) {
            try {
                return Double.compare(Double.parseDouble(read.trim()), Double.parseDouble(wanted.trim()));
            } catch (NumberFormatException notANumber) {
                return 0;
            }
        }
    }

    String GET = "get";

    String LOCATION = "location";

    String PERMISSION = "player-permission";

    String PLACEHOLDER = "placeholder";

    static Optional<CheckedTask> of(TaskSpec task) {
        Objects.requireNonNull(task, "task");
        try {
            return read(task);
        } catch (RuntimeException unreadable) {
            return Optional.empty();
        }
    }

    private static Optional<CheckedTask> read(TaskSpec task) {
        return switch (task.type()) {
            case GET -> Optional.of(new Holding(task.option("item")));
            case LOCATION ->
                Optional.of(new Standing(
                        first(task, "world"),
                        number(task, "x"),
                        number(task, "y"),
                        number(task, "z"),
                        number(task, RADIUS),
                        "TRUE".equalsIgnoreCase(first(task, "away"))));
            case PERMISSION -> Optional.of(new Permitted(first(task, "permission")));
            case PLACEHOLDER ->
                Optional.of(new Placeholder(
                        first(task, "placeholder"), comparison(first(task, "operator")), first(task, "value")));
            default -> Optional.empty();
        };
    }

    private static Comparison comparison(String written) {
        if (written.isEmpty()) {
            return Comparison.EQUALS;
        }
        return Comparison.valueOf(written.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
    }

    private static String first(TaskSpec task, String option) {
        List<String> values = task.option(option);
        return values.isEmpty() ? "" : values.get(0);
    }

    private static double number(TaskSpec task, String option) {
        return Double.parseDouble(first(task, option));
    }
}
