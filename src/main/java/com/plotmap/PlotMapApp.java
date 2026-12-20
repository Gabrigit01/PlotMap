package com.plotmap;

import com.plotmap.controller.MainController;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;

import javafx.stage.Stage;

import java.net.URL;
import java.util.Objects;

public class PlotMapApp extends Application {

    @Override
    public void start(Stage stage) throws Exception {

        FXMLLoader loader = new FXMLLoader(
                Objects.requireNonNull(
                        PlotMapApp.class.getResource(
                                "/com/plotmap/view/main-view.fxml"
                        )
                )
        );

        Parent root = loader.load();

        Scene scene = new Scene(
                root,
                1100,
                760
        );

        scene.getStylesheets().add(
                Objects.requireNonNull(
                        PlotMapApp.class.getResource(
                                "/com/plotmap/css/application.css"
                        )
                ).toExternalForm()
        );

        URL iconResource = PlotMapApp.class.getResource(
                "/com/plotmap/images/app-icon.png"
        );

        if (iconResource != null) {

            stage.getIcons().add(
                    new Image(
                            iconResource.toExternalForm()
                    )
            );
        }

        MainController controller = loader.getController();

        stage.setTitle("Plot Map");

        stage.setMinWidth(800);

        stage.setMinHeight(600);

        stage.setScene(scene);

        stage.setOnCloseRequest(event -> {

            if (controller.isBusy()) {

                event.consume();
            }
        });

        stage.centerOnScreen();

        stage.show();
    }

    public static void main(String[] args) {

        launch(args);
    }
}