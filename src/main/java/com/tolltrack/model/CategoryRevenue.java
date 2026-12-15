package com.tolltrack.model;

import java.math.BigDecimal;

public record CategoryRevenue(String categoryName, long vehicleCount, BigDecimal revenue) { }
