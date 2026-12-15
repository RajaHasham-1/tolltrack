package com.tolltrack.service;

import com.tolltrack.dao.TransactionDao;
import com.tolltrack.model.*;
import java.util.List;

public final class TransactionSearchService {
    private final SessionStore sessions;
    private final TransactionDao transactions;
    public TransactionSearchService(SessionStore sessions, TransactionDao transactions) { this.sessions = sessions; this.transactions = transactions; }
    public List<Transaction> search(TransactionFilter filter) {
        AuthenticatedSession session = sessions.current().orElseThrow(() -> new SecurityException("Sign in is required."));
        if (session.role() != Role.OPERATOR && session.role() != Role.ADMIN) throw new SecurityException("Your account cannot search transactions.");
        if (filter.startDate() != null && filter.endDate() != null && filter.startDate().isAfter(filter.endDate()))
            throw new IllegalArgumentException("Start date must be on or before end date.");
        return transactions.search(filter);
    }
    public List<Transaction> recentForCurrentShift() {
        AuthenticatedSession session = sessions.current().orElseThrow(() -> new SecurityException("Sign in is required."));
        if (session.role() != Role.OPERATOR) throw new SecurityException("Only operators can view this shift's recent records.");
        return transactions.recentForShift(session.activeShiftId(), 5);
    }
}

