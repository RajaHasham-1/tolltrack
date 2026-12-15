package com.tolltrack.service;

import com.tolltrack.dao.ReportDao;
import com.tolltrack.model.*;
import com.tolltrack.util.TrafficReportMath;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class TrafficAnalyticsService {
    private final SessionStore sessions; private final ReportDao reports;
    public TrafficAnalyticsService(SessionStore sessions, ReportDao reports) { this.sessions=sessions; this.reports=reports; }
    public TrafficReport analyze(LocalDate start, LocalDate end) {
        requireAdmin(); ReportPeriod period=new ReportPeriod(start,end);
        var result=TrafficReportMath.fillBuckets(reports.trafficByHour(period));
        return new TrafficReport(period, LocalDateTime.now(), result.buckets(), result.peakHours(), result.totalVehicles());
    }
    private void requireAdmin() { AuthenticatedSession s=sessions.current().orElseThrow(()->new SecurityException("Sign in is required.")); if(s.role()!=Role.ADMIN) throw new SecurityException("Administrator access is required."); }
}

