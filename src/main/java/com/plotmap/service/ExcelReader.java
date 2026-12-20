package com.plotmap.service;

import com.plotmap.exception.InvalidExcelException;
import com.plotmap.model.PointData;

import org.apache.poi.ss.usermodel.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ExcelReader {

    private static final String[] EXPECTED_HEADERS = {
            "Name",
            "Longitude",
            "Latitude",
            "Description",
            "type",
            "genre",
            "info1",
            "info2"
    };

    public List<PointData> read(Path file)
            throws IOException, InvalidExcelException {

        validateFile(file);

        List<PointData> points = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        try (Workbook workbook =
                     WorkbookFactory.create(file.toFile(), null, true)) {

            if (workbook.getNumberOfSheets() == 0) {
                throw new InvalidExcelException(
                        "Le classeur ne contient aucune feuille."
                );
            }

            Sheet sheet = workbook.getSheetAt(0);

            DataFormatter formatter = new DataFormatter();

            FormulaEvaluator evaluator = workbook
                    .getCreationHelper()
                    .createFormulaEvaluator();

            validateHeaders(sheet, formatter, evaluator);

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {

                Row row = sheet.getRow(i);

                if (isEmptyRow(row)) {
                    continue;
                }

                try {
                    PointData point = readPoint(
                            row,
                            formatter,
                            evaluator
                    );

                    points.add(point);

                } catch (InvalidExcelException
                         | IllegalArgumentException e) {

                    errors.add(
                            "Ligne " + (i + 1) + " : " + e.getMessage()
                    );
                }
            }

        } catch (RuntimeException e) {

            throw new IOException(
                    "Impossible de lire le classeur Excel.",
                    e
            );
        }

        if (!errors.isEmpty()) {
            throw new InvalidExcelException(
                    String.join(System.lineSeparator(), errors)
            );
        }

        if (points.isEmpty()) {
            throw new InvalidExcelException(
                    "Le fichier ne contient aucun point exploitable."
            );
        }

        return points;
    }

    private void validateFile(Path file)
            throws InvalidExcelException {

        if (file == null) {
            throw new InvalidExcelException(
                    "Aucun fichier n'a été sélectionné."
            );
        }

        if (!Files.isRegularFile(file) || !Files.isReadable(file)) {
            throw new InvalidExcelException(
                    "Le fichier est inexistant ou inaccessible."
            );
        }

        String filename = file.getFileName()
                .toString()
                .toLowerCase(Locale.ROOT);

        if (!filename.endsWith(".xls")
                && !filename.endsWith(".xlsx")) {

            throw new InvalidExcelException(
                    "Seuls les formats .xls et .xlsx sont acceptés."
            );
        }
    }

    private void validateHeaders(
            Sheet sheet,
            DataFormatter formatter,
            FormulaEvaluator evaluator
    ) throws InvalidExcelException {

        Row header = sheet.getRow(0);

        if (header == null) {
            throw new InvalidExcelException(
                    "La ligne d'en-tête est absente."
            );
        }

        for (int i = 0; i < EXPECTED_HEADERS.length; i++) {

            String actual = readText(
                    header,
                    i,
                    formatter,
                    evaluator
            ).trim();

            if (!EXPECTED_HEADERS[i].equals(actual)) {

                throw new InvalidExcelException(
                        "Colonne " + (i + 1)
                                + " : en-tête attendu « "
                                + EXPECTED_HEADERS[i]
                                + " », obtenu « "
                                + actual + " »."
                );
            }
        }

        validateExtraCells(header);
    }

    private PointData readPoint(
            Row row,
            DataFormatter formatter,
            FormulaEvaluator evaluator
    ) throws InvalidExcelException {

        validateExtraCells(row);

        String name = readText(row, 0, formatter, evaluator);

        if (name.isBlank()) {
            throw new InvalidExcelException(
                    "Le champ Name est obligatoire."
            );
        }

        double longitude = readCoordinate(
                row,
                1,
                "Longitude",
                -180,
                180,
                evaluator
        );

        double latitude = readCoordinate(
                row,
                2,
                "Latitude",
                -90,
                90,
                evaluator
        );

        return new PointData(
                name,
                longitude,
                latitude,
                readText(row, 3, formatter, evaluator),
                readText(row, 4, formatter, evaluator),
                readText(row, 5, formatter, evaluator),
                readText(row, 6, formatter, evaluator),
                readText(row, 7, formatter, evaluator)
        );
    }

    private String readText(
            Row row,
            int index,
            DataFormatter formatter,
            FormulaEvaluator evaluator
    ) throws InvalidExcelException {

        Cell cell = row.getCell(
                index,
                Row.MissingCellPolicy.RETURN_BLANK_AS_NULL
        );

        if (cell == null) {
            return "";
        }

        if (cell.getCellType() == CellType.ERROR) {
            throw new InvalidExcelException(
                    "Erreur dans la colonne " + (index + 1) + "."
            );
        }

        if (cell.getCellType() == CellType.FORMULA) {

            CellValue result = evaluator.evaluate(cell);

            if (result == null
                    || result.getCellType() == CellType.ERROR) {

                throw new InvalidExcelException(
                        "Formule invalide dans la colonne "
                                + (index + 1) + "."
                );
            }
        }

        return formatter.formatCellValue(cell, evaluator);
    }

    private double readCoordinate(
            Row row,
            int index,
            String field,
            double min,
            double max,
            FormulaEvaluator evaluator
    ) throws InvalidExcelException {

        Cell cell = row.getCell(
                index,
                Row.MissingCellPolicy.RETURN_BLANK_AS_NULL
        );

        if (cell == null) {
            throw new InvalidExcelException(
                    field + " est obligatoire."
            );
        }

        double value;

        if (cell.getCellType() == CellType.NUMERIC) {

            value = cell.getNumericCellValue();

        } else if (cell.getCellType() == CellType.FORMULA) {

            CellValue result = evaluator.evaluate(cell);

            if (result == null
                    || result.getCellType() != CellType.NUMERIC) {

                throw new InvalidExcelException(
                        field + " doit être numérique."
                );
            }

            value = result.getNumberValue();

        } else {

            throw new InvalidExcelException(
                    field + " doit être numérique."
            );
        }

        if (DateUtil.isCellDateFormatted(cell)) {

            throw new InvalidExcelException(
                    field + " ne peut pas être une date."
            );
        }

        if (!Double.isFinite(value) || value < min || value > max) {

            throw new InvalidExcelException(
                    field + " doit être comprise entre "
                            + min + " et " + max + "."
            );
        }

        return value;
    }

    private boolean isEmptyRow(Row row) {

        if (row == null) {
            return true;
        }

        for (Cell cell : row) {

            if (!isEmptyCell(cell)) {
                return false;
            }
        }

        return true;
    }

    private boolean isEmptyCell(Cell cell) {

        if (cell == null || cell.getCellType() == CellType.BLANK) {
            return true;
        }

        return cell.getCellType() == CellType.STRING
                && cell.getStringCellValue().isBlank();
    }

    private void validateExtraCells(Row row)
            throws InvalidExcelException {

        for (int i = EXPECTED_HEADERS.length;
             i < row.getLastCellNum();
             i++) {

            if (!isEmptyCell(row.getCell(i))) {

                throw new InvalidExcelException(
                        "Le fichier doit contenir uniquement "
                                + "les huit colonnes attendues."
                );
            }
        }
    }
}