package com.tolltrack.service;

import com.tolltrack.model.AuthenticatedSession;
import com.tolltrack.model.Role;
import com.tolltrack.model.SessionStore;
import java.util.List;
import java.util.Optional;

public final class NavigationService {
    public enum Screen {
        RECORD_PASSAGE("Record Passage", Role.OPERATOR), SEARCH_TRANSACTIONS("Search Transactions", null),
        SHIFT_SUMMARY("Shift Summary", Role.OPERATOR), EXECUTIVE_DASHBOARD("Executive Dashboard", Role.ADMIN),
        TRAFFIC_ANALYTICS("Traffic Analytics", Role.ADMIN), REVENUE_REPORTS("Revenue Reports", Role.ADMIN),
        TOLL_RATES("Toll Rates", Role.ADMIN), USER_MANAGEMENT("User Management", Role.ADMIN),
        SHIFT_AUDIT("Shift Audit", Role.ADMIN), AUDIT_LOG("Audit Log", Role.ADMIN), CHANGE_PASSWORD("Change Password", null);
        private final String title; private final Role restrictedRole;
        Screen(String title, Role restrictedRole) { this.title = title; this.restrictedRole = restrictedRole; }
        public String title() { return title; }
        public boolean allows(Role role) { return restrictedRole == null || restrictedRole == role; }
    }
    private final SessionStore sessions;
    public NavigationService(SessionStore sessions) { this.sessions = sessions; }
    public List<Screen> availableScreens() {
        AuthenticatedSession session = sessions.current().orElseThrow(() -> new SecurityException("Sign in is required."));
        if (session.role() == Role.OPERATOR) return List.of(Screen.RECORD_PASSAGE, Screen.SEARCH_TRANSACTIONS, Screen.SHIFT_SUMMARY, Screen.CHANGE_PASSWORD);
        return List.of(Screen.EXECUTIVE_DASHBOARD, Screen.SEARCH_TRANSACTIONS, Screen.TRAFFIC_ANALYTICS, Screen.REVENUE_REPORTS,
                Screen.TOLL_RATES, Screen.USER_MANAGEMENT, Screen.SHIFT_AUDIT, Screen.AUDIT_LOG, Screen.CHANGE_PASSWORD);
    }
    public Optional<AuthenticatedSession> authorize(Screen screen) {
        AuthenticatedSession session = sessions.current().orElseThrow(() -> new SecurityException("Sign in is required."));
        if (!screen.allows(session.role())) throw new SecurityException("Your account cannot open this screen.");
        return Optional.of(session);
    }
}
