package com.tolltrack.controller;

import com.tolltrack.app.AppContext;
import com.tolltrack.model.*;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.function.Function;

public final class ExecutiveDashboardController {
    private final AppContext app;
    @FXML private Label revenue, vehicles, operators, message;
    @FXML private ProgressIndicator progress;
    @FXML private TableView<Transaction> recent;
    @FXML private Button refresh;
    public ExecutiveDashboardController(AppContext app){this.app=app;}
    @FXML private void initialize(){ textColumn(0,t->t.occurredAt().format(DateTimeFormatter.ofPattern("HH:mm:ss")));textColumn(1,Transaction::vehicleRegistration);textColumn(2,t->t.category().name());textColumn(3,t->money(t.tollFee()));textColumn(4,Transaction::operatorName);progress.setVisible(false);load(); }
    @FXML private void load(){refresh.setDisable(true);progress.setVisible(true);message.setText("Loading today's actual database totalsâ€¦");Task<DashboardMetrics> task=new Task<>(){@Override protected DashboardMetrics call()throws Exception{return app.executiveDashboard().today();}};task.setOnSucceeded(e->{var m=task.getValue();revenue.setText(money(m.todaysRevenue()));vehicles.setText(Long.toString(m.todaysVehicles()));operators.setText(Long.toString(m.activeOperators()));recent.getItems().setAll(m.recentTransactions());message.setText(m.todaysVehicles()==0?"No vehicles recorded today.":"Today's totals refreshed from data files.");progress.setVisible(false);refresh.setDisable(false);});task.setOnFailed(e->{message.setText("Dashboard data could not be loaded. Check data files and refresh.");progress.setVisible(false);refresh.setDisable(false);});Thread worker=new Thread(task,"tolltrack-dashboard-metrics");worker.setDaemon(true);worker.start();}
    private String money(java.math.BigDecimal n){return n.setScale(2,RoundingMode.HALF_UP).toPlainString();}
    @SuppressWarnings("unchecked")private void textColumn(int index,Function<Transaction,String> display){TableColumn<Transaction,String> col=(TableColumn<Transaction,String>)recent.getColumns().get(index);col.setCellValueFactory(c->new ReadOnlyStringWrapper(display.apply(c.getValue())));}
}

