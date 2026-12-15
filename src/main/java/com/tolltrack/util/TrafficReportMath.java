package com.tolltrack.util;

import com.tolltrack.model.HourlyTraffic;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class TrafficReportMath {
    public record Result(List<HourlyTraffic> buckets, List<Integer> peakHours, int totalVehicles) { }
    private TrafficReportMath() { }
    public static Result fillBuckets(Map<Integer, Integer> counts) {
        List<HourlyTraffic> buckets = new ArrayList<>(24); int total = 0; int max = 0;
        for (int hour=0; hour<24; hour++) { int count = Math.max(0, counts.getOrDefault(hour, 0)); buckets.add(new HourlyTraffic(hour, count)); total += count; max = Math.max(max, count); }
        final int peakCount = max;
        List<Integer> peaks = peakCount == 0 ? List.of() : buckets.stream().filter(b -> b.vehicleCount() == peakCount).map(HourlyTraffic::hour).toList();
        return new Result(List.copyOf(buckets), peaks, total);
    }
}
