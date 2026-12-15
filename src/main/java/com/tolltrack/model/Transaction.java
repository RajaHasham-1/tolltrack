package com.tolltrack.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record Transaction(UUID transactionId, String vehicleRegistration, VehicleCategory category,
                         LocalDateTime occurredAt, BigDecimal tollFee, PaymentMode paymentMode,
                         long operatorId, String operatorName, long shiftId) {
    public enum PaymentMode { CASH, CARD, ETAG, OTHER }
}
