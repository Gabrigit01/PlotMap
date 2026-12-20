package com.plotmap.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import java.nio.file.Files;
import java.nio.file.Path;

import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

import java.util.Base64;
import java.util.Locale;
import java.util.Properties;

public final class MapTileCache {

    private static final String TILE_URL =
            "https://tile.openstreetmap.org/";

    private static final String USER_AGENT =
            "PlotMap/1.1.0 (+https://github.com/Gabrigit01/PlotMap)";

    private static final long DEFAULT_TTL =
            Duration.ofDays(7).toMillis();

    private final Path cacheDirectory;

    private final Object[] locks = new Object[64];

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .version(HttpClient.Version.HTTP_2)
            .build();

    public MapTileCache() {

        String localAppData = System.getenv("LOCALAPPDATA");

        Path base = localAppData == null
                || localAppData.isBlank()
                ? Path.of(System.getProperty("user.home"), ".plotmap")
                : Path.of(localAppData, "PlotMap");

        cacheDirectory = base.resolve("map-cache");

        for (int i = 0; i < locks.length; i++) {
            locks[i] = new Object();
        }
    }

    public String getTile(int z, int x, int y)
            throws IOException, InterruptedException {

        if (z < 0 || z > 19) {
            throw new IOException("Niveau de zoom invalide.");
        }

        int limit = 1 << z;

        if (x < 0 || y < 0 || x >= limit || y >= limit) {
            throw new IOException("Coordonnées de tuile invalides.");
        }

        String key = z + "/" + x + "/" + y;

        Object lock = locks[
                Math.floorMod(key.hashCode(), locks.length)
        ];

        synchronized (lock) {

            Path directory = cacheDirectory
                    .resolve(Integer.toString(z))
                    .resolve(Integer.toString(x));

            Files.createDirectories(directory);

            Path image = directory.resolve(y + ".png");

            Path metadata = directory.resolve(y + ".properties");

            Properties properties = loadMetadata(metadata);

            long now = System.currentTimeMillis();

            long expires = parseLong(
                    properties.getProperty("expires"),
                    0
            );

            if (Files.isRegularFile(image) && expires > now) {

                return toDataUrl(Files.readAllBytes(image));
            }

            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(TILE_URL + key + ".png"))
                    .timeout(Duration.ofSeconds(15))
                    .header("User-Agent", USER_AGENT)
                    .GET();

            if (Files.isRegularFile(image)) {

                String etag = properties.getProperty("etag");

                String lastModified =
                        properties.getProperty("lastModified");

                if (etag != null && !etag.isBlank()) {

                    builder.header("If-None-Match", etag);
                }

                if (lastModified != null && !lastModified.isBlank()) {

                    builder.header(
                            "If-Modified-Since",
                            lastModified
                    );
                }
            }

            HttpResponse<byte[]> response = client.send(
                    builder.build(),
                    HttpResponse.BodyHandlers.ofByteArray()
            );

            int status = response.statusCode();

            byte[] content;

            if (status == 304 && Files.isRegularFile(image)) {

                content = Files.readAllBytes(image);

            } else if (status == 200) {

                content = response.body();

                String contentType = response.headers()
                        .firstValue("Content-Type")
                        .orElse("");

                if (!contentType.toLowerCase(Locale.ROOT)
                        .startsWith("image/png")
                        || content.length == 0
                        || content.length > 2_000_000) {

                    throw new IOException(
                            "Réponse cartographique invalide."
                    );
                }

                properties.clear();

            } else {

                throw new IOException(
                        "Fond cartographique indisponible : HTTP "
                                + status
                );
            }

            String cacheControl = response.headers()
                    .firstValue("Cache-Control")
                    .orElse(properties.getProperty(
                            "cacheControl", ""
                    ));

            String normalized = cacheControl.toLowerCase(
                    Locale.ROOT
            );

            if (normalized.contains("no-store")) {

                Files.deleteIfExists(image);
                Files.deleteIfExists(metadata);

                return toDataUrl(content);
            }

            long expiry = calculateExpiry(
                    response,
                    cacheControl
            );

            properties.setProperty(
                    "expires",
                    Long.toString(expiry)
            );

            properties.setProperty(
                    "cacheControl",
                    cacheControl
            );

            response.headers()
                    .firstValue("ETag")
                    .ifPresent(value ->
                            properties.setProperty("etag", value)
                    );

            response.headers()
                    .firstValue("Last-Modified")
                    .ifPresent(value ->
                            properties.setProperty(
                                    "lastModified", value
                            )
                    );

            Files.write(image, content);

            try (OutputStream output =
                         Files.newOutputStream(metadata)) {

                properties.store(output, "PlotMap tile cache");
            }

            return toDataUrl(content);
        }
    }

    private Properties loadMetadata(Path file) {

        Properties properties = new Properties();

        if (Files.isRegularFile(file)) {

            try (InputStream input = Files.newInputStream(file)) {

                properties.load(input);

            } catch (IOException | IllegalArgumentException ignored) {

                properties.clear();
            }
        }

        return properties;
    }

    private long calculateExpiry(
            HttpResponse<?> response,
            String cacheControl
    ) {

        long now = System.currentTimeMillis();

        String normalized = cacheControl.toLowerCase(Locale.ROOT);

        if (normalized.contains("no-cache")) {
            return now;
        }

        long age = parseLong(
                response.headers()
                        .firstValue("Age")
                        .orElse("0"),
                0
        );

        for (String directive : normalized.split(",")) {

            String value = directive.trim();

            if (value.startsWith("max-age=")) {

                long seconds = parseLong(
                        value.substring(8).replace("\"", ""),
                        -1
                );

                if (seconds >= 0) {

                    return now + Math.max(
                            0,
                            seconds - age
                    ) * 1000;
                }
            }
        }

        String expires = response.headers()
                .firstValue("Expires")
                .orElse("");

        if (!expires.isBlank()) {

            try {

                Instant expiration = ZonedDateTime.parse(
                        expires,
                        DateTimeFormatter.RFC_1123_DATE_TIME
                ).toInstant();

                return expiration.toEpochMilli();

            } catch (RuntimeException ignored) {
            }
        }

        return now + DEFAULT_TTL;
    }

    private long parseLong(String value, long fallback) {

        try {

            return Long.parseLong(value);

        } catch (RuntimeException exception) {

            return fallback;
        }
    }

    private String toDataUrl(byte[] content) {

        return "data:image/png;base64,"
                + Base64.getEncoder().encodeToString(content);
    }
}