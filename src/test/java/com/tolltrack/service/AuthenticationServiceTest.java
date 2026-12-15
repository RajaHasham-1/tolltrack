package com.tolltrack.service;

import static org.junit.jupiter.api.Assertions.*;
import com.tolltrack.model.Role;
import org.junit.jupiter.api.Test;

class AuthenticationServiceTest {
    @Test void selectedRoleMustMatchStoredRole() {
        assertTrue(AuthenticationService.roleMatches(Role.OPERATOR, Role.OPERATOR));
        assertTrue(AuthenticationService.roleMatches(Role.ADMIN, Role.ADMIN));
        assertFalse(AuthenticationService.roleMatches(Role.OPERATOR, Role.ADMIN));
        assertFalse(AuthenticationService.roleMatches(Role.ADMIN, Role.OPERATOR));
    }
}
