package com.tolltrack.util;

import com.tolltrack.model.ReportPeriod;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

public final class ReportPeriods {
    private ReportPeriods() { }
    public static ReportPeriod daily(LocalDate today) { return new ReportPeriod(today, today); }
    public static ReportPeriod weekly(LocalDate today) {
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return new ReportPeriod(monday, monday.plusDays(6));
    }
    public static ReportPeriod custom(LocalDate start, LocalDate end) { return new ReportPeriod(start, end); }
}
