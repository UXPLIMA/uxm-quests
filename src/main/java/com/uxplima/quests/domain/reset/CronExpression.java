package com.uxplima.quests.domain.reset;

import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;

public final class CronExpression {

    private static final String[] MONTHS = {
        "jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec"
    };

    private static final String[] DAYS = {"sun", "mon", "tue", "wed", "thu", "fri", "sat"};

    private static final Pattern SPACES = Pattern.compile("\\s+");

    private static final Pattern COMMA = Pattern.compile(",");

    private static final int SEARCH_DAYS = 366 * 4;

    private final String expression;
    private final BitSet minutes;
    private final BitSet hours;
    private final BitSet daysOfMonth;
    private final BitSet months;
    private final BitSet daysOfWeek;
    private final boolean everyDayOfMonth;
    private final boolean everyDayOfWeek;

    private CronExpression(
            String expression,
            BitSet minutes,
            BitSet hours,
            BitSet daysOfMonth,
            BitSet months,
            BitSet daysOfWeek,
            boolean everyDayOfMonth,
            boolean everyDayOfWeek) {
        this.expression = expression;
        this.minutes = minutes;
        this.hours = hours;
        this.daysOfMonth = daysOfMonth;
        this.months = months;
        this.daysOfWeek = daysOfWeek;
        this.everyDayOfMonth = everyDayOfMonth;
        this.everyDayOfWeek = everyDayOfWeek;
    }

    public static CronExpression parse(String expression) {
        Objects.requireNonNull(expression, "expression");
        String[] fields = SPACES.split(expression.trim(), -1);
        if (fields.length != 5) {
            throw new IllegalArgumentException(
                    "a cron expression has five fields, got " + fields.length + ": " + expression);
        }
        return new CronExpression(
                expression.trim(),
                field(fields[0], 0, 59, null),
                field(fields[1], 0, 23, null),
                field(fields[2], 1, 31, null),
                field(fields[3], 1, 12, MONTHS),
                dayOfWeek(fields[4]),
                "*".equals(fields[2]),
                "*".equals(fields[4]));
    }

    public ZonedDateTime nextFrom(ZonedDateTime from) {
        Objects.requireNonNull(from, "from");
        ZonedDateTime candidate = from.truncatedTo(ChronoUnit.MINUTES);
        if (candidate.isBefore(from)) {
            candidate = candidate.plusMinutes(1);
        }
        ZonedDateTime limit = candidate.plusDays(SEARCH_DAYS);
        while (candidate.isBefore(limit)) {
            if (!months.get(candidate.getMonthValue())) {
                candidate = candidate.plusMonths(1).withDayOfMonth(1).truncatedTo(ChronoUnit.DAYS);
                continue;
            }
            if (!matchesDay(candidate)) {
                candidate = candidate.plusDays(1).truncatedTo(ChronoUnit.DAYS);
                continue;
            }
            if (!hours.get(candidate.getHour())) {
                candidate = candidate.plusHours(1).truncatedTo(ChronoUnit.HOURS);
                continue;
            }
            if (!minutes.get(candidate.getMinute())) {
                candidate = candidate.plusMinutes(1);
                continue;
            }
            return candidate;
        }
        throw new IllegalStateException("the cron expression never fires: " + expression);
    }

    private boolean matchesDay(ZonedDateTime candidate) {
        boolean byMonth = daysOfMonth.get(candidate.getDayOfMonth());
        boolean byWeek = daysOfWeek.get(candidate.getDayOfWeek().getValue() % 7);
        if (everyDayOfMonth) {
            return byWeek;
        }
        if (everyDayOfWeek) {
            return byMonth;
        }
        return byMonth || byWeek;
    }

    @Override
    public String toString() {
        return expression;
    }

    private static BitSet dayOfWeek(String field) {
        BitSet parsed = field(field, 0, 7, DAYS);
        if (parsed.get(7)) {
            parsed.set(0);
            parsed.clear(7);
        }
        return parsed;
    }

    private static BitSet field(String field, int least, int most, String @Nullable [] names) {
        BitSet values = new BitSet(most + 1);
        for (String part : COMMA.split(field, -1)) {
            range(values, part.trim(), least, most, names);
        }
        if (values.isEmpty()) {
            throw new IllegalArgumentException("the field matches nothing: " + field);
        }
        return values;
    }

    private static void range(BitSet values, String part, int least, int most, String @Nullable [] names) {
        int step = 1;
        String body = part;
        int slash = part.indexOf('/');
        if (slash >= 0) {
            body = part.substring(0, slash);
            step = number(part.substring(slash + 1), null);
            if (step < 1) {
                throw new IllegalArgumentException("a step must be at least one: " + part);
            }
        }

        int from;
        int to;
        if ("*".equals(body)) {
            from = least;
            to = most;
        } else {
            int hyphen = body.indexOf('-', 1);
            from = number(hyphen < 0 ? body : body.substring(0, hyphen), names);
            to = hyphen < 0 ? (slash < 0 ? from : most) : number(body.substring(hyphen + 1), names);
        }
        if (from < least || to > most || to < from) {
            throw new IllegalArgumentException("the value is outside " + least + " to " + most + ": " + part);
        }
        for (int value = from; value <= to; value += step) {
            values.set(value);
        }
    }

    private static int number(String text, String @Nullable [] names) {
        String value = text.trim();
        if (names != null) {
            List<String> known = new ArrayList<>(List.of(names));
            int index = known.indexOf(value.toLowerCase(Locale.ROOT));
            if (index >= 0) {
                return names == MONTHS ? index + 1 : index;
            }
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException notANumber) {
            throw new IllegalArgumentException("not a number this field understands: " + text, notANumber);
        }
    }
}
