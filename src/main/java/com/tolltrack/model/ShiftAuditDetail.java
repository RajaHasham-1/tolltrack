package com.tolltrack.model;

import java.math.BigDecimal;
import java.util.Map;

public record ShiftAuditDetail(ShiftAuditRecord summary, int transactionCount,
                               BigDecimal calculatedRevenue, BigDecimal calculatedCash,
                               Map<Transaction.PaymentMode, BigDecimal> revenueByPaymentMode) { }
