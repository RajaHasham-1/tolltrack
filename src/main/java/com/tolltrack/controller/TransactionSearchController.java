package com.tolltrack.controller;

import com.tolltrack.app.AppContext;
import com.tolltrack.model.TollRate;
import com.tolltrack.model.Transaction;
import com.tolltrack.model.TransactionFilter;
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

public final class TransactionSearchController {
    private final AppContext app;
    @FXML private TextField registration;
    @FXML private DatePicker startDate;
    @FXML private DatePicker endDate;
    @FXML private ComboBox<VehicleCategory> category;
    @FXML private Button searchButton;
    @FXML private ProgressIndicator progress;
    @FXML private Label message;
    @FXML private TableView<Transaction> results;
    public TransactionSearchController(AppContext app) { this.app = app; }
    @FXML private void initialize() {
        category.setPromptText("All categories");
        category.setCellFactory(v -> new ListCell<>() { @Override protected void updateItem(VehicleCategory item, boolean empty) { super.updateItem(item, empty); setText(empty || item == null ? null : item.name()); } });
        category.setButtonCell(new ListCell<>() { @Override protected void updateItem(VehicleCategory item, boolean empty) { super.updateItem(item, empty); setText(empty || item == null ? "All categories" : item.name()); } });
        configureTable(); progress.setVisible(false); loadCategories(); search();
    }
    private void configureTable() {
        textColumn(0, t -> t.transactionId().toString()); textColumn(1, Transaction::vehicleRegistration);
        textColumn(2, t -> t.category().name()); textColumn(3, t -> money(t.tollFee()));
        textColumn(4, t -> t.occurredAt().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss")));
        textColumn(5, t -> t.paymentMode().name()); textColumn(6, Transaction::operatorName);
    }
    @SuppressWarnings("unchecked") private <T> void textColumn(int index, Function<Transaction,String> display) {
        TableColumn<Transaction,String> column = (TableColumn<Transaction,String>) results.getColumns().get(index);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(display.apply(cell.getValue())));
    }
    private void loadCategories() {
        Task<List<TollRate>> task = new Task<>() { @Override protected List<TollRate> call() throws Exception { return app.tollRates().currentRates(); } };
        task.setOnSucceeded(e -> category.getItems().setAll(task.getValue().stream().map(TollRate::category).toList()));
        task.setOnFailed(e -> message.setText("Vehicle categories could not be loaded. Search can still run without a category filter."));
        Thread worker = new Thread(task, "tolltrack-search-categories"); worker.setDaemon(true); worker.start();
    }
    @FXML private void search() {
        String plate = registration.getText() == null ? "" : registration.getText().trim();
        if (!plate.isEmpty()) {
            try { plate = RegistrationValidator.normalize(plate); }
            catch (IllegalArgumentException ex) { message.setText(ex.getMessage()); registration.requestFocus(); return; }
        }
        if (startDate.getValue() != null && endDate.getValue() != null && startDate.getValue().isAfter(endDate.getValue())) { message.setText("Start date must be on or before end date."); return; }
        Long categoryId = category.getValue() == null ? null : category.getValue().categoryId();
        final String filterPlate = plate;
        TransactionFilter filter = new TransactionFilter(filterPlate, startDate.getValue(), endDate.getValue(), categoryId);
        searchButton.setDisable(true); progress.setVisible(true); message.setText("Loading transactions…");
        Task<List<Transaction>> task = new Task<>() { @Override protected List<Transaction> call() throws Exception { return app.transactionSearch().search(filter); } };
        task.setOnSucceeded(e -> {
            List<Transaction> rows = task.getValue(); results.getItems().setAll(rows); progress.setVisible(false); searchButton.setDisable(false);
            message.setText(rows.isEmpty() ? "No transactions match these filters." : rows.size() + (filter.isEmpty() ? " latest transactions shown." : " transactions found (up to 500 shown)."));
        });
        task.setOnFailed(e -> { progress.setVisible(false); searchButton.setDisable(false); message.setText("Could not load transactions. Check the database connection and try again."); });
        Thread worker = new Thread(task, "tolltrack-transaction-search"); worker.setDaemon(true); worker.start();
    }
    @FXML private void clearFilters() { registration.clear(); startDate.setValue(null); endDate.setValue(null); category.getSelectionModel().clearSelection(); search(); }
    private String money(java.math.BigDecimal amount) { return amount.setScale(2, RoundingMode.HALF_UP).toPlainString(); }
}
