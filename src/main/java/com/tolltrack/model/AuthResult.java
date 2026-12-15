package com.tolltrack.model;

public record AuthResult(AuthenticatedSession session, Failure failure) {
    public enum Failure { NONE, INVALID_CREDENTIALS, INACTIVE_ACCOUNT, ROLE_MISMATCH, DATABASE_UNAVAILABLE }
    public static AuthResult success(AuthenticatedSession session) { return new AuthResult(session, Failure.NONE); }
    public static AuthResult failure(Failure failure) { return new AuthResult(null, failure); }
    public boolean successful() { return session != null; }
}
