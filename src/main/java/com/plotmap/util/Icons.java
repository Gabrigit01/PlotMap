package com.plotmap.util;

import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

public final class Icons {

    public enum Type {

        IMPORT(
                "M4 17v3h16v-3 "
              + "M12 3v13 "
              + "M7 11l5 5 5-5"
        ),

        TABLE(
                "M3 3h18v18H3z "
              + "M3 9h18 M3 15h18 "
              + "M9 3v18 M15 3v18"
        ),

        MAP(
                "M3 6l6-3 6 3 6-3v15 "
              + "l-6 3-6-3-6 3z "
              + "M9 3v15 M15 6v15"
        ),

        PIN(
                "M19 10c0 5-7 12-7 12 "
              + "S5 15 5 10a7 7 0 1 1 14 0z "
              + "M15 10a3 3 0 1 1-6 0 "
              + "a3 3 0 1 1 6 0"
        ),

        SETTINGS(
                "M3 6h7 M14 6h7 "
              + "M3 12h12 M19 12h2 "
              + "M3 18h3 M10 18h11 "
              + "M14 6a2 2 0 1 1-4 0a2 2 0 1 1 4 0 "
              + "M19 12a2 2 0 1 1-4 0a2 2 0 1 1 4 0 "
              + "M10 18a2 2 0 1 1-4 0a2 2 0 1 1 4 0"
        ),

        EXPORT(
                "M4 17v3h16v-3 "
              + "M12 16V3 "
              + "M7 8l5-5 5 5"
        ),

        FOLDER(
                "M3 5h6l3 3h9v12H3z"
        ),

        FILE(
                "M5 2h9l5 5v15H5z "
              + "M14 2v6h5 M8 12h8 M8 16h8"
        ),

        INFO(
                "M22 12a10 10 0 1 1-20 0 "
              + "a10 10 0 1 1 20 0 "
              + "M12 11v6 M12 7v0.3"
        ),

        PLAY(
                "M8 4l13 8-13 8z"
        ),

        CHECK(
                "M4 12l5 5L20 6"
        );

        private final String path;

        Type(String path) {

            this.path = path;
        }
    }

    private Icons() {
    }

    public static StackPane create(
            Type type,
            String styleClass
    ) {

        SVGPath graphic = new SVGPath();

        graphic.setContent(type.path);

        graphic.setStrokeLineCap(
                StrokeLineCap.ROUND
        );

        graphic.setStrokeLineJoin(
                StrokeLineJoin.ROUND
        );

        graphic.getStyleClass().add(styleClass);

        StackPane container = new StackPane(graphic);

        container.setMinSize(24, 24);
        container.setPrefSize(24, 24);
        container.setMaxSize(24, 24);

        container.setMouseTransparent(true);

        return container;
    }
}