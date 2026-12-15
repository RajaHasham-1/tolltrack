package com.tolltrack.util;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TrafficReportMathTest {
 @Test void fillsMissingHoursWithZeroAndTotalsCounts(){var result=TrafficReportMath.fillBuckets(Map.of(2,3,8,1));assertEquals(24,result.buckets().size());assertEquals(0,result.buckets().get(0).vehicleCount());assertEquals(3,result.buckets().get(2).vehicleCount());assertEquals(4,result.totalVehicles());assertEquals(java.util.List.of(2),result.peakHours());}
 @Test void returnsAllTiedPeakHoursAndNoPeakForEmptyData(){assertEquals(java.util.List.of(4,19),TrafficReportMath.fillBuckets(Map.of(4,5,19,5)).peakHours());var empty=TrafficReportMath.fillBuckets(Map.of());assertTrue(empty.peakHours().isEmpty());assertEquals(0,empty.totalVehicles());}
}
