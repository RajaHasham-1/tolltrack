package com.tolltrack.model;

import java.time.LocalDate;

public record ShiftAuditFilter(LocalDate startDate, LocalDate endDate, Long operatorId,
                               ReconciliationStatus status) { }
