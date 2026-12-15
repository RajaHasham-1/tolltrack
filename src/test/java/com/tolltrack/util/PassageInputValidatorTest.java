package com.tolltrack.util;

import static org.junit.jupiter.api.Assertions.*;
import com.tolltrack.model.Transaction;
import com.tolltrack.model.VehicleCategory;
import org.junit.jupiter.api.Test;

class PassageInputValidatorTest {
    @Test void trimsAndNormalizesRegistration() {
        var input = PassageInputValidator.validate(" ab-123 ", new VehicleCategory(1,"Car"), Transaction.PaymentMode.CASH);
        assertEquals("AB-123", input.registration());
    }
    @Test void rejectsEmptyLongRegistrationAndMissingCategory() {
        assertThrows(IllegalArgumentException.class, () -> PassageInputValidator.validate("  ", new VehicleCategory(1,"Car"), Transaction.PaymentMode.CASH));
        assertThrows(IllegalArgumentException.class, () -> PassageInputValidator.validate("X".repeat(21), new VehicleCategory(1,"Car"), Transaction.PaymentMode.CASH));
        assertThrows(IllegalArgumentException.class, () -> PassageInputValidator.validate("AB-123", null, Transaction.PaymentMode.CASH));
    }
}
