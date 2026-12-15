package com.tolltrack.model;

import java.math.BigDecimal;
import java.util.List;

public record DashboardMetrics(BigDecimal todaysRevenue, long todaysVehicles, long activeOperators,
                               List<Transaction> recentTransactions) {
    public DashboardMetrics { recentTransactions = List.copyOf(recentTransactions); }
}
