package com.tolltrack.model;

public record PassageInput(String registration, VehicleCategory category, Transaction.PaymentMode paymentMode) { }
