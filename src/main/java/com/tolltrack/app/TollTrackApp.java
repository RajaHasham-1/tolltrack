package com.tolltrack.app;

import com.tolltrack.config.AppConfig;
import com.tolltrack.config.ConnectionFactory;
import com.tolltrack.storage.DataBootstrap;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class TollTrackApp extends Application {
    @Override public void start(Stage stage) throws Exception {
        Scene scene = new Scene(new javafx.scene.layout.StackPane(), 1200, 760);
        scene.getStylesheets().add(getClass().getResource("/com/tolltrack/css/app.css").toExternalForm());
        stage.setTitle("TollTrack | Toll Collection Management"); stage.setMinWidth(960); stage.setMinHeight(640); stage.setScene(scene); stage.show();
        ConnectionFactory connections = new ConnectionFactory(AppConfig.load());
        new DataBootstrap(connections.store()).ensure();
        new AppContext(stage, connections).showLogin();
    }
    public static void main(String[] args) { launch(args); }
}
