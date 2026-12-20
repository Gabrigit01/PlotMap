package com.plotmap.util;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;

import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class Icons {

    public enum Type {
        IMPORT("import-excel"), TABLE("data-table"), MAP("map"),
        PIN("map"), SETTINGS("settings"), STYLES("styles"),
        EXPORT("export-kml"), FOLDER("folder"), FILE("export-kml"),
        INFO("info"), PLAY("generate"), CHECK("success"),
        SUCCESS("success"), WARNING("warning"), ERROR("error");

        private final String name;

        Type(String name) {
            this.name = name;
        }
    }

    private static final Map<String, Image> CACHE = new HashMap<>();

    private Icons() {
    }

    private static Image load(String path, int resolution) {
        String key = path + "@" + resolution;
        return CACHE.computeIfAbsent(key, ignored -> {
            URL url = Objects.requireNonNull(
                    Icons.class.getResource(path),
                    "Ressource graphique introuvable : " + path
            );
            return new Image(url.toExternalForm(), resolution, resolution, true, true);
        });
    }

    public static Image applicationIcon() {
        return load("/com/plotmap/images/app-icon.png", 256);
    }

    public static ImageView logo(double size, boolean wordmark) {
        return view(load("/com/plotmap/images/" +
                (wordmark ? "logo.png" : "logo-symbol.png"), 512), size);
    }

    public static ImageView image(Type type, double size) {
        return view(load("/com/plotmap/icons/" + type.name + ".png", 128), size);
    }

    private static ImageView view(Image image, double size) {
        ImageView view = new ImageView(image);
        view.setFitWidth(size);
        view.setFitHeight(size);
        view.setPreserveRatio(true);
        view.setSmooth(true);
        view.setMouseTransparent(true);
        return view;
    }

    public static StackPane create(Type type, String styleClass) {
        return create(type, styleClass, 24);
    }

    public static StackPane create(Type type, String styleClass, double size) {
        StackPane box = new StackPane(image(type, size));
        if (styleClass != null && !styleClass.isBlank()) {
            box.getStyleClass().add(styleClass);
        }
        box.setMinSize(size, size);
        box.setPrefSize(size, size);
        box.setMaxSize(size, size);
        box.setMouseTransparent(true);
        return box;
    }
}
