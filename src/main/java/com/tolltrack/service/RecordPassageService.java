package com.tolltrack.service;

import com.tolltrack.dao.TransactionDao;
import com.tolltrack.model.*;
import com.tolltrack.util.PassageInputValidator;

public final class RecordPassageService {
    private final SessionStore sessions;
    private final TransactionDao transactions;
    public RecordPassageService(SessionStore sessions, TransactionDao transactions) { this.sessions = sessions; this.transactions = transactions; }
    public Transaction record(String registration, VehicleCategory category, Transaction.PaymentMode mode) {
        AuthenticatedSession session = sessions.current().orElseThrow(() -> new SecurityException("Sign in is required."));
        if (session.role() != Role.OPERATOR) throw new SecurityException("Only operators can record vehicle passage.");
        if (session.activeShiftId() <= 0) throw new IllegalStateException("No active shift is attached to this session. Sign out and sign in again.");
        var input = PassageInputValidator.validate(registration, category, mode);
        return transactions.record(session, input.registration(), input.category().categoryId(), input.paymentMode());
    }
}

