package com.tolltrack.model;

/** Minimal authenticated identity held in memory only. */
public record AuthenticatedSession(long userId, String username, String fullName, Role role, long activeShiftId) { }
