package com.tolltrack.service;

import com.tolltrack.dao.ShiftSummaryDao;
import com.tolltrack.model.*;
import java.util.List;

public final class ShiftAuditService {
    private final SessionStore sessions;
    private final ShiftSummaryDao summaries;
    public ShiftAuditService(SessionStore sessions, ShiftSummaryDao summaries) { this.sessions = sessions; this.summaries = summaries; }
    public List<ShiftAuditRecord> search(ShiftAuditFilter filter) {
        requireAdmin();
        if (filter.startDate() != null && filter.endDate() != null && filter.startDate().isAfter(filter.endDate())) throw new IllegalArgumentException("Start date must be on or before end date.");
        return summaries.search(filter);
    }
    public ShiftAuditDetail inspect(long summaryId) { return summaries.inspect(summaryId, requireAdmin().userId()); }
    public List<OperatorOption> operators() { requireAdmin(); return summaries.operatorsWithSummaries(); }
    private AuthenticatedSession requireAdmin() {
        AuthenticatedSession session = sessions.current().orElseThrow(() -> new SecurityException("Sign in is required."));
        if (session.role() != Role.ADMIN) throw new SecurityException("Only administrators can audit shift summaries.");
        return session;
    }
}

