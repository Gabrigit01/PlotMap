package com.plotmap.controller;

import com.google.gson.Gson;
import com.plotmap.model.PointData;
import com.plotmap.model.StyleConfig;
import com.plotmap.service.MapTileCache;
import com.plotmap.service.StyleManager;

import javafx.application.Platform;
import javafx.concurrent.Worker;
import javafx.scene.control.Label;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;

import netscape.javascript.JSObject;

import javax.imageio.ImageIO;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import java.nio.charset.StandardCharsets;

import java.util.ArrayList;
import java.util.Base64;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MapController {

    private final WebEngine engine;

    private final Label mapStatus;

    private final Runnable stylesAction;

    private final Gson gson = new Gson();

    private final MapTileCache tileCache = new MapTileCache();

    private final TileBridge bridge = new TileBridge();

    private final ExecutorService workers =
            Executors.newFixedThreadPool(4, runnable -> {

                Thread thread = new Thread(
                        runnable,
                        "plotmap-tile-worker"
                );

                thread.setDaemon(true);

                return thread;
            });

    private List<PointData> points = List.of();

    private StyleManager styleManager;

    private boolean ready;

    private boolean active;

    private boolean busy;

    private boolean dirty = true;

    public MapController(
            WebView view,
            Label mapStatus,
            Runnable stylesAction
    ) {

        this.engine = view.getEngine();

        this.mapStatus = mapStatus;

        this.stylesAction = stylesAction;

        view.setContextMenuEnabled(false);

        engine.setCreatePopupHandler(config -> null);

        engine.getLoadWorker()
                .stateProperty()
                .addListener((observable, previous, current) -> {

                    if (current == Worker.State.SUCCEEDED) {

                        initializeBridge();

                    } else if (current == Worker.State.FAILED) {

                        ready = false;

                        mapStatus.setText(
                                "Impossible de charger la carte."
                        );
                    }
                });

        loadMap();
    }

    private void loadMap() {

        try {

            String html = readResource("index.html");

            String css = readResource("leaflet/leaflet.css");

            String javascript =
                    readResource("leaflet/leaflet.js");

            html = html.replace(
                    "/* LEAFLET_CSS */",
                    css
            );

            html = html.replace(
                    "/* LEAFLET_JS */",
                    javascript
            );

            engine.loadContent(html, "text/html");

        } catch (IOException exception) {

            mapStatus.setText(
                    "Ressources cartographiques manquantes."
            );
        }
    }

    private String readResource(String filename)
            throws IOException {

        String path = "/com/plotmap/map/" + filename;

        try (InputStream input =
                     getClass().getResourceAsStream(path)) {

            if (input == null) {

                throw new IOException(
                        "Ressource introuvable : " + path
                );
            }

            return new String(
                    input.readAllBytes(),
                    StandardCharsets.UTF_8
            );
        }
    }

    private void initializeBridge() {

        try {

            JSObject window = getWindow();

            window.setMember("plotMapBridge", bridge);

            Object initialized = engine.executeScript(
                    "typeof window.renderPoints === 'function'"
            );

            ready = Boolean.TRUE.equals(initialized);

            if (!ready) {

                mapStatus.setText(
                        "Moteur cartographique indisponible."
                );

                return;
            }

            mapStatus.setText("Carte prête.");

            dirty = true;

            setBusy(busy);

            setActive(active);

        } catch (RuntimeException exception) {

            ready = false;

            mapStatus.setText(
                    "Erreur d'initialisation de la carte."
            );
        }
    }

    public void update(
            List<PointData> points,
            StyleManager styleManager
    ) {

        this.points = List.copyOf(points);

        this.styleManager = styleManager;

        dirty = true;

        refresh();
    }

    public void setActive(boolean active) {

        this.active = active;

        if (!ready) {
            return;
        }

        try {

            getWindow().call("setMapActive", active);

            if (active) {

                refresh();
            }

        } catch (RuntimeException exception) {

            mapStatus.setText(
                    "Impossible d'actualiser la carte."
            );
        }
    }

    public void setBusy(boolean busy) {

        this.busy = busy;

        if (ready) {

            try {

                getWindow().call("setBusy", busy);

            } catch (RuntimeException ignored) {
            }
        }
    }

    private void refresh() {

        if (!ready || !active || !dirty) {

            return;
        }

        try {

            List<Map<String, Object>> data =
                    new ArrayList<>();

            Map<StyleConfig, String> icons =
                    new IdentityHashMap<>();

            for (PointData point : points) {

                StyleConfig style = styleManager == null
                        ? null
                        : styleManager.getStyle(
                                point.getType(),
                                point.getGenre()
                        );

                boolean defaultStyle =
                        styleManager == null
                                || style == styleManager.getDefaultStyle();

                Map<String, Object> item =
                        new LinkedHashMap<>();

                item.put("name", point.getName());
                item.put("longitude", point.getLongitude());
                item.put("latitude", point.getLatitude());
                item.put("description", point.getDescription());
                item.put("type", point.getType());
                item.put("genre", point.getGenre());
                item.put("info1", point.getInfo1());
                item.put("info2", point.getInfo2());

                item.put("defaultStyle", defaultStyle);

                item.put(
                        "iconColor",
                        style == null
                                ? "#2563EB"
                                : style.getIconColor()
                );

                item.put(
                        "labelColor",
                        style == null
                                ? "#334155"
                                : style.getLabelColor()
                );

                String icon = null;

                if (style != null) {

                    if (!icons.containsKey(style)) {

                        icons.put(
                                style,
                                createIcon(style)
                        );
                    }

                    icon = icons.get(style);
                }

                item.put("icon", icon);

                data.add(item);
            }

            getWindow().call(
                    "renderPoints",
                    gson.toJson(data)
            );

            dirty = false;

            mapStatus.setText(
                    points.isEmpty()
                            ? "Importez un fichier Excel pour commencer."
                            : points.size()
                                    + " point(s) disponible(s) sur la carte"
            );

        } catch (RuntimeException exception) {

            mapStatus.setText(
                    "Impossible d'afficher les points."
            );
        }
    }

    private String createIcon(StyleConfig style) {

        try {

            BufferedImage original = ImageIO.read(
                    styleManager.resolveIcon(style).toFile()
            );

            if (original == null) {

                return null;
            }

            int size = 48;

            BufferedImage image = new BufferedImage(
                    size,
                    size,
                    BufferedImage.TYPE_INT_ARGB
            );

            Graphics2D graphics = image.createGraphics();

            try {

                graphics.setRenderingHint(
                        RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR
                );

                double scale = Math.min(
                        (double) size / original.getWidth(),
                        (double) size / original.getHeight()
                );

                int width = Math.max(
                        1,
                        (int) Math.round(
                                original.getWidth() * scale
                        )
                );

                int height = Math.max(
                        1,
                        (int) Math.round(
                                original.getHeight() * scale
                        )
                );

                graphics.drawImage(
                        original,
                        (size - width) / 2,
                        (size - height) / 2,
                        width,
                        height,
                        null
                );

            } finally {

                graphics.dispose();
            }

            java.awt.Color tint =
                    java.awt.Color.decode(
                            style.getIconColor()
                    );

            for (int y = 0; y < size; y++) {

                for (int x = 0; x < size; x++) {

                    int pixel = image.getRGB(x, y);

                    int alpha = (pixel >>> 24) & 255;

                    int red = ((pixel >>> 16) & 255)
                            * tint.getRed() / 255;

                    int green = ((pixel >>> 8) & 255)
                            * tint.getGreen() / 255;

                    int blue = (pixel & 255)
                            * tint.getBlue() / 255;

                    image.setRGB(
                            x,
                            y,
                            (alpha << 24)
                                    | (red << 16)
                                    | (green << 8)
                                    | blue
                    );
                }
            }

            ByteArrayOutputStream output =
                    new ByteArrayOutputStream();

            ImageIO.write(image, "png", output);

            return "data:image/png;base64,"
                    + Base64.getEncoder().encodeToString(
                            output.toByteArray()
                    );

        } catch (IOException | RuntimeException exception) {

            return null;
        }
    }

    private JSObject getWindow() {

        return (JSObject) engine.executeScript("window");
    }

    public final class TileBridge {

        public void requestTile(
                int z,
                int x,
                int y,
                String token
        ) {

            if (!ready || !active) {

                return;
            }

            workers.submit(() -> {

                String result = "";

                try {

                    result = tileCache.getTile(z, x, y);

                } catch (InterruptedException exception) {

                    Thread.currentThread().interrupt();

                } catch (IOException | RuntimeException ignored) {
                }

                String tile = result;

                Platform.runLater(() -> {

                    if (!ready || !active) {

                        return;
                    }

                    try {

                        getWindow().call(
                                "tileReady",
                                token,
                                tile
                        );

                    } catch (RuntimeException ignored) {
                    }
                });
            });
        }

        public void configureStyles() {

            Platform.runLater(() -> {

                if (!busy && stylesAction != null) {

                    stylesAction.run();
                }
            });
        }

        public void openAttribution() {

            try {

                if (java.awt.Desktop.isDesktopSupported()) {

                    java.awt.Desktop.getDesktop().browse(
                            java.net.URI.create(
                                    "https://www.openstreetmap.org/copyright"
                            )
                    );
                }

            } catch (IOException | RuntimeException ignored) {
            }
        }
    }
}