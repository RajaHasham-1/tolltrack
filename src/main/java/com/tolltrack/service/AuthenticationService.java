package com.tolltrack.service;

import com.tolltrack.dao.ShiftDao;
import com.tolltrack.dao.UserDao;
import com.tolltrack.model.*;
import com.tolltrack.util.PasswordHasher;

public final class AuthenticationService {
    private final UserDao users;
    private final ShiftDao shifts;
    public AuthenticationService(UserDao users, ShiftDao shifts) { this.users = users; this.shifts = shifts; }
    public AuthResult authenticate(String username, char[] password, Role selectedRole) {
        try {
            var found = users.findByUsername(username);
            if (found.isEmpty()) return AuthResult.failure(AuthResult.Failure.INVALID_CREDENTIALS);
            StoredUser user = found.get();
            if (!PasswordHasher.verify(password, user.passwordHash())) return AuthResult.failure(AuthResult.Failure.INVALID_CREDENTIALS);
            if (!user.active()) return AuthResult.failure(AuthResult.Failure.INACTIVE_ACCOUNT);
            if (!roleMatches(user.role(), selectedRole)) return AuthResult.failure(AuthResult.Failure.ROLE_MISMATCH);
            long shiftId = user.role() == Role.OPERATOR ? shifts.getOrCreateActiveShift(user.id()) : 0;
            return AuthResult.success(new AuthenticatedSession(user.id(), user.username(), user.fullName(), user.role(), shiftId));
        } catch (RuntimeException ex) {
            return AuthResult.failure(AuthResult.Failure.DATABASE_UNAVAILABLE);
        }
    }
    public static boolean roleMatches(Role storedRole, Role selectedRole) { return storedRole == selectedRole; }
}

