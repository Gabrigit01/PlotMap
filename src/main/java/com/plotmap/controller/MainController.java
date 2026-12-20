package com.plotmap.controller;

import com.plotmap.model.PointData;
import com.plotmap.service.ExcelReader;
import com.plotmap.service.StyleManager;
import com.plotmap.service.KMLGenerator;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.concurrent.Task;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;

import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;

import java.nio.file.Files;
import java.nio.file.Path;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public class MainController {

    @FXML
    private TextField sourceField;

    @FXML
    private TextField destinationField;

    @FXML
    private Label statusLabel;

    @FXML
    private Label pointsLabel;

    @FXML
    private Label stylesLabel;

    @FXML
    private Button importButton;

    @FXML
    private Button destinationButton;

    @FXML
    private Button generateButton;

    @FXML
    private Button configureStylesButton;

    @FXML
    private MenuItem configureStylesMenuItem;

    @FXML
    private ProgressIndicator progressIndicator;

    @FXML
    private TableView<PointData> pointsTable;

    @FXML
    private TableColumn<PointData, String> nameColumn;

    @FXML
    private TableColumn<PointData, Double> longitudeColumn;

    @FXML
    private TableColumn<PointData, Double> latitudeColumn;

    @FXML
    private TableColumn<PointData, String> typeColumn;

    @FXML
    private TableColumn<PointData, String> genreColumn;

    private final ExcelReader excelReader = new ExcelReader();

    private final KMLGenerator kmlGenerator = new KMLGenerator();

    private StyleManager styleManager;

    private List<PointData> points = List.of();

    private Path sourceFile;

    private Path destinationFile;

    private boolean busy;

    private boolean preferencesLoadFailed;

    @FXML
    private void initialize() {

        configureTable();

        try {

            styleManager = new StyleManager();

            try {

                styleManager.loadStyles();

                preferencesLoadFailed = false;

                statusLabel.setText("Prêt");

            } catch (IOException exception) {

                preferencesLoadFailed = true;

                statusLabel.setText(
                        "Préférences non chargées : style par défaut utilisé."
                );

                Platform.runLater(() -> showAlert(
                        Alert.AlertType.WARNING,
                        "Préférences",
                        "Impossible de charger les styles enregistrés.",
                        exception.getMessage()
                ));
            }

        } catch (IOException exception) {

            statusLabel.setText(
                    "Impossible d'initialiser le gestionnaire de styles."
            );

            Platform.runLater(() -> showAlert(
                    Alert.AlertType.ERROR,
                    "Initialisation",
                    "Le gestionnaire de styles est inaccessible.",
                    exception.getMessage()
            ));
        }

        refreshStyles();

        updateControls();
    }

    private void configureTable() {

        nameColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getName()
                )
        );

        longitudeColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(
                        data.getValue().getLongitude()
                )
        );

        latitudeColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(
                        data.getValue().getLatitude()
                )
        );

        typeColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getType()
                )
        );

        genreColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getGenre()
                )
        );

        pointsTable.setPlaceholder(
                new Label("Aucune donnée importée")
        );
    }

    @FXML
    private void importExcel() {

        if (busy) {
            return;
        }

        FileChooser chooser = new FileChooser();

        chooser.setTitle("Importer un fichier Excel");

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "Fichiers Excel (*.xls, *.xlsx)",
                        "*.xls",
                        "*.xlsx"
                )
        );

        File selectedFile = chooser.showOpenDialog(getWindow());

        if (selectedFile == null) {
            return;
        }

        Path selectedPath = selectedFile.toPath();

        points = List.of();

        sourceFile = null;

        pointsTable.getItems().clear();

        pointsLabel.setText("0 point");

        sourceField.setText(
                selectedPath.toString()
        );

        Task<List<PointData>> task = new Task<>() {

            @Override
            protected List<PointData> call() throws Exception {

                return excelReader.read(selectedPath);
            }
        };

        executeTask(
                task,
                "Lecture du fichier Excel...",
                importedPoints -> {

                    points = List.copyOf(importedPoints);

                    sourceFile = selectedPath;

                    pointsTable.getItems().setAll(points);

                    pointsLabel.setText(
                            points.size() + " point(s) importé(s)"
                    );

                    statusLabel.setText(
                            "Le fichier Excel a été chargé."
                    );
                },
                "Erreur d'importation"
        );
    }

    @FXML
    private void chooseDestination() {

        if (busy) {
            return;
        }

        FileChooser chooser = new FileChooser();

        chooser.setTitle("Enregistrer le fichier KML");

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "Fichier KML (*.kml)",
                        "*.kml"
                )
        );

        if (sourceFile != null) {

            String filename = sourceFile
                    .getFileName()
                    .toString();

            int extensionIndex = filename.lastIndexOf('.');

            if (extensionIndex > 0) {

                filename = filename.substring(
                        0,
                        extensionIndex
                );
            }

            chooser.setInitialFileName(filename + ".kml");

        } else {

            chooser.setInitialFileName("plotmap.kml");
        }

        File selectedFile = chooser.showSaveDialog(getWindow());

        if (selectedFile == null) {
            return;
        }

        Path selectedPath = selectedFile.toPath();

        if (!selectedPath.getFileName()
                .toString()
                .toLowerCase(Locale.ROOT)
                .endsWith(".kml")) {

            selectedPath = selectedPath.resolveSibling(
                    selectedPath.getFileName() + ".kml"
            );
        }

        destinationFile = selectedPath
                .toAbsolutePath()
                .normalize();

        destinationField.setText(
                destinationFile.toString()
        );

        statusLabel.setText(
                "Destination sélectionnée."
        );

        updateControls();
    }

    @FXML
    private void generateKml() {

        if (busy
                || points.isEmpty()
                || sourceFile == null
                || destinationFile == null
                || styleManager == null) {

            return;
        }

        Path output = destinationFile;

        if (Files.isDirectory(output)) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Destination incorrecte",
                    "La destination doit être un fichier KML.",
                    output.toString()
            );

            return;
        }

        if (Files.exists(output)) {

            Alert confirmation = new Alert(
                    Alert.AlertType.CONFIRMATION
            );

            confirmation.initOwner(getWindow());

            confirmation.setTitle(
                    "Remplacer le fichier"
            );

            confirmation.setHeaderText(
                    "Un fichier KML existe déjà."
            );

            confirmation.setContentText(
                    "Souhaitez-vous le remplacer ?"
            );

            if (confirmation.showAndWait()
                    .orElse(ButtonType.CANCEL) != ButtonType.OK) {

                return;
            }
        }

        List<PointData> data = List.copyOf(points);

        Task<Void> task = new Task<>() {

            @Override
            protected Void call() throws Exception {

                kmlGenerator.generate(
                        data,
                        styleManager,
                        output
                );

                return null;
            }
        };

        executeTask(
                task,
                "Génération du fichier KML...",
                result -> {

                    statusLabel.setText(
                            "Fichier KML généré avec succès."
                    );

                    showAlert(
                            Alert.AlertType.INFORMATION,
                            "Exportation réussie",
                            data.size() + " point(s) exporté(s).",
                            "Fichier :\n"
                                    + output
                                    + "\n\nConservez également le dossier "
                                    + "d'images associé au fichier KML."
                    );
                },
                "Erreur de génération"
        );
    }

    @FXML
    private void openStyles() {

        if (busy || styleManager == null) {
            return;
        }

        if (preferencesLoadFailed) {

            Alert confirmation = new Alert(
                    Alert.AlertType.CONFIRMATION
            );

            confirmation.initOwner(getWindow());

            confirmation.setTitle(
                    "Préférences non chargées"
            );

            confirmation.setHeaderText(
                    "Les anciennes préférences sont illisibles."
            );

            confirmation.setContentText(
                    "Enregistrer de nouveaux styles pourra remplacer "
                            + "le fichier de préférences existant.\n\n"
                            + "Sauvegardez ce fichier au préalable "
                            + "si vous souhaitez le conserver.\n\n"
                            + "Continuer vers la configuration ?"
            );

            if (confirmation.showAndWait()
                    .orElse(ButtonType.CANCEL) != ButtonType.OK) {

                return;
            }
        }

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/plotmap/view/styles-view.fxml"
                    )
            );

            Parent root = loader.load();

            StyleController controller = loader.getController();

            controller.configure(styleManager);

            Scene scene = new Scene(root, 940, 730);

            scene.getStylesheets().addAll(
                    sourceField.getScene().getStylesheets()
            );

            Stage stage = new Stage();

            stage.setTitle(
                    "Plot Map — Configuration des styles"
            );

            stage.initOwner(getWindow());

            stage.initModality(Modality.WINDOW_MODAL);

            stage.setMinWidth(780);

            stage.setMinHeight(600);

            stage.setScene(scene);

            stage.showAndWait();

            refreshStyles();

            if (controller.hasSavedChanges()) {

                preferencesLoadFailed = false;

                statusLabel.setText(
                        "Configurations cartographiques mises à jour."
                );
            }

            updateControls();

        } catch (IOException | RuntimeException exception) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Configuration indisponible",
                    "Impossible d'ouvrir la fenêtre des styles.",
                    exception.getMessage()
            );
        }
    }

    private <T> void executeTask(
            Task<T> task,
            String message,
            Consumer<T> onSuccess,
            String errorTitle
    ) {

        busy = true;

        statusLabel.setText(message);

        updateControls();

        task.setOnSucceeded(event -> {

            busy = false;

            onSuccess.accept(task.getValue());

            updateControls();
        });

        task.setOnFailed(event -> {

            busy = false;

            Throwable error = task.getException();

            statusLabel.setText(errorTitle);

            updateControls();

            showAlert(
                    Alert.AlertType.ERROR,
                    errorTitle,
                    "Le traitement n'a pas pu être terminé.",
                    error == null
                            ? "Erreur inconnue."
                            : error.getMessage()
            );
        });

        task.setOnCancelled(event -> {

            busy = false;

            statusLabel.setText(
                    "Le traitement a été annulé."
            );

            updateControls();
        });

        Thread worker = new Thread(
                task,
                "plotmap-worker"
        );

        worker.setDaemon(true);

        worker.start();
    }

    private void refreshStyles() {

        if (styleManager == null) {

            stylesLabel.setText(
                    "Styles indisponibles"
            );

            return;
        }

        stylesLabel.setText(
                styleManager.getStyles().size()
                        + " style(s) personnalisé(s)"
                        + " — style par défaut disponible"
        );
    }

    private void updateControls() {

        importButton.setDisable(busy);

        destinationButton.setDisable(busy);

        configureStylesButton.setDisable(
                busy || styleManager == null
        );

        configureStylesMenuItem.setDisable(
                busy || styleManager == null
        );

        generateButton.setDisable(
                busy
                        || points.isEmpty()
                        || sourceFile == null
                        || destinationFile == null
                        || styleManager == null
        );

        progressIndicator.setVisible(busy);

        progressIndicator.setManaged(busy);
    }

    public boolean isBusy() {

        return busy;
    }

    @FXML
    private void showAbout() {

        showAlert(
                Alert.AlertType.INFORMATION,
                "À propos de Plot Map",
                "Plot Map — Version 1.0.0",
                "Application de conversion Excel vers KML.\n\n"
                        + "Projet Java SIL3/RIT3\n"
                        + "UATM GASA FORMATION\n"
                        + "Année académique 2026-2027."
        );
    }

    @FXML
    private void exitApplication() {

        if (!busy) {

            Platform.exit();
        }
    }

    private Window getWindow() {

        return sourceField
                .getScene()
                .getWindow();
    }

    private void showAlert(
            Alert.AlertType type,
            String title,
            String header,
            String content
    ) {

        Alert alert = new Alert(type);

        alert.initOwner(getWindow());

        alert.setTitle(title);

        alert.setHeaderText(header);

        alert.setContentText(
                content == null ? "" : content
        );

        alert.getDialogPane().setMinHeight(
                javafx.scene.layout.Region.USE_PREF_SIZE
        );

        alert.showAndWait();
    }
}