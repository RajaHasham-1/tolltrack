package com.tolltrack.model;

import java.time.LocalDateTime;
import java.util.List;

public record TrafficReport(ReportPeriod period, LocalDateTime generatedAt, List<HourlyTraffic> hourlyBuckets,
                            List<Integer> peakHours, int totalVehicles) implements ReportSnapshot {
    public TrafficReport { hourlyBuckets = List.copyOf(hourlyBuckets); peakHours = List.copyOf(peakHours); }
    @Override public String title() { return "Traffic Analytics Report"; }
    @Override public List<String> summaryLines() {
        String peak = peakHours.isEmpty() ? "No traffic recorded" : String.join(", ", peakHours.stream().map(h -> String.format("%02d:00", h)).toList());
        return List.of("Total vehicles: " + totalVehicles, "Peak traffic hour(s): " + peak);
    }
    @Override public List<ReportTable> tables() {
        return List.of(new ReportTable("Vehicles by hour", List.of("Hour", "Vehicles"), hourlyBuckets.stream().map(b -> List.of(b.label(), Integer.toString(b.vehicleCount()))).toList()));
    }
    public String peakText() { return peakHours.isEmpty() ? "No vehicles were recorded in this period." : "Peak hour(s): " + String.join(", ", peakHours.stream().map(h -> String.format("%02d:00", h)).toList()); }
}
