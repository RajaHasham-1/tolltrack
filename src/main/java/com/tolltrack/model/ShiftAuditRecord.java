package com.tolltrack.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ShiftAuditRecord(long summaryId, long shiftId, long operatorId, String operatorName,
                               LocalDateTime startedAt, LocalDateTime endedAt, int vehicleCount,
                               BigDecimal totalRevenue, BigDecimal expectedCash, BigDecimal physicalCash,
                               BigDecimal discrepancy, ReconciliationStatus status, LocalDateTime createdAt) { }
