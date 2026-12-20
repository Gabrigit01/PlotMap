package com.plotmap.util;

import javafx.concurrent.Worker;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.web.WebView;
import javafx.util.Duration;

import java.io.IOException;
import java.io.InputStream;
import java.util.Base64;
import java.util.Map;

public final class WorkspaceLayout {

    private WorkspaceLayout() {
    }

    public static void install(FXMLLoader loader) {
        Map<String, Object> nodes = loader.getNamespace();
        BorderPane root = (BorderPane) nodes.get("workspaceRoot");
        VBox sidebar = (VBox) nodes.get("sidebar");
        VBox brandText = (VBox) nodes.get("brandText");
        Label subtitle = (Label) nodes.get("pageSubtitle");
        GridPane footer = (GridPane) nodes.get("exportBar");
        HBox statusBox = (HBox) nodes.get("statusBox");
        VBox destinationBox = (VBox) nodes.get("destinationBox");
        Button generate = (Button) nodes.get("generateButton");
        Button version = (Button) nodes.get("versionButton");
        Button navImport = (Button) nodes.get("navImport");
        Button navData = (Button) nodes.get("navData");
        Button navMap = (Button) nodes.get("navMap");
        Button navStyles = (Button) nodes.get("navStyles");
        Button navExport = (Button) nodes.get("navExport");
        Button importButton = (Button) nodes.get("importButton");
        Button destinationButton = (Button) nodes.get("destinationButton");
        Button[] navigation = {navImport, navData, navMap, navStyles, navExport, version};

        configureIcon(navImport, Icons.Type.IMPORT);
        configureIcon(navData, Icons.Type.TABLE);
        configureIcon(navMap, Icons.Type.MAP);
        configureIcon(navStyles, Icons.Type.STYLES);
        configureIcon(navExport, Icons.Type.EXPORT);
        configureIcon(version, Icons.Type.INFO);
        importButton.setGraphic(Icons.create(Icons.Type.IMPORT, "", 20));
        destinationButton.setGraphic(Icons.create(Icons.Type.FOLDER, "", 20));
        generate.setGraphic(Icons.create(Icons.Type.PLAY, "", 20));

        HBox brand = (HBox) brandText.getParent();
        ImageView emblem = Icons.logo(44, false);
        for (int i = 0; i < brand.getChildren().size(); i++) {
            if (brand.getChildren().get(i) instanceof ImageView) {
                brand.getChildren().set(i, emblem);
                break;
            }
        }
        Node sourceField = (Node) nodes.get("sourceField");
        if (sourceField.getParent() instanceof HBox filebar) {
            for (int i = 0; i < filebar.getChildren().size(); i++) {
                if (filebar.getChildren().get(i).getStyleClass().contains("pm-excel-icon")) {
                    filebar.getChildren().set(i, Icons.create(Icons.Type.IMPORT, "", 30));
                    break;
                }
            }
        }
        TabPane tabs = (TabPane) nodes.get("previewTabs");
        tabs.getTabs().get(0).setGraphic(Icons.create(Icons.Type.TABLE, "", 20));
        tabs.getTabs().get(1).setGraphic(Icons.create(Icons.Type.MAP, "", 20));
        Label statusDot = (Label) nodes.get("statusDot");
        statusDot.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        statusDot.setStyle("-fx-background-color: transparent; -fx-padding: 0;");
        Runnable statusGraphic = () -> statusDot.setGraphic(Icons.create(
                "!".equals(statusDot.getText()) ? Icons.Type.ERROR : Icons.Type.SUCCESS, "", 22));
        statusDot.textProperty().addListener((obs, old, value) -> statusGraphic.run());
        statusGraphic.run();

        sidebar.prefWidthProperty().unbind();
        Runnable update = () -> {
            double width = root.getWidth() > 0 ? root.getWidth() : 1100;
            double height = root.getHeight();
            boolean compact = width < 900;
            boolean stacked = width < 1100;
            boolean narrow = width < 620;
            boolean shortWindow = height > 0 && height < 580;
            setClass(root, "compact", compact);
            setClass(root, "short-window", shortWindow);

            double sidebarWidth = compact ? 68 : width >= 1440 ? 240 : width >= 1100 ? 218 : 190;
            sidebar.setMinWidth(sidebarWidth);
            sidebar.setPrefWidth(sidebarWidth);
            sidebar.setMaxWidth(sidebarWidth);
            emblem.setFitWidth(compact ? 36 : 44);
            emblem.setFitHeight(compact ? 36 : 44);
            brandText.setManaged(!compact);
            brandText.setVisible(!compact);
            subtitle.setManaged(!shortWindow);
            subtitle.setVisible(!shortWindow);
            for (Button button : navigation) {
                button.setContentDisplay(compact ? ContentDisplay.GRAPHIC_ONLY : ContentDisplay.LEFT);
            }
            importButton.setText(compact ? "Importer" : "Importer Excel");
            generate.setText(width < 900 ? "Exporter KML" : "Générer le fichier KML");
            if (narrow) {
                position(statusBox, 0, 0, 3);
                position(destinationBox, 0, 1, 3);
                position(generate, 0, 2, 3);
            } else if (stacked) {
                position(statusBox, 0, 0, 3);
                position(destinationBox, 0, 1, 2);
                position(generate, 2, 1, 1);
            } else {
                position(statusBox, 0, 0, 1);
                position(destinationBox, 1, 0, 1);
                position(generate, 2, 0, 1);
            }
            generate.setMaxWidth(Double.MAX_VALUE);
            footer.requestLayout();
        };
        root.widthProperty().addListener((obs, old, value) -> update.run());
        root.heightProperty().addListener((obs, old, value) -> update.run());

        WebView webView = (WebView) nodes.get("mapWebView");
        var mapCss = WorkspaceLayout.class.getResource("/com/plotmap/map/refinement.css");
        if (mapCss != null) webView.getEngine().setUserStyleSheetLocation(mapCss.toExternalForm());
        installMapGraphic(webView);
        update.run();
    }

