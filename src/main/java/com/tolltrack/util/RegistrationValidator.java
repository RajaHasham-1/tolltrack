package com.tolltrack.util;

public final class RegistrationValidator {
    public static final int MAX_LENGTH = 20;
    private RegistrationValidator() { }
    public static String normalize(String registration) {
        if (registration == null) throw new IllegalArgumentException("Enter a vehicle registration number.");
        String value = registration.trim();
        if (value.isEmpty()) throw new IllegalArgumentException("Enter a vehicle registration number.");
        if (value.length() > MAX_LENGTH) throw new IllegalArgumentException("Registration number must be 20 characters or fewer.");
        return value.toUpperCase(java.util.Locale.ROOT);
    }
}
