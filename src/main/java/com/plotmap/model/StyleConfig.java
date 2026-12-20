package com.plotmap.model;

import java.util.Locale;

public class StyleConfig {

    private final String type;
    private final String genre;
    private final String iconPath;
    private final String iconColor;
    private final String labelColor;

    public StyleConfig(
            String type,
            String genre,
            String iconPath,
            String iconColor,
            String labelColor
    ) {
        this.type = type == null ? "" : type.trim();
        this.genre = genre == null ? "" : genre.trim();
        this.iconPath = iconPath == null ? "" : iconPath.trim();
        this.iconColor = validateColor(iconColor);
        this.labelColor = validateColor(labelColor);
    }

    public String getType() {
        return type;
    }

    public String getGenre() {
        return genre;
    }

    public String getIconPath() {
        return iconPath;
    }

    public String getIconColor() {
        return iconColor;
    }

    public String getLabelColor() {
        return labelColor;
    }

    private String validateColor(String color) {
        if (color == null || !color.matches("#[0-9a-fA-F]{6}")) {
            throw new IllegalArgumentException(
                    "La couleur doit respecter le format #RRGGBB."
            );
        }

        return color.toUpperCase(Locale.ROOT);
    }

    @Override
    public String toString() {
        return type + " / " + genre;
    }
}