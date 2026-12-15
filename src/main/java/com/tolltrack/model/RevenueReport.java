package com.tolltrack.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record RevenueReport(ReportPeriod period, LocalDateTime generatedAt, long transactionCount,
                           BigDecimal totalRevenue, BigDecimal averageTollPerVehicle,
                           List<CategoryRevenue> byCategory, List<PaymentRevenue> byPaymentMode) implements ReportSnapshot {
    public RevenueReport { byCategory = List.copyOf(byCategory); byPaymentMode = List.copyOf(byPaymentMode); }
    @Override public String title() { return "Revenue Report"; }
    @Override public List<String> summaryLines() {
        return List.of("Total revenue: " + money(totalRevenue), "Vehicles / transactions: " + transactionCount,
                "Average toll per vehicle: " + money(averageTollPerVehicle));
    }
    @Override public List<ReportTable> tables() {
        ReportTable category = new ReportTable("Revenue and vehicle volume by category", List.of("Category", "Vehicles", "Revenue"),
                byCategory.stream().map(r -> List.of(r.categoryName(), Long.toString(r.vehicleCount()), money(r.revenue()))).toList());
        ReportTable payment = new ReportTable("Revenue by payment mode", List.of("Payment mode", "Transactions", "Revenue"),
                byPaymentMode.stream().map(r -> List.of(r.paymentMode().name(), Long.toString(r.transactionCount()), money(r.revenue()))).toList());
        return List.of(category, payment);
    }
    private static String money(BigDecimal amount) { return amount.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(); }
}
