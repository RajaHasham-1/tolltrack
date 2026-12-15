package com.tolltrack.util;

public final class SqlErrors {
    private SqlErrors() { }
    public static String friendlyMessage(Exception ex) {
        String msg = ex == null ? "" : ex.getMessage();
        if (msg == null || msg.isBlank()) return "Data operation failed. Check the local data files and try again.";
        return msg;
    }
}
