package com.tolltrack.app;

import com.tolltrack.config.ConnectionFactory;
import com.tolltrack.dao.ShiftDao;
import com.tolltrack.dao.CategoryRateDao;
import com.tolltrack.dao.TransactionDao;
import com.tolltrack.dao.UserDao;
import com.tolltrack.model.SessionStore;
import com.tolltrack.service.AuthenticationService;
import com.tolltrack.service.DatabaseTestService;
import com.tolltrack.service.NavigationService;
import com.tolltrack.service.RecordPassageService;
import com.tolltrack.service.TollRateService;
import com.tolltrack.service.TransactionSearchService;
import com.tolltrack.dao.ShiftSummaryDao;
import com.tolltrack.service.ShiftSummaryService;
import com.tolltrack.service.ShiftAuditService;
import com.tolltrack.dao.ReportDao;
import com.tolltrack.service.ExecutiveDashboardService;
import com.tolltrack.service.TrafficAnalyticsService;
import com.tolltrack.service.RevenueReportService;
import com.tolltrack.service.ReportExportService;
import com.tolltrack.dao.AdminRateDao;
import com.tolltrack.dao.UserAdminDao;
import com.tolltrack.dao.AuditLogDao;
import com.tolltrack.service.RateManagementService;
import com.tolltrack.service.UserManagementService;
import com.tolltrack.service.PasswordChangeService;
import com.tolltrack.service.AuditLogService;
import com.tolltrack.controller.DashboardController;
import com.tolltrack.controller.LoginController;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.stage.Stage;

public final class AppContext {
    private final Stage stage;
    private final SessionStore sessions = new SessionStore();
    private final AuthenticationService authentication;
    private final DatabaseTestService databaseTest;
    private final NavigationService navigation = new NavigationService(sessions);
    private final RecordPassageService recordPassage;
    private final TollRateService tollRates;
    private final TransactionSearchService transactionSearch;
    private final ShiftSummaryService shiftSummary;
    private final ShiftAuditService shiftAudit;
    private final ExecutiveDashboardService executiveDashboard;
    private final TrafficAnalyticsService trafficAnalytics;
    private final RevenueReportService revenueReports;
    private final ReportExportService reportExports = new ReportExportService();
    private final RateManagementService rateManagement;
    private final UserManagementService userManagement;
    private final PasswordChangeService passwordChange;
    private final AuditLogService auditLog;
    public AppContext(Stage stage, ConnectionFactory connections) {
        this.stage = stage; authentication = new AuthenticationService(new UserDao(connections), new ShiftDao(connections));
        databaseTest = new DatabaseTestService(connections);
        TransactionDao transactionDao = new TransactionDao(connections);
        recordPassage = new RecordPassageService(sessions, transactionDao);
        tollRates = new TollRateService(new CategoryRateDao(connections));
        transactionSearch = new TransactionSearchService(sessions, transactionDao);
        ShiftSummaryDao shiftSummaryDao = new ShiftSummaryDao(connections);
        shiftSummary = new ShiftSummaryService(sessions, shiftSummaryDao);
        shiftAudit = new ShiftAuditService(sessions, shiftSummaryDao);
        ReportDao reportDao = new ReportDao(connections);
        executiveDashboard = new ExecutiveDashboardService(sessions, reportDao);
        trafficAnalytics = new TrafficAnalyticsService(sessions, reportDao);
        revenueReports = new RevenueReportService(sessions, reportDao);
        UserAdminDao adminUsers=new UserAdminDao(connections);
        rateManagement=new RateManagementService(sessions,new AdminRateDao(connections),tollRates);
        userManagement=new UserManagementService(sessions,adminUsers);
        passwordChange=new PasswordChangeService(sessions,adminUsers);
        auditLog=new AuditLogService(sessions,new AuditLogDao(connections));
    }
    public AuthenticationService authentication() { return authentication; }
    public DatabaseTestService databaseTest() { return databaseTest; }
    public SessionStore sessions() { return sessions; }
    public NavigationService navigation() { return navigation; }
    public RecordPassageService recordPassage() { return recordPassage; }
    public TollRateService tollRates() { return tollRates; }
    public TransactionSearchService transactionSearch() { return transactionSearch; }
    public ShiftSummaryService shiftSummary() { return shiftSummary; }
    public ShiftAuditService shiftAudit() { return shiftAudit; }
    public ExecutiveDashboardService executiveDashboard() { return executiveDashboard; }
    public TrafficAnalyticsService trafficAnalytics() { return trafficAnalytics; }
    public RevenueReportService revenueReports() { return revenueReports; }
    public ReportExportService reportExports() { return reportExports; }
    public RateManagementService rateManagement(){return rateManagement;}
    public UserManagementService userManagement(){return userManagement;}
    public PasswordChangeService passwordChange(){return passwordChange;}
    public AuditLogService auditLog(){return auditLog;}
    public void showLogin() { sessions.clear(); setRoot("/com/tolltrack/view/login.fxml", new LoginController(this)); }
    public void showDashboard() {
        if (sessions.current().isEmpty()) { showLogin(); return; }
        setRoot("/com/tolltrack/view/dashboard.fxml", new DashboardController(this));
    }
    private void setRoot(String resource, Object controller) {
        try { FXMLLoader loader = new FXMLLoader(getClass().getResource(resource)); loader.setController(controller); Parent root = loader.load(); stage.getScene().setRoot(root); }
        catch (Exception ex) { throw new IllegalStateException("Unable to load TollTrack screen: " + resource, ex); }
    }
}
