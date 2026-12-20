package com.plotmap;

import com.plotmap.controller.MainController;

import com.plotmap.util.WindowLayout;
import com.plotmap.util.WorkspaceLayout;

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
                        getClass().getResource(
                                "/com/plotmap/view/main-view.fxml"
                        )
                )
        );

        Parent root = loader.load();

        Scene scene = new Scene(root);

        scene.getStylesheets().add(
                Objects.requireNonNull(
                        getClass().getResource(
                                "/com/plotmap/css/application.css"
                        )
                ).toExternalForm()
        );

        URL icon = getClass().getResource(
                "/com/plotmap/images/app-icon.png"
        );

        if (icon != null) {

            stage.getIcons().add(
                    new Image(icon.toExternalForm())
            );
        }

        MainController controller = loader.getController();

        stage.setTitle("Plot Map");

        stage.setScene(scene);

        stage.setResizable(true);

        WorkspaceLayout.install(loader);

        WindowLayout.fit(
                stage,
                null,
                1360,
                850,
                640,
                440
        );

        stage.setOnCloseRequest(event -> {

            if (controller.isBusy()) {

                event.consume();
            }
        });

        stage.show();
    }

    public static void main(String[] args) {

        launch(args);
    }
}