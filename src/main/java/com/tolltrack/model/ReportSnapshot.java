package com.tolltrack.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public interface ReportSnapshot {
    DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");
    String title();
    ReportPeriod period();
    LocalDateTime generatedAt();
    List<String> summaryLines();
    List<ReportTable> tables();
    default String periodText() { return DATE.format(period().startDate()) + " to " + DATE.format(period().endDateInclusive()); }
}
