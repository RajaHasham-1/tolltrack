package com.tolltrack.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TollRate(long rateId, VehicleCategory category, BigDecimal amount, LocalDateTime lastUpdatedAt) { }
