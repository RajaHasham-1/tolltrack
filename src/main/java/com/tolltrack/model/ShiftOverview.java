package com.tolltrack.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

public record ShiftOverview(long shiftId, LocalDateTime startedAt, int vehicleCount,
                            BigDecimal totalRevenue, BigDecimal expectedCash,
                            Map<Transaction.PaymentMode, BigDecimal> revenueByPaymentMode) { }
