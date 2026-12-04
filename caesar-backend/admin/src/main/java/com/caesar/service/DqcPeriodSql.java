package com.caesar.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

/** Resolves the two half-open windows used by a single comparison SQL query. */
public final class DqcPeriodSql {
    private DqcPeriodSql() { }

    public static String resolve(String sql, LocalDate date, String periodUnit, String kind) {
        if (sql == null) return null;
        String unit = periodUnit == null ? "day" : periodUnit;
        LocalDate currentStart;
        LocalDate currentEnd;
        if ("week".equals(unit)) {
            currentStart = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            currentEnd = currentStart.plusWeeks(1);
        } else if ("month".equals(unit)) {
            currentStart = date.withDayOfMonth(1);
            currentEnd = currentStart.plusMonths(1);
        } else if ("day".equals(unit)) {
            currentStart = date;
            currentEnd = date.plusDays(1);
        } else throw new IllegalArgumentException("不支持的 DQC 周期：" + unit);
        LocalDate previousStart;
        LocalDate previousEnd;
        if ("YOY".equals(kind)) {
            previousStart = "week".equals(unit) ? currentStart.minusWeeks(52) : currentStart.minusYears(1);
            previousEnd = "week".equals(unit) ? previousStart.plusWeeks(1)
                    : "month".equals(unit) ? previousStart.plusMonths(1) : previousStart.plusDays(1);
        } else if ("week".equals(unit)) {
            previousStart = currentStart.minusWeeks(1);
            previousEnd = currentStart;
        } else if ("month".equals(unit)) {
            previousStart = currentStart.minusMonths(1);
            previousEnd = currentStart;
        } else {
            previousStart = currentStart.minusDays(1);
            previousEnd = currentStart;
        }
        return sql.replace("${current_period_start}", currentStart.toString())
                .replace("${current_period_end}", currentEnd.toString())
                .replace("${previous_period_start}", previousStart.toString())
                .replace("${previous_period_end}", previousEnd.toString())
                .replace("${current_date}", date.toString())
                .replace("${previous_date}", date.minusDays(1).toString())
                .replace("${year_ago_date}", date.minusYears(1).toString());
    }
}
