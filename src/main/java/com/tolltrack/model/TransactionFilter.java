package com.tolltrack.model;

import java.time.LocalDate;

public record TransactionFilter(String registration, LocalDate startDate, LocalDate endDate, Long categoryId) {
    public boolean isEmpty() { return (registration == null || registration.isBlank()) && startDate == null && endDate == null && categoryId == null; }
}
