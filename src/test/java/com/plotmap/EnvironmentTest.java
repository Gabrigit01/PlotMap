package com.plotmap;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import com.google.gson.Gson;

import de.micromata.opengis.kml.v_2_2_0.Kml;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EnvironmentTest {

    @Test
    void testJavaVersion() {

        assertEquals(21, Runtime.version().feature());
    }

    @Test
    void testExcelXls() throws IOException {

        try (HSSFWorkbook workbook = new HSSFWorkbook()) {

            workbook.createSheet("Points");

            assertEquals(1, workbook.getNumberOfSheets());
        }
    }

    @Test
    void testExcelXlsx() throws IOException {

        try (XSSFWorkbook workbook = new XSSFWorkbook()) {

            workbook.createSheet("Points");

            assertEquals(1, workbook.getNumberOfSheets());
        }
    }

    @Test
    void testGson() {

        Gson gson = new Gson();

        String result = gson.toJson("Plot Map");

        assertEquals("\"Plot Map\"", result);
    }

    @Test
    void testKmlGeneration() throws IOException {

        Kml kml = new Kml();

        kml.createAndSetDocument()
            .withName("Plot Map");

        ByteArrayOutputStream output =
            new ByteArrayOutputStream();

        kml.marshal(output);

        String result = output.toString(
            StandardCharsets.UTF_8
        );

        assertTrue(result.contains("Plot Map"));
    }
}