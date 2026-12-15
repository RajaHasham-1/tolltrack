package com.tolltrack.model;

import com.tolltrack.model.Transaction.PaymentMode;
import java.math.BigDecimal;

public record PaymentRevenue(PaymentMode paymentMode, long transactionCount, BigDecimal revenue) { }
