package com.tolltrack.model;

public record StoredUser(long id, String username, String passwordHash, String fullName, Role role, boolean active) { }
