package com.tolltrack.util;

import static org.junit.jupiter.api.Assertions.*;
import com.tolltrack.model.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class RevenueReportMathTest {
 @Test void summarizesRevenueCountAndRoundedAverage(){var period=ReportPeriods.daily(LocalDate.now());var report=RevenueReportMath.summarize(period,LocalDateTime.now(),List.of(new CategoryRevenue("Car",2,new BigDecimal("10.01")),new CategoryRevenue("Bus",1,new BigDecimal("4.00"))),List.of(new PaymentRevenue(Transaction.PaymentMode.CASH,3,new BigDecimal("14.01"))));assertEquals(3,report.transactionCount());assertEquals(new BigDecimal("14.01"),report.totalRevenue());assertEquals(new BigDecimal("4.67"),report.averageTollPerVehicle());assertEquals(4,report.byPaymentMode().size());}
 @Test void emptyPeriodIsZeroValueReport(){var report=RevenueReportMath.summarize(ReportPeriods.daily(LocalDate.now()),LocalDateTime.now(),List.of(),List.of());assertEquals(0,report.transactionCount());assertEquals(new BigDecimal("0.00"),report.totalRevenue());assertEquals(new BigDecimal("0.00"),report.averageTollPerVehicle());assertTrue(report.byCategory().isEmpty());}
}
