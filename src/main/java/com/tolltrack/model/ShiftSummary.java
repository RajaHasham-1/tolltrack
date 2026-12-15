package com.tolltrack.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ShiftSummary(long summaryId, long shiftId, int totalVehicles, BigDecimal totalRevenue,
                          BigDecimal expectedCash, BigDecimal physicalCash, BigDecimal discrepancy,
                          ReconciliationStatus status, LocalDateTime createdAt) { }
