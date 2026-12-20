package com.plotmap;

import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class PlotMapApp extends Application {

    @Override
    public void start(Stage stage) {

        Label title = new Label("Plot Map");

        title.setStyle(
            "-fx-font-size: 32px;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: #0F172A;"
        );

        Label subtitle = new Label(
            "Conversion de données géographiques Excel en KML"
        );

        subtitle.setStyle(
            "-fx-font-size: 14px;" +
            "-fx-text-fill: #64748B;"
        );

        VBox root = new VBox(15, title, subtitle);

        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: #F1F5F9;");

        Scene scene = new Scene(root, 1000, 700);

        stage.setTitle("Plot Map");
        stage.setMinWidth(850);
        stage.setMinHeight(600);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}