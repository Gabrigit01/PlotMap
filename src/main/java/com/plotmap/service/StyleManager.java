package com.plotmap.service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import com.plotmap.model.StyleConfig;

import java.awt.image.BufferedImage;

import javax.imageio.ImageIO;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.io.Reader;
import java.io.Writer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class StyleManager {

    private record StyleKey(String type, String genre) {
    }

    private record Preferences(
            StyleConfig defaultStyle,
            List<StyleConfig> styles
    ) {
    }

    private final Map<StyleKey, StyleConfig> styles =
            new LinkedHashMap<>();

    private final Gson gson = new GsonBuilder()
            .setPrettyPrinting()
            .create();

    private final Path configDirectory;
    private final Path configFile;
    private final Path iconsDirectory;
    private final Path defaultIcon;

    private StyleConfig defaultStyle;

    public StyleManager() throws IOException {
        this(resolveConfigDirectory());
    }

    public StyleManager(Path configDirectory) throws IOException {

        this.configDirectory = configDirectory
                .toAbsolutePath()
                .normalize();

        this.configFile = this.configDirectory.resolve("styles.json");

        this.iconsDirectory = this.configDirectory.resolve("icons");

        this.defaultIcon = iconsDirectory.resolve("default-marker.png");

        Files.createDirectories(iconsDirectory);

        createDefaultIcon();

        this.defaultStyle = new StyleConfig(
                "",
                "",
                defaultIcon.toString(),
                "#2563EB",
                "#334155"
        );
    }

    public StyleConfig getStyle(String type, String genre) {

        if (normalize(type).isEmpty()
                || normalize(genre).isEmpty()) {

            return defaultStyle;
        }

        return styles.getOrDefault(
                createKey(type, genre),
                defaultStyle
        );
    }

    public StyleConfig getDefaultStyle() {
        return defaultStyle;
    }

    public void setDefaultStyle(StyleConfig style) {

        defaultStyle = new StyleConfig(
                "",
                "",
                style.getIconPath(),
                style.getIconColor(),
                style.getLabelColor()
        );
    }

    public void addOrUpdateStyle(StyleConfig style) {

        if (style.getType().isBlank()
                || style.getGenre().isBlank()) {

            throw new IllegalArgumentException(
                    "Le type et le genre sont obligatoires."
            );
        }

        styles.put(
                createKey(style.getType(), style.getGenre()),
                style
        );
    }

    public void removeStyle(String type, String genre) {
        styles.remove(createKey(type, genre));
    }

    public List<StyleConfig> getStyles() {
        return new ArrayList<>(styles.values());
    }

    public Path importIcon(Path source) throws IOException {

        BufferedImage image = ImageIO.read(source.toFile());

        if (image == null) {
            throw new IOException("L'image sélectionnée est invalide.");
        }

        Path destination = iconsDirectory.resolve(
                UUID.randomUUID() + ".png"
        );

        if (!ImageIO.write(image, "png", destination.toFile())) {
            throw new IOException("Impossible d'enregistrer l'icône.");
        }

        return destination;
    }

    public Path resolveIcon(StyleConfig style) throws IOException {

        if (style.getIconPath().isBlank()) {
            return defaultIcon;
        }

        Path path = Path.of(style.getIconPath());

        if (!Files.isRegularFile(path) || !Files.isReadable(path)) {

            throw new IOException(
                    "Icône inaccessible : " + path
            );
        }

        return path;
    }

    public void saveStyles() throws IOException {

        Files.createDirectories(configDirectory);

        Path temporaryFile = Files.createTempFile(
                configDirectory,
                "styles-",
                ".tmp"
        );

        try {

            try (Writer writer = Files.newBufferedWriter(temporaryFile)) {

                gson.toJson(
                        new Preferences(defaultStyle, getStyles()),
                        writer
                );
            }

            Files.move(
                    temporaryFile,
                    configFile,
                    StandardCopyOption.REPLACE_EXISTING
            );

        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    public void loadStyles() throws IOException {

        if (!Files.exists(configFile)) {
            saveStyles();
            return;
        }

        try (Reader reader = Files.newBufferedReader(configFile)) {

            Preferences preferences = gson.fromJson(
                    reader,
                    Preferences.class
            );

            if (preferences == null
                    || preferences.defaultStyle() == null
                    || preferences.styles() == null) {

                throw new IOException(
                        "Le fichier de préférences est incomplet."
                );
            }

            StyleConfig loadedDefault = validateStyle(
                    preferences.defaultStyle()
            );

            Map<StyleKey, StyleConfig> loadedStyles =
                    new LinkedHashMap<>();

            for (StyleConfig style : preferences.styles()) {

                StyleConfig validated = validateStyle(style);

                if (validated.getType().isBlank()
                        || validated.getGenre().isBlank()) {

                    throw new IOException(
                            "Une configuration de style est incomplète."
                    );
                }

                StyleKey key = createKey(
                        validated.getType(),
                        validated.getGenre()
                );

                if (loadedStyles.putIfAbsent(key, validated) != null) {
                    throw new IOException(
                            "Une configuration de style est en double."
                    );
                }
            }

            setDefaultStyle(loadedDefault);

            styles.clear();
            styles.putAll(loadedStyles);

        } catch (JsonParseException | IllegalArgumentException e) {

            throw new IOException(
                    "Le fichier de préférences contient des données invalides.",
                    e
            );
        }
    }

    private StyleConfig validateStyle(StyleConfig style)
            throws IOException {

        if (style == null) {
            throw new IOException("Configuration de style invalide.");
        }

        return new StyleConfig(
                style.getType(),
                style.getGenre(),
                style.getIconPath(),
                style.getIconColor(),
                style.getLabelColor()
        );
    }

    private StyleKey createKey(String type, String genre) {

        return new StyleKey(
                normalize(type),
                normalize(genre)
        );
    }

    private String normalize(String value) {

        return value == null
                ? ""
                : value.trim().toLowerCase(Locale.ROOT);
    }

    private static Path resolveConfigDirectory() {

        String localAppData = System.getenv("LOCALAPPDATA");

        if (localAppData != null && !localAppData.isBlank()) {
            return Path.of(localAppData, "PlotMap");
        }

        return Path.of(
                System.getProperty("user.home"),
                ".plotmap"
        );
    }

    public Path getStandardIcon() {
        return defaultIcon;
    }

    private void createDefaultIcon() throws IOException {
        byte[] data;
        try (InputStream input = StyleManager.class.getResourceAsStream(
                "/com/plotmap/images/default-marker.png")) {
            if (input == null) {
                throw new IOException("Ressource du marqueur standard introuvable.");
            }
            data = input.readAllBytes();
        }

        if (Files.isRegularFile(defaultIcon)
                && Arrays.equals(data, Files.readAllBytes(defaultIcon))) {
            return;
        }

        Path temporary = Files.createTempFile(iconsDirectory, "marker-", ".tmp");
        try {
            Files.write(temporary, data);
            try {
                Files.move(temporary, defaultIcon, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, defaultIcon, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
