package com.tolltrack.util;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class PasswordHasherTest {
    @Test void verifiesCorrectPasswordAndRejectsWrongPassword() {
        char[] password = "correct horse battery".toCharArray();
        String hash = PasswordHasher.hash(password);
        assertNotEquals(new String(password), hash);
        assertTrue(PasswordHasher.verify("correct horse battery".toCharArray(), hash));
        assertFalse(PasswordHasher.verify("different password".toCharArray(), hash));
    }
    @Test void usesDifferentRandomSaltForEachHash() {
        assertNotEquals(PasswordHasher.hash("same password".toCharArray()), PasswordHasher.hash("same password".toCharArray()));
    }
}
