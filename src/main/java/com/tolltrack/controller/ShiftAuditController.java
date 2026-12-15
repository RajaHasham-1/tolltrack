package com.tolltrack.controller;

import com.tolltrack.app.AppContext;
import com.tolltrack.model.*;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;

public final class ShiftAuditController {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private final AppContext app;
    @FXML
    private DatePicker startDate;
    @FXML
    private DatePicker endDate;
    @FXML
    private ComboBox<OperatorOption> operator;
    @FXML
    private ComboBox<ReconciliationStatus> status;
    @FXML
    private Button searchButton;
    @FXML
    private ProgressIndicator progress;
    @FXML
    private Label message;
    @FXML
    private TableView<ShiftAuditRecord> table;

    public ShiftAuditController(AppContext app) {
        this.app = app;
    }

    @FXML
    private void initialize() {
        operator.setPromptText("All operators");
        status.setPromptText("All statuses");
        status.getItems().setAll(ReconciliationStatus.values());
        operator.setCellFactory(v -> new ListCell<>() {
            @Override
            protected void updateItem(OperatorOption item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.fullName());
            }
        });
        operator.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(OperatorOption item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "All operators" : item.fullName());
            }
        });
        status.setCellFactory(v -> new ListCell<>() {
            @Override
            protected void updateItem(ReconciliationStatus item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.name());
            }
        });
        status.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(ReconciliationStatus item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "All statuses" : item.name());
            }
        });
        configureTable();
        table.setOnMouseClicked(e -> {
            if (e.getClickCount() == 1 && table.getSelectionModel().getSelectedItem() != null)
                inspect(table.getSelectionModel().getSelectedItem());
        });
        progress.setVisible(false);
        loadOperators();
        search();
    }

    private void configureTable() {
        textColumn(0, r -> r.startedAt().format(DATE));
        textColumn(1, ShiftAuditRecord::operatorName);
        textColumn(2, r -> r.startedAt().format(TIME));
        textColumn(3, r -> r.endedAt() == null ? "—" : r.endedAt().format(TIME));
        textColumn(4, r -> Integer.toString(r.vehicleCount()));
        textColumn(5, r -> money(r.expectedCash()));
        textColumn(6, r -> money(r.totalRevenue()));
        textColumn(7, r -> money(r.physicalCash()));
        textColumn(8, r -> money(r.discrepancy()));
        @SuppressWarnings("unchecked")
        TableColumn<ShiftAuditRecord, String> statusColumn = (TableColumn<ShiftAuditRecord, String>) table.getColumns()
                .get(9);
        statusColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().status().name()));
        statusColumn.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                setText(null);
                getStyleClass().removeAll("audit-matched", "audit-discrepancy");
                if (empty || value == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(value.equals("DISCREPANCY") ? "DISCREPANCY · REVIEW" : "MATCHED");
                badge.getStyleClass().add(value.equals("DISCREPANCY") ? "audit-discrepancy" : "audit-matched");
                setGraphic(badge);
            }
        });
    }

    @SuppressWarnings("unchecked")
    private <T> void textColumn(int index, Function<ShiftAuditRecord, String> display) {
        TableColumn<ShiftAuditRecord, String> column = (TableColumn<ShiftAuditRecord, String>) table.getColumns()
                .get(index);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(display.apply(cell.getValue())));
    }

    private void loadOperators() {
        Task<List<OperatorOption>> task = new Task<>() {
            @Override
            protected List<OperatorOption> call() throws Exception {
                return app.shiftAudit().operators();
            }
        };
        task.setOnSucceeded(e -> operator.getItems().setAll(task.getValue()));
        task.setOnFailed(
                e -> message.setText("Operator filter could not be loaded. You can still search all operators."));
        Thread worker = new Thread(task, "tolltrack-audit-operators");
        worker.setDaemon(true);
        worker.start();
    }

    @FXML
    private void search() {
        if (startDate.getValue() != null && endDate.getValue() != null
                && startDate.getValue().isAfter(endDate.getValue())) {
            message.setText("Start date must be on or before end date.");
            return;
        }
        ShiftAuditFilter filter = new ShiftAuditFilter(startDate.getValue(), endDate.getValue(),
                operator.getValue() == null ? null : operator.getValue().userId(), status.getValue());
        searchButton.setDisable(true);
        progress.setVisible(true);
        message.setText("Loading historical shift summaries…");
        Task<List<ShiftAuditRecord>> task = new Task<>() {
            @Override
            protected List<ShiftAuditRecord> call() throws Exception {
                return app.shiftAudit().search(filter);
            }
        };
        task.setOnSucceeded(e -> {
            List<ShiftAuditRecord> rows = task.getValue();
            table.getItems().setAll(rows);
            searchButton.setDisable(false);
            progress.setVisible(false);
            message.setText(rows.isEmpty() ? "No shift summaries match these filters."
                    : rows.size() + " shift summaries found. Select a row to inspect the calculation details.");
        });
        task.setOnFailed(e -> {
            searchButton.setDisable(false);
            progress.setVisible(false);
            message.setText("Could not load shift summaries. Check the database and try again.");
        });
        Thread worker = new Thread(task, "tolltrack-shift-audit-search");
        worker.setDaemon(true);
        worker.start();
    }

    @FXML
    private void clearFilters() {
        startDate.setValue(null);
        endDate.setValue(null);
        operator.getSelectionModel().clearSelection();
        status.getSelectionModel().clearSelection();
        search();
    }

    private void inspect(ShiftAuditRecord row) {
        Task<ShiftAuditDetail> task = new Task<>() {
            @Override
            protected ShiftAuditDetail call() throws Exception {
                return app.shiftAudit().inspect(row.summaryId());
            }
        };
        task.setOnSucceeded(e -> showDetail(task.getValue()));
        task.setOnFailed(e -> message.setText("Could not inspect this shift summary. Please try selecting it again."));
        Thread worker = new Thread(task, "tolltrack-inspect-shift");
        worker.setDaemon(true);
        worker.start();
    }

    private void showDetail(ShiftAuditDetail detail) {
        ShiftAuditRecord r = detail.summary();
        StringBuilder modes = new StringBuilder();
        for (Transaction.PaymentMode mode : Transaction.PaymentMode.values())
            modes.append(mode).append(": ")
                    .append(money(detail.revenueByPaymentMode().getOrDefault(mode, BigDecimal.ZERO))).append('\n');
        Alert dialog = new Alert(Alert.AlertType.INFORMATION);
        dialog.setTitle("Shift audit details");
        dialog.setHeaderText("Shift " + r.shiftId() + " · " + r.status().name());
        dialog.setContentText("Operator: " + r.operatorName() + "\nDate: " + r.startedAt().format(DATE) + "\nStarted: "
                + r.startedAt().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss"))
                + "\nEnded: "
                + (r.endedAt() == null ? "—" : r.endedAt().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss")))
                + "\n\nRelated transactions: " + detail.transactionCount() + "\nRevenue from transactions: "
                + money(detail.calculatedRevenue())
                + "\nTotal revenue saved: " + money(r.totalRevenue()) + "\n\nRevenue by payment mode:\n" + modes
                + "\nExpected cash (CASH only): " + money(detail.calculatedCash()) + "\nExpected cash saved: "
                + money(r.expectedCash())
                + "\nPhysical cash recorded: " + money(r.physicalCash()) + "\nDiscrepancy (physical − expected): "
                + money(r.discrepancy())
                + "\nStatus: " + r.status().name() + "\n\nAudit view only. Historical records were not changed.");
        dialog.showAndWait();
    }

    private String money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
