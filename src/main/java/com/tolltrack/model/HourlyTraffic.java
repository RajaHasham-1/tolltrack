package com.tolltrack.model;

public record HourlyTraffic(int hour, int vehicleCount) {
    public String label() { return String.format("%02d:00", hour); }
}
