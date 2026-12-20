package com.plotmap.util;

import java.util.Locale;

public final class KmlColorConverter {

    private KmlColorConverter() {
    }

    public static String toKmlColor(String color) {

        if (color == null || !color.matches("#[0-9a-fA-F]{6}")) {

            throw new IllegalArgumentException(
                    "Format de couleur invalide."
            );
        }

        String red = color.substring(1, 3);
        String green = color.substring(3, 5);
        String blue = color.substring(5, 7);

        return ("ff" + blue + green + red)
                .toLowerCase(Locale.ROOT);
    }
}