package com.tolltrack.service;

import com.tolltrack.dao.ReportDao;
import com.tolltrack.model.*;
import java.time.LocalDate;

public final class ExecutiveDashboardService {
    private final SessionStore sessions; private final ReportDao reports;
    public ExecutiveDashboardService(SessionStore sessions, ReportDao reports) { this.sessions=sessions; this.reports=reports; }
    public DashboardMetrics today() { requireAdmin(); return reports.dashboard(LocalDate.now()); }
    private void requireAdmin() { AuthenticatedSession s=sessions.current().orElseThrow(()->new SecurityException("Sign in is required.")); if(s.role()!=Role.ADMIN) throw new SecurityException("Administrator access is required."); }
}

