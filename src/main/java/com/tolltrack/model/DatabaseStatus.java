package com.tolltrack.model;

public record DatabaseStatus(boolean connected, String message) {
    public static DatabaseStatus success(String path) { return new DatabaseStatus(true, "Data files ready: " + path); }
    public static DatabaseStatus unavailable(String message) { return new DatabaseStatus(false, message); }
}
