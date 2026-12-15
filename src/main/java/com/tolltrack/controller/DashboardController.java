package com.tolltrack.controller;

import com.tolltrack.app.AppContext;
import com.tolltrack.model.AuthenticatedSession;
import com.tolltrack.service.NavigationService;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Region;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.layout.Priority;

public final class DashboardController {
    private final AppContext app;
    @FXML private VBox navigation;
    @FXML private Label screenTitle;
    @FXML private Label accountName;
    @FXML private Label accountRole;
    @FXML private VBox screenContent;
    public DashboardController(AppContext app) { this.app = app; }
    @FXML private void initialize() {
        AuthenticatedSession user = app.sessions().current().orElseThrow(() -> new SecurityException("Sign in is required."));
        accountName.setText(user.fullName()); accountRole.setText(user.role() == com.tolltrack.model.Role.ADMIN ? "Administrator" : "Operator");
        navigation.getChildren().clear();
        for (NavigationService.Screen screen : app.navigation().availableScreens()) {
            Button item = new Button(screen.title()); item.getStyleClass().add("nav-button"); item.setMaxWidth(Double.MAX_VALUE);
            item.setOnAction(e -> openScreen(screen)); navigation.getChildren().add(item);
        }
        openScreen(app.navigation().availableScreens().get(0));
    }
    private void openScreen(NavigationService.Screen screen) {
        try { app.navigation().authorize(screen); }
        catch (SecurityException ex) { showScreen("Access denied", "Your account is not authorized to open this screen."); return; }
        screenTitle.setText(screen.title());
        if (screen == NavigationService.Screen.RECORD_PASSAGE || screen == NavigationService.Screen.SEARCH_TRANSACTIONS
                || screen == NavigationService.Screen.SHIFT_SUMMARY || screen == NavigationService.Screen.SHIFT_AUDIT) {
            showWorkflow(screen); return;
        }
        if (screen == NavigationService.Screen.EXECUTIVE_DASHBOARD || screen == NavigationService.Screen.TRAFFIC_ANALYTICS || screen == NavigationService.Screen.REVENUE_REPORTS) {
            showWorkflow(screen); return;
        }
        if (screen == NavigationService.Screen.TOLL_RATES || screen == NavigationService.Screen.USER_MANAGEMENT || screen == NavigationService.Screen.AUDIT_LOG || screen == NavigationService.Screen.CHANGE_PASSWORD) { showWorkflow(screen); return; }
    }
    private void showWorkflow(NavigationService.Screen screen) {
        String path = switch (screen) {
            case RECORD_PASSAGE -> "/com/tolltrack/view/record-passage.fxml";
            case SHIFT_SUMMARY -> "/com/tolltrack/view/shift-summary.fxml";
            case SHIFT_AUDIT -> "/com/tolltrack/view/shift-audit.fxml";
            case EXECUTIVE_DASHBOARD -> "/com/tolltrack/view/executive-dashboard.fxml";
            case TRAFFIC_ANALYTICS -> "/com/tolltrack/view/traffic-analytics.fxml";
            case REVENUE_REPORTS -> "/com/tolltrack/view/revenue-reports.fxml";
            case TOLL_RATES -> "/com/tolltrack/view/toll-rates.fxml";
            case USER_MANAGEMENT -> "/com/tolltrack/view/user-management.fxml";
            case AUDIT_LOG -> "/com/tolltrack/view/audit-log.fxml";
            case CHANGE_PASSWORD -> "/com/tolltrack/view/change-password.fxml";
            default -> "/com/tolltrack/view/transaction-search.fxml";
        };
        Object controller = switch (screen) {
            case RECORD_PASSAGE -> new RecordPassageController(app);
            case SHIFT_SUMMARY -> new ShiftSummaryController(app);
            case SHIFT_AUDIT -> new ShiftAuditController(app);
            case EXECUTIVE_DASHBOARD -> new ExecutiveDashboardController(app);
            case TRAFFIC_ANALYTICS -> new TrafficAnalyticsController(app);
            case REVENUE_REPORTS -> new RevenueReportsController(app);
            case TOLL_RATES -> new TollRatesController(app);
            case USER_MANAGEMENT -> new UserManagementController(app);
            case AUDIT_LOG -> new AuditLogController(app);
            case CHANGE_PASSWORD -> new ChangePasswordController(app);
            default -> new TransactionSearchController(app);
        };
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(path)); loader.setController(controller);
            Parent view = loader.load();
            VBox.setVgrow(view, Priority.ALWAYS);
            if (view instanceof Region region) region.setMaxWidth(Double.MAX_VALUE);
            screenContent.getChildren().setAll(view);
        } catch (Exception ex) { showScreen("Could not open " + screen.title(), "The screen could not be loaded. Please return to the navigation and try again."); }
    }
    private void showScreen(String title, String text) {
        screenContent.getChildren().clear(); Label heading = new Label(title); heading.getStyleClass().add("page-title");
        Label description = new Label(text); description.setWrapText(true); description.getStyleClass().add("subheading");
        VBox card = new VBox(12, heading, description); card.getStyleClass().add("content-card"); screenContent.getChildren().setAll(card);
    }
    @FXML private void logout() { Long actor=app.sessions().current().map(AuthenticatedSession::userId).orElse(null);Thread audit=new Thread(()->{try{app.auditLog().record(actor,"LOGOUT","authentication","User signed out.");}catch(Exception ex){java.util.logging.Logger.getLogger(DashboardController.class.getName()).warning("Logout audit event could not be recorded.");}} ,"tolltrack-logout-audit");audit.setDaemon(true);audit.start();app.sessions().clear();app.showLogin(); }
    @FXML private void changePassword() { openScreen(NavigationService.Screen.CHANGE_PASSWORD); }
}
