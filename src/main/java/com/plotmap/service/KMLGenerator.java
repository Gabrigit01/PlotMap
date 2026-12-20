package com.plotmap.service;

import com.plotmap.model.PointData;
import com.plotmap.model.StyleConfig;

import com.plotmap.util.HtmlBuilder;
import com.plotmap.util.KmlColorConverter;

import de.micromata.opengis.kml.v_2_2_0.*;

import javax.imageio.ImageIO;

import java.awt.image.BufferedImage;

import java.io.IOException;
import java.io.OutputStream;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class KMLGenerator {

    public void generate(
            List<PointData> points,
            StyleManager styleManager,
            Path destination
    ) throws IOException {

        if (points == null || points.isEmpty()) {

            throw new IllegalArgumentException(
                    "Aucun point à exporter."
            );
        }

        if (destination == null) {

            throw new IllegalArgumentException(
                    "La destination est obligatoire."
            );
        }

        Path outputFile = destination
                .toAbsolutePath()
                .normalize();

        if (!outputFile.getFileName().toString()
                .toLowerCase(Locale.ROOT).endsWith(".kml")) {

            throw new IllegalArgumentException(
                    "Le fichier de destination doit avoir l'extension .kml."
            );
        }

        Path parent = outputFile.getParent();

        if (!Files.isDirectory(parent)) {

            throw new IOException(
                    "Le dossier de destination n'existe pas."
            );
        }

        Kml kml = KmlFactory.createKml();

        Document document = kml.createAndSetDocument();

        document.setName(
                outputFile.getFileName().toString()
        );

        Path assetsDirectory = Files.createTempDirectory(
                parent,
                "plotmap-assets-"
        );

        Map<StyleConfig, String> registeredStyles =
                new HashMap<>();

        for (PointData point : points) {

            StyleConfig configuration = styleManager.getStyle(
                    point.getType(),
                    point.getGenre()
            );

            String styleId = registeredStyles.get(configuration);

            if (styleId == null) {

                styleId = "style-" + (registeredStyles.size() + 1);

                registerStyle(
                        document,
                        configuration,
                        styleManager,
                        assetsDirectory,
                        styleId
                );

                registeredStyles.put(
                        configuration,
                        styleId
                );
            }

            Placemark placemark = document.createAndAddPlacemark();

            placemark.setName(point.getName());

            placemark.setDescription(
                    HtmlBuilder.buildDescription(point)
            );

            placemark.setStyleUrl("#" + styleId);

            Point geographicPoint = placemark.createAndSetPoint();

            geographicPoint.addToCoordinates(
                    point.getLongitude(),
                    point.getLatitude()
            );
        }

        Path temporaryFile = Files.createTempFile(
                parent,
                "plotmap-",
                ".tmp"
        );

        try {

            try (OutputStream output =
                         Files.newOutputStream(temporaryFile)) {

                if (!kml.marshal(output)) {

                    throw new IOException(
                            "Impossible de générer le document KML."
                    );
                }
            }

            Files.move(
                    temporaryFile,
                    outputFile,
                    StandardCopyOption.REPLACE_EXISTING
            );

        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    private void registerStyle(
            Document document,
            StyleConfig configuration,
            StyleManager styleManager,
            Path assetsDirectory,
            String styleId
    ) throws IOException {

        Style style = document.createAndAddStyle();

        style.setId(styleId);

        IconStyle iconStyle = style.createAndSetIconStyle();

        iconStyle.setColor(
                KmlColorConverter.toKmlColor(
                        configuration.getIconColor()
                )
        );

        iconStyle.setScale(1.0);

        Path sourceIcon = styleManager.resolveIcon(configuration);

        Path destinationIcon = assetsDirectory.resolve(
                styleId + ".png"
        );

        BufferedImage image = ImageIO.read(sourceIcon.toFile());

        if (image == null
                || !ImageIO.write(
                        image,
                        "png",
                        destinationIcon.toFile()
                )) {

            throw new IOException(
                    "Impossible de préparer l'icône du style."
            );
        }

        String relativeIconPath =
                assetsDirectory.getFileName().toString()
                        + "/"
                        + destinationIcon.getFileName().toString();

        iconStyle.createAndSetIcon().setHref(relativeIconPath);

        LabelStyle labelStyle = style.createAndSetLabelStyle();

        labelStyle.setColor(
                KmlColorConverter.toKmlColor(
                        configuration.getLabelColor()
                )
        );

        labelStyle.setScale(1.0);
    }
}