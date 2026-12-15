package com.tolltrack.util;

import com.tolltrack.model.PassageInput;
import com.tolltrack.model.VehicleCategory;
import com.tolltrack.model.Transaction;

public final class PassageInputValidator {
    private PassageInputValidator() { }
    public static PassageInput validate(String registration, VehicleCategory category, Transaction.PaymentMode paymentMode) {
        String normalized = RegistrationValidator.normalize(registration);
        if (category == null) throw new IllegalArgumentException("Select a vehicle category.");
        if (paymentMode == null) throw new IllegalArgumentException("Select a payment mode.");
        return new PassageInput(normalized, category, paymentMode);
    }
}
