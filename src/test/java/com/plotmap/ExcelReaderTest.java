package com.plotmap;

import com.plotmap.exception.InvalidExcelException;
import com.plotmap.model.PointData;
import com.plotmap.service.ExcelReader;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.ss.usermodel.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.io.OutputStream;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExcelReaderTest {

    @TempDir
    Path tempDir;

    private final ExcelReader reader = new ExcelReader();

    private Path createExcel(String extension, double latitude)
            throws IOException {

        Path file = tempDir.resolve("points." + extension);

        try (
                Workbook workbook = extension.equals("xls")
                        ? new HSSFWorkbook()
                        : new XSSFWorkbook();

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

            Row row = sheet.createRow(1);

            row.createCell(0).setCellValue("École A");
            row.createCell(1).setCellValue(2.4310);
            row.createCell(2).setCellValue(latitude);
            row.createCell(3).setCellValue("École primaire");
            row.createCell(4).setCellValue("Éducation");
            row.createCell(5).setCellValue("Public");
            row.createCell(6).setCellValue("350 élèves");
            row.createCell(7).setCellValue("Active");

            workbook.write(output);
        }

        return file;
    }

    @Test
    void readsXlsxFile() throws Exception {

        Path file = createExcel("xlsx", 6.3700);

        List<PointData> points = reader.read(file);

        assertEquals(1, points.size());
        assertEquals("École A", points.get(0).getName());
        assertEquals(2.4310, points.get(0).getLongitude(), 0.000001);
        assertEquals(6.3700, points.get(0).getLatitude(), 0.000001);
    }

    @Test
    void readsXlsFile() throws Exception {

        Path file = createExcel("xls", 6.3700);

        assertEquals(1, reader.read(file).size());
    }

    @Test
    void rejectsInvalidLatitude() throws IOException {

        Path file = createExcel("xlsx", 120);

        InvalidExcelException exception = assertThrows(
                InvalidExcelException.class,
                () -> reader.read(file)
        );

        assertTrue(exception.getMessage().contains("Ligne 2"));
        assertTrue(exception.getMessage().contains("Latitude"));
    }

    @Test
    void rejectsMissingFile() {

        Path file = tempDir.resolve("missing.xlsx");

        assertThrows(
                InvalidExcelException.class,
                () -> reader.read(file)
        );
    }

    @Test
    void acceptsZeroCoordinates() throws Exception {

        Path file = createExcel("xlsx", 0);

        assertEquals(
                0.0,
                reader.read(file).get(0).getLatitude(),
                0.000001
        );
    }
}