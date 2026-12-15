package com.uxplima.quests.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;

import com.uxplima.quests.domain.reset.CronExpression;
import org.junit.jupiter.api.Test;

class CronExpressionTest {

    private static ZonedDateTime at(String text) {
        return ZonedDateTime.parse(text + "Z").withZoneSameInstant(ZoneOffset.UTC);
    }

    private static ZonedDateTime next(String cron, String from) {
        return CronExpression.parse(cron).nextFrom(at(from));
    }

    @Test
    void aDailyResetFiresAtItsTimeTheSameDayOrTheNext() {
        assertThat(next("0 4 * * *", "2026-10-28T03:59:00")).isEqualTo(at("2026-10-28T04:00:00"));
        assertThat(next("0 4 * * *", "2026-10-28T04:00:00")).isEqualTo(at("2026-10-28T04:00:00"));
        assertThat(next("0 4 * * *", "2026-10-28T04:00:30")).isEqualTo(at("2026-10-29T04:00:00"));
    }

    @Test
    void aWeeklyResetFindsItsDayByNameOrNumber() {
        assertThat(next("0 0 * * mon", "2026-10-28T12:00:00")).isEqualTo(at("2026-11-02T00:00:00"));
        assertThat(next("0 0 * * 7", "2026-10-28T12:00:00")).isEqualTo(at("2026-11-01T00:00:00"));
        assertThat(next("0 0 * * 0", "2026-10-28T12:00:00")).isEqualTo(at("2026-11-01T00:00:00"));
    }

    @Test
    void stepsAndRangesExpandFromTheirStart() {
        assertThat(next("*/15 * * * *", "2026-10-28T10:16:00")).isEqualTo(at("2026-10-28T10:30:00"));
        assertThat(next("0 9-17/4 * * *", "2026-10-28T14:00:00")).isEqualTo(at("2026-10-28T17:00:00"));
        assertThat(next("30 6 1 jan,jul *", "2026-10-28T00:00:00")).isEqualTo(at("2027-01-01T06:30:00"));
    }

    @Test
    void aDayOfMonthAndADayOfWeekTogetherMatchEither() {
        assertThat(next("0 0 1 * fri", "2026-10-28T12:00:00")).isEqualTo(at("2026-10-30T00:00:00"));
    }

    @Test
    void aMalformedExpressionIsRefused() {
        assertThatThrownBy(() -> CronExpression.parse("0 4 * *")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CronExpression.parse("60 4 * * *")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CronExpression.parse("*/0 * * * *")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CronExpression.parse("0 4 * * someday")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aDateThatNeverComesIsReported() {
        assertThatThrownBy(() -> next("0 0 31 2 *", "2026-10-28T00:00:00")).isInstanceOf(IllegalStateException.class);
    }
}
