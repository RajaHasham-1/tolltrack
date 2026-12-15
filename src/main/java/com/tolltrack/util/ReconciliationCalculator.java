package com.tolltrack.util;

import com.tolltrack.model.ReconciliationStatus;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import com.tolltrack.model.Transaction;

public final class ReconciliationCalculator {
    public record Result(BigDecimal expectedCash, BigDecimal physicalCash, BigDecimal discrepancy,
                         ReconciliationStatus status) { }
    private ReconciliationCalculator() { }
    public static BigDecimal money(BigDecimal amount) {
        if (amount == null) throw new IllegalArgumentException("Cash amount is required.");
        if (amount.signum() < 0) throw new IllegalArgumentException("Cash amount cannot be negative.");
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
    public static Result calculate(BigDecimal expectedCash, BigDecimal physicalCash) {
        BigDecimal expected = money(expectedCash);
        BigDecimal physical = money(physicalCash);
        BigDecimal discrepancy = physical.subtract(expected).setScale(2, RoundingMode.HALF_UP);
        ReconciliationStatus status = discrepancy.compareTo(BigDecimal.ZERO.setScale(2)) == 0
                ? ReconciliationStatus.MATCHED : ReconciliationStatus.DISCREPANCY;
        return new Result(expected, physical, discrepancy, status);
    }
    public static BigDecimal expectedCashFromPaymentModes(Map<Transaction.PaymentMode, BigDecimal> amounts) {
        if (amounts == null) throw new IllegalArgumentException("Payment totals are required.");
        return money(amounts.getOrDefault(Transaction.PaymentMode.CASH, BigDecimal.ZERO));
    }
}
