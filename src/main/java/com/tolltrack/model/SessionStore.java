package com.tolltrack.model;

import java.util.Optional;

public final class SessionStore {
    private AuthenticatedSession current;
    public synchronized void establish(AuthenticatedSession session) { current = session; }
    public synchronized Optional<AuthenticatedSession> current() { return Optional.ofNullable(current); }
    public synchronized void clear() { current = null; }
}
