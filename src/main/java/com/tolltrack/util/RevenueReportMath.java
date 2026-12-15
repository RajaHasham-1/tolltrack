package com.tolltrack.util;

import com.tolltrack.model.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

public final class RevenueReportMath {
    private RevenueReportMath() { }
    public static RevenueReport summarize(ReportPeriod period, LocalDateTime generatedAt, List<CategoryRevenue> categories,
                                         List<PaymentRevenue> payments) {
        long count = categories.stream().mapToLong(CategoryRevenue::vehicleCount).sum();
        BigDecimal revenue = categories.stream().map(CategoryRevenue::revenue).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        BigDecimal average = count == 0 ? BigDecimal.ZERO.setScale(2) : revenue.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
        List<PaymentRevenue> completePayments = java.util.Arrays.stream(Transaction.PaymentMode.values())
                .map(mode -> payments.stream().filter(p -> p.paymentMode() == mode).findFirst()
                        .orElse(new PaymentRevenue(mode, 0, BigDecimal.ZERO.setScale(2))))
                .toList();
        return new RevenueReport(period, generatedAt, count, revenue, average, categories, completePayments);
    }
}
