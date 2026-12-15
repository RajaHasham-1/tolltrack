package com.tolltrack.controller;

import com.tolltrack.app.AppContext;
import com.tolltrack.model.ShiftOverview;
import com.tolltrack.model.ShiftSummary;
import com.tolltrack.model.Transaction;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.Map;

public final class ShiftSummaryController {
    private final AppContext app;
    @FXML
    private Label operatorName;
    @FXML
    private Label shiftStart;
    @FXML
    private Label shiftStatus;
    @FXML
    private Label vehicleCount;
    @FXML
    private Label revenue;
    @FXML
    private Label expectedCash;
    @FXML
    private VBox paymentBreakdown;
    @FXML
    private TextField physicalCash;
    @FXML
    private Button closeButton;
    @FXML
    private ProgressIndicator progress;
    @FXML
    private Label message;

    public ShiftSummaryController(AppContext app) {
        this.app = app;
    }

    @FXML
    private void initialize() {
        operatorName.setText(app.sessions().current().map(s -> s.fullName()).orElse("—"));
        progress.setVisible(false);
        closeButton.setDisable(true);
        loadOverview();
    }

    private void loadOverview() {
        message.setText("Loading shift figures from recorded transactions…");
        Task<ShiftOverview> task = new Task<>() {
            @Override
            protected ShiftOverview call() throws Exception {
                return app.shiftSummary().currentOverview();
            }
        };
        task.setOnSucceeded(e -> {
            ShiftOverview shift = task.getValue();
            shiftStart.setText(shift.startedAt().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss")));
            shiftStatus.setText("ACTIVE");
            vehicleCount.setText(Integer.toString(shift.vehicleCount()));
            revenue.setText(money(shift.totalRevenue()));
            expectedCash.setText(money(shift.expectedCash()));
            paymentBreakdown.getChildren().clear();
            for (Transaction.PaymentMode mode : Transaction.PaymentMode.values()) {
                Label line = new Label(
                        mode + "   " + money(shift.revenueByPaymentMode().getOrDefault(mode, BigDecimal.ZERO)));
                line.getStyleClass().add("breakdown-line");
                paymentBreakdown.getChildren().add(line);
            }
            message.setText("");
            closeButton.setDisable(false);
        });
        task.setOnFailed(e -> message.setText(
                "Could not load the active shift. Check the database connection and retry by reopening this page."));
        Thread worker = new Thread(task, "tolltrack-shift-overview");
        worker.setDaemon(true);
        worker.start();
    }

    @FXML
    private void closeShift() {
        String raw = physicalCash.getText() == null ? "" : physicalCash.getText().trim();
        if (raw.isEmpty()) {
            message.setText("Enter the physical cash count before submitting.");
            physicalCash.requestFocus();
            return;
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(raw);
            if (amount.signum() < 0)
                throw new IllegalArgumentException();
        } catch (IllegalArgumentException ex) {
            message.setText("Enter a valid, non-negative cash amount.");
            physicalCash.requestFocus();
            return;
        }
        amount = amount.setScale(2, RoundingMode.HALF_UP);
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("End operator shift");
        confirm.setHeaderText("Confirm shift closure");
        confirm.setContentText(
                "The system will save the summary and end this shift. You must sign in again to start another shift.");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK)
            return;
        final BigDecimal physical = amount;
        closeButton.setDisable(true);
        physicalCash.setDisable(true);
        progress.setVisible(true);
        message.setText("Saving summary and closing shift…");
        Task<ShiftSummary> task = new Task<>() {
            @Override
            protected ShiftSummary call() throws Exception {
                return app.shiftSummary().closeShift(physical);
            }
        };
        task.setOnSucceeded(e -> {
            ShiftSummary summary = task.getValue();
            progress.setVisible(false);
            Alert receipt = new Alert(Alert.AlertType.INFORMATION);
            receipt.setTitle("Shift closed");
            receipt.setHeaderText("Shift summary saved — " + summary.status());
            receipt.setContentText(
                    "Vehicles: " + summary.totalVehicles() + "\nTotal toll revenue: " + money(summary.totalRevenue())
                            + "\nExpected cash (CASH only): " + money(summary.expectedCash()) + "\nPhysical cash: "
                            + money(summary.physicalCash())
                            + "\nDiscrepancy (physical − expected): " + money(summary.discrepancy())
                            + "\n\nThis shift is ended. Sign in again to start a new shift.");
            receipt.showAndWait();
            app.sessions().clear();
            app.showLogin();
        });
        task.setOnFailed(e -> {
            progress.setVisible(false);
            closeButton.setDisable(false);
            physicalCash.setDisable(false);
            message.setText(
                    "Shift closure failed. The shift remains open unless the database confirmed otherwise. Your cash count is preserved; retry after checking the connection.");
        });
        Thread worker = new Thread(task, "tolltrack-close-shift");
        worker.setDaemon(true);
        worker.start();
    }

    private String money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
