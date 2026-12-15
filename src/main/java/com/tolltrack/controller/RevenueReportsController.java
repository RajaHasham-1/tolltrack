package com.tolltrack.controller;

import com.tolltrack.app.AppContext;
import com.tolltrack.model.*;
import com.tolltrack.util.ReportPeriods;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public final class RevenueReportsController {
 private enum Kind { DAILY("Daily"), WEEKLY("Weekly"), CUSTOM("Custom date range"); private final String label;Kind(String l){label=l;}@Override public String toString(){return label;} }
 private final AppContext app;private final ReportExportActions exporter;private RevenueReport current;
 @FXML private ComboBox<Kind> kind;@FXML private DatePicker startDate,endDate;@FXML private HBox customDates;@FXML private Button generate,exportCsv,exportPdf;@FXML private ProgressIndicator progress;@FXML private Label status,totalRevenue,vehicleCount,average;@FXML private TableView<CategoryRevenue> categoryTable;@FXML private TableView<PaymentRevenue> paymentTable;
 public RevenueReportsController(AppContext app){this.app=app;exporter=new ReportExportActions(app);}
 @FXML private void initialize(){kind.getItems().setAll(Kind.values());kind.getSelectionModel().select(Kind.DAILY);startDate.setValue(LocalDate.now());endDate.setValue(LocalDate.now());customDates.setVisible(false);customDates.setManaged(false);progress.setVisible(false);exportCsv.setDisable(true);exportPdf.setDisable(true);columns();}
 @FXML private void periodChanged(){Kind selected=kind.getValue();boolean custom=selected==Kind.CUSTOM;customDates.setVisible(custom);customDates.setManaged(custom);if(selected==Kind.DAILY){startDate.setValue(LocalDate.now());endDate.setValue(LocalDate.now());}else if(selected==Kind.WEEKLY){ReportPeriod week=ReportPeriods.weekly(LocalDate.now());startDate.setValue(week.startDate());endDate.setValue(week.endDateInclusive());}}
 private void columns(){textCol(categoryTable,0,r->r.categoryName());textCol(categoryTable,1,r->Long.toString(r.vehicleCount()));textCol(categoryTable,2,r->money(r.revenue()));textCol(paymentTable,0,r->r.paymentMode().name());textCol(paymentTable,1,r->Long.toString(r.transactionCount()));textCol(paymentTable,2,r->money(r.revenue()));}
 @SuppressWarnings("unchecked")private <T>void textCol(TableView<T> table,int i,java.util.function.Function<T,String> f){TableColumn<T,String> c=(TableColumn<T,String>)table.getColumns().get(i);c.setCellValueFactory(v->new ReadOnlyStringWrapper(f.apply(v.getValue())));}
 @FXML private void generate(){try{ReportPeriod period=switch(kind.getValue()){case DAILY->ReportPeriods.daily(LocalDate.now());case WEEKLY->ReportPeriods.weekly(LocalDate.now());case CUSTOM->ReportPeriods.custom(startDate.getValue(),endDate.getValue());};load(period);}catch(IllegalArgumentException ex){status.setText(ex.getMessage());}}
 private void load(ReportPeriod period){generate.setDisable(true);progress.setVisible(true);status.setText("Generating report from transactionsâ€¦");Task<RevenueReport> task=new Task<>(){@Override protected RevenueReport call()throws Exception{return app.revenueReports().generate(period);}};task.setOnSucceeded(e->{current=task.getValue();totalRevenue.setText(money(current.totalRevenue()));vehicleCount.setText(Long.toString(current.transactionCount()));average.setText(money(current.averageTollPerVehicle()));categoryTable.getItems().setAll(current.byCategory());paymentTable.getItems().setAll(current.byPaymentMode());status.setText(current.transactionCount()==0?"No transactions match this period. The zero-total report is ready to export.":"Report period: "+current.periodText());generate.setDisable(false);progress.setVisible(false);exportCsv.setDisable(false);exportPdf.setDisable(false);});task.setOnFailed(e->{generate.setDisable(false);progress.setVisible(false);status.setText("Revenue report could not be generated. Check data files and try again.");});Thread worker=new Thread(task,"tolltrack-revenue-report");worker.setDaemon(true);worker.start();}
 @FXML private void csv(){exporter.export(current,false,totalRevenue.getScene().getWindow(),status,progress,exportCsv,exportPdf);}
 @FXML private void pdf(){exporter.export(current,true,totalRevenue.getScene().getWindow(),status,progress,exportCsv,exportPdf);}
 private String money(BigDecimal n){return n.setScale(2,RoundingMode.HALF_UP).toPlainString();}
}

