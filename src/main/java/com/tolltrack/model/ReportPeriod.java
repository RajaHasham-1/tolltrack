package com.tolltrack.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ReportPeriod(LocalDate startDate, LocalDate endDateInclusive) {
    public ReportPeriod {
        if (startDate == null || endDateInclusive == null) throw new IllegalArgumentException("Choose both a start and end date.");
        if (startDate.isAfter(endDateInclusive)) throw new IllegalArgumentException("Start date must be on or before end date.");
    }
    public LocalDateTime startInclusive() { return startDate.atStartOfDay(); }
    public LocalDateTime endExclusive() { return endDateInclusive.plusDays(1).atStartOfDay(); }
}
