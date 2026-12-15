package com.tolltrack.model;

import static org.junit.jupiter.api.Assertions.*;
import com.tolltrack.util.ReportPeriods;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ReportPeriodTest {
 @Test void validatesDateOrderAndCreatesExclusiveEnd(){var start=LocalDate.of(2026,12,1);var p=new ReportPeriod(start,start.plusDays(1));assertEquals(start.atStartOfDay(),p.startInclusive());assertEquals(start.plusDays(2).atStartOfDay(),p.endExclusive());assertThrows(IllegalArgumentException.class,()->new ReportPeriod(start.plusDays(1),start));}
 @Test void dailyAndWeeklyUseLocalDateBoundaries(){var today=LocalDate.of(2026,12,6);assertEquals(today,ReportPeriods.daily(today).startDate());var week=ReportPeriods.weekly(today);assertEquals(LocalDate.of(2026,11,30),week.startDate());assertEquals(LocalDate.of(2026,12,6),week.endDateInclusive());}
}
