package com.tolltrack.controller;

import com.tolltrack.app.AppContext;
import com.tolltrack.model.TollRate;
import com.tolltrack.model.Transaction;
import com.tolltrack.model.VehicleCategory;
import com.tolltrack.util.RegistrationValidator;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;

public final class RecordPassageController {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss");
    private final AppContext app;
    private List<TollRate> rates = List.of();
    @FXML
    private TextField registration;
    @FXML
    private ComboBox<TollRate> category;
    @FXML
    private Label fee;
    @FXML
    private ComboBox<Transaction.PaymentMode> paymentMode;
    @FXML
    private CheckBox collected;
    @FXML
    private Button recordButton;
    @FXML
    private ProgressIndicator progress;
    @FXML
    private Label message;
    @FXML
    private TableView<Transaction> recentTable;

    public RecordPassageController(AppContext app) {
        this.app = app;
    }

    @FXML
    private void initialize() {
        paymentMode.getItems().setAll(Transaction.PaymentMode.values());
        paymentMode.getSelectionModel().select(Transaction.PaymentMode.CASH);
        category.setCellFactory(v -> new ListCell<>() {
            @Override
            protected void updateItem(TollRate item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.category().name());
            }
        });
        category.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(TollRate item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.category().name());
            }
        });
        category.valueProperty()
                .addListener((obs, old, value) -> fee.setText(value == null ? "Ã¢â‚¬â€" : money(value.amount())));
        configureRecentTable();
        loadRates();
        loadRecent();
        progress.setVisible(false);
    }

    private void configureRecentTable() {
        textColumn(recentTable, 0, Transaction::vehicleRegistration);
        textColumn(recentTable, 1, t -> t.category().name());
        textColumn(recentTable, 2, t -> money(t.tollFee()));
        textColumn(recentTable, 3, t -> t.occurredAt().format(DateTimeFormatter.ofPattern("dd MMM HH:mm")));
        textColumn(recentTable, 4, t -> t.paymentMode().name());
    }

    @SuppressWarnings("unchecked")
    private <T> void textColumn(TableView<T> view, int index, Function<T, String> display) {
        TableColumn<T, String> column = (TableColumn<T, String>) view.getColumns().get(index);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(display.apply(cell.getValue())));
    }

    private void loadRates() {
        Task<List<TollRate>> task = new Task<>() {
            @Override
            protected List<TollRate> call() throws Exception {
                return app.tollRates().currentRates();
            }
        };
        task.setOnSucceeded(e -> {
            rates = task.getValue();
            category.getItems().setAll(rates);
            if (!rates.isEmpty())
                category.getSelectionModel().selectFirst();
            else
                message.setText("No vehicle categories with toll rates are configured.");
        });
        task.setOnFailed(e -> message.setText(
                "Could not load vehicle categories and toll rates. Check the database and retry by reopening this page."));
        Thread worker = new Thread(task, "tolltrack-load-rates");
        worker.setDaemon(true);
        worker.start();
    }

    private void loadRecent() {
        Task<List<Transaction>> task = new Task<>() {
            @Override
            protected List<Transaction> call() throws Exception {
                return app.transactionSearch().recentForCurrentShift();
            }
        };
        task.setOnSucceeded(e -> recentTable.getItems().setAll(task.getValue()));
        task.setOnFailed(e -> {
            if (message.getText().isBlank())
                message.setText("Recent passage records are unavailable right now.");
        });
        Thread worker = new Thread(task, "tolltrack-recent-records");
        worker.setDaemon(true);
        worker.start();
    }

    @FXML
    private void recordPassage() {
        if (registration.getText() == null || registration.getText().trim().isEmpty()) {
            message.setText("Enter a vehicle registration number.");
            registration.requestFocus();
            return;
        }
        try {
            RegistrationValidator.normalize(registration.getText());
        } catch (IllegalArgumentException ex) {
            message.setText(ex.getMessage());
            registration.requestFocus();
            return;
        }
        TollRate selected = category.getValue();
        if (selected == null) {
            message.setText("Select a vehicle category with a current toll rate.");
            category.requestFocus();
            return;
        }
        if (paymentMode.getValue() == null) {
            message.setText("Select the payment mode.");
            paymentMode.requestFocus();
            return;
        }
        if (!collected.isSelected()) {
            message.setText("Confirm that payment was collected before recording this passage.");
            collected.requestFocus();
            return;
        }
        String plate = registration.getText();
        Transaction.PaymentMode mode = paymentMode.getValue();
        setSaving(true);
        message.setText("Saving transactionÃ¢â‚¬Â¦");
        Task<Transaction> task = new Task<>() {
            @Override
            protected Transaction call() throws Exception {
                return app.recordPassage().record(plate, selected.category(), mode);
            }
        };
        task.setOnSucceeded(e -> {
            Transaction saved = task.getValue();
            setSaving(false);
            message.setText("");
            Alert receipt = new Alert(Alert.AlertType.INFORMATION);
            receipt.setTitle("Passage recorded");
            receipt.setHeaderText("Transaction saved successfully");
            receipt.setContentText("Transaction ID: " + saved.transactionId() + "\nRegistration: "
                    + saved.vehicleRegistration() + "\nCategory: " + saved.category().name() + "\nToll fee: "
                    + money(saved.tollFee()) + "\nPayment: " + saved.paymentMode() + "\nTime: "
                    + saved.occurredAt().format(DATE_TIME) + "\nOperator: " + saved.operatorName());
            receipt.showAndWait();
            registration.clear();
            collected.setSelected(false);
            paymentMode.getSelectionModel().select(Transaction.PaymentMode.CASH);
            category.getSelectionModel().clearSelection();
            if (!rates.isEmpty())
                category.getSelectionModel().selectFirst();
            fee.setText(category.getValue() == null ? "Ã¢â‚¬â€" : money(category.getValue().amount()));
            loadRecent();
            registration.requestFocus();
        });
        task.setOnFailed(e -> {
            setSaving(false);
            message.setText(friendly(task.getException()));
        });
        Thread worker = new Thread(task, "tolltrack-record-passage");
        worker.setDaemon(true);
        worker.start();
    }

    private void setSaving(boolean saving) {
        recordButton.setDisable(saving);
        registration.setDisable(saving);
        category.setDisable(saving);
        paymentMode.setDisable(saving);
        collected.setDisable(saving);
        progress.setVisible(saving);
    }

    private String money(java.math.BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String friendly(Throwable ex) {
        if (ex instanceof IllegalArgumentException || ex instanceof IllegalStateException
                || ex instanceof SecurityException)
            return ex.getMessage();
        if (ex instanceof com.tolltrack.storage.StorageException) {
            String msg = ex.getMessage();
            return (msg == null || msg.isBlank())
                    ? "Could not save the passage. Check the data files and try again. Your entries are preserved."
                    : msg;
        }
        return "Could not save the passage. Check the data files and try again. Your entries are preserved.";
    }
}