    private static void installMapGraphic(WebView webView) {
        try (InputStream input = WorkspaceLayout.class.getResourceAsStream("/com/plotmap/icons/settings.png")) {
            if (input == null) return;
            String url = "data:image/png;base64," + Base64.getEncoder().encodeToString(input.readAllBytes());
            Runnable apply = () -> {
                try {
                    webView.getEngine().executeScript("(function(){var b=document.getElementById('stylesButton');" +
                            "if(!b||b.querySelector('img[data-plotmap]'))return;" +
                            "var i=document.createElement('img');i.src='" + url + "';" +
                            "i.alt='';i.width=22;i.height=22;i.setAttribute('data-plotmap','1');" +
                            "var s=b.querySelector('svg');if(s)b.replaceChild(i,s);else b.insertBefore(i,b.firstChild);})()");
                } catch (RuntimeException ignored) {
                }
            };
            webView.getEngine().getLoadWorker().stateProperty().addListener((obs, old, state) -> {
                if (state == Worker.State.SUCCEEDED) apply.run();
            });
            if (webView.getEngine().getLoadWorker().getState() == Worker.State.SUCCEEDED) apply.run();
        } catch (IOException ignored) {
        }
    }

    private static void configureIcon(Button button, Icons.Type type) {
        button.setGraphic(Icons.create(type, "", 24));
        button.setAccessibleText(button.getText());
        Tooltip tooltip = new Tooltip(button.getText());
        tooltip.setShowDelay(Duration.millis(300));
        button.setTooltip(tooltip);
    }

    private static void setClass(BorderPane root, String name, boolean enabled) {
        if (enabled) {
            if (!root.getStyleClass().contains(name)) root.getStyleClass().add(name);
        } else root.getStyleClass().remove(name);
    }

    private static void position(Node node, int column, int row, int span) {
        GridPane.setColumnIndex(node, column);
        GridPane.setRowIndex(node, row);
        GridPane.setColumnSpan(node, span);
    }
}
