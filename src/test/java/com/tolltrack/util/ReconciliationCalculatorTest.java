package com.tolltrack.util;

import static org.junit.jupiter.api.Assertions.*;
import com.tolltrack.model.ReconciliationStatus;
import com.tolltrack.model.Transaction;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ReconciliationCalculatorTest {
    @Test void expectedPhysicalCashUsesCashTransactionsOnly() {
        var totals = Map.of(Transaction.PaymentMode.CASH, new BigDecimal("31.25"), Transaction.PaymentMode.CARD, new BigDecimal("50.00"), Transaction.PaymentMode.ETAG, new BigDecimal("12.00"));
        assertEquals(new BigDecimal("31.25"), ReconciliationCalculator.expectedCashFromPaymentModes(totals));
    }
    @Test void discrepancyIsPhysicalMinusExpectedAndMatchedUsesExactRoundedMoney() {
        var matched = ReconciliationCalculator.calculate(new BigDecimal("10.00"), new BigDecimal("10.004"));
        assertEquals(ReconciliationStatus.MATCHED, matched.status()); assertEquals(new BigDecimal("0.00"), matched.discrepancy());
        var over = ReconciliationCalculator.calculate(new BigDecimal("10.00"), new BigDecimal("10.01"));
        assertEquals(new BigDecimal("0.01"), over.discrepancy()); assertEquals(ReconciliationStatus.DISCREPANCY, over.status());
        var shortCash = ReconciliationCalculator.calculate(new BigDecimal("10.00"), new BigDecimal("9.99"));
        assertEquals(new BigDecimal("-0.01"), shortCash.discrepancy()); assertEquals(ReconciliationStatus.DISCREPANCY, shortCash.status());
    }
    @Test void physicalCashRoundsHalfUpToTwoPlacesAndRejectsNegativeValues() {
        assertEquals(new BigDecimal("2.35"), ReconciliationCalculator.money(new BigDecimal("2.345")));
        assertThrows(IllegalArgumentException.class, () -> ReconciliationCalculator.money(new BigDecimal("-0.01")));
        assertThrows(IllegalArgumentException.class, () -> ReconciliationCalculator.money(null));
    }
}
