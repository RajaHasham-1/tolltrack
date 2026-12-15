package com.tolltrack.app;

import com.tolltrack.util.PasswordHasher;
import java.io.Console;
import java.util.Arrays;

/** Local first-admin bootstrap helper; prints only a salted hash, never the password. */
public final class PasswordHashCli {
    private PasswordHashCli() { }
    public static void main(String[] args) {
        Console console = System.console();
        if (console == null) { System.err.println("Run this helper in a terminal that supports hidden password input."); System.exit(2); }
        char[] password = console.readPassword("Choose initial admin password: ");
        if (password == null || password.length < 12) { System.err.println("Use at least 12 characters."); if (password != null) Arrays.fill(password, '\0'); System.exit(2); }
        try { console.printf("PBKDF2 hash (copy into users.password_hash):%n%s%n", PasswordHasher.hash(password)); }
        finally { Arrays.fill(password, '\0'); }
    }
}
