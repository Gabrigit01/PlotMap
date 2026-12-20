package com.plotmap.util;

import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.net.URL;
import java.util.Comparator;

public final class WindowLayout {

    private static boolean dialogPolicyInstalled;

    private WindowLayout() {
    }

    public static void fit(Stage stage, Window owner,
                           double preferredWidth, double preferredHeight,
                           double minimumWidth, double minimumHeight) {
        installDialogPolicy();
        Rectangle2D bounds = findScreen(owner).getVisualBounds();
        double width = Math.max(1, Math.min(preferredWidth, bounds.getWidth() - 16));
        double height = Math.max(1, Math.min(preferredHeight, bounds.getHeight() - 16));

        stage.setMinWidth(Math.min(minimumWidth, width));
        stage.setMinHeight(Math.min(minimumHeight, height));
        stage.setWidth(width);
        stage.setHeight(height);

        double cx = owner == null ? bounds.getMinX() + bounds.getWidth() / 2
                : owner.getX() + owner.getWidth() / 2;
        double cy = owner == null ? bounds.getMinY() + bounds.getHeight() / 2
                : owner.getY() + owner.getHeight() / 2;
        stage.setX(clamp(cx - width / 2, bounds.getMinX(), bounds.getMaxX() - width));
        stage.setY(clamp(cy - height / 2, bounds.getMinY(), bounds.getMaxY() - height));
    }

    public static Scene secondaryScene(Parent content) {
        if (content.getStyleClass().contains("pm-style-window")) {
            Scene scene = new Scene(content);
            addStylesheet(scene, "/com/plotmap/css/application.css");
            addStylesheet(scene, "/com/plotmap/css/secondary.css");
            return scene;
        }

        ScrollPane viewport = new ScrollPane(content);
        viewport.getStyleClass().add("pm-secondary");
        content.getStyleClass().add("pm-secondary-content");
        viewport.setFitToWidth(true);
        viewport.setFitToHeight(true);
        viewport.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        viewport.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        viewport.setMinSize(0, 0);
        viewport.setPrefViewportWidth(900);
        viewport.setPrefViewportHeight(690);

        Scene scene = new Scene(viewport);
        addStylesheet(scene, "/com/plotmap/css/application.css");
        addStylesheet(scene, "/com/plotmap/css/secondary.css");
        content.applyCss();

        if (content instanceof Region region) {
            double width = Math.max(740, region.minWidth(-1));
            double height = Math.max(680, Math.max(region.minHeight(width), region.prefHeight(width)));
            region.setMinWidth(width);
            region.setMinHeight(height);
        }
        return scene;
    }

    public static void installDialogPolicy() {
        if (dialogPolicyInstalled) return;
        dialogPolicyInstalled = true;

        Window.getWindows().addListener((ListChangeListener<Window>) change -> {
            while (change.next()) {
                if (!change.wasAdded()) continue;
                for (Window window : change.getAddedSubList()) {
                    if (window instanceof Stage stage) {
                        Platform.runLater(() -> adaptDialog(stage));
                    }
                }
            }
        });
    }

    private static void adaptDialog(Stage stage) {
        if (!stage.isShowing() || stage.getScene() == null
                || !(stage.getScene().getRoot() instanceof DialogPane pane)) return;
        if (Boolean.TRUE.equals(pane.getProperties().get("plotmap.adapted"))) return;
        pane.getProperties().put("plotmap.adapted", true);

        Window owner = stage.getOwner();
        Rectangle2D bounds = findScreen(owner).getVisualBounds();
        double availableWidth = Math.max(1, bounds.getWidth() - 16);
        double availableHeight = Math.max(1, bounds.getHeight() - 16);
        double width = Math.min(540, availableWidth);

        addStylesheet(stage.getScene(), "/com/plotmap/css/secondary.css");
        pane.getStyleClass().add("pm-dialog");
        pane.setMinSize(0, 0);
        pane.setPrefWidth(Math.max(1, width - 20));
        stage.setResizable(true);
        if (stage.getIcons().isEmpty()) stage.getIcons().add(Icons.applicationIcon());

        if (!(pane.getGraphic() instanceof ImageView)
                && !(pane.getGraphic() instanceof javafx.scene.layout.StackPane)) {
            Icons.Type icon = pane.getStyleClass().contains("error") ? Icons.Type.ERROR
                    : pane.getStyleClass().contains("warning") ? Icons.Type.WARNING
                    : Icons.Type.INFO;
            pane.setGraphic(Icons.create(icon, "pm-dialog-icon", 36));
        }

        String message = pane.getContentText();
        if (pane.getContent() == null && message != null && !message.isBlank()) {
            Label label = new Label(message);
            label.setWrapText(true);
            label.setMaxWidth(Double.MAX_VALUE);
            label.getStyleClass().add("pm-dialog-message");

            ScrollPane body = new ScrollPane(label);
            body.getStyleClass().add("pm-dialog-scroll");
            body.setFitToWidth(true);
            body.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            body.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            body.setMinSize(0, 40);
            double textWidth = Math.max(80, width - 100);
            body.setPrefViewportWidth(textWidth);
            pane.setContent(body);
            pane.applyCss();
            double naturalHeight = label.prefHeight(textWidth - 18) + 12;
            double maximumHeight = Math.max(50, Math.min(300, availableHeight * 0.47));
            body.setPrefViewportHeight(Math.max(42, Math.min(naturalHeight, maximumHeight)));
        }

        pane.applyCss();
        double height = Math.min(availableHeight, Math.max(200, pane.prefHeight(width - 20) + 48));
        fit(stage, owner, width, height, 300, 180);
    }

    private static void addStylesheet(Scene scene, String path) {
        URL url = WindowLayout.class.getResource(path);
        if (url != null && !scene.getStylesheets().contains(url.toExternalForm())) {
            scene.getStylesheets().add(url.toExternalForm());
        }
    }

    private static Screen findScreen(Window owner) {
        if (owner == null || !Double.isFinite(owner.getX()) || !Double.isFinite(owner.getY())) {
            return Screen.getPrimary();
        }
        Rectangle2D area = new Rectangle2D(owner.getX(), owner.getY(),
                Math.max(1, owner.getWidth()), Math.max(1, owner.getHeight()));
        return Screen.getScreensForRectangle(area).stream()
                .max(Comparator.comparingDouble(screen -> intersection(area, screen.getVisualBounds())))
                .orElse(Screen.getPrimary());
    }

    private static double intersection(Rectangle2D a, Rectangle2D b) {
        return Math.max(0, Math.min(a.getMaxX(), b.getMaxX()) - Math.max(a.getMinX(), b.getMinX()))
                * Math.max(0, Math.min(a.getMaxY(), b.getMaxY()) - Math.max(a.getMinY(), b.getMinY()));
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(value, max));
    }
}
