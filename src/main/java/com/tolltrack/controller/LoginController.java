package com.tolltrack.controller;

import com.tolltrack.app.AppContext;
import com.tolltrack.model.AuthResult;
import com.tolltrack.model.DatabaseStatus;
import com.tolltrack.model.Role;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.util.StringConverter;
import java.util.Arrays;

public final class LoginController {
    private final AppContext app;
    @FXML private TextField username;
    @FXML private PasswordField password;
    @FXML private ComboBox<Role> role;
    @FXML private Button loginButton;
    @FXML private ProgressIndicator progress;
    @FXML private Label message;
    @FXML private Label databaseStatus;
    public LoginController(AppContext app) { this.app = app; }
    @FXML private void initialize() {
        role.getItems().setAll(Role.OPERATOR, Role.ADMIN); role.getSelectionModel().select(Role.OPERATOR);
        role.setConverter(new StringConverter<>() {
            @Override public String toString(Role value) { return value == null ? "" : value == Role.OPERATOR ? "Operator" : "Admin"; }
            @Override public Role fromString(String value) { return "Admin".equals(value) ? Role.ADMIN : Role.OPERATOR; }
        });
        progress.setVisible(false); refreshDatabaseStatus();
    }
    @FXML private void login() {
        String name = username.getText() == null ? "" : username.getText().trim();
        char[] secret = password.getText() == null ? new char[0] : password.getText().toCharArray();
        if (name.isBlank() || secret.length == 0 || role.getValue() == null) { message.setText("Enter your username and password, then choose your account role."); Arrays.fill(secret, '\0'); return; }
        setBusy(true); message.setText("Checking your accountâ€¦");
        Role selectedRole = role.getValue();
        Task<AuthResult> task = new Task<>() { @Override protected AuthResult call() {
            AuthResult result=app.authentication().authenticate(name,secret,selectedRole);
            try { app.auditLog().record(result.successful()?result.session().userId():null,result.successful()?"LOGIN_SUCCEEDED":"LOGIN_FAILED","authentication",result.successful()?"role="+selectedRole:"failure="+result.failure().name()); } catch(Exception ex) { java.util.logging.Logger.getLogger(LoginController.class.getName()).warning("Authentication audit event could not be recorded."); }
            return result;
        } };
        task.setOnSucceeded(e -> {
            Arrays.fill(secret, '\0'); password.clear(); setBusy(false);
            AuthResult result = task.getValue();
            if (!result.successful()) { message.setText(messageFor(result.failure())); return; }
            app.sessions().establish(result.session()); app.showDashboard();
        });
        task.setOnFailed(e -> { Arrays.fill(secret, '\0'); password.clear(); setBusy(false); message.setText("Sign-in could not be completed. Check the database connection and try again."); });
        Thread worker = new Thread(task, "tolltrack-authentication"); worker.setDaemon(true); worker.start();
    }
    private String messageFor(AuthResult.Failure failure) {
        return switch (failure) {
            case INVALID_CREDENTIALS -> "Sign-in failed. Check your username and password.";
            case INACTIVE_ACCOUNT -> "This account is inactive. Ask an administrator for help.";
            case ROLE_MISMATCH -> "The selected role does not match this account.";
            case DATABASE_UNAVAILABLE -> "Data files unavailable. Check the data folder and try again.";
            case NONE -> "";
        };
    }
    private void setBusy(boolean busy) { loginButton.setDisable(busy); username.setDisable(busy); password.setDisable(busy); role.setDisable(busy); progress.setVisible(busy); }
    private void refreshDatabaseStatus() {
        databaseStatus.setText("Checking databaseâ€¦");
        Task<DatabaseStatus> task = new Task<>() { @Override protected DatabaseStatus call() { return app.databaseTest().check(); } };
        task.setOnSucceeded(e -> { DatabaseStatus s = task.getValue(); databaseStatus.setText(s.connected() ? "Data ready" : "Data unavailable"); databaseStatus.setTooltip(new Tooltip(s.message())); databaseStatus.getStyleClass().removeAll("status-ok", "status-error"); databaseStatus.getStyleClass().add(s.connected() ? "status-ok" : "status-error"); });
        task.setOnFailed(e -> { databaseStatus.setText("Data unavailable"); databaseStatus.setTooltip(new Tooltip("Check data folder configuration.")); });
        Thread worker = new Thread(task, "tolltrack-login-db-status"); worker.setDaemon(true); worker.start();
    }
}

