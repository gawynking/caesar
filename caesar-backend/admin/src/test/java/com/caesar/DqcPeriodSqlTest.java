package com.caesar;

import com.caesar.service.DqcPeriodSql;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DqcPeriodSqlTest {
    private static final String WINDOWS = "${current_period_start}|${current_period_end}|${previous_period_start}|${previous_period_end}";

    @Test
    void dailyMonthOverMonthUsesPreviousDay() {
        assertEquals("2026-12-04|2026-12-05|2026-12-03|2026-12-04",
                DqcPeriodSql.resolve(WINDOWS, LocalDate.of(2026, 12, 4), "day", "MOM"));
    }

    @Test
    void weeklyComparisonUsesMondayBoundaries() {
        assertEquals("2026-11-30|2026-12-07|2026-11-23|2026-11-30",
                DqcPeriodSql.resolve(WINDOWS, LocalDate.of(2026, 12, 4), "week", "MOM"));
    }

    @Test
    void monthlyComparisonUsesPreviousCalendarMonth() {
        assertEquals("2026-03-01|2026-04-01|2026-02-01|2026-03-01",
                DqcPeriodSql.resolve(WINDOWS, LocalDate.of(2026, 3, 15), "month", "MOM"));
    }

    @Test
    void yearOverYearUsesPreviousYearWindow() {
        assertEquals("2026-03-01|2026-04-01|2025-03-01|2025-04-01",
                DqcPeriodSql.resolve(WINDOWS, LocalDate.of(2026, 3, 15), "month", "YOY"));
    }

    @Test
    void leapYearComparisonKeepsWeeklyWindowSevenDays() {
        assertEquals("2024-02-26|2024-03-04|2023-02-27|2023-03-06",
                DqcPeriodSql.resolve(WINDOWS, LocalDate.of(2024, 2, 29), "week", "YOY"));
    }
}
