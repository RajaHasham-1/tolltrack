package com.tolltrack.controller;

import com.tolltrack.model.ReportSnapshot;
import com.tolltrack.service.ReportExportService;
import com.tolltrack.app.AppContext;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import java.nio.file.Path;
import java.util.Locale;

final class ReportExportActions {
    private record ExportResult(Path path, boolean auditRecorded) {
    }

    private final AppContext app;

    ReportExportActions(AppContext app) {
        this.app = app;
    }

    void export(ReportSnapshot report, boolean pdf, Window owner, Label status, ProgressIndicator progress,
            Button... buttons) {
        if (report == null) {
            status.setText("Generate a report before exporting.");
            return;
        }
        String extension = pdf ? ".pdf" : ".csv";
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export " + report.title());
        chooser.getExtensionFilters()
                .add(new FileChooser.ExtensionFilter(pdf ? "PDF document" : "CSV spreadsheet", "*" + extension));
        String base = report.title().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        chooser.setInitialFileName(base + extension);
        java.io.File selection = chooser.showSaveDialog(owner);
        if (selection == null)
            return;
        Path path = selection.toPath();
        if (!path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(extension))
            path = path.resolveSibling(path.getFileName() + extension);
        final Path destination = path;
        final ReportSnapshot snapshot = report;
        for (Button button : buttons)
            button.setDisable(true);
        progress.setVisible(true);
        status.setText("Writing export…");
        Task<ExportResult> task = new Task<>() {
            @Override
            protected ExportResult call() throws Exception {
                if (pdf)
                    app.reportExports().writePdf(snapshot, destination);
                else
                    app.reportExports().writeCsv(snapshot, destination);
                boolean logged = true;
                try {
                    Long actor = app.sessions().current().map(s -> s.userId()).orElse(null);
                    app.auditLog().record(actor, "REPORT_EXPORTED", snapshot.title(),
                            "format=" + (pdf ? "PDF" : "CSV") + "; period=" + snapshot.periodText());
                } catch (Exception ex) {
                    logged = false;
                    java.util.logging.Logger.getLogger(ReportExportActions.class.getName())
                            .warning("Report was exported but its audit event could not be recorded.");
                }
                return new ExportResult(destination, logged);
            }
        };
        task.setOnSucceeded(e -> {
            progress.setVisible(false);
            for (Button button : buttons)
                button.setDisable(false);
            ExportResult result = task.getValue();
            status.setText(result.auditRecorded() ? "Export saved: " + result.path().getFileName()
                    : "Export saved, but the audit event could not be recorded.");
        });
        task.setOnFailed(e -> {
            progress.setVisible(false);
            for (Button button : buttons)
                button.setDisable(false);
            status.setText("Export failed. Check that the destination is writable and try again.");
        });
        Thread worker = new Thread(task, "tolltrack-report-export");
        worker.setDaemon(true);
        worker.start();
    }
}
