package com.tolltrack.service;

import com.tolltrack.dao.ShiftSummaryDao;
import com.tolltrack.model.*;
import com.tolltrack.util.ReconciliationCalculator;
import java.math.BigDecimal;

public final class ShiftSummaryService {
    private final SessionStore sessions;
    private final ShiftSummaryDao summaries;
    public ShiftSummaryService(SessionStore sessions, ShiftSummaryDao summaries) { this.sessions = sessions; this.summaries = summaries; }
    public ShiftOverview currentOverview() {
        AuthenticatedSession session = operator();
        return summaries.currentOverview(session);
    }
    public ShiftSummary closeShift(BigDecimal physicalCash) {
        AuthenticatedSession session = operator();
        ReconciliationCalculator.money(physicalCash);
        return summaries.close(session, physicalCash);
    }
    private AuthenticatedSession operator() {
        AuthenticatedSession session = sessions.current().orElseThrow(() -> new SecurityException("Sign in is required."));
        if (session.role() != Role.OPERATOR) throw new SecurityException("Only operators can close a shift.");
        if (session.activeShiftId() <= 0) throw new IllegalStateException("No active shift is attached to this session.");
        return session;
    }
}

