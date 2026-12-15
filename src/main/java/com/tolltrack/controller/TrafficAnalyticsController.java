package com.tolltrack.controller;

import com.tolltrack.app.AppContext;
import com.tolltrack.model.*;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import java.time.LocalDate;

public final class TrafficAnalyticsController {
 private final AppContext app; private final ReportExportActions exporter;
 private TrafficReport current;
 @FXML private DatePicker startDate,endDate; @FXML private Button analyze,exportCsv,exportPdf; @FXML private ProgressIndicator progress; @FXML private Label status,peak,total; @FXML private BarChart<String,Number> chart; @FXML private TableView<HourlyTraffic> table; @FXML private TableColumn<HourlyTraffic,String> hourColumn,vehicleCountColumn;
 public TrafficAnalyticsController(AppContext app){this.app=app;exporter=new ReportExportActions(app);}
 @FXML private void initialize(){LocalDate today=LocalDate.now();startDate.setValue(today);endDate.setValue(today);progress.setVisible(false);exportCsv.setDisable(true);exportPdf.setDisable(true);hourColumn.setCellValueFactory(v->new ReadOnlyStringWrapper(v.getValue().label()));vehicleCountColumn.setCellValueFactory(v->new ReadOnlyStringWrapper(Integer.toString(v.getValue().vehicleCount())));}
 @FXML private void run(){if(startDate.getValue()==null||endDate.getValue()==null){status.setText("Choose both dates.");return;}if(startDate.getValue().isAfter(endDate.getValue())){status.setText("Start date must be on or before end date.");return;}analyze.setDisable(true);progress.setVisible(true);status.setText("Analyzing transaction recordsâ€¦");LocalDate from=startDate.getValue(),to=endDate.getValue();Task<TrafficReport> task=new Task<>(){@Override protected TrafficReport call()throws Exception{return app.trafficAnalytics().analyze(from,to);}};task.setOnSucceeded(e->{current=task.getValue();display(current);progress.setVisible(false);analyze.setDisable(false);exportCsv.setDisable(false);exportPdf.setDisable(false);});task.setOnFailed(e->{progress.setVisible(false);analyze.setDisable(false);status.setText("Traffic report could not be loaded. Check data files and try again.");});Thread worker=new Thread(task,"tolltrack-traffic-report");worker.setDaemon(true);worker.start();}
 private void display(TrafficReport report){table.getItems().setAll(report.hourlyBuckets());XYChart.Series<String,Number> series=new XYChart.Series<>();series.setName("Vehicles");for(HourlyTraffic b:report.hourlyBuckets())series.getData().add(new XYChart.Data<>(b.label(),b.vehicleCount()));chart.getData().setAll(java.util.List.of(series));total.setText("Total vehicles: "+report.totalVehicles());peak.setText(report.peakText());status.setText(report.totalVehicles()==0?"No transactions were recorded in this period; all hourly buckets are zero.":"Report period: "+report.periodText());}
 @FXML private void csv(){exporter.export(current,false,chart.getScene().getWindow(),status,progress,exportCsv,exportPdf);}
 @FXML private void pdf(){exporter.export(current,true,chart.getScene().getWindow(),status,progress,exportCsv,exportPdf);}
}

