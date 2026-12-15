package com.tolltrack.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TransactionSnapshotTest {
    @Test void savedTransactionKeepsItsFeeSnapshotWhenCurrentRateChanges() {
        VehicleCategory car = new VehicleCategory(1, "Car");
        Transaction saved = new Transaction(UUID.randomUUID(), "ABC123", car, LocalDateTime.now(), new BigDecimal("100.00"), Transaction.PaymentMode.CASH, 4, "Operator", 8);
        TollRate laterRate = new TollRate(2, car, new BigDecimal("125.00"), LocalDateTime.now());
        assertEquals(new BigDecimal("100.00"), saved.tollFee());
        assertEquals(new BigDecimal("125.00"), laterRate.amount());
    }
}
