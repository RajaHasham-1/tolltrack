package com.tolltrack.service;

import com.tolltrack.dao.ReportDao;
import com.tolltrack.model.*;
import com.tolltrack.util.RevenueReportMath;
import java.time.LocalDateTime;

public final class RevenueReportService {
    private final SessionStore sessions; private final ReportDao reports;
    public RevenueReportService(SessionStore sessions, ReportDao reports) { this.sessions=sessions; this.reports=reports; }
    public RevenueReport generate(ReportPeriod period) {
        AuthenticatedSession s=sessions.current().orElseThrow(()->new SecurityException("Sign in is required."));
        if(s.role()!=Role.ADMIN) throw new SecurityException("Administrator access is required.");
        return RevenueReportMath.summarize(period, LocalDateTime.now(), reports.revenueByCategory(period), reports.revenueByPaymentMode(period));
    }
}

