package com.plotmap.util;

import javafx.fxml.FXMLLoader;

import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;

import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import javafx.scene.web.WebView;

import javafx.util.Duration;

import java.util.Map;

public final class WorkspaceLayout {

    private WorkspaceLayout() {
    }

    public static void install(FXMLLoader loader) {

        Map<String, Object> nodes =
                loader.getNamespace();

        BorderPane root =
                (BorderPane) nodes.get("workspaceRoot");

        VBox sidebar =
                (VBox) nodes.get("sidebar");

        VBox brandText =
                (VBox) nodes.get("brandText");

        Label subtitle =
                (Label) nodes.get("pageSubtitle");

        GridPane footer =
                (GridPane) nodes.get("exportBar");

        HBox statusBox =
                (HBox) nodes.get("statusBox");

        VBox destinationBox =
                (VBox) nodes.get("destinationBox");

        Button generate =
                (Button) nodes.get("generateButton");

        Button version =
                (Button) nodes.get("versionButton");

        Button navImport =
                (Button) nodes.get("navImport");

        Button navData =
                (Button) nodes.get("navData");

        Button navMap =
                (Button) nodes.get("navMap");

        Button navStyles =
                (Button) nodes.get("navStyles");

        Button navExport =
                (Button) nodes.get("navExport");

        Button importButton =
                (Button) nodes.get("importButton");

        Button destinationButton =
                (Button) nodes.get("destinationButton");

        Button[] navigation = {

                navImport,
                navData,
                navMap,
                navStyles,
                navExport,
                version
        };

        configureIcon(navImport, Icons.Type.IMPORT);
        configureIcon(navData, Icons.Type.TABLE);
        configureIcon(navMap, Icons.Type.MAP);
        configureIcon(navStyles, Icons.Type.SETTINGS);
        configureIcon(navExport, Icons.Type.EXPORT);
        configureIcon(version, Icons.Type.INFO);

        importButton.setGraphic(
                Icons.create(
                        Icons.Type.FOLDER,
                        "pm-action-icon"
                )
        );

        destinationButton.setGraphic(
                Icons.create(
                        Icons.Type.FOLDER,
                        "pm-action-icon"
                )
        );

        generate.setGraphic(
                Icons.create(
                        Icons.Type.PLAY,
                        "pm-white-icon"
                )
        );

        sidebar.prefWidthProperty().unbind();

        Runnable update = () -> {

            double width = root.getWidth();

            double height = root.getHeight();

            if (width <= 0) {

                width = 1100;
            }

            boolean compact = width < 900;

            boolean stacked = width < 1100;

            boolean narrow = width < 690;

            boolean shortWindow = height > 0
                    && height < 580;

            setClass(root, "compact", compact);

            setClass(root, "short-window", shortWindow);

            double sidebarWidth;

            if (compact) {

                sidebarWidth = 68;

            } else if (width >= 1440) {

                sidebarWidth = 240;

            } else if (width >= 1100) {

                sidebarWidth = 218;

            } else {

                sidebarWidth = 190;
            }

            sidebar.setMinWidth(sidebarWidth);
            sidebar.setPrefWidth(sidebarWidth);
            sidebar.setMaxWidth(sidebarWidth);

            brandText.setManaged(!compact);
            brandText.setVisible(!compact);

            subtitle.setManaged(!shortWindow);
            subtitle.setVisible(!shortWindow);

            for (Button button : navigation) {

                button.setContentDisplay(
                        compact
                                ? ContentDisplay.GRAPHIC_ONLY
                                : ContentDisplay.LEFT
                );
            }

            importButton.setText(
                    compact
                            ? "Importer"
                            : "Importer Excel"
            );

            generate.setText(
                    narrow
                            ? "Exporter KML"
                            : "Générer le fichier KML"
            );

            if (narrow) {

                position(statusBox, 0, 0, 3);

                position(destinationBox, 0, 1, 3);

                position(generate, 0, 2, 3);

                generate.setMaxWidth(
                        Double.MAX_VALUE
                );

            } else if (stacked) {

                position(statusBox, 0, 0, 3);

                position(destinationBox, 0, 1, 2);

                position(generate, 2, 1, 1);

                generate.setMaxWidth(
                        Double.MAX_VALUE
                );

            } else {

                position(statusBox, 0, 0, 1);

                position(destinationBox, 1, 0, 1);

                position(generate, 2, 0, 1);

                generate.setMaxWidth(
                        Double.MAX_VALUE
                );
            }

            footer.requestLayout();
        };

        root.widthProperty().addListener(
                (observable, oldValue, newValue) ->
                        update.run()
        );

        root.heightProperty().addListener(
                (observable, oldValue, newValue) ->
                        update.run()
        );

        WebView webView =
                (WebView) nodes.get("mapWebView");

        var mapCss = WorkspaceLayout.class.getResource(
                "/com/plotmap/map/refinement.css"
        );

        if (mapCss != null) {

            webView.getEngine()
                    .setUserStyleSheetLocation(
                            mapCss.toExternalForm()
                    );
        }

        update.run();
    }

    private static void configureIcon(
            Button button,
            Icons.Type type
    ) {

        button.setGraphic(
                Icons.create(
                        type,
                        "pm-nav-icon"
                )
        );

        button.setAccessibleText(
                button.getText()
        );

        Tooltip tooltip = new Tooltip(
                button.getText()
        );

        tooltip.setShowDelay(
                Duration.millis(300)
        );

        button.setTooltip(tooltip);
    }

    private static void setClass(
            BorderPane root,
            String name,
            boolean enabled
    ) {

        if (enabled) {

            if (!root.getStyleClass().contains(name)) {

                root.getStyleClass().add(name);
            }

        } else {

            root.getStyleClass().remove(name);
        }
    }

    private static void position(
            javafx.scene.Node node,
            int column,
            int row,
            int span
    ) {

        GridPane.setColumnIndex(node, column);

        GridPane.setRowIndex(node, row);

        GridPane.setColumnSpan(node, span);
    }
}