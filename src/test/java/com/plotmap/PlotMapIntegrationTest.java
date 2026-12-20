package com.plotmap;

import com.plotmap.model.PointData;
import com.plotmap.model.StyleConfig;

import com.plotmap.service.ExcelReader;
import com.plotmap.service.StyleManager;
import com.plotmap.service.KMLGenerator;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlotMapIntegrationTest {

    private static final String KML_NAMESPACE =
            "http://www.opengis.net/kml/2.2";

    @TempDir
    Path tempDir;

    @Test
    void convertsExcelToStyledKml() throws Exception {

        Path workDirectory = Boolean.getBoolean("plotmap.demo")
                ? Files.createDirectories(
                        Path.of("target", "plotmap-demo")
                ).toAbsolutePath()
                : tempDir;

        Path excelFile = workDirectory.resolve("points.xlsx");

        Path kmlFile = workDirectory.resolve("points.kml");

        createExcelFile(excelFile);

        ExcelReader excelReader = new ExcelReader();

        List<PointData> points = excelReader.read(excelFile);

        assertEquals(2, points.size());

        StyleManager styleManager = new StyleManager(
                workDirectory.resolve("preferences")
        );

        styleManager.addOrUpdateStyle(
                new StyleConfig(
                        "Éducation",
                        "Public",
                        "",
                        "#FF0000",
                        "#334155"
                )
        );

        styleManager.saveStyles();

        KMLGenerator generator = new KMLGenerator();

        generator.generate(
                points,
                styleManager,
                kmlFile
        );

        assertTrue(Files.exists(kmlFile));
        assertTrue(Files.size(kmlFile) > 0);

        DocumentBuilderFactory factory =
                DocumentBuilderFactory.newInstance();

        factory.setNamespaceAware(true);

        Document xml = factory.newDocumentBuilder()
                .parse(kmlFile.toFile());

        NodeList placemarks = xml.getElementsByTagNameNS(
                KML_NAMESPACE,
                "Placemark"
        );

        assertEquals(2, placemarks.getLength());

        NodeList styles = xml.getElementsByTagNameNS(
                KML_NAMESPACE,
                "Style"
        );

        assertEquals(2, styles.getLength());

        NodeList descriptions = xml.getElementsByTagNameNS(
                KML_NAMESPACE,
                "description"
        );

        assertTrue(
                descriptions.item(0).getTextContent()
                        .contains("<table")
        );

        assertTrue(
                descriptions.item(0).getTextContent()
                        .contains("350 élèves")
        );

        NodeList coordinates = xml.getElementsByTagNameNS(
                KML_NAMESPACE,
                "coordinates"
        );

        String[] firstCoordinate = coordinates.item(0)
                .getTextContent()
                .trim()
                .split(",");

        assertEquals(
                2.4310,
                Double.parseDouble(firstCoordinate[0]),
                0.000001
        );

        assertEquals(
                6.3700,
                Double.parseDouble(firstCoordinate[1]),
                0.000001
        );

        NodeList icons = xml.getElementsByTagNameNS(
                KML_NAMESPACE,
                "href"
        );

        assertEquals(2, icons.getLength());

        for (int i = 0; i < icons.getLength(); i++) {

            Path icon = workDirectory.resolve(
                    icons.item(i).getTextContent()
            );

            assertTrue(Files.exists(icon));
        }

        assertEquals(
                "ff0000ff",
                xml.getElementsByTagNameNS(
                        KML_NAMESPACE,
                        "color"
                ).item(0).getTextContent()
        );
    }

    private void createExcelFile(Path file) throws Exception {

        try (
                Workbook workbook = new XSSFWorkbook();

                OutputStream output = Files.newOutputStream(file)
        ) {

            Sheet sheet = workbook.createSheet("Points");

            String[] headers = {
                    "Name", "Longitude", "Latitude",
                    "Description", "type", "genre",
                    "info1", "info2"
            };

            Row header = sheet.createRow(0);

            for (int i = 0; i < headers.length; i++) {
                header.createCell(i).setCellValue(headers[i]);
            }

            Row first = sheet.createRow(1);

            first.createCell(0).setCellValue("École A");
            first.createCell(1).setCellValue(2.4310);
            first.createCell(2).setCellValue(6.3700);
            first.createCell(3).setCellValue("École primaire");
            first.createCell(4).setCellValue("Éducation");
            first.createCell(5).setCellValue("Public");
            first.createCell(6).setCellValue("350 élèves");
            first.createCell(7).setCellValue("Active");

            Row second = sheet.createRow(2);

            second.createCell(0).setCellValue("Centre B");
            second.createCell(1).setCellValue(2.4520);
            second.createCell(2).setCellValue(6.3810);
            second.createCell(3).setCellValue("Centre médical");
            second.createCell(4).setCellValue("Santé");
            second.createCell(5).setCellValue("Privé");
            second.createCell(6).setCellValue("25 lits");
            second.createCell(7).setCellValue("Actif");

            workbook.write(output);
        }
    }
}